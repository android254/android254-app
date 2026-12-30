-- `live_alert` is the alert still waiting for an answer, as `kind:end:session`. `live_extended_until` is the end that the
-- 5 extra minutes gave, and `live_warned_for` the end already warned about, so moving the end warns again.
alter table public.events
  add column live_alert text,
  add column live_extended_until timestamptz,
  add column live_warned_for timestamptz;

create function public.clear_time_alert()
returns trigger
language plpgsql
set search_path = ''
as $$
begin
  new.live_alert := null;
  new.live_extended_until := null;
  new.live_warned_for := null;
  return new;
end;
$$;

create trigger clear_time_alert
  before update of live_session_id on public.events
  for each row
  when (old.live_session_id is distinct from new.live_session_id)
  execute function public.clear_time_alert();

alter table public.notifications drop constraint notifications_type_check;
alter table public.notifications add constraint notifications_type_check check (type in (
  'TALK_ACCEPTED', 'MEETUP_REMINDER', 'MENTOR_ASSIGNED', 'RECORDING_AVAILABLE', 'TRENDING_TOPIC',
  'WAITLIST_PROMOTED', 'EVENT_CANCELLED', 'EVENT_ANNOUNCED', 'EVENT_UPDATE', 'RSVP_RECEIVED', 'RATE_MEETUP',
  'TIME_ALERT', 'CONNECTION_REQUEST', 'GENERAL'
));

-- One notification per organiser and meetup, which each alert replaces, so "Time's up" takes the place of "5 minutes left".
create function public.send_time_alert(
  p_event_id text,
  p_alert text,
  p_title text,
  p_body text,
  p_can_start_next boolean,
  p_expires_at timestamptz
)
returns integer
language plpgsql
set search_path = ''
as $$
declare
  created integer;
begin
  update public.events e set live_alert = p_alert where e.id = p_event_id;
  insert into public.notifications as n (member_id, type, title, body, target, dedupe_key, push_expires_at)
  select
    o.member_id,
    'TIME_ALERT',
    p_title,
    p_body,
    jsonb_build_object('type', 'RUN_DAY', 'id', p_event_id, 'alertId', p_alert, 'canStartNext', p_can_start_next),
    'time:' || p_event_id,
    p_expires_at
  from public.event_organisers e
  join public.organisers o on o.member_id = e.member_id
  where e.event_id = p_event_id
  on conflict (member_id, dedupe_key) do update
    set title = excluded.title,
        body = excluded.body,
        target = excluded.target,
        push_expires_at = excluded.push_expires_at,
        read_at = null,
        created_at = now(),
        push_status = 'WAITING',
        push_attempts = 0,
        push_claimed_at = null;
  get diagnostics created = row_count;
  return created;
end;
$$;

-- Runs every minute. It only touches meetups where an organiser picked what's on now. Nobody answers, so: a warning
-- 5 minutes before the end, 5 extra minutes at the end, then the next one starts, though never before its own time.
-- It waits for a locked meetup, because other jobs lock it in the same second, and takes them by ID to avoid deadlocks.
create function public.run_time_alerts()
returns integer
language plpgsql
security definer
set search_path = ''
as $$
declare
  event public.events;
  live public.sessions;
  next public.sessions;
  extended_to timestamptz;
  before jsonb;
  created integer := 0;
