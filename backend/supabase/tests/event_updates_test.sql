begin;
create extension if not exists pgtap with schema extensions;
set search_path = public, extensions;

select plan(18);

insert into auth.users (id, instance_id, aud, role, email, raw_app_meta_data, raw_user_meta_data, is_anonymous, created_at, updated_at)
select
  id::uuid, '00000000-0000-0000-0000-000000000000', 'authenticated', 'authenticated', handle || '@example.com',
  '{"provider": "github", "providers": ["github"]}', json_build_object('full_name', handle, 'user_name', handle), false, now(), now()
from (values
  ('b0000000-0000-0000-0000-000000000001', 'up-owner'),
  ('b0000000-0000-0000-0000-000000000002', 'up-other-organiser'),
  ('b0000000-0000-0000-0000-000000000003', 'up-going'),
  ('b0000000-0000-0000-0000-000000000004', 'up-cancelled'),
  ('b0000000-0000-0000-0000-000000000005', 'up-late')
) as people (id, handle);
insert into public.organisers (member_id) values
  ('b0000000-0000-0000-0000-000000000001'), ('b0000000-0000-0000-0000-000000000002');

insert into public.events (id, chapter_id, title, description, starts_at, ends_at, doors_open_at, location_type, join_url, capacity, status)
select id, 'chp_nairobi', title, 'Text.', now() + starts, now() + ends, now() + starts, 'ONLINE', 'https://meet.example.com/x', null, status
from (values
  ('up_live', 'Live meetup', interval '-1 hour', interval '2 hours', 'SCHEDULED'),
  ('up_draft', 'Draft', interval '1 day', interval '2 days', 'DRAFT'),
  ('up_over', 'Over', interval '-3 hours', interval '-1 hour', 'SCHEDULED'),
  ('up_unlisted', 'Nobody listed', interval '1 day', interval '2 days', 'SCHEDULED')
) as e (id, title, starts, ends, status);
insert into public.event_organisers (event_id, member_id)
select id, 'b0000000-0000-0000-0000-000000000001' from public.events where id in ('up_live', 'up_draft', 'up_over');
insert into public.rsvps (event_id, member_id, status) values
  ('up_live', 'b0000000-0000-0000-0000-000000000001', 'GOING'),
  ('up_live', 'b0000000-0000-0000-0000-000000000003', 'GOING'),
  ('up_live', 'b0000000-0000-0000-0000-000000000004', 'CANCELLED');

create function pg_temp.act_as(p_user text) returns void language sql as $$
  select set_config('request.jwt.claims', json_build_object('sub', p_user, 'role', 'authenticated', 'is_anonymous', false)::text, true);
$$;

set local role authenticated;
select pg_temp.act_as('b0000000-0000-0000-0000-000000000001');
select is(public.event_audience_count('up_live'), 1, 'the count leaves out the sender and people who cancelled');
select results_eq(
  $$select body, notified_count from public.send_event_update('up_live', '  We moved to Hall B  ', 'key-1')$$,
  $$values ('We moved to Hall B'::text, 1)$$,
  'one of the meetup''s organisers sends an update'
);
select results_eq(
  $$select body, notified_count from public.send_event_update('up_live', 'We moved to Hall B', 'key-1')$$,
  $$values ('We moved to Hall B'::text, 1)$$,
  'sending the same request again gives the same reply'
);
select is((select count(*)::integer from public.my_event_updates('up_live')), 1, 'and makes no second update');
select lives_ok($$select public.send_event_update('up_live', 'Tea is ready', 'key-2')$$, 'more than one can be sent');
select throws_ok($$select public.send_event_update('up_live', '   ', 'key-3')$$, 'AN422', null, 'an empty one is refused');
select throws_ok($$select public.send_event_update('up_live', repeat('a', 501), 'key-4')$$, 'AN422', null, 'so is a long one');
select throws_ok($$select public.send_event_update('up_draft', 'Hi', 'key-5')$$, '23505', null, 'a draft has nobody to tell');
select throws_ok($$select public.send_event_update('up_over', 'Hi', 'key-6')$$, '23505', null, 'nor does a meetup that ended');

select pg_temp.act_as('b0000000-0000-0000-0000-000000000002');
select throws_ok($$select public.send_event_update('up_live', 'Hi', 'key-7')$$, '42501', null, 'another organiser cannot send one');
select throws_ok(
  $$select public.send_event_update('up_unlisted', 'Hi', 'key-8')$$, '42501', null,
  'with nobody listed, an organiser adds themselves first'
);

select pg_temp.act_as('b0000000-0000-0000-0000-000000000003');
select throws_ok($$select public.send_event_update('up_live', 'Hi', 'key-9')$$, '42501', null, 'a member cannot send one');
select is((select count(*)::integer from public.my_event_updates('up_live')), 2, 'someone going reads them');
select throws_ok($$select * from public.event_updates$$, '42501', null, 'but not from the table');

select pg_temp.act_as('b0000000-0000-0000-0000-000000000004');
select is((select count(*)::integer from public.my_event_updates('up_live')), 0, 'someone who cancelled does not');
reset role;

select results_eq(
  $$select n.member_id::text, n.title, n.body from public.notifications n where n.type = 'EVENT_UPDATE' and n.target ->> 'id' = 'up_live' order by n.body$$,
  $$values
    ('b0000000-0000-0000-0000-000000000003', 'Live meetup', 'Tea is ready'),
    ('b0000000-0000-0000-0000-000000000003', 'Live meetup', 'We moved to Hall B')$$,
  'only the person going is notified'
);

insert into public.rsvps (event_id, member_id, status) values ('up_live', 'b0000000-0000-0000-0000-000000000005', 'GOING');
set local role authenticated;
select pg_temp.act_as('b0000000-0000-0000-0000-000000000005');
select is((select count(*)::integer from public.my_event_updates('up_live')), 2, 'someone who RSVPs later still reads them');
reset role;

insert into public.notification_settings (member_id, events) values ('b0000000-0000-0000-0000-000000000003', false);
select ok(not public.wants_push('b0000000-0000-0000-0000-000000000003', 'EVENT_UPDATE'), 'turning Events off stops the push');

select * from finish();
rollback;
