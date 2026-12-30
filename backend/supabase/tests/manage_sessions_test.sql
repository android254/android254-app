begin;
create extension if not exists pgtap with schema extensions;
set search_path = public, extensions;

select plan(30);

insert into auth.users (id, instance_id, aud, role, email, raw_app_meta_data, raw_user_meta_data, is_anonymous, created_at, updated_at)
select
  id::uuid, '00000000-0000-0000-0000-000000000000', 'authenticated', 'authenticated', handle || '@example.com',
  '{"provider": "github", "providers": ["github"]}', json_build_object('full_name', handle, 'user_name', handle), false, now(), now()
from (values
  ('c0000000-0000-0000-0000-000000000001', 'se-owner'),
  ('c0000000-0000-0000-0000-000000000002', 'se-other-organiser'),
  ('c0000000-0000-0000-0000-000000000003', 'se-speaker')
) as people (id, handle);
insert into public.organisers (member_id) values
  ('c0000000-0000-0000-0000-000000000001'), ('c0000000-0000-0000-0000-000000000002');

insert into public.events (id, chapter_id, title, description, starts_at, ends_at, doors_open_at, location_type, join_url, capacity, status)
values
  ('se_next', 'chp_nairobi', 'Next', 'Text.', '2099-01-10 06:00Z', '2099-01-10 10:00Z', '2099-01-10 05:30Z', 'ONLINE', 'https://meet.example.com/x', null, 'SCHEDULED'),
  ('se_live', 'chp_nairobi', 'Live', 'Text.', now() - interval '1 hour', now() + interval '3 hours', now() - interval '1 hour', 'ONLINE', 'https://meet.example.com/x', null, 'SCHEDULED'),
  ('se_over', 'chp_nairobi', 'Over', 'Text.', now() - interval '3 hours', now() - interval '1 hour', now() - interval '3 hours', 'ONLINE', 'https://meet.example.com/x', null, 'SCHEDULED');
insert into public.event_organisers (event_id, member_id)
select id, 'c0000000-0000-0000-0000-000000000001' from public.events where id like 'se\_%';
insert into public.sessions (id, event_id, title, description, format, starts_at, ends_at) values
  ('se_l1', 'se_live', 'On now', '', 'TALK', now() - interval '10 minutes', now() + interval '20 minutes'),
  ('se_l2', 'se_live', 'After it', '', 'TALK', now() + interval '20 minutes', now() + interval '40 minutes');

create function pg_temp.act_as(p_user text) returns void language sql as $$
  select set_config('request.jwt.claims', json_build_object('sub', p_user, 'role', 'authenticated', 'is_anonymous', false)::text, true);
$$;
create function pg_temp.session(p_title text, p_starts text, p_ends text, p_more jsonb default '{}') returns jsonb language sql as $$
  select jsonb_build_object(
    'title', p_title, 'description', 'About it.', 'format', 'TALK',
    'startsAt', '2099-01-10T' || p_starts || ':00Z', 'endsAt', '2099-01-10T' || p_ends || ':00Z'
  ) || p_more;
$$;
create function pg_temp.programme(p_event text) returns text language sql as $$
  select string_agg(title || ' ' || to_char(starts_at at time zone 'UTC', 'HH24:MI') || '-' || to_char(ends_at at time zone 'UTC', 'HH24:MI'), ', ' order by starts_at)
  from public.sessions where event_id = p_event;
$$;

