alter table public.notifications drop constraint notifications_type_check;
alter table public.notifications add constraint notifications_type_check check (type in (
  'TALK_ACCEPTED', 'MEETUP_REMINDER', 'MENTOR_ASSIGNED', 'RECORDING_AVAILABLE', 'TRENDING_TOPIC',
  'WAITLIST_PROMOTED', 'EVENT_CANCELLED', 'EVENT_ANNOUNCED', 'RSVP_RECEIVED', 'CONNECTION_REQUEST', 'GENERAL'
));

alter table public.notifications add column push_after timestamptz;
alter table public.notification_settings add column rsvps boolean not null default true;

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
        when p_type in ('WAITLIST_PROMOTED', 'EVENT_CANCELLED', 'EVENT_ANNOUNCED') then s.events
        when p_type = 'RSVP_RECEIVED' then s.rsvps
        else true
      end
      from public.notification_settings s
      where s.member_id = p_member_id
    ),
    true
  );
$$;

-- The same people as manages_event: the meetup's organisers, or every organiser when it lists none.
create function public.event_team(p_event_id text)
returns uuid[]
language sql
stable
set search_path = ''
as $$
  select array(
    select o.member_id
    from public.organisers o
    where exists (
        select 1 from public.event_organisers e where e.event_id = p_event_id and e.member_id = o.member_id
      )
      or not exists (
        select 1
        from public.event_organisers e
        join public.organisers team on team.member_id = e.member_id
        where e.event_id = p_event_id
      )
  );
$$;

-- One notification per organiser, meetup and day, whose number grows. Its first push waits 5 minutes and later ones an
-- hour, so a busy day is a few pushes. The text only changes when the number does, so cancelling and coming back is
-- not news.
create function public.notify_rsvp_received()
returns trigger
language plpgsql
security definer
set search_path = ''
as $$
declare
  event public.events;
  today date := (now() at time zone 'Africa/Nairobi')::date;
  day_start timestamptz := today::timestamp at time zone 'Africa/Nairobi';
  day_end timestamptz := (today + 1)::timestamp at time zone 'Africa/Nairobi';
  people integer;
begin
  select * into event from public.events e where e.id = new.event_id;
  if event.status <> 'SCHEDULED' or event.ends_at <= now() then
    return null;
  end if;
  select count(*) into people
  from public.rsvps r
  where r.event_id = new.event_id and r.status = 'GOING' and r.updated_at >= day_start;

  insert into public.notifications as n (member_id, type, title, body, target, dedupe_key, push_after)
  select
    organiser,
    'RSVP_RECEIVED',
    'New RSVPs',
    format('%s RSVP''d to %s today.', case people when 1 then '1 person' else people || ' people' end, event.title),
    jsonb_build_object('type', 'EVENT', 'id', event.id),
    format('rsvps:%s:%s', event.id, today),
    least(now() + interval '5 minutes', day_end)
  from unnest(public.event_team(event.id)) as organiser
  where organiser <> new.member_id
  on conflict (member_id, dedupe_key) do update
    set body = excluded.body,
        read_at = null,
        created_at = now(),
        push_status = 'WAITING',
        push_attempts = 0,
        push_after = case
          when n.push_status = 'WAITING' and n.push_claimed_at is null then n.push_after
          else least(now() + interval '1 hour', day_end)
        end
    where n.body <> excluded.body;
  return null;
exception when others then
  -- An RSVP must still go through when its notification can't be created.
  raise warning 'RSVP notification failed for event %: %', new.event_id, sqlerrm;
  return null;
end;
$$;

create trigger notify_new_rsvp
  after insert on public.rsvps
  for each row
  when (new.status = 'GOING')
  execute function public.notify_rsvp_received();

create trigger notify_returning_rsvp
  after update of status on public.rsvps
  for each row
  when (old.status = 'CANCELLED' and new.status = 'GOING')
  execute function public.notify_rsvp_received();

create or replace function public.claim_pushes(p_limit integer default 100)
returns table (id uuid, type text, title text, body text, target jsonb, expires_at timestamptz, tokens text[])
language plpgsql
security definer
set search_path = ''
as $$
#variable_conflict use_column
begin
  update public.notifications n
  set push_status = 'SKIPPED'
  where n.push_status = 'WAITING'
    and (
      n.created_at < now() - interval '1 day'
      or n.push_expires_at <= now()
      or not public.wants_push(n.member_id, n.type)
      or not exists (select 1 from public.devices d where d.member_id = n.member_id)
    );

  return query
  with claimed as (
    update public.notifications n
    set push_claimed_at = now(), push_attempts = n.push_attempts + 1
    where n.id in (
      select w.id
      from public.notifications w
      where w.push_status = 'WAITING'
        and (w.push_after is null or w.push_after <= now())
        and (w.push_claimed_at is null or w.push_claimed_at < now() - interval '5 minutes')
      order by w.created_at
      limit p_limit
      for update skip locked
    )
    returning n.id, n.member_id, n.type, n.title, n.body, n.target, n.push_expires_at
  )
  select c.id, c.type, c.title, c.body, c.target, c.push_expires_at,
    array(select d.token from public.devices d where d.member_id = c.member_id order by d.created_at)
  from claimed c;
end;
$$;

revoke execute on function public.event_team(text) from public, anon, authenticated;
revoke execute on function public.notify_rsvp_received() from public, anon, authenticated;
