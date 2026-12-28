create table public.member_blocks (
  blocker_id uuid not null references public.members (id) on delete cascade,
  blocked_id uuid not null references public.members (id) on delete cascade,
  created_at timestamptz not null default now(),
  primary key (blocker_id, blocked_id),
  check (blocker_id <> blocked_id)
);

create index member_blocks_blocked_id_idx on public.member_blocks (blocked_id);

alter table public.member_blocks enable row level security;

create policy "Members see their own blocks" on public.member_blocks
  for select to authenticated
  using (public.is_member() and blocker_id = (select auth.uid()));

create function public.is_blocked_between(a uuid, b uuid)
returns boolean
language sql
stable
security definer
set search_path = ''
as $$
  select exists (
    select 1 from public.member_blocks mb
    where (mb.blocker_id = a and mb.blocked_id = b)
       or (mb.blocker_id = b and mb.blocked_id = a)
  );
$$;

create policy "Blocked members are hidden" on public.members
  as restrictive
  for select to authenticated
  using (id = (select auth.uid()) or not public.is_blocked_between((select auth.uid()), id));

create function public.block_member(p_member_id uuid)
returns boolean
language plpgsql
security definer
set search_path = ''
as $$
declare
  me uuid := auth.uid();
begin
  if not public.is_member() then
    raise exception 'Not a member' using errcode = '42501';
  end if;
  if p_member_id is null or p_member_id = me then
    raise exception 'You cannot block yourself.' using errcode = 'AN422', detail = 'memberId';
  end if;
  if not exists (select 1 from public.members m where m.id = p_member_id) then
    raise exception 'No member with that ID.' using errcode = 'P0002';
  end if;
  if exists (
    select 1 from public.member_blocks mb where mb.blocker_id = me and mb.blocked_id = p_member_id
  ) then
    raise exception 'You have already blocked this member.' using errcode = '23505';
  end if;
  delete from public.connections c
  where c.member_a = least(me, p_member_id) and c.member_b = greatest(me, p_member_id);
  delete from public.connection_requests r
  where (r.requester_id = me and r.recipient_id = p_member_id)
     or (r.requester_id = p_member_id and r.recipient_id = me);
  insert into public.member_blocks (blocker_id, blocked_id) values (me, p_member_id);
  return true;
end;
$$;

create function public.unblock_member(p_member_id uuid)
returns boolean
language plpgsql
security definer
set search_path = ''
as $$
declare
  removed integer;
begin
  if not public.is_member() then
    raise exception 'Not a member' using errcode = '42501';
  end if;
  delete from public.member_blocks mb
  where mb.blocker_id = auth.uid() and mb.blocked_id = p_member_id;
  get diagnostics removed = row_count;
  if removed = 0 then
    raise exception 'You have not blocked that member.' using errcode = 'P0002';
  end if;
  return true;
end;
$$;

create function public.my_blocks()
returns table (member_id uuid, blocked_at timestamptz)
language plpgsql
stable
security definer
set search_path = ''
as $$
begin
  if not public.is_member() then
    raise exception 'Not a member' using errcode = '42501';
  end if;
  return query
    select mb.blocked_id, mb.created_at
    from public.member_blocks mb
    where mb.blocker_id = auth.uid()
    order by mb.created_at desc, mb.blocked_id;
end;
$$;

create or replace function public.my_network()
returns jsonb
language plpgsql
stable
security definer
set search_path = ''
as $$
declare
  me uuid := auth.uid();
  result jsonb;
