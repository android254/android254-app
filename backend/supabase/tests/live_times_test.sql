begin;
create extension if not exists pgtap with schema extensions;
set search_path = public, extensions;

select plan(34);

insert into auth.users (id, instance_id, aud, role, email, raw_app_meta_data, raw_user_meta_data, is_anonymous, created_at, updated_at)
select
  id::uuid, '00000000-0000-0000-0000-000000000000', 'authenticated', 'authenticated', handle || '@example.com',
  '{"provider": "github", "providers": ["github"]}', json_build_object('full_name', handle, 'user_name', handle), false, now(), now()
from (values ('c3000000-0000-0000-0000-000000000001', 'times-owner'), ('c3000000-0000-0000-0000-000000000002', 'times-other')) as people (id, handle);
insert into public.organisers (member_id) values ('c3000000-0000-0000-0000-000000000001'), ('c3000000-0000-0000-0000-000000000002');

create function pg_temp.minute(p_offset integer) returns timestamptz language sql as $$
  select date_trunc('minute', now()) + make_interval(mins => p_offset);
$$;

-- `on` is 20 minutes late: its first talk was planned for 20 minutes ago. Its items are 30, 15, 30 and 30 minutes long.
insert into public.events (id, chapter_id, title, description, starts_at, ends_at, doors_open_at, location_type, join_url, capacity, status)
values
  ('lt_on', 'chp_nairobi', 'Late', 'Text.', pg_temp.minute(-20), pg_temp.minute(90), pg_temp.minute(-20), 'ONLINE', 'https://meet.example.com/x', null, 'SCHEDULED'),
  ('lt_next', 'chp_nairobi', 'Next', 'Text.', '2099-01-10 06:00Z', '2099-01-10 08:00Z', '2099-01-10 05:30Z', 'ONLINE', 'https://meet.example.com/x', null, 'SCHEDULED');
insert into public.event_organisers (event_id, member_id) values
  ('lt_on', 'c3000000-0000-0000-0000-000000000001'), ('lt_next', 'c3000000-0000-0000-0000-000000000001');
insert into public.sessions (id, event_id, title, description, format, starts_at, ends_at) values
  ('lt_a', 'lt_on', 'A', '', 'TALK', pg_temp.minute(-20), pg_temp.minute(10)),
  ('lt_b', 'lt_on', 'B', '', 'BREAK', pg_temp.minute(10), pg_temp.minute(25)),
  ('lt_c', 'lt_on', 'C', '', 'TALK', pg_temp.minute(25), pg_temp.minute(55)),
  ('lt_d', 'lt_on', 'D', '', 'TALK', pg_temp.minute(60), pg_temp.minute(90)),
  ('lt_n1', 'lt_next', 'N1', '', 'TALK', '2099-01-10 06:00Z', '2099-01-10 06:30Z'),
  ('lt_n2', 'lt_next', 'N2', '', 'TALK', '2099-01-10 06:30Z', '2099-01-10 07:00Z');

create function pg_temp.act_as(p_user text) returns void language sql as $$
  select set_config('request.jwt.claims', json_build_object('sub', p_user, 'role', 'authenticated', 'is_anonymous', false)::text, true);
$$;
create function pg_temp.plan_of(p_event text, p_from timestamptz default date_trunc('minute', now())) returns text language sql as $$
  select string_agg(
    format('%s %s-%s', s.title, extract(epoch from s.starts_at - p_from)::integer / 60, extract(epoch from s.ends_at - p_from)::integer / 60),
    ', ' order by s.starts_at, s.id
  ) from public.sessions s where s.event_id = p_event;
$$;
create function pg_temp.preview_of(p_times jsonb) returns text language sql as $$
  select string_agg(
    format('%s %s-%s', upper(right(i ->> 'id', 1)),
      extract(epoch from (i ->> 'startsAt')::timestamptz - date_trunc('minute', now()))::integer / 60,
      extract(epoch from (i ->> 'endsAt')::timestamptz - date_trunc('minute', now()))::integer / 60),
    ', ' order by (i ->> 'startsAt')::timestamptz
  ) from jsonb_array_elements(p_times -> 'items') as i;
$$;
create function pg_temp.settle() returns void language sql security definer as $$
  update public.events set live_started_at = now() - interval '4 minutes' where id = 'lt_on';
$$;

set local role authenticated;
select pg_temp.act_as('c3000000-0000-0000-0000-000000000001');
select is(
  pg_temp.preview_of(public.start_session('lt_on', 'lt_a', true, true)),
  'A 0-30, B 30-45, C 45-75, D 80-110', 'starting 20 minutes late moves everything after it by 20 minutes'
);
select is(pg_temp.plan_of('lt_on'), 'A -20-10, B 10-25, C 25-55, D 60-90', 'a preview changes nothing');
select lives_ok($$select public.start_session('lt_on', 'lt_a', true)$$, 'then it is started');
select is(pg_temp.plan_of('lt_on'), 'A 0-30, B 30-45, C 45-75, D 80-110', 'with the times it showed');
select is((select ends_at from public.events where id = 'lt_on'), pg_temp.minute(110), 'the meetup ends later to fit');
select lives_ok($$select public.start_session('lt_on', 'lt_a', true)$$, 'a second organiser starts the same one');
select is(pg_temp.plan_of('lt_on'), 'A 0-30, B 30-45, C 45-75, D 80-110', 'and the times don''t move twice');

