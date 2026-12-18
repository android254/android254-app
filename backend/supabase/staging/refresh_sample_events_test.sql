begin;

create extension if not exists pgtap with schema extensions;

select plan(11);

insert into auth.users (id, instance_id, aud, role, email, raw_app_meta_data, raw_user_meta_data, is_anonymous, created_at, updated_at)
values (
  'aaaaaaaa-0000-0000-0000-000000000001', '00000000-0000-0000-0000-000000000000', 'authenticated', 'authenticated',
  'amina@example.com', '{"provider": "github", "providers": ["github"]}', '{"full_name": "Amina", "user_name": "amina"}', false, now(), now()
);

delete from public.events where id in ('evt_nairobi_past', 'evt_nairobi_next', 'evt_nairobi_cancelled', 'evt_online_next');

\ir ../seed.sql

insert into public.events (id, chapter_id, title, description, starts_at, ends_at, doors_open_at, location_type, join_url)
values (
  'evt_unrelated', 'chp_online', 'Unrelated', 'Added by a tester.',
  now() - interval '2 days', now() - interval '47 hours', now() - interval '2 days', 'ONLINE', 'https://meet.example.com/unrelated'
);
insert into public.rsvps (event_id, member_id, status) values ('evt_nairobi_next', 'aaaaaaaa-0000-0000-0000-000000000001', 'GOING');

create temporary table seeded as
  select id, starts_at, ends_at, doors_open_at from public.events where id <> 'evt_unrelated';
create temporary table seeded_sessions as
  select s.id, s.starts_at - e.starts_at as start_offset, s.ends_at - e.starts_at as end_offset
  from public.sessions s join public.events e on e.id = s.event_id;
create temporary table unrelated as select * from public.events where id = 'evt_unrelated';
create temporary table rsvps_before as select * from public.rsvps;

\ir refresh_sample_events.sql

select is(
  (select starts_at from public.events where id = 'evt_nairobi_next'),
  (select starts_at from seeded where id = 'evt_nairobi_next'),
  'nothing moves while the next event is 7 or more days away'
);

update public.events
set starts_at = starts_at - interval '40 days', ends_at = ends_at - interval '40 days', doors_open_at = doors_open_at - interval '40 days'
where id in (select id from seeded);
update public.sessions set starts_at = starts_at - interval '40 days', ends_at = ends_at - interval '40 days'
where event_id in (select id from seeded);

select ok(
  (select starts_at < now() from public.events where id = 'evt_nairobi_next'),
  'the aged next event is in the past'
);

\ir refresh_sample_events.sql

select ok(
  (select starts_at >= now() + interval '7 days' from public.events where id = 'evt_nairobi_next'),
  'the next event is 7 or more days away again'
);

select results_eq(
  'select id, starts_at, ends_at, doors_open_at from public.events where id in (select id from seeded) order by id',
  'select id, starts_at, ends_at, doors_open_at from seeded order by id',
  'every sample event moves by the same days and keeps its time of day'
);

select results_eq(
  'select s.id, s.starts_at - e.starts_at, s.ends_at - e.starts_at
   from public.sessions s join public.events e on e.id = s.event_id order by s.id',
  'select id, start_offset, end_offset from seeded_sessions order by id',
  'sessions stay at the same point inside their event'
);

select is_empty(
  'select s.id from public.sessions s join public.events e on e.id = s.event_id
   where s.starts_at < e.starts_at or s.ends_at > e.ends_at',
  'no session falls outside its event'
);

select results_eq(
  'select * from public.events where id = ''evt_unrelated''',
  'select * from unrelated',
  'an event that is not a sample stays where it was'
);

select results_eq('select * from public.rsvps', 'select * from rsvps_before', 'RSVPs are unchanged');

create temporary table refreshed as select id, starts_at from public.events;

\ir refresh_sample_events.sql

select results_eq(
  'select id, starts_at from public.events order by id',
  'select id, starts_at from refreshed order by id',
  'a second run changes nothing'
);

update public.events
set starts_at = now() + interval '6 days', ends_at = now() + interval '6 days 4 hours', doors_open_at = now() + interval '6 days'
where id = 'evt_nairobi_next';

\ir refresh_sample_events.sql

select ok(
  (select starts_at >= now() + interval '29 days' from public.events where id = 'evt_nairobi_next'),
  'an event less than 7 days away moves too'
);

delete from public.events where id = 'evt_nairobi_next';
create temporary table without_next as select id, starts_at from public.events;

\ir refresh_sample_events.sql

select results_eq(
  'select id, starts_at from public.events order by id',
  'select id, starts_at from without_next order by id',
  'nothing moves when the next event is missing'
);

select * from finish();

rollback;
