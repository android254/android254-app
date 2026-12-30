alter table public.notifications drop constraint notifications_type_check;
alter table public.notifications add constraint notifications_type_check check (type in (
  'TALK_ACCEPTED', 'MEETUP_REMINDER', 'MENTOR_ASSIGNED', 'RECORDING_AVAILABLE', 'TRENDING_TOPIC',
  'WAITLIST_PROMOTED', 'EVENT_CANCELLED', 'EVENT_ANNOUNCED', 'EVENT_UPDATE', 'RSVP_RECEIVED', 'RATE_MEETUP',
  'TIME_ALERT', 'SAVED_SESSION', 'CONNECTION_REQUEST', 'GENERAL'
));

alter table public.notification_settings add column saved_sessions boolean not null default true;

create or replace function public.wants_push(p_member_id uuid, p_type text)
returns boolean
language sql
stable
set search_path = ''
as $$
  select coalesce(
    (
      select case
        when p_type = 'MEETUP_REMINDER' then s.meetup_reminders
        when p_type in ('WAITLIST_PROMOTED', 'EVENT_CANCELLED', 'EVENT_ANNOUNCED', 'EVENT_UPDATE', 'RATE_MEETUP') then s.events
        when p_type = 'RSVP_RECEIVED' then s.rsvps
        when p_type = 'SAVED_SESSION' then s.saved_sessions
        else true
      end
      from public.notification_settings s
      where s.member_id = p_member_id
    ),
    true
  );
$$;

-- Runs every minute, on the live times. One notification per member and session, so "has started" takes the place of
-- "starting soon", and its text only changes when there is something new to say. The first session's start is left to
-- `create_programme_news` for members who are going, unless they turned those pushes off.
create function public.create_saved_session_alerts()
returns integer
language plpgsql
security definer
set search_path = ''
as $$
declare
  created integer;
begin
  insert into public.notifications as n (member_id, type, title, body, target, dedupe_key, push_expires_at)
  select
    saved.member_id,
    'SAVED_SESSION',
    case when due.started then 'On now' else 'Starting soon' end,
    case
      when due.started then format('“%s” has started%s.', due.title, coalesce(' in ' || due.room, ''))
      else format('“%s” starts at %s%s.', due.title, public.eat_time(due.starts_at), coalesce(' in ' || due.room, ''))
    end,
    jsonb_build_object('type', 'SESSION', 'eventId', due.event_id, 'sessionId', due.id),
    'saved-session:' || due.id,
    case when due.started then now() + interval '10 minutes' else due.starts_at end
  from (
    select s.id, s.event_id, s.title, s.room, s.starts_at, phase.started, phase.began_at,
      not exists (
        select 1 from public.sessions b
        where b.event_id = s.event_id and b.format <> 'BREAK' and (b.starts_at, b.id) < (s.starts_at, s.id)
      ) as first
    from public.events e
    join public.sessions s on s.event_id = e.id
    cross join lateral (
      select
        coalesce(public.stage(s) = 'LIVE', s.starts_at <= now()) as started,
        case when public.stage(s) is null then s.starts_at else e.live_started_at end as began_at,
        public.stage(s) as stage
    ) phase
    where e.status = 'SCHEDULED'
      and e.ends_at > now()
      and e.starts_at <= now() + interval '5 minutes'
      and s.format <> 'BREAK'
      and phase.stage is distinct from 'ENDED'
      and case
        when phase.started then phase.began_at > now() - interval '10 minutes'
        else s.starts_at > now() and s.starts_at <= now() + interval '5 minutes'
      end
  ) due
  join public.saved_sessions saved on saved.session_id = due.id
  where not due.started
    or (
      saved.created_at <= due.began_at
      and not (
        due.first
        and public.wants_push(saved.member_id, 'EVENT_UPDATE')
        and exists (
          select 1 from public.rsvps r where r.event_id = due.event_id and r.member_id = saved.member_id and r.status = 'GOING'
        )
      )
    )
  on conflict (member_id, dedupe_key) do update
    set title = excluded.title,
        body = excluded.body,
        push_expires_at = excluded.push_expires_at,
        read_at = null,
        created_at = now(),
        push_status = 'WAITING',
        push_attempts = 0,
        push_claimed_at = null
    where n.body <> excluded.body;
  get diagnostics created = row_count;
  if created > 0 then
    perform public.request_push_sending();
  end if;
  return created;
end;
$$;

revoke execute on function public.create_saved_session_alerts() from public, anon, authenticated;

select cron.schedule('saved-session-alerts', '* * * * *', $$select public.create_saved_session_alerts()$$);
