alter table public.notifications add column push_expires_at timestamptz;

drop function public.notify_about_event(uuid[], text, text, text, text, text);

create function public.notify_about_event(
  p_member_ids uuid[],
  p_type text,
  p_title text,
  p_body text,
  p_event_id text,
  p_dedupe_key text,
  p_push_expires_at timestamptz default null
)
returns integer
language plpgsql
set search_path = ''
as $$
declare
  created integer;
begin
  insert into public.notifications (member_id, type, title, body, target, dedupe_key, push_expires_at)
  select m, p_type, p_title, p_body, jsonb_build_object('type', 'EVENT', 'id', p_event_id), p_dedupe_key, p_push_expires_at
  from unnest(p_member_ids) as m
  on conflict (member_id, dedupe_key) do nothing;
  get diagnostics created = row_count;
  return created;
end;
$$;

create function public.remind_about_event(
  p_event_id text,
  p_title text,
  p_dedupe_key text,
  p_push_expires_at timestamptz
)
returns integer
language plpgsql
set search_path = ''
as $$
declare
  event record;
begin
  select e.title, e.starts_at, v.name as venue_name into event
  from public.events e
  left join public.venues v on v.id = e.venue_id
  where e.id = p_event_id;

  return public.notify_about_event(
    array(select r.member_id from public.rsvps r where r.event_id = p_event_id and r.status = 'GOING'),
    'MEETUP_REMINDER',
    p_title,
    format(
      '%s, %s %s, %s.',
      event.title,
      public.event_day_text(event.starts_at),
      case when event.venue_name is null then 'online' else 'at ' || event.venue_name end,
      public.event_time_text(event.starts_at)
    ),
    p_event_id,
    p_dedupe_key,
    p_push_expires_at
  );
end;
$$;

create or replace function public.create_meetup_reminders(p_day date)
returns integer
language plpgsql
set search_path = ''
as $$
declare
  reminder record;
  created integer := 0;
begin
  for reminder in
    select e.id as event_id, d.days, d.title
    from (values (7, 'Meetup in 1 week'), (3, 'Meetup in 3 days'), (1, 'Meetup tomorrow')) as d (days, title)
    join public.events e on (e.starts_at at time zone 'Africa/Nairobi')::date = p_day + d.days
    where e.status = 'SCHEDULED'
  loop
    created := created + public.remind_about_event(
      reminder.event_id,
      reminder.title,
      format('reminder:%s:%s:%s-days', reminder.event_id, p_day + reminder.days, reminder.days),
      (p_day + 1)::timestamp at time zone 'Africa/Nairobi'
    );
  end loop;
  return created;
end;
$$;

-- The window is wider than the job's 5 minutes, so one missed run doesn't lose a reminder.
create function public.create_hour_reminders(p_now timestamptz default now())
returns integer
language plpgsql
set search_path = ''
as $$
declare
  event record;
  created integer := 0;
begin
  for event in
    select e.id, e.starts_at
    from public.events e
    where e.status = 'SCHEDULED'
      and e.starts_at > p_now + interval '50 minutes'
      and e.starts_at <= p_now + interval '1 hour'
  loop
    created := created + public.remind_about_event(
      event.id,
      'Meetup in 1 hour',
      format('reminder:%s:%s:1-hour', event.id, extract(epoch from event.starts_at)),
      event.starts_at
    );
  end loop;
  return created;
end;
$$;

drop function public.claim_pushes(integer);

create function public.claim_pushes(p_limit integer default 100)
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

revoke execute on function public.notify_about_event(uuid[], text, text, text, text, text, timestamptz)
  from public, anon, authenticated;
revoke execute on function public.remind_about_event(text, text, text, timestamptz) from public, anon, authenticated;
revoke execute on function public.create_hour_reminders(timestamptz) from public, anon, authenticated;
revoke execute on function public.claim_pushes(integer) from public, anon, authenticated;
grant execute on function public.claim_pushes(integer) to service_role;

select cron.schedule('meetup-hour-reminders', '*/5 * * * *', $$select public.create_hour_reminders()$$);
