begin;
create extension if not exists pgtap with schema extensions;
set search_path = public, extensions;

select plan(22);

insert into auth.users (id, instance_id, aud, role, email, raw_app_meta_data, raw_user_meta_data, is_anonymous, created_at, updated_at)
select
  id::uuid, '00000000-0000-0000-0000-000000000000', 'authenticated', 'authenticated', handle || '@example.com',
  '{"provider": "github", "providers": ["github"]}', json_build_object('full_name', handle, 'user_name', handle), false, now(), now()
from (values
  ('c5000000-0000-0000-0000-000000000001', 'news-going'), ('c5000000-0000-0000-0000-000000000002', 'news-going-too'),
  ('c5000000-0000-0000-0000-000000000003', 'news-cancelled'), ('c5000000-0000-0000-0000-000000000004', 'news-not-going')
) as people (id, handle);

create function pg_temp.minute(p_offset integer) returns timestamptz language sql as $$
  select date_trunc('minute', now()) + make_interval(mins => p_offset);
$$;

insert into public.events (id, chapter_id, title, description, starts_at, ends_at, doors_open_at, location_type, join_url, capacity, status)
values
  ('nw_soon', 'chp_nairobi', 'Soon', 'Text.', pg_temp.minute(60), pg_temp.minute(240), pg_temp.minute(30), 'ONLINE', 'https://meet.example.com/x', null, 'SCHEDULED'),
  ('nw_later', 'chp_nairobi', 'Later', 'Text.', '2099-01-10 06:00Z', '2099-01-10 08:00Z', '2099-01-10 05:30Z', 'ONLINE', 'https://meet.example.com/x', null, 'SCHEDULED');
insert into public.rsvps (event_id, member_id, status)
select e.id, m.id::uuid, m.status
from public.events e, (values
  ('c5000000-0000-0000-0000-000000000001', 'GOING'), ('c5000000-0000-0000-0000-000000000002', 'GOING'), ('c5000000-0000-0000-0000-000000000003', 'CANCELLED')
) as m (id, status)
where e.id in ('nw_soon', 'nw_later');
insert into public.sessions (id, event_id, title, description, format, starts_at, ends_at, room) values
  ('nw_0', 'nw_soon', 'Coffee', '', 'BREAK', pg_temp.minute(60), pg_temp.minute(70), null),
  ('nw_1', 'nw_soon', 'One', '', 'TALK', pg_temp.minute(70), pg_temp.minute(100), 'Hall A'),
  ('nw_2', 'nw_soon', 'Two', '', 'TALK', pg_temp.minute(100), pg_temp.minute(130), 'Hall A'),
  ('nw_3', 'nw_soon', 'Three', '', 'TALK', pg_temp.minute(130), pg_temp.minute(160), 'Hall A'),
  ('nw_l1', 'nw_later', 'Far', '', 'TALK', '2099-01-10 06:00Z', '2099-01-10 06:30Z', 'Hall A');

create function pg_temp.quiet() returns void language sql as $$
  update public.events set live_changed_at = now() - interval '2 minutes' where live_changed_at is not null and id like 'nw\_%';
$$;
create function pg_temp.sent() returns integer language sql as $$
  select count(*)::integer from public.notifications n where n.target ->> 'id' like 'nw\_%' and n.type <> 'RSVP_RECEIVED';
$$;
create function pg_temp.body(p_text text) returns integer language sql as $$
  select count(*)::integer from public.notifications n where n.target ->> 'id' like 'nw\_%' and n.body = p_text;
$$;
create function pg_temp.shift(p_minutes integer) returns void language sql as $$
  update public.sessions set starts_at = starts_at + make_interval(mins => p_minutes), ends_at = ends_at + make_interval(mins => p_minutes)
  where id in ('nw_1', 'nw_2', 'nw_3');
$$;

select public.create_programme_news();
select is(pg_temp.sent(), 0, 'nothing is news yet');

select pg_temp.shift(10);
select pg_temp.quiet();
select public.create_programme_news();
select is(pg_temp.sent(), 0, 'ten minutes later is a small change');

