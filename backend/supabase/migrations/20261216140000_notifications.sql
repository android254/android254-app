create extension if not exists pg_cron with schema pg_catalog;

create table public.notifications (
  id uuid primary key default gen_random_uuid(),
  member_id uuid not null references public.members (id) on delete cascade,
  type text not null check (type in (
    'TALK_ACCEPTED', 'MEETUP_REMINDER', 'MENTOR_ASSIGNED', 'RECORDING_AVAILABLE', 'TRENDING_TOPIC',
    'WAITLIST_PROMOTED', 'EVENT_CANCELLED', 'GENERAL'
  )),
  title text not null,
  body text not null,
  target jsonb not null default '{"type": "NONE"}' check (target ? 'type'),
  dedupe_key text not null,
  read_at timestamptz,
  created_at timestamptz not null default now(),
  unique (member_id, dedupe_key)
);

create index notifications_member_id_created_at_idx on public.notifications (member_id, created_at desc, id);

alter table public.notifications enable row level security;

create policy "Members see their own notifications" on public.notifications
  for select to authenticated using (member_id = (select auth.uid()) and public.is_member());

create policy "Members mark their own notifications as read" on public.notifications
  for update to authenticated
  using (member_id = (select auth.uid()) and public.is_member())
  with check (member_id = (select auth.uid()));

revoke all on public.notifications from anon, authenticated;
grant select, update (read_at) on public.notifications to authenticated;

create function public.notify_about_event(
  p_member_ids uuid[],
  p_type text,
  p_title text,
  p_body text,
  p_event_id text,
  p_dedupe_key text
)
returns integer
language plpgsql
set search_path = ''
as $$
declare
  created integer;
begin
  insert into public.notifications (member_id, type, title, body, target, dedupe_key)
  select m, p_type, p_title, p_body, jsonb_build_object('type', 'EVENT', 'id', p_event_id), p_dedupe_key
  from unnest(p_member_ids) as m
  on conflict (member_id, dedupe_key) do nothing;
  get diagnostics created = row_count;
  return created;
end;
$$;

create function public.event_day_text(p_starts_at timestamptz)
returns text
language sql
stable
set search_path = ''
as $$
  select to_char(p_starts_at at time zone 'Africa/Nairobi', 'Dy FMDD Mon');
$$;

create function public.event_time_text(p_starts_at timestamptz)
returns text
language sql
stable
set search_path = ''
as $$
  select to_char(p_starts_at at time zone 'Africa/Nairobi', 'FMHH12:MI AM') || ' EAT';
$$;

create function public.create_meetup_reminders(p_day date)
returns integer
language plpgsql
set search_path = ''
as $$
declare
  event record;
  created integer := 0;
begin
  for event in
    select e.id, e.title, e.starts_at, v.name as venue_name
    from public.events e
    left join public.venues v on v.id = e.venue_id
    where e.status = 'SCHEDULED'
      and (e.starts_at at time zone 'Africa/Nairobi')::date = p_day + 3
  loop
    created := created + public.notify_about_event(
      array(select r.member_id from public.rsvps r where r.event_id = event.id and r.status = 'GOING'),
      'MEETUP_REMINDER',
      'Meetup in 3 days',
      format(
        '%s, %s %s, %s.',
        event.title,
        public.event_day_text(event.starts_at),
        case when event.venue_name is null then 'online' else 'at ' || event.venue_name end,
        public.event_time_text(event.starts_at)
      ),
      event.id,
      format('reminder:%s:%s', event.id, p_day + 3)
    );
  end loop;
  return created;
end;
$$;

create function public.notify_waitlist_promotion()
returns trigger
language plpgsql
security definer
set search_path = ''
as $$
declare
  event public.events;
begin
  select * into event from public.events e where e.id = new.event_id;
  if event.status = 'SCHEDULED' and event.starts_at > now() then
    perform public.notify_about_event(
      array[new.member_id],
      'WAITLIST_PROMOTED',
      'You''re off the waitlist',
      format(
        'You have a spot at %s, %s at %s. If you can''t make it, cancel so someone else can go.',
        event.title,
        public.event_day_text(event.starts_at),
        public.event_time_text(event.starts_at)
      ),
      event.id,
      format('waitlist:%s:%s', event.id, extract(epoch from new.updated_at))
    );
  end if;
  return null;
exception when others then
  -- An RSVP or an account deletion must still go through when its notification can't be created.
  raise warning 'Waitlist notification failed for event %: %', new.event_id, sqlerrm;
  return null;
end;
$$;

create trigger notify_waitlist_promotion
  after update of status on public.rsvps
  for each row
  when (old.status = 'WAITLISTED' and new.status = 'GOING')
  execute function public.notify_waitlist_promotion();

create function public.notify_event_cancelled()
returns trigger
language plpgsql
security definer
set search_path = ''
as $$
begin
  perform public.notify_about_event(
    array(select r.member_id from public.rsvps r where r.event_id = new.id and r.status in ('GOING', 'WAITLISTED')),
    'EVENT_CANCELLED',
    'Event cancelled',
    format('%s on %s won''t go ahead.', new.title, public.event_day_text(new.starts_at)),
    new.id,
    format('cancelled:%s:%s', new.id, extract(epoch from now()))
  );
  return null;
exception when others then
  raise warning 'Cancellation notifications failed for event %: %', new.id, sqlerrm;
  return null;
end;
$$;

create trigger notify_event_cancelled
  after update of status on public.events
  for each row
  when (old.status = 'SCHEDULED' and new.status = 'CANCELLED' and new.starts_at > now())
  execute function public.notify_event_cancelled();

revoke execute on function public.notify_about_event(uuid[], text, text, text, text, text) from public, anon, authenticated;
revoke execute on function public.event_day_text(timestamptz) from public, anon, authenticated;
revoke execute on function public.event_time_text(timestamptz) from public, anon, authenticated;
revoke execute on function public.create_meetup_reminders(date) from public, anon, authenticated;
revoke execute on function public.notify_waitlist_promotion() from public, anon, authenticated;
revoke execute on function public.notify_event_cancelled() from public, anon, authenticated;

select cron.schedule(
  'meetup-reminders',
  '0 6 * * *',
  $$select public.create_meetup_reminders((now() at time zone 'Africa/Nairobi')::date)$$
);
