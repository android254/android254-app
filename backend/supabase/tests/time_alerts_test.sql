begin;
create extension if not exists pgtap with schema extensions;
set search_path = public, extensions;

select plan(36);

insert into auth.users (id, instance_id, aud, role, email, raw_app_meta_data, raw_user_meta_data, is_anonymous, created_at, updated_at)
select
  id::uuid, '00000000-0000-0000-0000-000000000000', 'authenticated', 'authenticated', handle || '@example.com',
  '{"provider": "github", "providers": ["github"]}', json_build_object('full_name', handle, 'user_name', handle), false, now(), now()
from (values
  ('c4000000-0000-0000-0000-000000000001', 'alert-owner'), ('c4000000-0000-0000-0000-000000000002', 'alert-second'),
  ('c4000000-0000-0000-0000-000000000003', 'alert-other-organiser'), ('c4000000-0000-0000-0000-000000000004', 'alert-member')
) as people (id, handle);
insert into public.organisers (member_id) values
  ('c4000000-0000-0000-0000-000000000001'), ('c4000000-0000-0000-0000-000000000002'), ('c4000000-0000-0000-0000-000000000003');

create function pg_temp.minute(p_offset integer) returns timestamptz language sql as $$
  select date_trunc('minute', now()) + make_interval(mins => p_offset);
$$;

insert into public.events (id, chapter_id, title, description, starts_at, ends_at, doors_open_at, location_type, join_url, capacity, status)
values ('al_on', 'chp_nairobi', 'Alerts', 'Text.', pg_temp.minute(-25), pg_temp.minute(120), pg_temp.minute(-25), 'ONLINE', 'https://meet.example.com/x', null, 'SCHEDULED');
insert into public.event_organisers (event_id, member_id) values
  ('al_on', 'c4000000-0000-0000-0000-000000000001'), ('al_on', 'c4000000-0000-0000-0000-000000000002');
insert into public.rsvps (event_id, member_id, status) values ('al_on', 'c4000000-0000-0000-0000-000000000004', 'GOING');
insert into public.sessions (id, event_id, title, description, format, starts_at, ends_at) values
  ('al_a', 'al_on', 'A', '', 'TALK', pg_temp.minute(-25), pg_temp.minute(5)),
  ('al_b', 'al_on', 'B', '', 'BREAK', pg_temp.minute(5), pg_temp.minute(20)),
  ('al_c', 'al_on', 'C', '', 'TALK', pg_temp.minute(30), pg_temp.minute(60));

create function pg_temp.act_as(p_user text) returns void language sql as $$
  select set_config('request.jwt.claims', json_build_object('sub', p_user, 'role', 'authenticated', 'is_anonymous', false)::text, true);
$$;
create function pg_temp.plan_now() returns text language sql as $$
  select string_agg(
    format('%s %s-%s', s.title, extract(epoch from s.starts_at - pg_temp.minute(0))::integer / 60, extract(epoch from s.ends_at - pg_temp.minute(0))::integer / 60),
    ', ' order by s.starts_at, s.id
  ) from public.sessions s where s.event_id = 'al_on';
$$;
-- Moves the whole day back, as if that many minutes went by.
create function pg_temp.wait(p_minutes integer) returns void language sql security definer as $$
  update public.sessions set starts_at = starts_at - make_interval(mins => p_minutes), ends_at = ends_at - make_interval(mins => p_minutes) where event_id = 'al_on';
  update public.events
  set live_started_at = live_started_at - make_interval(mins => p_minutes),
      live_extended_until = live_extended_until - make_interval(mins => p_minutes),
      live_warned_for = live_warned_for - make_interval(mins => p_minutes)
  where id = 'al_on';
$$;
create function pg_temp.live() returns text language sql security definer as $$
  select live_session_id from public.events where id = 'al_on';
$$;
create function pg_temp.alert() returns text language sql security definer as $$
  select live_alert from public.events where id = 'al_on';
$$;
create function pg_temp.latest() returns text language sql security definer as $$
  select max(title || ': ' || body) from public.notifications where type = 'TIME_ALERT';
$$;

select is(public.run_time_alerts(), 0, 'nothing is sent while the planned times decide');
update public.events set live_session_id = 'al_a', live_started_at = now() - interval '25 minutes' where id = 'al_on';

select is(public.run_time_alerts(), 2, 'both of the meetup''s organisers are told 5 minutes before the end');
select is(
  pg_temp.latest(), format('5 minutes left: “A” ends at %s. Next: “B”.', public.eat_time(pg_temp.minute(5))), 'with what comes next'
);
select is(
  (select count(*)::integer from public.notifications where type = 'TIME_ALERT' and member_id in ('c4000000-0000-0000-0000-000000000003', 'c4000000-0000-0000-0000-000000000004')),
  0, 'other organisers and members aren''t told'
);
select is(public.run_time_alerts(), 0, 'and only once');

