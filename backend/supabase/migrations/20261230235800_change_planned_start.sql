-- Something whose planned time has come hasn't started until an organiser starts it, so its start can still move.
-- Only the start of what an organiser started stays put. The rest is `change_session_times` as it was.
create or replace function public.change_session_times(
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
  picked_phase text;
  phase text;
begin
  select * into current_session from public.sessions s where s.id = p_session_id and s.event_id = p_event_id;
  if current_session.id is null then
    raise exception 'No session with that ID.' using errcode = 'P0002';
  end if;
  if p_was_starts is distinct from current_session.starts_at or p_was_ends is distinct from current_session.ends_at then
    raise exception 'Someone else changed these times. Check them and try again.' using errcode = '23505';
  end if;
  picked_phase := public.stage(current_session);
  phase := coalesce(picked_phase, case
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
  if picked_phase = 'LIVE' and p_starts <> current_session.starts_at then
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
