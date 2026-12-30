begin;
create extension if not exists pgtap with schema extensions;
set search_path = public, extensions;

select plan(22);

insert into auth.users (id, instance_id, aud, role, email, raw_app_meta_data, raw_user_meta_data, is_anonymous, created_at, updated_at)
select
  id::uuid, '00000000-0000-0000-0000-000000000000', 'authenticated', 'authenticated', handle || '@example.com',
  '{"provider": "github", "providers": ["github"]}', json_build_object('full_name', handle, 'user_name', handle), false, now(), now()
from (values
  ('c6000000-0000-0000-0000-000000000001', 'star-going'), ('c6000000-0000-0000-0000-000000000002', 'star-not-going'),
  ('c6000000-0000-0000-0000-000000000003', 'star-none')
) as people (id, handle);

create function pg_temp.minute(p_offset integer) returns timestamptz language sql as $$
  select date_trunc('minute', now()) + make_interval(mins => p_offset);
$$;

insert into public.events (id, chapter_id, title, description, starts_at, ends_at, doors_open_at, location_type, join_url, capacity, status)
values ('st_on', 'chp_nairobi', 'Stars', 'Text.', pg_temp.minute(0), pg_temp.minute(180), pg_temp.minute(0), 'ONLINE', 'https://meet.example.com/x', null, 'SCHEDULED');
insert into public.rsvps (event_id, member_id, status) values
  ('st_on', 'c6000000-0000-0000-0000-000000000001', 'GOING'), ('st_on', 'c6000000-0000-0000-0000-000000000003', 'GOING');
insert into public.sessions (id, event_id, title, description, format, starts_at, ends_at, room) values
  ('st_1', 'st_on', 'One', '', 'TALK', pg_temp.minute(6), pg_temp.minute(30), 'Hall A'),
  ('st_2', 'st_on', 'Two', '', 'TALK', pg_temp.minute(30), pg_temp.minute(60), null);
insert into public.saved_sessions (member_id, session_id, created_at)
select m::uuid, s, now() - interval '1 day'
from unnest(array['c6000000-0000-0000-0000-000000000001', 'c6000000-0000-0000-0000-000000000002']) as m, unnest(array['st_1', 'st_2']) as s;

create function pg_temp.starts(p_id text, p_offset integer) returns void language sql as $$
  update public.sessions set starts_at = pg_temp.minute(p_offset), ends_at = pg_temp.minute(p_offset + 30) where id = p_id;
$$;
create function pg_temp.told(p_text text) returns integer language sql as $$
  select count(*)::integer from public.notifications where type = 'SAVED_SESSION' and title || ': ' || body = p_text;
$$;

select is(public.create_saved_session_alerts(), 0, 'nothing yet, 6 minutes before');
select pg_temp.starts('st_1', 5);
select is(public.create_saved_session_alerts(), 2, 'everyone who starred it is told 5 minutes before');
select is(pg_temp.told(format('Starting soon: “One” starts at %s in Hall A.', public.eat_time(pg_temp.minute(5)))), 2, 'when and where');
select is(
  (select max(target ->> 'sessionId') from public.notifications where type = 'SAVED_SESSION'), 'st_1', 'and it opens the session'
);
select is((select count(*)::integer from public.notifications where type = 'SAVED_SESSION' and member_id = 'c6000000-0000-0000-0000-000000000003'), 0, 'nobody else is');
select is(public.create_saved_session_alerts(), 0, 'once');

select pg_temp.starts('st_1', 20);
select is(public.create_saved_session_alerts(), 0, 'a session that moved away waits');
select pg_temp.starts('st_1', 4);
select is(public.create_saved_session_alerts(), 2, 'and is told again at its new time');

select pg_temp.starts('st_1', 0);
select is(public.create_saved_session_alerts(), 1, 'when the first one starts, only the member who isn''t going hears it here');
select is(
  (select max(member_id::text) from public.notifications where type = 'SAVED_SESSION' and title = 'On now'), 'c6000000-0000-0000-0000-000000000002',
  'because everyone going is told already'
);
insert into public.notification_settings (member_id, events) values ('c6000000-0000-0000-0000-000000000001', false);
select is(public.create_saved_session_alerts(), 1, 'unless they turned that off');
select is(public.create_saved_session_alerts(), 0, 'and the start is told once');

update public.events set live_session_id = 'st_1', live_started_at = now() - interval '20 minutes' where id = 'st_on';
select pg_temp.starts('st_1', -20);
select pg_temp.starts('st_2', -2);
select is(public.create_saved_session_alerts(), 0, 'a session an organiser hasn''t started yet isn''t on, whatever its time says');
update public.events set live_session_id = 'st_2', live_started_at = now() where id = 'st_on';
select is(public.create_saved_session_alerts(), 2, 'it is when they start it');
select is(pg_temp.told('On now: “Two” has started.'), 2, 'for everyone who starred it');
select is((select count(*)::integer from public.notifications where type = 'SAVED_SESSION'), 4, 'in one notification per session');

delete from public.notifications where type = 'SAVED_SESSION';
update public.saved_sessions set created_at = now() + interval '1 minute' where session_id = 'st_2';
select is(public.create_saved_session_alerts(), 0, 'starring what is already on tells nothing');
update public.saved_sessions set created_at = now() - interval '1 day' where session_id = 'st_2';
update public.events set status = 'CANCELLED' where id = 'st_on';
select is(public.create_saved_session_alerts(), 0, 'nor does a cancelled meetup');

select ok(public.wants_push('c6000000-0000-0000-0000-000000000001', 'SAVED_SESSION'), 'it has a switch of its own');
update public.notification_settings set saved_sessions = false where member_id = 'c6000000-0000-0000-0000-000000000001';
select ok(not public.wants_push('c6000000-0000-0000-0000-000000000001', 'SAVED_SESSION'), 'that turns it off');
select ok(public.wants_push('c6000000-0000-0000-0000-000000000002', 'SAVED_SESSION'), 'and starts on');
select ok(not has_function_privilege('authenticated', 'public.create_saved_session_alerts()', 'execute'), 'only the job sends them');

select * from finish();
rollback;