select pg_temp.shift(5);
select public.create_programme_news();
select is(pg_temp.sent(), 0, 'a change waits while more may follow');
update public.sessions set room = 'Hall B' where id = 'nw_1';
select pg_temp.quiet();
select public.create_programme_news();
select is(pg_temp.sent(), 2, 'small changes add up, and close ones are one notification for each person going');
select is(
  pg_temp.body(format('“One” now starts at %s in Hall B. 2 more sessions changed too.', public.eat_time(pg_temp.minute(85)))), 2, 'which says what changed'
);
select is(
  (select count(*)::integer from public.notifications n where n.target ->> 'id' = 'nw_soon' and n.member_id in ('c5000000-0000-0000-0000-000000000003', 'c5000000-0000-0000-0000-000000000004')),
  0, 'members who cancelled or never RSVP''d aren''t told'
);
select is(
  (select max(type) from public.notifications n where n.target ->> 'id' = 'nw_soon' and n.type <> 'RSVP_RECEIVED'), 'EVENT_UPDATE', 'it is an event update'
);
select pg_temp.quiet();
select public.create_programme_news();
select is(pg_temp.sent(), 2, 'and it is told once');

update public.sessions set room = 'Garden' where id = 'nw_3';
select pg_temp.quiet();
select public.create_programme_news();
select is(pg_temp.body('“Three” is now in Garden.'), 2, 'a new room is news by itself');
update public.sessions set room = null where id = 'nw_3';
select pg_temp.quiet();
select public.create_programme_news();
select is(pg_temp.sent(), 4, 'a room that was taken away isn''t');

update public.sessions set starts_at = starts_at + interval '30 minutes', ends_at = ends_at + interval '30 minutes' where id = 'nw_0';
select pg_temp.quiet();
select public.create_programme_news();
select is(pg_temp.sent(), 4, 'nor is a break');
update public.sessions set starts_at = starts_at + interval '1 hour', ends_at = ends_at + interval '1 hour', room = 'Hall C' where id = 'nw_l1';
select pg_temp.quiet();
select public.create_programme_news();
select is(pg_temp.sent(), 4, 'nor is a meetup that is more than a day away');
insert into public.sessions (id, event_id, title, description, format, starts_at, ends_at, room)
values ('nw_4', 'nw_soon', 'Four', '', 'TALK', pg_temp.minute(200), pg_temp.minute(230), 'Hall D');
select public.create_programme_news();
select is(pg_temp.sent(), 4, 'nor is a new session');

update public.events set starts_at = pg_temp.minute(-5), doors_open_at = pg_temp.minute(-30) where id = 'nw_soon';
delete from public.notifications n where n.target ->> 'id' = 'nw_soon';
update public.sessions set starts_at = pg_temp.minute(-5), ends_at = pg_temp.minute(1) where id = 'nw_0';
update public.sessions set starts_at = pg_temp.minute(1), ends_at = pg_temp.minute(31) where id = 'nw_1';
update public.events set live_changed_at = null where id = 'nw_soon';
select public.create_programme_news();
select is(pg_temp.sent(), 0, 'coffee isn''t the start');
update public.events set live_session_id = 'nw_1', live_started_at = now() where id = 'nw_soon';
select public.create_programme_news();
select is(pg_temp.body('“One” is on now in Hall B.'), 2, 'everyone going is told when an organiser starts the first session');
select public.create_programme_news();
select is(pg_temp.sent(), 2, 'once');
update public.events set live_session_id = 'nw_2' where id = 'nw_soon';
select public.create_programme_news();
select is(pg_temp.sent(), 2, 'and not for the ones after it');

update public.events set live_session_id = null, live_started_at = null, live_start_told_at = null, live_changed_at = null where id = 'nw_soon';
select public.create_programme_news();
select is(pg_temp.sent(), 2, 'without a pick, not before the planned time');
update public.sessions set starts_at = pg_temp.minute(0) where id = 'nw_1';
update public.events set live_changed_at = null where id = 'nw_soon';
delete from public.notifications n where n.target ->> 'id' = 'nw_soon';
select public.create_programme_news();
select is(pg_temp.sent(), 2, 'but at it');
update public.sessions set starts_at = pg_temp.minute(-40), ends_at = pg_temp.minute(-10) where id = 'nw_1';
update public.events set live_start_told_at = null, live_changed_at = null where id = 'nw_soon';
delete from public.notifications n where n.target ->> 'id' = 'nw_soon';
select public.create_programme_news();
select is(pg_temp.sent(), 0, 'a start missed by a while isn''t news any more');

select ok(not has_function_privilege('authenticated', 'public.create_programme_news()', 'execute'), 'only the job tells people');
select ok(not has_table_privilege('authenticated', 'public.told_sessions', 'select'), 'and what was told isn''t public');

select * from finish();
rollback;