begin
  if not public.is_member() then
    raise exception 'Not a member' using errcode = '42501';
  end if;
  with mine as (
    select case when c.member_a = me then c.member_b else c.member_a end as other_id
    from public.connections c
    where (c.member_a = me or c.member_b = me)
      and not public.is_blocked_between(me, case when c.member_a = me then c.member_b else c.member_a end)
  ),
  shared as (
    select mine.other_id, count(mt_other.topic_id)::integer as shared_topics
    from mine
    left join public.member_topics mt_me on mt_me.member_id = me
    left join public.member_topics mt_other
      on mt_other.member_id = mine.other_id and mt_other.topic_id = mt_me.topic_id
    group by mine.other_id
  ),
  shared_topic_ids as (
    select distinct mt_me.topic_id
    from mine
    join public.member_topics mt_me on mt_me.member_id = me
    join public.member_topics mt_other on mt_other.member_id = mine.other_id and mt_other.topic_id = mt_me.topic_id
  )
  select jsonb_build_object(
    'connectionCount', (select count(*) from mine),
    'sharedTopicCount', (select count(*) from shared_topic_ids),
    'members', coalesce((
      select jsonb_agg(jsonb_build_object('memberId', s.other_id, 'sharedTopics', s.shared_topics)
        order by s.shared_topics desc, lower(m.display_name), s.other_id)
      from shared s join public.members m on m.id = s.other_id
    ), '[]'::jsonb),
    'links', coalesce((
      select jsonb_agg(jsonb_build_object('a', c.member_a, 'b', c.member_b) order by c.member_a, c.member_b)
      from public.connections c
      where c.member_a in (select other_id from mine) and c.member_b in (select other_id from mine)
    ), '[]'::jsonb)
  ) into result;
  return result;
end;
$$;

create or replace function public.send_connection_request(p_member_id uuid, p_note text)
returns table (state text, at timestamptz)
language plpgsql
security definer
set search_path = ''
as $$
declare
  me uuid := auth.uid();
  clean_note text := nullif(btrim(coalesce(p_note, '')), '');
  made_at timestamptz;
  sender_name text;
begin
  if not public.is_member() then
    raise exception 'Not a member' using errcode = '42501';
  end if;
  if p_member_id is null or p_member_id = me then
    raise exception 'You cannot connect to yourself.' using errcode = 'AN422', detail = 'memberId';
  end if;
  if char_length(clean_note) > 200 then
    raise exception 'A note can be at most 200 characters.' using errcode = 'AN422', detail = 'note';
  end if;
  if not exists (select 1 from public.members m where m.id = p_member_id)
    or public.is_blocked_between(me, p_member_id) then
    raise exception 'No member with that ID.' using errcode = 'P0002';
  end if;
  if exists (
    select 1 from public.connections c
    where c.member_a = least(me, p_member_id) and c.member_b = greatest(me, p_member_id)
  ) then
    raise exception 'You are already connected.' using errcode = '23505';
  end if;
  if exists (
    select 1 from public.connection_requests r
    where r.requester_id = me and r.recipient_id = p_member_id
  ) then
    raise exception 'You have already asked this member.' using errcode = '23505';
  end if;
  if exists (
    select 1 from public.connection_requests r
    where r.requester_id = p_member_id and r.recipient_id = me
  ) then
    delete from public.connection_requests r
    where r.requester_id = p_member_id and r.recipient_id = me;
    insert into public.connections (member_a, member_b)
    values (least(me, p_member_id), greatest(me, p_member_id))
    returning public.connections.connected_at into made_at;
    return query select 'CONNECTED'::text, made_at;
    return;
  end if;
  insert into public.connection_requests (requester_id, recipient_id, note)
  values (me, p_member_id, clean_note)
  returning public.connection_requests.created_at into made_at;
  select m.display_name into sender_name from public.members m where m.id = me;
  insert into public.notifications (member_id, type, title, body, target, dedupe_key)
  values (
    p_member_id,
    'CONNECTION_REQUEST',
    sender_name || ' wants to connect',
    coalesce(clean_note, 'Open their profile to accept or ignore.'),
    jsonb_build_object('type', 'MEMBER', 'id', me),
    format('connection-request:%s:%s', me, extract(epoch from made_at))
  );
  return query select 'REQUEST_SENT'::text, made_at;
end;
$$;

create or replace function public.my_connection_requests()
returns jsonb
language plpgsql
stable
security definer
set search_path = ''
as $$
declare
  me uuid := auth.uid();
begin
  if not public.is_member() then
    raise exception 'Not a member' using errcode = '42501';
  end if;
  return jsonb_build_object(
    'received', coalesce((
      select jsonb_agg(
        jsonb_build_object(
          'memberId', r.requester_id,
          'note', r.note,
          'sentAt', r.created_at,
          'sharedTopics', coalesce((
            select jsonb_agg(t.name order by t.name)
            from public.member_topics mt_me
            join public.member_topics mt_other
              on mt_other.topic_id = mt_me.topic_id and mt_other.member_id = r.requester_id
            join public.topics t on t.id = mt_me.topic_id
            where mt_me.member_id = me
          ), '[]'::jsonb)
        )
        order by r.created_at desc, r.requester_id
      )
      from public.connection_requests r
      where r.recipient_id = me and r.status = 'PENDING'
        and not public.is_blocked_between(me, r.requester_id)
    ), '[]'::jsonb),
    'sentCount', (
      select count(*) from public.connection_requests r
      where r.requester_id = me and not public.is_blocked_between(me, r.recipient_id)
    )
  );
