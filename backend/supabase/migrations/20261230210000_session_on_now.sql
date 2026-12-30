-- Not a foreign key: a second link between events and sessions would make PostgREST's embeds ambiguous. A session that
-- is gone counts as nothing picked.
alter table public.events
  add column live_session_id text,
  add column live_started_at timestamptz;

create function public.is_eat_today(p_at timestamptz)
returns boolean
language sql
stable
set search_path = ''
as $$
  select (p_at at time zone 'Africa/Nairobi')::date = (now() at time zone 'Africa/Nairobi')::date;
$$;

-- Where a session stands because an organiser picked what's on now: LIVE, ENDED or UPCOMING. Null means nobody picked
-- one today, or the meetup is over, so the planned times apply. PostgREST offers it as a column of `sessions`.
create function public.stage(session public.sessions)
returns text
language sql
stable
security definer
set search_path = ''
as $$
  select case
    when live.id = session.id then 'LIVE'
    when (session.starts_at, session.id) < (live.starts_at, live.id) then 'ENDED'
    else 'UPCOMING'
  end
  from public.events e
  join public.sessions live on live.id = e.live_session_id and live.event_id = e.id
  where e.id = session.event_id
    and e.status = 'SCHEDULED'
    and e.ends_at > now()
    and public.is_eat_today(e.live_started_at);
$$;

create function public.live_event_for_update(p_event_id text)
returns public.events
language plpgsql
security definer
set search_path = ''
as $$
declare
  event public.events := public.programme_event_for_update(p_event_id);
begin
  if event.status = 'DRAFT' then
    raise exception 'Publish this meetup before running it.' using errcode = '23505';
  end if;
  if event.starts_at > now() and not public.is_eat_today(event.starts_at) then
    raise exception 'You can start sessions on the day of the meetup.' using errcode = '23505';
  end if;
  return event;
end;
$$;

-- The lock makes a second organiser wait, and starting what is already on changes nothing.
create function public.start_session(p_event_id text, p_session_id text)
returns void
language plpgsql
security definer
set search_path = ''
as $$
declare
  event public.events := public.live_event_for_update(p_event_id);
begin
  if not exists (select 1 from public.sessions s where s.id = p_session_id and s.event_id = p_event_id) then
    raise exception 'No session with that ID.' using errcode = 'P0002';
  end if;
  if event.live_session_id = p_session_id and public.is_eat_today(event.live_started_at) then
    return;
  end if;
  update public.events e set live_session_id = p_session_id, live_started_at = now() where e.id = p_event_id;
end;
$$;

create function public.follow_planned_times(p_event_id text)
returns void
language plpgsql
security definer
set search_path = ''
as $$
begin
  perform public.live_event_for_update(p_event_id);
  update public.events e set live_session_id = null, live_started_at = null where e.id = p_event_id;
end;
$$;

revoke execute on function public.is_eat_today(timestamptz) from public, anon, authenticated;
revoke execute on function public.live_event_for_update(text) from public, anon, authenticated;
revoke execute on function public.start_session(text, text) from public, anon;
revoke execute on function public.follow_planned_times(text) from public, anon;
revoke execute on function public.stage(public.sessions) from public;
grant execute on function public.stage(public.sessions) to anon, authenticated, service_role;
grant execute on function public.start_session(text, text) to authenticated;
grant execute on function public.follow_planned_times(text) to authenticated;
