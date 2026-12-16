begin;

create extension if not exists pgtap with schema extensions;

select plan(18);

insert into auth.users (id, instance_id, aud, role, email, raw_app_meta_data, raw_user_meta_data, is_anonymous, created_at, updated_at)
values
  (
    'bbbbbbbb-0000-0000-0000-000000000001', '00000000-0000-0000-0000-000000000000', 'authenticated', 'authenticated',
    'amina@example.com', '{"provider": "github", "providers": ["github"]}', '{"full_name": "Amina", "user_name": "amina"}', false, now(), now()
  ),
  (
    'bbbbbbbb-0000-0000-0000-000000000002', '00000000-0000-0000-0000-000000000000', 'authenticated', 'authenticated',
    'baraka@example.com', '{"provider": "github", "providers": ["github"]}', '{"full_name": "Baraka", "user_name": "baraka"}', false, now(), now()
  ),
  (
    'bbbbbbbb-0000-0000-0000-000000000003', '00000000-0000-0000-0000-000000000000', 'authenticated', 'authenticated',
    null, '{"provider": "anonymous", "providers": ["anonymous"]}', '{}', true, now(), now()
  );

insert into public.venues (id, name, address) values ('ven_delete', 'Test venue', 'Nairobi');
insert into public.events (id, chapter_id, title, description, starts_at, ends_at, doors_open_at, location_type, venue_id, capacity, status)
values
  ('evt_soon', 'chp_nairobi', 'Upcoming', 'One seat.', now() + interval '1 day', now() + interval '2 days',
    now() + interval '1 day', 'IN_PERSON', 'ven_delete', 1, 'SCHEDULED'),
  ('evt_done', 'chp_nairobi', 'Past', 'One seat.', now() - interval '2 days', now() - interval '1 day',
    now() - interval '2 days', 'IN_PERSON', 'ven_delete', 1, 'SCHEDULED');
insert into public.rsvps (event_id, member_id, status)
values
  ('evt_soon', 'bbbbbbbb-0000-0000-0000-000000000001', 'GOING'),
  ('evt_soon', 'bbbbbbbb-0000-0000-0000-000000000002', 'WAITLISTED'),
  ('evt_done', 'bbbbbbbb-0000-0000-0000-000000000001', 'GOING'),
  ('evt_done', 'bbbbbbbb-0000-0000-0000-000000000002', 'WAITLISTED');
insert into public.speakers (id, name, member_id) values ('spk_delete', 'Amina', 'bbbbbbbb-0000-0000-0000-000000000001');
insert into public.member_followed_chapters (member_id, chapter_id) values ('bbbbbbbb-0000-0000-0000-000000000001', 'chp_online');
insert into public.member_badges (member_id, badge_id) values ('bbbbbbbb-0000-0000-0000-000000000001', 'first_meetup');
insert into public.idempotency_keys (member_id, key, status, response) values ('bbbbbbbb-0000-0000-0000-000000000001', 'k', 200, '{}');
insert into public.topics (id, name, is_custom) values ('top_hers', 'Only hers', true), ('top_shared', 'Shared by both', true);
insert into public.member_topics (member_id, topic_id)
values
  ('bbbbbbbb-0000-0000-0000-000000000001', 'top_hers'),
  ('bbbbbbbb-0000-0000-0000-000000000001', 'top_shared'),
  ('bbbbbbbb-0000-0000-0000-000000000002', 'top_shared');

select ok(not has_function_privilege('anon', 'public.delete_my_account()', 'execute'), 'a signed-out caller cannot run the deletion');

create function pg_temp.act_as(p_id text, p_anonymous boolean default false) returns void language sql as $$
  select set_config(
    'request.jwt.claims',
    json_build_object('sub', p_id, 'role', 'authenticated', 'is_anonymous', p_anonymous)::text,
    true
  );
$$;

set local role authenticated;

select pg_temp.act_as('bbbbbbbb-0000-0000-0000-000000000003', true);
select throws_ok($$select public.delete_my_account()$$, '42501', null, 'a guest is refused');

select pg_temp.act_as('bbbbbbbb-0000-0000-0000-000000000001');
select lives_ok($$select public.delete_my_account()$$, 'a member deletes their account');

reset role;

select is_empty($$select 1 from auth.users where id = 'bbbbbbbb-0000-0000-0000-000000000001'$$, 'the sign-in account is gone');
select is_empty($$select 1 from public.members where id = 'bbbbbbbb-0000-0000-0000-000000000001'$$, 'the profile is gone');
select is_empty($$select 1 from public.rsvps where member_id = 'bbbbbbbb-0000-0000-0000-000000000001'$$, 'the RSVPs are gone');
select is_empty($$select 1 from public.member_topics where member_id = 'bbbbbbbb-0000-0000-0000-000000000001'$$, 'the topic picks are gone');
select is_empty(
  $$select 1 from public.member_followed_chapters where member_id = 'bbbbbbbb-0000-0000-0000-000000000001'$$,
  'the followed chapters are gone'
);
select is_empty($$select 1 from public.member_badges where member_id = 'bbbbbbbb-0000-0000-0000-000000000001'$$, 'the badges are gone');
select is_empty(
  $$select 1 from public.idempotency_keys where member_id = 'bbbbbbbb-0000-0000-0000-000000000001'$$,
  'the stored request keys are gone'
);

select is(
  (select status from public.rsvps where event_id = 'evt_soon' and member_id = 'bbbbbbbb-0000-0000-0000-000000000002'),
  'GOING',
  'the spot at an upcoming event goes to the waitlist'
);
select is(
  (select status from public.rsvps where event_id = 'evt_done' and member_id = 'bbbbbbbb-0000-0000-0000-000000000002'),
  'WAITLISTED',
  'a past event does not change'
);

select results_eq(
  $$select name, member_id from public.speakers where id = 'spk_delete'$$,
  $$values ('Amina'::text, null::uuid)$$,
  'the speaker entry stays without the link'
);

select is_empty($$select 1 from public.topics where id = 'top_hers'$$, 'a created topic nobody else uses is deleted');
select isnt_empty($$select 1 from public.topics where id = 'top_shared'$$, 'a created topic someone else uses stays');

select isnt_empty($$select 1 from public.members where id = 'bbbbbbbb-0000-0000-0000-000000000002'$$, 'another member is untouched');
select isnt_empty(
  $$select 1 from public.member_topics where member_id = 'bbbbbbbb-0000-0000-0000-000000000002' and topic_id = 'top_shared'$$,
  'another member keeps their topics'
);
select isnt_empty($$select 1 from auth.users where id = 'bbbbbbbb-0000-0000-0000-000000000003'$$, 'the refused guest still exists');

select * from finish();
rollback;
