-- What the last start changed, so a wrong tap can be taken back: `{sessionId, startedAt, before, after}`.
alter table public.events add column live_undo jsonb;

create function public.programme_times(p_event_id text)
returns jsonb
language sql
stable
security definer
set search_path = ''
as $$
  select jsonb_build_object(
    'endsAt', e.ends_at,
    'items', coalesce((
      select jsonb_agg(jsonb_build_object('id', s.id, 'startsAt', s.starts_at, 'endsAt', s.ends_at) order by s.starts_at, s.id)
      from public.sessions s
      where s.event_id = e.id
    ), '[]')
  )
  from public.events e
  where e.id = p_event_id;
$$;

-- Starts one item now and moves the rest around it. The one that was on ends now, and the picked one keeps its length.
-- What it skipped comes right after it, and everything later moves by the same amount.
create function public.move_times_for_start(p_event_id text, p_session_id text)
returns void
language plpgsql
security definer
set search_path = ''
as $$
declare
  starts timestamptz := date_trunc('minute', now());
  picked public.sessions;
  live public.sessions;
  picked_stage text;
  ends timestamptz;
  skipped text[];
  later text[];
  skipped_shift interval;
  later_shift interval;
begin
  select * into picked from public.sessions s where s.id = p_session_id;
  picked_stage := public.stage(picked);
  ends := starts + (picked.ends_at - picked.starts_at);

  if picked_stage is null then
    select * into live
    from public.sessions s
    where s.event_id = p_event_id and s.starts_at <= now() and s.ends_at > starts
      and (s.starts_at, s.id) < (picked.starts_at, picked.id)
    order by s.starts_at desc, s.id desc
    limit 1;
  else
    select s.* into live from public.sessions s join public.events e on e.live_session_id = s.id where e.id = p_event_id;
  end if;

  select array_agg(s.id) into skipped
  from public.sessions s
  where s.event_id = p_event_id and (s.starts_at, s.id) < (picked.starts_at, picked.id)
    and coalesce(public.stage(s) = 'UPCOMING' and picked_stage = 'UPCOMING', s.starts_at > now());
  select array_agg(s.id) into later
  from public.sessions s
  where s.event_id = p_event_id and (s.starts_at, s.id) > (picked.starts_at, picked.id)
    and coalesce(public.stage(s), 'UPCOMING') = 'UPCOMING';

  if cardinality(skipped) > 0 then
    select ends - min(s.starts_at), max(s.ends_at) + (ends - min(s.starts_at)) into skipped_shift, ends
    from public.sessions s
    where s.id = any (skipped);
  end if;
  later_shift := ends - picked.ends_at;
  if picked_stage = 'ENDED' then
    select greatest(ends - min(s.starts_at), interval '0') into later_shift from public.sessions s where s.id = any (later);
  end if;

  update public.sessions s set starts_at = s.starts_at + skipped_shift, ends_at = s.ends_at + skipped_shift where s.id = any (skipped);
  update public.sessions s set starts_at = s.starts_at + later_shift, ends_at = s.ends_at + later_shift where s.id = any (later);
  update public.sessions s
  set starts_at = least(s.starts_at, starts - interval '1 minute'), ends_at = starts
  where s.id = live.id and s.id <> picked.id;
  update public.sessions s set starts_at = starts, ends_at = starts + (picked.ends_at - picked.starts_at) where s.id = picked.id;
  perform public.move_later_sessions(p_event_id, starts, interval '0');
end;
$$;

-- Takes back a start made less than three minutes ago, unless the times have changed since.
create function public.undo_recent_start(p_event_id text)
returns void
language plpgsql
security definer
set search_path = ''
as $$
declare
  event public.events;
begin
  select * into event from public.events e where e.id = p_event_id;
  if event.live_undo is null
    or event.live_started_at <= now() - interval '3 minutes'
    or event.live_undo -> 'after' is distinct from public.programme_times(p_event_id) then
    return;
  end if;
  update public.sessions s
  set starts_at = (saved.item ->> 'startsAt')::timestamptz, ends_at = (saved.item ->> 'endsAt')::timestamptz
  from jsonb_array_elements(event.live_undo -> 'before' -> 'items') as saved (item)
  where s.id = saved.item ->> 'id' and s.event_id = p_event_id;
  update public.events e
  set ends_at = (event.live_undo -> 'before' ->> 'endsAt')::timestamptz,
      live_session_id = event.live_undo ->> 'sessionId',
      live_started_at = (event.live_undo ->> 'startedAt')::timestamptz,
      live_undo = null
  where e.id = p_event_id;
end;
$$;

drop function public.start_session(text, text);

-- The lock makes a second organiser wait, and starting what is already on changes nothing, so the times never move
-- twice. A preview does the same work, then takes it back.
create function public.start_session(p_event_id text, p_session_id text, p_move boolean default false, p_preview boolean default false)
returns jsonb
language plpgsql
security definer
set search_path = ''
as $$
declare
  event public.events := public.live_event_for_update(p_event_id);
  before jsonb;
