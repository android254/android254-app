create table public.call_for_speakers (
  id boolean primary key default true check (id),
  closes_at timestamptz not null
);

insert into public.call_for_speakers (closes_at)
values ('2027-02-10 23:59:00'::timestamp at time zone 'Africa/Nairobi');

create table public.talk_submissions (
  id text primary key check (length(id) between 1 and 64),
  member_id uuid not null references public.members (id) on delete cascade,
  title text not null default '',
  format text not null check (format in ('LIGHTNING', 'FULL_SESSION', 'WORKSHOP', 'PANEL')),
  abstract text not null default '',
  outline text not null default '',
  level text check (level in ('BEGINNER', 'INTERMEDIATE', 'ADVANCED')),
  prior_speaking text not null default '',
  is_first_time_speaker boolean not null default false,
  material_links text[] not null default '{}',
  own_role text not null default 'PANELIST' check (own_role in ('MODERATOR', 'PANELIST')),
  status text not null default 'DRAFT' check (status in ('DRAFT', 'SUBMITTED', 'ACCEPTED', 'DECLINED')),
  last_saved_at timestamptz not null default now(),
  submitted_at timestamptz,
  edited_at timestamptz,
  slot_session_id text references public.sessions (id) on delete set null,
  check (status = 'DRAFT' or submitted_at is not null),
  check (slot_session_id is null or status = 'ACCEPTED')
);

create index talk_submissions_member_id_idx on public.talk_submissions (member_id, last_saved_at desc);
create index talk_submissions_slot_session_id_idx on public.talk_submissions (slot_session_id);

create table public.talk_submission_topics (
  submission_id text not null references public.talk_submissions (id) on delete cascade,
  topic_id text not null references public.topics (id) on delete cascade,
  primary key (submission_id, topic_id)
);

create index talk_submission_topics_topic_id_idx on public.talk_submission_topics (topic_id);

create table public.panel_invites (
  submission_id text not null references public.talk_submissions (id) on delete cascade,
  member_id uuid not null references public.members (id) on delete cascade,
  role text not null check (role in ('MODERATOR', 'PANELIST')),
  status text not null default 'PENDING' check (status in ('PENDING', 'ACCEPTED', 'DECLINED', 'EXPIRED')),
  sent_at timestamptz not null default now(),
  expires_at timestamptz not null,
  primary key (submission_id, member_id)
);

create index panel_invites_member_id_idx on public.panel_invites (member_id);

create function public.set_panel_invite_expiry()
returns trigger
language plpgsql
set search_path = ''
as $$
begin
  if new.expires_at is null then
    new.expires_at := new.sent_at + interval '7 days';
  end if;
  return new;
end;
$$;

create trigger panel_invites_set_expiry
  before insert on public.panel_invites
  for each row execute function public.set_panel_invite_expiry();

create function public.owns_talk_submission(p_id text)
returns boolean
language sql
stable
security definer
set search_path = ''
as $$
  select public.is_member() and exists (
    select 1 from public.talk_submissions s where s.id = p_id and s.member_id = auth.uid()
  );
$$;

create function public.is_invited_to_talk(p_id text)
returns boolean
language sql
stable
security definer
set search_path = ''
as $$
  select public.is_member() and exists (
    select 1 from public.panel_invites i where i.submission_id = p_id and i.member_id = auth.uid()
  );
$$;

alter table public.call_for_speakers enable row level security;
alter table public.talk_submissions enable row level security;
alter table public.talk_submission_topics enable row level security;
alter table public.panel_invites enable row level security;

create policy "Members read the call for speakers" on public.call_for_speakers
  for select to authenticated using (public.is_member());

create policy "Members read their own and invited talks" on public.talk_submissions
  for select to authenticated
  using (public.owns_talk_submission(id) or public.is_invited_to_talk(id));

create policy "Members read the topics of their own and invited talks" on public.talk_submission_topics
  for select to authenticated
  using (public.owns_talk_submission(submission_id) or public.is_invited_to_talk(submission_id));

create policy "Members read the invites on their talks and their own" on public.panel_invites
  for select to authenticated
  using (public.is_member() and (member_id = (select auth.uid()) or public.owns_talk_submission(submission_id)));

create function public.talk_panel_is_overfull(p_id text)
returns boolean
language sql
stable
set search_path = ''
as $$
  select
    (select count(*) from public.panel_invites i
      where i.submission_id = p_id and (i.status = 'ACCEPTED' or (i.status = 'PENDING' and i.expires_at > now()))) > 4
    or
    (select (s.own_role = 'MODERATOR')::integer from public.talk_submissions s where s.id = p_id)
    + (select count(*) from public.panel_invites i
        where i.submission_id = p_id and i.role = 'MODERATOR'
          and (i.status = 'ACCEPTED' or (i.status = 'PENDING' and i.expires_at > now()))) > 1;