begin
  for event in
    select e.*
    from public.events e
    where e.status = 'SCHEDULED' and e.live_session_id is not null and e.ends_at > now() and public.is_eat_today(e.live_started_at)
    order by e.id
    for update
  loop
    select * into live from public.sessions s where s.id = event.live_session_id and s.event_id = event.id;
    continue when live.id is null;
    select * into next
    from public.sessions s
    where s.event_id = event.id and (s.starts_at, s.id) > (live.starts_at, live.id)
    order by s.starts_at, s.id
    limit 1;

    if live.ends_at <= now() and event.live_extended_until = live.ends_at then
      if next.starts_at <= now() then
        before := public.programme_times(event.id);
        perform public.move_times_for_start(event.id, next.id);
        update public.events e
        set live_session_id = next.id,
            live_started_at = now(),
            live_undo = jsonb_build_object(
              'sessionId', event.live_session_id, 'startedAt', event.live_started_at,
              'before', before, 'after', public.programme_times(event.id)
            )
        where e.id = event.id;
      end if;
    elsif live.ends_at <= now() and next.id is not null then
      extended_to := date_trunc('minute', now()) + interval '5 minutes';
      perform public.move_later_sessions(event.id, next.starts_at, greatest(extended_to - next.starts_at, interval '0'));
      update public.sessions s set ends_at = extended_to where s.id = live.id;
      update public.events e set live_extended_until = extended_to, live_warned_for = extended_to where e.id = event.id;
      created := created + public.send_time_alert(
        event.id,
        format('up:%s:%s', extract(epoch from extended_to)::bigint, live.id),
        'Time''s up',
        format('“%s” gets 5 more minutes. “%s” starts at %s.', live.title, next.title, public.eat_time(greatest(next.starts_at, extended_to))),
        true,
        extended_to
      );
    elsif live.ends_at <= now() then
      if event.live_alert is distinct from format('up:%s:%s', extract(epoch from live.ends_at)::bigint, live.id) then
        created := created + public.send_time_alert(
          event.id,
          format('up:%s:%s', extract(epoch from live.ends_at)::bigint, live.id),
          'Time''s up',
          format('“%s” has had its time, and nothing is planned after it.', live.title),
          false,
          event.ends_at
        );
      end if;
    elsif live.ends_at <= now() + interval '5 minutes'
      and live.ends_at - interval '5 minutes' > event.live_started_at
      and event.live_warned_for is distinct from live.ends_at then
      update public.events e set live_warned_for = live.ends_at where e.id = event.id;
      created := created + public.send_time_alert(
        event.id,
        format('left:%s:%s', extract(epoch from live.ends_at)::bigint, live.id),
        case ceil(extract(epoch from live.ends_at - now()) / 60)::integer
          when 1 then '1 minute left'
          else format('%s minutes left', ceil(extract(epoch from live.ends_at - now()) / 60)::integer)
        end,
        format('“%s” ends at %s.', live.title, public.eat_time(live.ends_at)) || coalesce(format(' Next: “%s”.', next.title), ''),
        next.id is not null,
        live.ends_at
      );
    end if;
  end loop;
  if created > 0 then
    perform public.request_push_sending();
  end if;
  return created;
end;
$$;

-- The first organiser to answer settles the alert. `p_add_minutes` counts from the planned end, so after "Time's up" the
-- 5 minutes already given are part of it. Without it, the next one starts.
create function public.answer_time_alert(p_event_id text, p_alert text, p_add_minutes integer default null)
returns void
language plpgsql
security definer
set search_path = ''
as $$
declare
  event public.events := public.live_event_for_update(p_event_id);
  live public.sessions;
  next_id text;
  extended boolean;
  new_end timestamptz;
begin
  select * into live from public.sessions s where s.id = event.live_session_id and s.event_id = event.id;
  if live.id is null
    or event.live_alert is distinct from p_alert
    or split_part(p_alert, ':', 2) is distinct from extract(epoch from live.ends_at)::bigint::text then
    raise exception 'Someone already sorted this.' using errcode = '23505';
  end if;

  if p_add_minutes is null then
    select s.id into next_id
    from public.sessions s
    where s.event_id = event.id and (s.starts_at, s.id) > (live.starts_at, live.id)
    order by s.starts_at, s.id
    limit 1;
    if next_id is null then
      raise exception 'Nothing is planned after this one.' using errcode = '23505';
    end if;
    perform public.start_session(p_event_id, next_id, true);
  elsif p_add_minutes in (5, 10) then
    extended := coalesce(event.live_extended_until = live.ends_at, false);
    new_end := live.ends_at + make_interval(mins => p_add_minutes - case when extended then 5 else 0 end);
    if live.ends_at <= now() and not extended then
      new_end := date_trunc('minute', now()) + make_interval(mins => p_add_minutes);
    end if;
    if new_end <> live.ends_at then
      perform public.change_session_times(p_event_id, live.id, live.starts_at, live.ends_at, live.starts_at, new_end, true);
    end if;
    update public.events e set live_extended_until = null where e.id = p_event_id;
  else
    raise exception 'Add 5 or 10 minutes.' using errcode = 'AN422', detail = 'addMinutes';
  end if;

  update public.events e set live_alert = null where e.id = p_event_id;
  update public.notifications n
  set push_status = 'SKIPPED'
  where n.type = 'TIME_ALERT' and n.dedupe_key = 'time:' || p_event_id and n.push_status = 'WAITING';
end;
$$;

revoke execute on function public.clear_time_alert() from public, anon, authenticated;
revoke execute on function public.send_time_alert(text, text, text, text, boolean, timestamptz) from public, anon, authenticated;
revoke execute on function public.run_time_alerts() from public, anon, authenticated;
revoke execute on function public.answer_time_alert(text, text, integer) from public, anon;
grant execute on function public.answer_time_alert(text, text, integer) to authenticated;

select cron.schedule('time-alerts', '* * * * *', $$select public.run_time_alerts()$$);
