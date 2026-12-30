begin;
create extension if not exists pgtap with schema extensions;
set search_path = public, extensions;

select plan(17);

insert into auth.users (id, instance_id, aud, role, email, raw_app_meta_data, raw_user_meta_data, is_anonymous, created_at, updated_at)
select
  id::uuid, '00000000-0000-0000-0000-000000000000', 'authenticated', 'authenticated', handle || '@example.com',
  '{"provider": "github", "providers": ["github"]}', json_build_object('full_name', handle, 'user_name', handle), false, now(), now()
from (values
  ('c2000000-0000-0000-0000-000000000001', 'on-owner'),
  ('c2000000-0000-0000-0000-000000000002', 'on-second-owner'),
  ('c2000000-0000-0000-0000-000000000003', 'on-other-organiser')
) as people (id, handle);
insert into public.organisers (member_id) select id::uuid from (values
  ('c2000000-0000-0000-0000-000000000001'), ('c2000000-0000-0000-0000-000000000002'), ('c2000000-0000-0000-0000-000000000003')
) as people (id);

insert into public.events (id, chapter_id, title, description, starts_at, ends_at, doors_open_at, location_type, join_url, capacity, status)
values
  ('on_live', 'chp_nairobi', 'Live', 'Text.', now() - interval '1 minute', now() + interval '3 hours', now() - interval '1 minute', 'ONLINE', 'https://meet.example.com/x', null, 'SCHEDULED'),
  ('on_next', 'chp_nairobi', 'Next', 'Text.', '2099-01-10 06:00Z', '2099-01-10 08:00Z', '2099-01-10 05:30Z', 'ONLINE', 'https://meet.example.com/x', null, 'SCHEDULED'),
  ('on_draft', 'chp_nairobi', 'Draft', 'Text.', now(), now() + interval '3 hours', now(), 'ONLINE', 'https://meet.example.com/x', null, 'DRAFT');
insert into public.event_organisers (event_id, member_id)
select e.id, m.id::uuid from public.events e, (values ('c2000000-0000-0000-0000-000000000001'), ('c2000000-0000-0000-0000-000000000002')) as m (id)
where e.id like 'on\_%';
insert into public.sessions (id, event_id, title, description, format, starts_at, ends_at) values
  ('on_1', 'on_live', 'One', '', 'TALK', now() - interval '1 minute', now() + interval '30 minutes'),
  ('on_2', 'on_live', 'Two', '', 'BREAK', now() + interval '30 minutes', now() + interval '45 minutes'),
  ('on_3', 'on_live', 'Three', '', 'TALK', now() + interval '45 minutes', now() + interval '90 minutes'),
  ('on_n1', 'on_next', 'Later', '', 'TALK', '2099-01-10 06:00Z', '2099-01-10 06:30Z'),
  ('on_d1', 'on_draft', 'Draft talk', '', 'TALK', now(), now() + interval '30 minutes');

create function pg_temp.act_as(p_user text) returns void language sql as $$
  select set_config('request.jwt.claims', json_build_object('sub', p_user, 'role', 'authenticated', 'is_anonymous', false)::text, true);
$$;
create function pg_temp.stages(p_event text) returns text language sql as $$
  select string_agg(s.title || ' ' || coalesce(public.stage(s), 'PLANNED'), ', ' order by s.starts_at) from public.sessions s where s.event_id = p_event;
$$;

set local role authenticated;
select pg_temp.act_as('c2000000-0000-0000-0000-000000000001');
select is(pg_temp.stages('on_live'), 'One PLANNED, Two PLANNED, Three PLANNED', 'the planned times apply until someone picks');
select lives_ok($$select public.start_session('on_live', 'on_2')$$, 'an organiser starts a break early');
select is(pg_temp.stages('on_live'), 'One ENDED, Two LIVE, Three UPCOMING', 'it is on now, whatever its planned time says');

reset role;
update public.events set live_started_at = now() - interval '1 second' where id = 'on_live';
set local role authenticated;
select pg_temp.act_as('c2000000-0000-0000-0000-000000000002');
select lives_ok($$select public.start_session('on_live', 'on_2')$$, 'a second organiser starting the same one is fine');
reset role;
select is((select live_started_at from public.events where id = 'on_live'), now() - interval '1 second', 'but it only starts once');
set local role authenticated;
select lives_ok($$select public.start_session('on_live', 'on_3')$$, 'the next one starts');
select is(pg_temp.stages('on_live'), 'One ENDED, Two ENDED, Three LIVE', 'which ends the one before it');
select lives_ok($$select public.start_session('on_live', 'on_1')$$, 'going back is allowed, for a wrong tap');
select is(pg_temp.stages('on_live'), 'One LIVE, Two UPCOMING, Three UPCOMING', 'and the rest is still to come');

select throws_ok($$select public.start_session('on_live', 'on_n1')$$, 'P0002', null, 'the session must be in the meetup');
select throws_ok($$select public.start_session('on_next', 'on_n1')$$, '23505', null, 'nothing starts before the day');
select throws_ok($$select public.start_session('on_draft', 'on_d1')$$, '23505', null, 'nor in a draft');

set local role anon;
select is(pg_temp.stages('on_live'), 'One LIVE, Two UPCOMING, Three UPCOMING', 'everyone sees what is on now');

reset role;
update public.events set live_started_at = now() - interval '1 day' where id = 'on_live';
select is(pg_temp.stages('on_live'), 'One PLANNED, Two PLANNED, Three PLANNED', 'a pick lasts for that day');
update public.events set live_started_at = now() where id = 'on_live';

set local role authenticated;
select lives_ok($$select public.follow_planned_times('on_live')$$, 'an organiser can go back to the planned times');
select is(pg_temp.stages('on_live'), 'One PLANNED, Two PLANNED, Three PLANNED', 'which then apply again');
select pg_temp.act_as('c2000000-0000-0000-0000-000000000003');
select throws_ok($$select public.start_session('on_live', 'on_2')$$, '42501', null, 'another meetup''s organiser can''t');

select * from finish();
rollback;