$$;

create function public.talk_panel_is_complete(p_id text)
returns boolean
language sql
stable
set search_path = ''
as $$
  select
    (select count(*) from public.panel_invites i
      where i.submission_id = p_id and (i.status = 'ACCEPTED' or (i.status = 'PENDING' and i.expires_at > now()))) between 2 and 4
    and
    (select (s.own_role = 'MODERATOR')::integer from public.talk_submissions s where s.id = p_id)
    + (select count(*) from public.panel_invites i
        where i.submission_id = p_id and i.role = 'MODERATOR'
          and (i.status = 'ACCEPTED' or (i.status = 'PENDING' and i.expires_at > now()))) = 1;
$$;

create function public.first_missing_talk_field(p_id text)
returns text
language plpgsql
stable
set search_path = ''
as $$
declare
  s public.talk_submissions;
begin
  select * into s from public.talk_submissions t where t.id = p_id;
  if length(trim(s.title)) = 0 then
    return 'title';
  elsif length(trim(s.abstract)) = 0 then
    return 'abstract';
  elsif length(trim(s.outline)) = 0 then
    return 'outline';
  elsif s.level is null then
    return 'level';
  elsif not exists (select 1 from public.talk_submission_topics tt where tt.submission_id = p_id) then
    return 'topicIds';
  elsif s.format = 'PANEL' and not public.talk_panel_is_complete(p_id) then
    return 'panelists';
  end if;
  return null;
end;
$$;

create function public.save_talk_submission(p_submission jsonb)
returns public.talk_submissions
language plpgsql
security definer
set search_path = ''
as $$
declare
  me uuid := auth.uid();
  sub_id text;
  s public.talk_submissions;
  existing boolean;
  wanted_status text;
  missing text;
  topic_ids text[];
  links text[];
