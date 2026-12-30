begin;
create extension if not exists pgtap with schema extensions;
set search_path = public, extensions;

select plan(27);

insert into auth.users (id, instance_id, aud, role, email, raw_app_meta_data, raw_user_meta_data, is_anonymous, created_at, updated_at)
select
  id::uuid, '00000000-0000-0000-0000-000000000000', 'authenticated', 'authenticated', handle || '@example.com',
  '{"provider": "github", "providers": ["github"]}', json_build_object('full_name', handle, 'user_name', handle), false, now(), now()
from (values
  ('c1000000-0000-0000-0000-000000000001', 'br-owner'),
  ('c1000000-0000-0000-0000-000000000002', 'br-other-organiser')
) as people (id, handle);
insert into public.organisers (member_id) values
  ('c1000000-0000-0000-0000-000000000001'), ('c1000000-0000-0000-0000-000000000002');

insert into public.events (id, chapter_id, title, description, starts_at, ends_at, doors_open_at, location_type, join_url, capacity, status)
values
  ('br_next', 'chp_nairobi', 'Next', 'Text.', '2099-01-10 06:00Z', '2099-01-10 08:00Z', '2099-01-10 05:30Z', 'ONLINE', 'https://meet.example.com/x', null, 'SCHEDULED'),
  ('br_empty', 'chp_nairobi', 'Empty', 'Text.', '2099-01-10 06:00Z', '2099-01-10 08:00Z', '2099-01-10 05:30Z', 'ONLINE', 'https://meet.example.com/x', null, 'DRAFT'),
  ('br_live', 'chp_nairobi', 'Live', 'Text.', date_trunc('minute', now()) - interval '1 hour', date_trunc('minute', now()) + interval '3 hours', now() - interval '1 hour', 'ONLINE', 'https://meet.example.com/x', null, 'SCHEDULED'),
  ('br_over', 'chp_nairobi', 'Over', 'Text.', now() - interval '3 hours', now() - interval '1 hour', now() - interval '3 hours', 'ONLINE', 'https://meet.example.com/x', null, 'SCHEDULED');
insert into public.event_organisers (event_id, member_id)
select id, 'c1000000-0000-0000-0000-000000000001' from public.events where id like 'br\_%';
insert into public.sessions (id, event_id, title, description, format, starts_at, ends_at) values
  ('br_n1', 'br_next', 'One', '', 'TALK', '2099-01-10 06:00Z', '2099-01-10 06:30Z'),
  ('br_n2', 'br_next', 'Two', '', 'TALK', '2099-01-10 06:40Z', '2099-01-10 07:10Z'),
  ('br_n3', 'br_next', 'Three', '', 'TALK', '2099-01-10 07:10Z', '2099-01-10 07:50Z'),
  ('br_l0', 'br_live', 'Finished', '', 'TALK', date_trunc('minute', now()) - interval '50 minutes', date_trunc('minute', now()) - interval '20 minutes'),
  ('br_l1', 'br_live', 'On now', '', 'TALK', date_trunc('minute', now()) - interval '10 minutes', date_trunc('minute', now()) + interval '20 minutes'),
  ('br_l2', 'br_live', 'After it', '', 'TALK', date_trunc('minute', now()) + interval '20 minutes', date_trunc('minute', now()) + interval '40 minutes');

create function pg_temp.act_as(p_user text) returns void language sql as $$
  select set_config('request.jwt.claims', json_build_object('sub', p_user, 'role', 'authenticated', 'is_anonymous', false)::text, true);
$$;
create function pg_temp.programme(p_event text) returns text language sql as $$
  select string_agg(title || ' ' || to_char(starts_at at time zone 'UTC', 'HH24:MI') || '-' || to_char(ends_at at time zone 'UTC', 'HH24:MI'), ', ' order by starts_at)
  from public.sessions where event_id = p_event;
$$;
create function pg_temp.minutes_from_now(p_event text) returns text language sql as $$
  select string_agg(title || ' ' || (extract(epoch from starts_at - date_trunc('minute', now())) / 60)::integer || '..' || (extract(epoch from ends_at - date_trunc('minute', now())) / 60)::integer, ', ' order by starts_at)
  from public.sessions where event_id = p_event;
$$;
create function pg_temp.break_in(p_event text) returns text language sql as $$
  select id from public.sessions where event_id = p_event and format = 'BREAK' order by starts_at limit 1;
$$;

