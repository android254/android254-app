-- `live_changed_at` is when the programme last changed, and `live_start_told_at` when everyone going heard it started.
alter table public.events
  add column live_changed_at timestamptz,
  add column live_start_told_at timestamptz;

-- The time and room people last heard for each session. Small changes are measured from here, so they add up.
create table public.told_sessions (
  session_id text primary key references public.sessions (id) on delete cascade,
  starts_at timestamptz not null,
  room text
);

alter table public.told_sessions enable row level security;
revoke all on public.told_sessions from anon, authenticated;

create function public.note_programme_change()
returns trigger
language plpgsql
security definer
set search_path = ''
as $$
begin
  update public.events e set live_changed_at = now() where e.id = new.event_id and e.live_changed_at is distinct from now();
  return null;
end;
$$;

create trigger note_programme_change
  after update of starts_at, room on public.sessions
  for each row
  when (old.starts_at is distinct from new.starts_at or old.room is distinct from new.room)
  execute function public.note_programme_change();

-- Runs every minute. Changes count from a day before the meetup until it ends, and wait for 2 quiet minutes, so an
-- organiser who is still moving things sends one notification. It locks meetups the way `run_time_alerts` does.
create function public.create_programme_news()
returns integer
language plpgsql
security definer
set search_path = ''
as $$
declare
  event public.events;
  first public.sessions;
  changed public.sessions[];
  headline public.sessions;
  told public.told_sessions;
  body text;
  created integer := 0;
begin
  for event in
    select e.*
    from public.events e
    where e.status = 'SCHEDULED' and e.ends_at > now() and e.starts_at <= now() + interval '1 day'
    order by e.id
    for update
  loop
    select * into first
    from public.sessions s
    where s.event_id = event.id and s.format <> 'BREAK'
    order by s.starts_at, s.id
    limit 1;
    if first.id is not null
      and (event.live_start_told_at is null or not public.is_eat_today(event.live_start_told_at))
      and coalesce(public.stage(first) in ('LIVE', 'ENDED'), first.starts_at <= now()) then
      update public.events e set live_start_told_at = now() where e.id = event.id;
      if public.stage(first) = 'LIVE' or first.starts_at > now() - interval '10 minutes' then
        created := created + public.notify_about_event(
          public.event_audience(event.id, null),
          'EVENT_UPDATE',
          format('%s is starting', event.title),
          format('“%s” is on now%s.', first.title, coalesce(' in ' || first.room, '')),
          event.id,
          format('started:%s:%s', event.id, extract(epoch from now())::bigint),
          now() + interval '30 minutes'
        );
      end if;
    end if;

    insert into public.told_sessions (session_id, starts_at, room)
    select s.id, s.starts_at, s.room from public.sessions s where s.event_id = event.id
    on conflict (session_id) do nothing;
    continue when event.live_changed_at is null or event.live_changed_at > now() - interval '2 minutes';

    update public.events e set live_changed_at = null where e.id = event.id;
    select array_agg(s order by s.starts_at, s.id) into changed
    from public.sessions s
    join public.told_sessions t on t.session_id = s.id
    where s.event_id = event.id
      and s.format <> 'BREAK'
      and coalesce(public.stage(s), 'UPCOMING') = 'UPCOMING'
      and s.starts_at > now()
      and (
        s.starts_at not between t.starts_at - interval '14 minutes' and t.starts_at + interval '14 minutes'
        or (s.room is not null and s.room is distinct from t.room)
      );
    continue when changed is null;

    headline := changed[1];
    select * into told from public.told_sessions t where t.session_id = headline.id;
    body := case
      when headline.starts_at between told.starts_at - interval '14 minutes' and told.starts_at + interval '14 minutes'
        then format('“%s” is now in %s.', headline.title, headline.room)
      when headline.room is not null and headline.room is distinct from told.room
        then format('“%s” now starts at %s in %s.', headline.title, public.eat_time(headline.starts_at), headline.room)
      else format('“%s” now starts at %s.', headline.title, public.eat_time(headline.starts_at))
    end || case cardinality(changed)
      when 1 then ''
      when 2 then ' 1 more session changed too.'
      else format(' %s more sessions changed too.', cardinality(changed) - 1)
    end;
    created := created + public.notify_about_event(
      public.event_audience(event.id, null),
      'EVENT_UPDATE',
      format('Programme change: %s', event.title),
      body,
      event.id,
      format('programme:%s', gen_random_uuid()),
      event.ends_at
    );
    update public.told_sessions t
    set starts_at = s.starts_at, room = s.room
    from unnest(changed) as s
    where t.session_id = s.id;
  end loop;
  if created > 0 then
    perform public.request_push_sending();
  end if;
  return created;
end;
$$;

revoke execute on function public.note_programme_change() from public, anon, authenticated;
revoke execute on function public.create_programme_news() from public, anon, authenticated;

select cron.schedule('programme-news', '* * * * *', $$select public.create_programme_news()$$);