begin
  if not exists (select 1 from public.sessions s where s.id = p_session_id and s.event_id = p_event_id) then
    raise exception 'No session with that ID.' using errcode = 'P0002';
  end if;
  if event.live_session_id is distinct from p_session_id or not public.is_eat_today(event.live_started_at) then
    perform public.undo_recent_start(p_event_id);
    select * into event from public.events e where e.id = p_event_id;
  end if;
  if event.live_session_id is distinct from p_session_id or not public.is_eat_today(event.live_started_at) then
    before := public.programme_times(p_event_id);
    if p_move then
      perform public.move_times_for_start(p_event_id, p_session_id);
    end if;
    update public.events e
    set live_session_id = p_session_id,
        live_started_at = now(),
        live_undo = jsonb_build_object(
          'sessionId', event.live_session_id, 'startedAt', event.live_started_at,
          'before', before, 'after', public.programme_times(p_event_id)
        )
    where e.id = p_event_id;
  end if;
  if p_preview then
    raise exception '%', public.programme_times(p_event_id) using errcode = 'AN200';
  end if;
  return public.programme_times(p_event_id);
exception when sqlstate 'AN200' then
  return sqlerrm::jsonb;
end;
$$;

create or replace function public.follow_planned_times(p_event_id text)
returns void
language plpgsql
security definer
set search_path = ''
as $$
begin
  perform public.live_event_for_update(p_event_id);
  perform public.undo_recent_start(p_event_id);
  update public.events e set live_session_id = null, live_started_at = null, live_undo = null where e.id = p_event_id;
end;
$$;

-- `p_was_starts` and `p_was_ends` are the times the organiser was looking at. When they are no longer the saved ones,
-- someone else changed them first and nothing moves.
create function public.change_session_times(
  p_event_id text,
  p_session_id text,
  p_was_starts timestamptz,
  p_was_ends timestamptz,
  p_starts timestamptz,
  p_ends timestamptz,
  p_move_later boolean default true,
  p_preview boolean default false
)
returns jsonb
language plpgsql
security definer
set search_path = ''
as $$
declare
  event public.events := public.programme_event_for_update(p_event_id);
  running boolean := event.status = 'SCHEDULED' and (event.starts_at <= now() or public.is_eat_today(event.starts_at));
  current_session public.sessions;
  clash public.sessions;
  phase text;
begin
  select * into current_session from public.sessions s where s.id = p_session_id and s.event_id = p_event_id;
  if current_session.id is null then
    raise exception 'No session with that ID.' using errcode = 'P0002';
  end if;
  if p_was_starts is distinct from current_session.starts_at or p_was_ends is distinct from current_session.ends_at then
    raise exception 'Someone else changed these times. Check them and try again.' using errcode = '23505';
  end if;
  phase := coalesce(public.stage(current_session), case
    when not running or current_session.starts_at > now() then 'UPCOMING'
    when current_session.ends_at > now() then 'LIVE'
    else 'ENDED'
  end);
  if phase = 'ENDED' then
    raise exception '“%” is over, so its times can''t be changed.', current_session.title using errcode = '23505';
  end if;
  if p_starts is null or p_ends is null or p_ends - p_starts not between interval '5 minutes' and interval '8 hours' then
    raise exception 'A session or break lasts 5 minutes to 8 hours.' using errcode = 'AN422', detail = 'endsAt';
  end if;
  if phase = 'LIVE' and p_starts <> current_session.starts_at then
    raise exception '“%” has already started.', current_session.title using errcode = 'AN422', detail = 'startsAt';
  end if;
  if p_starts <> current_session.starts_at and (p_starts < event.doors_open_at or (running and p_starts < date_trunc('minute', now()))) then
    raise exception 'It can''t start that early.' using errcode = 'AN422', detail = 'startsAt';
  end if;
  if running and p_ends <= now() then
    raise exception 'It can''t end before now. Start the next one instead.' using errcode = 'AN422', detail = 'endsAt';
  end if;

  if p_move_later then
    update public.sessions s
    set starts_at = s.starts_at + (p_ends - current_session.ends_at), ends_at = s.ends_at + (p_ends - current_session.ends_at)
    where s.event_id = p_event_id and (s.starts_at, s.id) > (current_session.starts_at, current_session.id);
  end if;
  update public.sessions s set starts_at = p_starts, ends_at = p_ends where s.id = p_session_id;
  select * into clash
  from public.sessions s
  where s.event_id = p_event_id and s.id <> p_session_id and s.starts_at < p_ends and s.ends_at > p_starts
  order by s.starts_at, s.id
  limit 1;
  if clash.id is not null then
    raise exception '“%” is on from % to %. Pick another time.', clash.title, public.eat_time(clash.starts_at), public.eat_time(clash.ends_at)
      using errcode = 'AN422', detail = 'overlap';
  end if;
  perform public.move_later_sessions(p_event_id, p_starts, interval '0');

  if p_preview then
    raise exception '%', public.programme_times(p_event_id) using errcode = 'AN200';
  end if;
  return public.programme_times(p_event_id);
exception when sqlstate 'AN200' then
  return sqlerrm::jsonb;
end;
$$;

revoke execute on function public.programme_times(text) from public, anon, authenticated;
revoke execute on function public.move_times_for_start(text, text) from public, anon, authenticated;
revoke execute on function public.undo_recent_start(text) from public, anon, authenticated;
revoke execute on function public.start_session(text, text, boolean, boolean) from public, anon;
revoke execute on function public.change_session_times(text, text, timestamptz, timestamptz, timestamptz, timestamptz, boolean, boolean) from public, anon;
grant execute on function public.start_session(text, text, boolean, boolean) to authenticated;
grant execute on function public.change_session_times(text, text, timestamptz, timestamptz, timestamptz, timestamptz, boolean, boolean) to authenticated;