end;
$$;

create or replace function public.connect_by_code(p_payload text)
returns table (member_id uuid, connected_at timestamptz)
language plpgsql
security definer
set search_path = ''
as $$
declare
  code_text text;
  owner uuid;
begin
  if not public.is_member() then
    raise exception 'Not a member' using errcode = '42501';
  end if;
  code_text := substring(coalesce(p_payload, '') from '^kke254:member:([0-9a-f]{24})$');
  if code_text is null then
    raise exception 'That is not a member code.' using errcode = 'AN422', detail = 'qrPayload';
  end if;
  select c.member_id into owner from public.connection_codes c where c.code = code_text;
  if owner is null or public.is_blocked_between(auth.uid(), owner) then
    raise exception 'No member has that code.' using errcode = 'P0002';
  end if;
  if owner = auth.uid() then
    raise exception 'That is your own code.' using errcode = 'AN422', detail = 'qrPayload';
  end if;
  return query select * from public.connect_to_member(owner);
  delete from public.connection_requests r
  where (r.requester_id = auth.uid() and r.recipient_id = owner)
     or (r.requester_id = owner and r.recipient_id = auth.uid());
end;
$$;

create or replace function public.member_talks(p_member_id uuid)
returns table (
  session_id text,
  event_id text,
  title text,
  event_title text,
  starts_at timestamptz,
  minutes integer
)
language sql
stable
security invoker
set search_path = ''
as $$
  select
    s.id,
    s.event_id,
    s.title,
    e.title,
    s.starts_at,
    (extract(epoch from (s.ends_at - s.starts_at)) / 60)::integer
  from public.sessions s
  join public.events e on e.id = s.event_id
  where not public.is_blocked_between(auth.uid(), p_member_id)
    and exists (
    select 1
    from public.session_speakers ss
    join public.speakers sp on sp.id = ss.speaker_id
    where ss.session_id = s.id and sp.member_id = p_member_id
  )
  order by s.starts_at desc, s.id;
$$;

create or replace function public.request_mentorship(p_mentor_id uuid)
returns boolean
language plpgsql
security definer
set search_path = ''
as $$
declare
  me uuid := auth.uid();
  accepting boolean;
begin
  if not public.is_member() then
    raise exception 'Not a member' using errcode = '42501';
  end if;
  select m.accepts_mentees into accepting from public.members m where m.id = p_mentor_id;
  if not found or public.is_blocked_between(me, p_mentor_id) then
    raise exception 'No member with that ID.' using errcode = 'P0002';
  end if;
  if p_mentor_id = me then
    raise exception 'You cannot ask yourself for mentorship.' using errcode = 'AN422', detail = 'memberId';
  end if;
  if not accepting then
    raise exception 'That member does not accept mentees.' using errcode = 'AN422', detail = 'memberId';
  end if;
  if exists (
    select 1 from public.mentorship_requests r where r.mentee_id = me and r.mentor_id = p_mentor_id
  ) then
    raise exception 'You have already asked this member.' using errcode = '23505';
  end if;
  insert into public.mentorship_requests (mentee_id, mentor_id) values (me, p_mentor_id);
  return true;
end;
$$;

revoke all on public.member_blocks from anon, authenticated;
grant select on public.member_blocks to authenticated;

revoke execute on function public.is_blocked_between(uuid, uuid) from public, anon;
revoke execute on function public.block_member(uuid) from public, anon;
revoke execute on function public.unblock_member(uuid) from public, anon;
revoke execute on function public.my_blocks() from public, anon;
grant execute on function public.is_blocked_between(uuid, uuid) to authenticated;
grant execute on function public.block_member(uuid) to authenticated;
grant execute on function public.unblock_member(uuid) to authenticated;
grant execute on function public.my_blocks() to authenticated;