begin
  if not public.is_member() then
    raise exception 'Not a member' using errcode = '42501';
  end if;
  if p_submission is null or jsonb_typeof(p_submission) <> 'object' then
    raise exception 'Send a talk submission.' using errcode = 'AN422', detail = 'id';
  end if;

  sub_id := trim(coalesce(p_submission ->> 'id', ''));
  if length(sub_id) not between 1 and 64 then
    raise exception 'A talk needs an ID.' using errcode = 'AN422', detail = 'id';
  end if;

  select * into s from public.talk_submissions t where t.id = sub_id for update;
  existing := found;
  if existing and s.member_id <> me then
    raise exception 'No talk with that ID.' using errcode = 'P0002';
  end if;

  if jsonb_typeof(p_submission -> 'status') = 'object' then
    wanted_status := p_submission -> 'status' ->> 'type';
  else
    wanted_status := p_submission ->> 'status';
  end if;

  if existing then
    if s.status in ('ACCEPTED', 'DECLINED') then
      raise exception 'This talk can no longer be edited.' using errcode = '23505';
    end if;
    if s.status = 'SUBMITTED' then
      if wanted_status = 'DRAFT' then
        raise exception 'This talk is already submitted.' using errcode = '23505';
      end if;
      if now() > (select c.closes_at from public.call_for_speakers c) then
        raise exception 'The call for speakers has closed.' using errcode = '23505';
      end if;
    end if;
  else
    s.id := sub_id;
    s.member_id := me;
    s.format := null;
    s.title := '';
    s.abstract := '';
    s.outline := '';
    s.level := null;
    s.prior_speaking := '';
    s.is_first_time_speaker := false;
    s.material_links := '{}';
    s.own_role := 'PANELIST';
    s.status := 'DRAFT';
  end if;

  if p_submission ? 'format' then
    s.format := p_submission ->> 'format';
  end if;
  if s.format is null or s.format not in ('LIGHTNING', 'FULL_SESSION', 'WORKSHOP', 'PANEL') then
    raise exception 'Pick a talk format.' using errcode = 'AN422', detail = 'format';
  end if;

  if p_submission ? 'title' then
    s.title := coalesce(p_submission ->> 'title', '');
  end if;
  if p_submission ? 'abstract' then
    s.abstract := coalesce(p_submission ->> 'abstract', '');
  end if;
  if p_submission ? 'outline' then
    s.outline := coalesce(p_submission ->> 'outline', '');
  end if;
  if p_submission ? 'priorSpeaking' then
    s.prior_speaking := coalesce(p_submission ->> 'priorSpeaking', '');
  end if;
  if p_submission ? 'level' then
    s.level := p_submission ->> 'level';
    if s.level is not null and s.level not in ('BEGINNER', 'INTERMEDIATE', 'ADVANCED') then
      raise exception 'Pick a level.' using errcode = 'AN422', detail = 'level';
    end if;
  end if;
  if p_submission ? 'ownRole' then
    s.own_role := coalesce(p_submission ->> 'ownRole', 'PANELIST');
    if s.own_role not in ('MODERATOR', 'PANELIST') then
      raise exception 'Pick a role.' using errcode = 'AN422', detail = 'ownRole';
    end if;
  end if;
  if p_submission ? 'isFirstTimeSpeaker' then
    if jsonb_typeof(p_submission -> 'isFirstTimeSpeaker') <> 'boolean' then
      raise exception 'Say whether this is your first talk.' using errcode = 'AN422', detail = 'isFirstTimeSpeaker';
    end if;
    s.is_first_time_speaker := (p_submission ->> 'isFirstTimeSpeaker')::boolean;
  end if;
  if p_submission ? 'materialLinks' then
    if jsonb_typeof(p_submission -> 'materialLinks') <> 'array' then
      raise exception 'Material links are a list.' using errcode = 'AN422', detail = 'materialLinks';
    end if;
    select coalesce(array_agg(l.value order by l.ordinality), '{}') into links
    from jsonb_array_elements_text(p_submission -> 'materialLinks') with ordinality as l(value, ordinality);
    s.material_links := links;
  end if;

  if p_submission ? 'topicIds' then
    if jsonb_typeof(p_submission -> 'topicIds') <> 'array' then
      raise exception 'Topics are a list.' using errcode = 'AN422', detail = 'topicIds';
    end if;
    select coalesce(array_agg(distinct t.value), '{}') into topic_ids
    from jsonb_array_elements_text(p_submission -> 'topicIds') as t(value);
    if exists (select 1 from unnest(topic_ids) u where not exists (select 1 from public.topics tp where tp.id = u)) then
      raise exception 'Unknown topic.' using errcode = 'AN422', detail = 'topicIds';
    end if;
  end if;

  if existing then
    update public.talk_submissions t set
      title = s.title, format = s.format, abstract = s.abstract, outline = s.outline, level = s.level,
      prior_speaking = s.prior_speaking, is_first_time_speaker = s.is_first_time_speaker,
      material_links = s.material_links, own_role = s.own_role,
      last_saved_at = case when s.status = 'DRAFT' then now() else t.last_saved_at end,
      edited_at = case when s.status = 'SUBMITTED' then now() else t.edited_at end
    where t.id = sub_id
    returning * into s;
  else
    s.last_saved_at := now();
    insert into public.talk_submissions
    select s.*;
  end if;

  if topic_ids is not null then
    delete from public.talk_submission_topics tt where tt.submission_id = sub_id;
    insert into public.talk_submission_topics (submission_id, topic_id)
    select sub_id, u from unnest(topic_ids) u;
  end if;

  if s.status = 'SUBMITTED' then
    missing := public.first_missing_talk_field(sub_id);
    if missing is not null then
      raise exception 'A submitted talk needs its %.', missing using errcode = 'AN422', detail = missing;
    end if;
  end if;

  select * into s from public.talk_submissions t where t.id = sub_id;
  return s;
end;
$$;

create function public.submit_talk_submission(p_id text)
returns public.talk_submissions
language plpgsql
security definer
set search_path = ''
as $$
declare
  s public.talk_submissions;
  missing text;
begin
  if not public.is_member() then
    raise exception 'Not a member' using errcode = '42501';
  end if;
  select * into s from public.talk_submissions t where t.id = p_id and t.member_id = auth.uid() for update;
  if not found then
    raise exception 'No talk with that ID.' using errcode = 'P0002';
  end if;
  if s.status <> 'DRAFT' then
    raise exception 'This talk is already submitted.' using errcode = '23505';
  end if;
  if now() > (select c.closes_at from public.call_for_speakers c) then
    raise exception 'The call for speakers has closed.' using errcode = '23505';
  end if;
  missing := public.first_missing_talk_field(p_id);
  if missing is not null then
    raise exception 'A talk needs its %.', missing using errcode = 'AN422', detail = missing;
  end if;
  update public.talk_submissions t
  set status = 'SUBMITTED', submitted_at = now()
  where t.id = p_id
  returning * into s;
  return s;
end;
$$;

create function public.invite_panelist(p_id text, p_member_id uuid, p_role text)
returns public.panel_invites
language plpgsql
security definer
set search_path = ''
as $$
declare
  s public.talk_submissions;
  invite public.panel_invites;
