begin;

create extension if not exists pgtap with schema extensions;

select plan(20);

insert into auth.users (id, instance_id, aud, role, email, raw_app_meta_data, raw_user_meta_data, is_anonymous, created_at, updated_at)
values
  (
    'aaaaaaaa-0000-0000-0000-000000000001', '00000000-0000-0000-0000-000000000000', 'authenticated', 'authenticated',
    'amina@example.com', '{"provider": "github", "providers": ["github"]}', '{"full_name": "Amina", "user_name": "amina"}', false, now(), now()
  ),
  (
    'aaaaaaaa-0000-0000-0000-000000000002', '00000000-0000-0000-0000-000000000000', 'authenticated', 'authenticated',
    'baraka@example.com', '{"provider": "github", "providers": ["github"]}', '{"full_name": "Baraka", "user_name": "baraka"}', false, now(), now()
  ),
  (
    'aaaaaaaa-0000-0000-0000-000000000003', '00000000-0000-0000-0000-000000000000', 'authenticated', 'authenticated',
    'chebet@example.com', '{"provider": "github", "providers": ["github"]}', '{"full_name": "Chebet", "user_name": "chebet"}', false, now(), now()
  ),
  (
    'aaaaaaaa-0000-0000-0000-000000000004', '00000000-0000-0000-0000-000000000000', 'authenticated', 'authenticated',
    null, '{"provider": "anonymous", "providers": ["anonymous"]}', '{}', true, now(), now()
  );

insert into public.venues (id, name, address) values ('ven_test', 'Test venue', 'Nairobi');
insert into public.events (id, chapter_id, title, description, starts_at, ends_at, doors_open_at, location_type, venue_id, capacity, status)
values
  ('evt_small', 'chp_nairobi', 'Small meetup', 'Two seats.', now() + interval '1 day', now() + interval '1 day 3 hours',
    now() + interval '1 day', 'IN_PERSON', 'ven_test', 2, 'SCHEDULED'),
  ('evt_off', 'chp_nairobi', 'Called off', 'Cancelled.', now() + interval '2 days', now() + interval '2 days 3 hours',
    now() + interval '2 days', 'IN_PERSON', 'ven_test', null, 'CANCELLED');
insert into public.sessions (id, event_id, title, description, format, starts_at, ends_at)
values
  ('ses_small', 'evt_small', 'Opening', 'Hello.', 'TALK', now() + interval '1 day', now() + interval '1 day 30 minutes'),
  ('ses_small_tea', 'evt_small', 'Tea break', 'Tea.', 'BREAK', now() + interval '1 day 30 minutes', now() + interval '1 day 1 hour');

select throws_ok(
  $$insert into public.events (id, chapter_id, title, description, starts_at, ends_at, doors_open_at, location_type, join_url)
    values ('evt_bad', 'chp_online', 'Bad', 'No venue.', now(), now() + interval '1 hour', now(), 'IN_PERSON', null)$$,
  '23514',
  null,
  'an in-person event needs a venue'
);

create function pg_temp.act_as(p_id text, p_anonymous boolean default false) returns void language sql as $$
  select set_config(
    'request.jwt.claims',
    json_build_object('sub', p_id, 'role', 'authenticated', 'is_anonymous', p_anonymous)::text,
    true
  );
$$;

set local role authenticated;

select pg_temp.act_as('aaaaaaaa-0000-0000-0000-000000000001');
select is((select status from public.my_rsvp('evt_small')), 'NOT_RESPONDED', 'no RSVP yet is NOT_RESPONDED');
select lives_ok($$select public.rsvp_to_event('evt_small')$$, 'the first member RSVPs');
select is((select status from public.my_rsvp('evt_small')), 'GOING', 'the first member is going');
select throws_ok($$select public.rsvp_to_event('evt_small')$$, '23505', null, 'RSVPing twice is a conflict');
select throws_ok($$select public.rsvp_to_event('evt_off')$$, '22023', null, 'a cancelled event takes no RSVPs');
select throws_ok($$select public.rsvp_to_event('evt_nope')$$, 'P0002', null, 'an unknown event is not found');

select pg_temp.act_as('aaaaaaaa-0000-0000-0000-000000000002');
select public.rsvp_to_event('evt_small');
select is((select status from public.my_rsvp('evt_small')), 'GOING', 'the second member takes the last seat');

select pg_temp.act_as('aaaaaaaa-0000-0000-0000-000000000003');
select public.rsvp_to_event('evt_small');
select results_eq(
  $$select status, waitlist_position from public.my_rsvp('evt_small')$$,
  $$values ('WAITLISTED'::text, 1)$$,
  'a full event waitlists the third member at position 1'
);
select is((select count(*)::integer from public.rsvps), 1, 'a member sees only their own RSVP');

select results_eq(
  $$select going_count, session_count from public.event_counts(array['evt_small'])$$,
  $$values (2, 1)$$,
  'event counts show going members and sessions, without breaks'
);

select throws_ok(
  $$insert into public.rsvps (event_id, member_id, status) values ('evt_small', 'aaaaaaaa-0000-0000-0000-000000000003', 'GOING')$$,
  '42501',
  null,
  'a member cannot write RSVPs directly'
);

select pg_temp.act_as('aaaaaaaa-0000-0000-0000-000000000001');
select lives_ok($$select public.cancel_rsvp('evt_small')$$, 'a going member cancels');
select is((select status from public.my_rsvp('evt_small')), 'CANCELLED', 'the cancelled RSVP reads as CANCELLED');

select pg_temp.act_as('aaaaaaaa-0000-0000-0000-000000000003');
select is((select status from public.my_rsvp('evt_small')), 'GOING', 'cancelling promotes the first waitlisted member');

select pg_temp.act_as('aaaaaaaa-0000-0000-0000-000000000001');
select public.rsvp_to_event('evt_small');
select results_eq(
  $$select status, waitlist_position from public.my_rsvp('evt_small')$$,
  $$values ('WAITLISTED'::text, 1)$$,
  'RSVPing again after cancelling joins the waitlist when full'
);

select pg_temp.act_as('aaaaaaaa-0000-0000-0000-000000000004', true);
select throws_ok($$select public.rsvp_to_event('evt_small')$$, '42501', null, 'a guest cannot RSVP');
select throws_ok($$select public.my_rsvp('evt_small')$$, '42501', null, 'a guest has no RSVP to read');

reset role;
set local role anon;
select set_config('request.jwt.claims', '{"role": "anon"}', true);

select is((select count(*)::integer from public.events where id = 'evt_small'), 1, 'anyone can read events');
select throws_ok($$select count(*) from public.rsvps$$, '42501', null, 'anyone signed out cannot read RSVPs');

reset role;

select * from finish();

rollback;
