-- The months without talks, every year. Add or delete a row to close or open one.
create table public.closed_talk_months (
  month integer primary key check (month between 1 and 12)
);

insert into public.closed_talk_months (month) values (11), (12);

alter table public.closed_talk_months enable row level security;
revoke all on public.closed_talk_months from anon, authenticated;

alter table public.talk_submissions
  add column preferred_month date check (extract(day from preferred_month) = 1);

-- The next 12 months in Nairobi, as 'YYYY-MM', without the closed ones.
create function public.open_talk_months()
returns setof text
language sql
stable
security definer
set search_path = ''
as $$
  select to_char(m.starts, 'YYYY-MM')
  from generate_series(1, 12) as ahead(months)
  cross join lateral (
    select date_trunc('month', now() at time zone 'Africa/Nairobi') + make_interval(months => ahead.months) as starts
  ) m
  where extract(month from m.starts) not in (select c.month from public.closed_talk_months c)
  order by m.starts;
$$;

revoke execute on function public.open_talk_months() from public, anon;
grant execute on function public.open_talk_months() to authenticated;

-- The call for speakers is open all year, so saving and submitting no longer check a closing date.
create or replace function public.save_talk_submission(p_submission jsonb)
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
  wanted_month text;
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
  if p_submission ? 'preferredMonth' then
    wanted_month := p_submission ->> 'preferredMonth';
    if wanted_month is distinct from to_char(s.preferred_month, 'YYYY-MM') then
      if wanted_month is not null and wanted_month not in (select public.open_talk_months()) then
        raise exception 'Pick a month that is open for talks.' using errcode = 'AN422', detail = 'preferredMonth';
      end if;
      s.preferred_month := to_date(wanted_month, 'YYYY-MM');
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
      material_links = s.material_links, own_role = s.own_role, preferred_month = s.preferred_month,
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

create or replace function public.submit_talk_submission(p_id text)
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
  missing := public.first_missing_talk_field(p_id);
  if missing is not null then
    raise exception 'A talk needs its %.', missing using errcode = 'AN422', detail = missing;
  end if;
  if s.preferred_month is not null
     and to_char(s.preferred_month, 'YYYY-MM') not in (select public.open_talk_months()) then
    raise exception 'Pick a month that is open for talks.' using errcode = 'AN422', detail = 'preferredMonth';
  end if;
  update public.talk_submissions t
  set status = 'SUBMITTED', submitted_at = now()
  where t.id = p_id
  returning * into s;
  return s;
end;
$$;

drop table public.call_for_speakers;