select lives_ok($$select public.start_session('lt_on', 'lt_b', true)$$, 'a wrong tap starts the break');
select lives_ok($$select public.start_session('lt_on', 'lt_a', true)$$, 'and going back at once');
select is(pg_temp.plan_of('lt_on'), 'A 0-30, B 30-45, C 45-75, D 80-110', 'restores the times');

reset role;
update public.sessions set starts_at = starts_at - interval '20 minutes', ends_at = ends_at - interval '20 minutes' where event_id = 'lt_on';
set local role authenticated;
select pg_temp.settle();
select is(pg_temp.plan_of('lt_on'), 'A -20-10, B 10-25, C 25-55, D 60-90', 'twenty minutes into the first talk');
select is(
  pg_temp.preview_of(public.start_session('lt_on', 'lt_b', true, true)),
  'A -20-0, B 0-15, C 15-45, D 50-80', 'starting the next one early ends this one and brings the rest forward'
);
select is(
  pg_temp.preview_of(public.start_session('lt_on', 'lt_c', true, true)),
  'A -20-0, C 0-30, B 30-45, D 50-80', 'what was skipped comes right after'
);
select is(
  pg_temp.preview_of(public.start_session('lt_on', 'lt_c', false, true)),
  'A -20-10, B 10-25, C 25-55, D 60-90', 'the times can stay as they are'
);

create function pg_temp.change(p_id text, p_starts integer, p_ends integer, p_move boolean, p_preview boolean default false) returns jsonb language sql as $$
  select public.change_session_times('lt_on', s.id, s.starts_at, s.ends_at, pg_temp.minute(p_starts), pg_temp.minute(p_ends), p_move, p_preview)
  from public.sessions s where s.id = p_id;
$$;
select is(pg_temp.preview_of(pg_temp.change('lt_a', -20, 15, true, true)), 'A -20-15, B 15-30, C 30-60, D 65-95', 'five more minutes move the rest by five');
select is(pg_temp.preview_of(pg_temp.change('lt_c', 25, 45, true, true)), 'A -20-10, B 10-25, C 25-45, D 50-80', 'a shorter one brings the rest forward');
select is(pg_temp.preview_of(pg_temp.change('lt_c', 30, 60, true, true)), 'A -20-10, B 10-25, C 30-60, D 65-95', 'a later start moves the rest too');
select is(pg_temp.plan_of('lt_on'), 'A -20-10, B 10-25, C 25-55, D 60-90', 'none of the previews changed anything');
select lives_ok($$select pg_temp.change('lt_c', 25, 60, false)$$, 'one can be changed by itself when it fits');
select is(pg_temp.plan_of('lt_on'), 'A -20-10, B 10-25, C 25-60, D 60-90', 'and the others stay');
select throws_ok($$select pg_temp.change('lt_c', 25, 65, false)$$, 'AN422', null, 'but not over another one');
select throws_ok($$select pg_temp.change('lt_c', 20, 60, true)$$, 'AN422', null, 'nor over the one before');
select throws_ok($$select pg_temp.change('lt_a', -15, 10, true)$$, 'AN422', null, 'what is on now can''t start again');
select throws_ok($$select pg_temp.change('lt_a', -20, 0, true)$$, 'AN422', null, 'or end before now');
select throws_ok($$select pg_temp.change('lt_d', 60, 62, true)$$, 'AN422', null, 'two minutes is too short');
select throws_ok(
  $$select public.change_session_times('lt_on', 'lt_c', pg_temp.minute(25), pg_temp.minute(55), pg_temp.minute(25), pg_temp.minute(65))$$,
  '23505', null, 'an organiser looking at old times is told, so the times don''t move twice'
);
select lives_ok(
  $$select public.change_session_times('lt_next', 'lt_n1', '2099-01-10 06:00Z', '2099-01-10 06:30Z', '2099-01-10 06:00Z', '2099-01-10 06:45Z')$$,
  'it works before the day too'
);
select is(pg_temp.plan_of('lt_next', '2099-01-10 06:00Z'), 'N1 0-45, N2 45-75', 'and moves the rest');

select lives_ok($$select public.follow_planned_times('lt_on')$$, 'nothing is started any more');
select is(
  pg_temp.preview_of(pg_temp.change('lt_a', 5, 35, true, true)),
  'A 5-35, B 35-50, C 50-85, D 85-115', 'what was planned for now but not started can start later'
);
select throws_ok($$select pg_temp.change('lt_a', -15, 10, true)$$, 'AN422', null, 'but not before now');

select pg_temp.act_as('c3000000-0000-0000-0000-000000000002');
select throws_ok($$select pg_temp.change('lt_c', 25, 50, true)$$, '42501', null, 'another meetup''s organiser can''t');
set local role anon;
select throws_ok($$select public.start_session('lt_on', 'lt_b', true)$$, '42501', null, 'nor can a visitor');
reset role;
select ok(not has_column_privilege('authenticated', 'public.events', 'live_undo', 'select'), 'the undo is not public');

select * from finish();
rollback;