set local role authenticated;
select pg_temp.act_as('c0000000-0000-0000-0000-000000000001');
select lives_ok(
  $$select public.save_session('se_next', null, pg_temp.session('Opening', '06:00', '06:30', '{"room": " Hall A ", "speakers": [{"memberId": "c0000000-0000-0000-0000-000000000003"}, {"name": "Jane Guest", "headline": "Android at Example"}, {"memberId": "c0000000-0000-0000-0000-000000000003"}]}'))$$,
  'one of its organisers adds a session'
);
select is((select room from public.sessions where event_id = 'se_next'), 'Hall A', 'with its room');
select results_eq(
  $$select s.name, s.member_id is not null from public.session_speakers k join public.speakers s on s.id = k.speaker_id
    join public.sessions x on x.id = k.session_id where x.event_id = 'se_next' order by k.position$$,
  $$values ('se-speaker'::text, true), ('Jane Guest'::text, false)$$,
  'and its speakers in order, each once'
);
select lives_ok(
  $$select public.save_session('se_next', null, pg_temp.session('Second', '06:40', '07:20', '{"speakers": [{"memberId": "c0000000-0000-0000-0000-000000000003"}]}'))$$,
  'a second session follows'
);
select is((select count(*)::integer from public.speakers where member_id = 'c0000000-0000-0000-0000-000000000003'), 1, 'a member stays one speaker');
select throws_ok(
  $$select public.save_session('se_next', null, pg_temp.session('Clash', '06:20', '06:50'))$$,
  'AN422', '“Opening” is on from 9:00 AM to 9:30 AM. Pick another time.', 'an overlap is refused, naming what is on'
);
select lives_ok($$select public.save_session('se_next', null, pg_temp.session('Third', '07:20', '07:30'))$$, 'one can start as another ends');
select throws_ok($$select public.save_session('se_next', null, pg_temp.session('Early', '05:00', '05:20'))$$, 'AN422', null, 'none before the doors open');
select throws_ok($$select public.save_session('se_next', null, pg_temp.session('Late', '09:30', '10:30'))$$, 'AN422', 'The meetup ends at 1:00 PM.', 'none past the end');
select throws_ok($$select public.save_session('se_next', null, pg_temp.session('Backwards', '09:30', '09:00'))$$, 'AN422', null, 'none that ends before it starts');
select throws_ok($$select public.save_session('se_next', null, pg_temp.session('Short', '09:00', '09:04'))$$, 'AN422', 'A session lasts at least 5 minutes.', 'none shorter than 5 minutes');
select throws_ok($$select public.save_session('se_next', null, pg_temp.session('No', '09:00', '09:30'))$$, 'AN422', null, 'a short title is refused');
select throws_ok($$select public.save_session('se_next', null, pg_temp.session('Nobody', '09:00', '09:30', '{"speakers": [{"name": " "}]}'))$$, 'AN422', null, 'so is a speaker with no name');
select throws_ok($$select public.save_session('se_next', 'se_l1', pg_temp.session('Not mine', '09:00', '09:30'))$$, 'P0002', null, 'another meetup''s session isn''t found');

select lives_ok(
  $$select public.save_session('se_next', (select id from public.sessions where title = 'Third'), pg_temp.session('Third talk', '07:20', '07:40'))$$,
  'a session can be edited without clashing with itself'
);
select is(pg_temp.programme('se_next'), 'Opening 06:00-06:30, Second 06:40-07:20, Third talk 07:20-07:40', 'and shows its new times');

select public.place_session('se_next', (select id from public.sessions where title = 'Second'), (select id from public.sessions where title = 'Opening'), true);
select is(pg_temp.programme('se_next'), 'Second 06:00-06:40, Opening 06:50-07:20, Third talk 07:20-07:40', 'moving one up swaps the pair and keeps the gap');
select public.place_session('se_next', (select id from public.sessions where title = 'Second'), (select id from public.sessions where title = 'Opening'), true);
select is(pg_temp.programme('se_next'), 'Second 06:00-06:40, Opening 06:50-07:20, Third talk 07:20-07:40', 'asking twice changes nothing more');
select throws_ok(
  $$select public.place_session('se_next', (select id from public.sessions where title = 'Third talk'), (select id from public.sessions where title = 'Second'), true)$$,
  '23505', null, 'only neighbours swap'
);
select throws_ok($$select public.place_session('se_live', 'se_l2', 'se_l1', true)$$, '23505', null, 'what already started keeps its place');

select lives_ok($$select public.remove_session('se_next', (select id from public.sessions where title = 'Opening'))$$, 'a session can be removed');
set constraints all immediate;
set constraints all deferred;
select results_eq(
  $$select name from public.speakers where name in ('Jane Guest', 'se-speaker')$$,
  $$values ('se-speaker'::text)$$,
  'a speaker added for it goes too, unless they have another session'
);
select throws_ok($$select public.remove_session('se_next', 'ses_none')$$, 'P0002', null, 'an unknown one isn''t found');
select throws_ok($$select public.save_session('se_over', null, pg_temp.session('Late', '09:00', '09:30'))$$, '23505', null, 'a meetup that ended keeps its programme');

select pg_temp.act_as('c0000000-0000-0000-0000-000000000002');
select throws_ok($$select public.save_session('se_next', null, pg_temp.session('Theirs', '09:00', '09:30'))$$, '42501', null, 'another organiser is refused');
select throws_ok($$select public.remove_session('se_next', 'x')$$, '42501', null, 'and can''t remove one');
select pg_temp.act_as('c0000000-0000-0000-0000-000000000003');
select throws_ok($$select public.save_session('se_next', null, pg_temp.session('Mine', '09:00', '09:30'))$$, '42501', null, 'so is any other member');
select throws_ok($$insert into public.sessions (id, event_id, title, description, format, starts_at, ends_at) values ('x', 'se_next', 'x', '', 'TALK', now(), now() + interval '1 hour')$$, '42501', null, 'nobody writes the table directly');

reset role;
update public.events set starts_at = starts_at + interval '1 day 30 minutes', ends_at = ends_at + interval '1 day 30 minutes' where id = 'se_next';
select is(pg_temp.programme('se_next'), 'Second 06:30-07:10, Third talk 07:50-08:10', 'the programme moves with the meetup');
select is((select min(starts_at)::date from public.sessions where event_id = 'se_next'), '2099-01-11'::date, 'to its new date');

select * from finish();
rollback;