set local role authenticated;
select pg_temp.act_as('c1000000-0000-0000-0000-000000000001');
select lives_ok($$select public.add_break('br_next', 'br_n1', ' Tea break ', 15)$$, 'one of its organisers adds a break');
select is(
  pg_temp.programme('br_next'), 'One 06:00-06:30, Tea break 06:30-06:45, Two 06:45-07:15, Three 07:15-07:55',
  'it uses the gap first, and the rest moves by what is left'
);
select is((select ends_at from public.events where id = 'br_next'), '2099-01-10 08:00Z'::timestamptz, 'the meetup''s end stays when it all fits');
select is((select session_count from public.event_counts(array['br_next'])), 3, 'a break isn''t counted as a session');

select lives_ok($$select public.update_break('br_next', pg_temp.break_in('br_next'), 'Lunch', 30)$$, 'a break can be longer');
select is(
  pg_temp.programme('br_next'), 'One 06:00-06:30, Lunch 06:30-07:00, Two 07:00-07:30, Three 07:30-08:10',
  'what comes later moves by the same amount'
);
select is((select ends_at from public.events where id = 'br_next'), '2099-01-10 08:10Z'::timestamptz, 'and the meetup ends later when it has to');
select lives_ok($$select public.update_break('br_next', pg_temp.break_in('br_next'), 'Lunch', 20)$$, 'or shorter');
select is(
  pg_temp.programme('br_next'), 'One 06:00-06:30, Lunch 06:30-06:50, Two 06:50-07:20, Three 07:20-08:00',
  'which brings the rest forward'
);
select lives_ok($$select public.place_session('br_next', pg_temp.break_in('br_next'), 'br_n2', false)$$, 'a break moves down like a session');
select is(
  pg_temp.programme('br_next'), 'One 06:00-06:30, Two 06:30-07:00, Lunch 07:00-07:20, Three 07:20-08:00',
  'and what is around it gets new times'
);
select lives_ok($$select public.remove_break('br_next', pg_temp.break_in('br_next'))$$, 'a break can be removed');
select is(pg_temp.programme('br_next'), 'One 06:00-06:30, Two 06:30-07:00, Three 07:00-07:40', 'which closes its gap');

select lives_ok($$select public.add_break('br_next', null, 'Welcome tea', 10)$$, 'a break can come first');
select is(
  pg_temp.programme('br_next'), 'Welcome tea 06:00-06:10, One 06:10-06:40, Two 06:40-07:10, Three 07:10-07:50',
  'and everything moves after it'
);
select lives_ok($$select public.add_break('br_empty', null, 'Tea', 30)$$, 'a draft with nothing on it can start with one');
select is(pg_temp.programme('br_empty'), 'Tea 06:00-06:30', 'at the meetup''s start');

select lives_ok($$select public.add_break('br_live', 'br_l1', 'Tea break', 15)$$, 'a break can be added while the meetup runs');
select is(
  pg_temp.minutes_from_now('br_live'), 'Finished -50..-20, On now -10..20, Tea break 20..35, After it 35..55',
  'after what is on now'
);
select throws_ok(
  $$select public.add_break('br_live', 'br_l0', 'Too late', 15)$$, '23505',
  '“On now” has already started, so a break can''t go before it.', 'not before something that has started'
);
select throws_ok($$select public.add_break('br_over', null, 'Tea break', 15)$$, '23505', null, 'an ended meetup is left alone');
select throws_ok($$select public.add_break('br_next', 'br_l1', 'Tea break', 15)$$, 'P0002', null, 'the item before it must be in the same meetup');
select throws_ok($$select public.add_break('br_next', null, 'Tea break', 3)$$, 'AN422', null, 'a break has a sensible length');
select throws_ok($$select public.update_break('br_next', 'br_n1', 'Not a break', 15)$$, 'P0002', null, 'a session isn''t a break');

reset role;
update public.sessions set starts_at = date_trunc('minute', now()) - interval '10 minutes', ends_at = date_trunc('minute', now()) + interval '10 minutes'
where id = pg_temp.break_in('br_live');
update public.sessions set starts_at = starts_at - interval '20 minutes', ends_at = ends_at - interval '20 minutes' where id = 'br_l1';
update public.sessions set starts_at = date_trunc('minute', now()) + interval '10 minutes', ends_at = date_trunc('minute', now()) + interval '30 minutes' where id = 'br_l2';
set local role authenticated;
select lives_ok($$select public.remove_break('br_live', pg_temp.break_in('br_live'))$$, 'a break that is on can be cut short');
select is(
  (select extract(epoch from starts_at - date_trunc('minute', now()))::integer from public.sessions where id = 'br_l2'), 60,
  'and the next one never starts in the past'
);

select pg_temp.act_as('c1000000-0000-0000-0000-000000000002');
select throws_ok($$select public.add_break('br_next', null, 'Tea break', 15)$$, '42501', null, 'another meetup''s organiser can''t');

select * from finish();
rollback;