begin
  if not public.is_member() then
    raise exception 'Not a member' using errcode = '42501';
  end if;
  select * into s from public.talk_submissions t where t.id = p_id and t.member_id = auth.uid() for update;
  if not found then
    raise exception 'No talk with that ID.' using errcode = 'P0002';
  end if;
  if s.format <> 'PANEL' then
    raise exception 'Only a panel has panelists.' using errcode = 'AN422', detail = 'format';
  end if;
  if p_role is null or p_role not in ('MODERATOR', 'PANELIST') then
    raise exception 'Pick a role.' using errcode = 'AN422', detail = 'role';
  end if;
  if p_member_id is null or p_member_id = auth.uid()
     or not exists (select 1 from public.members m where m.id = p_member_id) then
    raise exception 'No member with that ID.' using errcode = 'AN422', detail = 'memberId';
  end if;
  if s.status not in ('DRAFT', 'SUBMITTED') then
    raise exception 'This talk can no longer change its panel.' using errcode = '23505';
  end if;

  if exists (
    select 1 from public.panel_invites i
    where i.submission_id = p_id and i.member_id = p_member_id
      and (i.status = 'ACCEPTED' or (i.status = 'PENDING' and i.expires_at > now()))
  ) then
    raise exception 'That member is already invited.' using errcode = '23505';
  end if;

  insert into public.panel_invites (submission_id, member_id, role)
  values (p_id, p_member_id, p_role)
  on conflict (submission_id, member_id) do update
    set role = excluded.role, status = 'PENDING', sent_at = now(), expires_at = now() + interval '7 days'
  returning * into invite;

  if public.talk_panel_is_overfull(p_id) then
    raise exception 'A panel has one moderator and at most 4 panelists.' using errcode = 'AN422', detail = 'panelists';
  end if;
  return invite;
end;
$$;

create function public.leave_panel(p_id text)
returns boolean
language plpgsql
security definer
set search_path = ''
as $$
declare
  changed integer;
begin
  if not public.is_member() then
    raise exception 'Not a member' using errcode = '42501';
  end if;
  update public.panel_invites i
  set status = 'DECLINED'
  where i.submission_id = p_id and i.member_id = auth.uid() and i.status in ('PENDING', 'ACCEPTED');
  get diagnostics changed = row_count;
  if changed = 0 then
    raise exception 'You are not on that panel.' using errcode = 'P0002';
  end if;
  return true;
end;
$$;

create function public.respond_to_panel_invite(p_id text, p_accept boolean)
returns public.panel_invites
language plpgsql
security definer
set search_path = ''
as $$
declare
  invite public.panel_invites;
begin
  if not public.is_member() then
    raise exception 'Not a member' using errcode = '42501';
  end if;
  select * into invite from public.panel_invites i
  where i.submission_id = p_id and i.member_id = auth.uid() for update;
  if not found then
    raise exception 'You are not invited to that panel.' using errcode = 'P0002';
  end if;
  if invite.status <> 'PENDING' or invite.expires_at <= now() then
    raise exception 'That invite has expired or was already answered.' using errcode = '23505';
  end if;
  update public.panel_invites i
  set status = case when coalesce(p_accept, false) then 'ACCEPTED' else 'DECLINED' end
  where i.submission_id = p_id and i.member_id = auth.uid()
  returning * into invite;
  return invite;
end;
$$;

revoke all on public.call_for_speakers, public.talk_submissions, public.talk_submission_topics, public.panel_invites
  from anon, authenticated;
grant select on public.call_for_speakers, public.talk_submissions, public.talk_submission_topics, public.panel_invites
  to authenticated;

revoke execute on function public.set_panel_invite_expiry() from public, anon, authenticated;
revoke execute on function public.talk_panel_is_overfull(text) from public, anon, authenticated;
revoke execute on function public.talk_panel_is_complete(text) from public, anon, authenticated;
revoke execute on function public.first_missing_talk_field(text) from public, anon, authenticated;
revoke execute on function public.owns_talk_submission(text) from public, anon;
revoke execute on function public.is_invited_to_talk(text) from public, anon;
revoke execute on function public.save_talk_submission(jsonb) from public, anon;
revoke execute on function public.submit_talk_submission(text) from public, anon;
revoke execute on function public.invite_panelist(text, uuid, text) from public, anon;
revoke execute on function public.leave_panel(text) from public, anon;
revoke execute on function public.respond_to_panel_invite(text, boolean) from public, anon;
grant execute on function public.owns_talk_submission(text) to authenticated;
grant execute on function public.is_invited_to_talk(text) to authenticated;
grant execute on function public.save_talk_submission(jsonb) to authenticated;
grant execute on function public.submit_talk_submission(text) to authenticated;
grant execute on function public.invite_panelist(text, uuid, text) to authenticated;
grant execute on function public.leave_panel(text) to authenticated;
grant execute on function public.respond_to_panel_invite(text, boolean) to authenticated;