select pg_temp.act_as('c4000000-0000-0000-0000-000000000003');
set local role authenticated;
select throws_ok($$select public.answer_time_alert('al_on', pg_temp.alert(), 5)$$, '42501', null, 'another meetup''s organiser can''t answer');
select pg_temp.act_as('c4000000-0000-0000-0000-000000000001');
create temp table seen as select pg_temp.alert() as id;
select throws_ok($$select public.answer_time_alert('al_on', (select id from seen), 7)$$, 'AN422', null, 'only 5 or 10 minutes can be added');
select lives_ok($$select public.answer_time_alert('al_on', (select id from seen), 10)$$, 'an organiser adds 10 minutes');
select is(pg_temp.plan_now(), 'A -25-15, B 15-30, C 40-70', 'and the rest moves by 10');
select pg_temp.act_as('c4000000-0000-0000-0000-000000000002');
select throws_ok($$select public.answer_time_alert('al_on', (select id from seen), 10)$$, '23505', null, 'the second organiser to answer changes nothing');
select is(pg_temp.plan_now(), 'A -25-15, B 15-30, C 40-70', 'so it moves once');
reset role;
select is((select count(*)::integer from public.notifications where type = 'TIME_ALERT' and push_status = 'WAITING'), 0, 'an answered alert isn''t pushed any more');

select is(public.run_time_alerts(), 0, 'adding time moves the alert too');
select pg_temp.wait(10);
select is(public.run_time_alerts(), 2, 'to 5 minutes before the new end');
select is((select count(*)::integer from public.notifications where type = 'TIME_ALERT'), 2, 'in the same notification');

select pg_temp.wait(5);
select is(public.run_time_alerts(), 2, 'at the end they are told time is up');
select is(
  pg_temp.latest(), format('Time''s up: “A” gets 5 more minutes. “B” starts at %s.', public.eat_time(pg_temp.minute(5))), 'and what happens if nobody answers'
);
select is(pg_temp.plan_now(), 'A -40-5, B 5-20, C 30-60', 'the rest moves by the 5 extra minutes');
select is(public.run_time_alerts(), 0, 'the extra minutes have no warning of their own');
select is(pg_temp.live(), 'al_a', 'and it stays on during them');

create temp table kept as select id, starts_at, ends_at from public.sessions where event_id = 'al_on';
create temp table kept_event as select live_alert, live_extended_until, live_warned_for from public.events where id = 'al_on';
grant select on seen, kept, kept_event to authenticated;
set local role authenticated;
select lives_ok($$select public.answer_time_alert('al_on', pg_temp.alert(), 5)$$, 'answering "5 more" keeps the 5 minutes already given');
select is(pg_temp.plan_now(), 'A -40-5, B 5-20, C 30-60', 'without adding 5 again');
reset role;
select is(public.run_time_alerts(), 0, 'and doesn''t warn straight away');
update public.events e set live_alert = k.live_alert, live_extended_until = k.live_extended_until from kept_event k where e.id = 'al_on';
set local role authenticated;
select lives_ok($$select public.answer_time_alert('al_on', pg_temp.alert(), 10)$$, 'answering "10 more"');
select is(pg_temp.plan_now(), 'A -40-10, B 10-25, C 35-65', 'gives 10 in all');
reset role;
update public.sessions s set starts_at = k.starts_at, ends_at = k.ends_at from kept k where s.id = k.id;
update public.events e
set live_alert = k.live_alert, live_extended_until = k.live_extended_until, live_warned_for = k.live_warned_for
from kept_event k where e.id = 'al_on';

select pg_temp.wait(5);
select is(public.run_time_alerts(), 0, 'when nobody answers');
select is(pg_temp.live(), 'al_b', 'the next one starts 5 minutes after the end');
select is(pg_temp.plan_now(), 'A -45-0, B 0-15, C 25-55', 'on the times already shown');

set local role authenticated;
select lives_ok($$select public.start_session('al_on', 'al_a', true)$$, 'an organiser who wasn''t done goes back');
reset role;
select is(public.run_time_alerts(), 2, 'gets 5 more minutes and the choice again');
select is(pg_temp.live(), 'al_a', 'and isn''t moved on at once');

update public.events set live_session_id = 'al_b', live_started_at = now() - interval '15 minutes' where id = 'al_on';
update public.sessions set starts_at = pg_temp.minute(-40), ends_at = pg_temp.minute(-15) where id = 'al_a';
update public.sessions set starts_at = pg_temp.minute(-15), ends_at = pg_temp.minute(0) where id = 'al_b';
update public.sessions set starts_at = pg_temp.minute(10), ends_at = pg_temp.minute(40) where id = 'al_c';
select public.run_time_alerts();
select is(pg_temp.plan_now(), 'A -40--15, B -15-5, C 10-40', 'a gap takes up the 5 minutes');
select pg_temp.wait(5);
select public.run_time_alerts();
select is(pg_temp.live(), 'al_b', 'and the next one never starts before its own time');

update public.sessions set starts_at = pg_temp.minute(-30), ends_at = pg_temp.minute(0) where id = 'al_c';
update public.sessions set starts_at = pg_temp.minute(-50), ends_at = pg_temp.minute(-30) where id = 'al_b';
update public.events set live_session_id = 'al_c', live_started_at = now() - interval '30 minutes' where id = 'al_on';
select public.run_time_alerts();
select is(pg_temp.latest(), 'Time''s up: “C” has had its time, and nothing is planned after it.', 'the last one just ends');
select is(public.run_time_alerts(), 0, 'and says so once');

select ok(not has_function_privilege('authenticated', 'public.run_time_alerts()', 'execute'), 'only the job runs the alerts');

select * from finish();
rollback;
