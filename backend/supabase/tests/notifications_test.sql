begin;

create extension if not exists pgtap with schema extensions;

select plan(31);

insert into auth.users (id, instance_id, aud, role, email, raw_app_meta_data, raw_user_meta_data, is_anonymous, created_at, updated_at)
select
  id::uuid, '00000000-0000-0000-0000-000000000000', 'authenticated', 'authenticated', handle || '@example.com',
  '{"provider": "github", "providers": ["github"]}', json_build_object('full_name', handle, 'user_name', handle), false, now(), now()
from (values
  ('cccccccc-0000-0000-0000-000000000001', 'asha'),
  ('cccccccc-0000-0000-0000-000000000002', 'bakari'),
  ('cccccccc-0000-0000-0000-000000000003', 'chebet'),
  ('cccccccc-0000-0000-0000-000000000004', 'dalila')
) as people (id, handle);
insert into auth.users (id, instance_id, aud, role, email, raw_app_meta_data, raw_user_meta_data, is_anonymous, created_at, updated_at)
values (
  'cccccccc-0000-0000-0000-000000000009', '00000000-0000-0000-0000-000000000000', 'authenticated', 'authenticated',
  null, '{"provider": "anonymous", "providers": ["anonymous"]}', '{}', true, now(), now()
);

insert into public.venues (id, name, address) values ('ven_notify', 'iHub Nairobi', 'Nairobi');
insert into public.events (id, chapter_id, title, description, starts_at, ends_at, doors_open_at, location_type, venue_id, join_url, capacity, status)
values
  ('evt_remind', 'chp_nairobi', 'January Meetup', 'In person.', '2040-01-24 06:30+00', '2040-01-24 10:00+00', '2040-01-24 06:00+00',
    'IN_PERSON', 'ven_notify', null, null, 'SCHEDULED'),
  ('evt_remind_late', 'chp_online', 'Midnight hour', 'Starts after midnight in Nairobi.', '2040-01-23 21:30+00', '2040-01-23 22:30+00', '2040-01-23 21:20+00',
    'ONLINE', null, 'https://meet.example.com/x', null, 'SCHEDULED'),
  ('evt_remind_off', 'chp_nairobi', 'Called off', 'Cancelled.', '2040-01-24 06:30+00', '2040-01-24 10:00+00', '2040-01-24 06:00+00',
    'IN_PERSON', 'ven_notify', null, null, 'CANCELLED'),
  ('evt_full', 'chp_nairobi', 'Full house', 'One seat.', now() + interval '20 days', now() + interval '21 days', now() + interval '20 days',
    'IN_PERSON', 'ven_notify', null, 1, 'SCHEDULED'),
  ('evt_over', 'chp_nairobi', 'Over', 'One seat.', now() - interval '2 days', now() - interval '1 day', now() - interval '2 days',
    'IN_PERSON', 'ven_notify', null, 1, 'SCHEDULED');
insert into public.rsvps (event_id, member_id, status, updated_at)
values
  ('evt_remind', 'cccccccc-0000-0000-0000-000000000001', 'GOING', now()),
  ('evt_remind', 'cccccccc-0000-0000-0000-000000000002', 'WAITLISTED', now()),
  ('evt_remind', 'cccccccc-0000-0000-0000-000000000003', 'CANCELLED', now()),
  ('evt_remind_late', 'cccccccc-0000-0000-0000-000000000001', 'GOING', now()),
  ('evt_remind_off', 'cccccccc-0000-0000-0000-000000000001', 'GOING', now()),
  ('evt_full', 'cccccccc-0000-0000-0000-000000000001', 'GOING', now()),
  ('evt_full', 'cccccccc-0000-0000-0000-000000000002', 'WAITLISTED', now() - interval '3 hours'),
  ('evt_full', 'cccccccc-0000-0000-0000-000000000003', 'WAITLISTED', now() - interval '2 hours'),
  ('evt_full', 'cccccccc-0000-0000-0000-000000000004', 'WAITLISTED', now() - interval '1 hour'),
  ('evt_over', 'cccccccc-0000-0000-0000-000000000001', 'GOING', now()),
  ('evt_over', 'cccccccc-0000-0000-0000-000000000002', 'WAITLISTED', now());

create function pg_temp.act_as(p_id text, p_anonymous boolean default false) returns void language sql as $$
  select set_config(
    'request.jwt.claims',
    json_build_object('sub', p_id, 'role', 'authenticated', 'is_anonymous', p_anonymous)::text,
    true
  );
$$;

select is(public.create_meetup_reminders('2040-01-20'), 0, 'no reminder 4 days before');
select is(public.create_meetup_reminders('2040-01-22'), 0, 'no reminder 2 days before');
select is(public.create_meetup_reminders('2040-01-21'), 2, 'a reminder for each event 3 Nairobi days away');
select is(public.create_meetup_reminders('2040-01-21'), 0, 'running the reminders again creates nothing');
select results_eq(
  $$select member_id, title, body, target from public.notifications where dedupe_key like 'reminder:evt_remind:%'$$,
  $$values (
    'cccccccc-0000-0000-0000-000000000001'::uuid, 'Meetup in 3 days'::text,
    'January Meetup, Tue 24 Jan at iHub Nairobi, 9:30 AM EAT.'::text, '{"type": "EVENT", "id": "evt_remind"}'::jsonb
  )$$,
  'only a member who is going is reminded, in Nairobi time'
);
select is(
  (select body from public.notifications where dedupe_key like 'reminder:evt_remind_late:%'),
  'Midnight hour, Tue 24 Jan online, 12:30 AM EAT.',
  'an online event says so, and uses the Nairobi date'
);
select is_empty($$select 1 from public.notifications where target ->> 'id' = 'evt_remind_off'$$, 'a cancelled event has no reminder');

update public.events
set starts_at = starts_at + interval '7 days', ends_at = ends_at + interval '7 days', doors_open_at = doors_open_at + interval '7 days'
where id = 'evt_remind';
select is(public.create_meetup_reminders('2040-01-28'), 1, 'a moved event reminds the member again');

select is((select schedule from cron.job where jobname = 'meetup-reminders'), '0 6 * * *', 'the reminders run daily at 9:00 in Nairobi');

set local role authenticated;
select pg_temp.act_as('cccccccc-0000-0000-0000-000000000001');
select lives_ok($$select public.cancel_rsvp('evt_full')$$, 'a member gives up their spot');
select lives_ok($$select public.cancel_rsvp('evt_over')$$, 'a member cancels at a past event');
reset role;

select results_eq(
  $$select member_id, type from public.notifications where target ->> 'id' = 'evt_full'$$,
  $$values ('cccccccc-0000-0000-0000-000000000002'::uuid, 'WAITLIST_PROMOTED'::text)$$,
  'only the first member on the waitlist is told'
);
select is_empty($$select 1 from public.notifications where target ->> 'id' = 'evt_over'$$, 'a past event tells nobody');

set local role authenticated;
select pg_temp.act_as('cccccccc-0000-0000-0000-000000000002');
select lives_ok($$select public.delete_my_account()$$, 'the promoted member deletes their account');
reset role;
select is_empty(
  $$select 1 from public.notifications where member_id = 'cccccccc-0000-0000-0000-000000000002'$$,
  'their notifications go with it'
);
select isnt_empty(
  $$select 1 from public.notifications where member_id = 'cccccccc-0000-0000-0000-000000000003' and type = 'WAITLIST_PROMOTED'$$,
  'the next member on the waitlist is told'
);

alter table public.notifications add constraint always_fails check (false) not valid;
set local role authenticated;
select pg_temp.act_as('cccccccc-0000-0000-0000-000000000003');
select lives_ok($$select public.cancel_rsvp('evt_full')$$, 'a failing notification does not block the cancellation');
reset role;
select is(
  (select status from public.rsvps where event_id = 'evt_full' and member_id = 'cccccccc-0000-0000-0000-000000000004'),
  'GOING',
  'the spot still moves on'
);
alter table public.notifications drop constraint always_fails;

insert into public.rsvps (event_id, member_id, status) values ('evt_full', 'cccccccc-0000-0000-0000-000000000001', 'WAITLISTED')
on conflict (event_id, member_id) do update set status = excluded.status;
update public.events set status = 'CANCELLED' where id in ('evt_full', 'evt_over');
select results_eq(
  $$select member_id from public.notifications where type = 'EVENT_CANCELLED' and target ->> 'id' = 'evt_full' order by member_id$$,
  $$values ('cccccccc-0000-0000-0000-000000000001'::uuid), ('cccccccc-0000-0000-0000-000000000004'::uuid)$$,
  'members who are going or waitlisted are told about a cancelled event, and nobody else'
);
select is_empty(
  $$select 1 from public.notifications where type = 'EVENT_CANCELLED' and target ->> 'id' = 'evt_over'$$,
  'cancelling a past event tells nobody'
);
update public.events set title = 'Full house, renamed' where id = 'evt_full';
select is(
  (select count(*)::integer from public.notifications where type = 'EVENT_CANCELLED'), 2,
  'editing a cancelled event tells nobody again'
);

select ok(not has_table_privilege('anon', 'public.notifications', 'select'), 'a signed-out caller cannot read notifications');
select ok(not has_table_privilege('authenticated', 'public.notifications', 'insert'), 'a member cannot create a notification');
select ok(not has_table_privilege('authenticated', 'public.notifications', 'delete'), 'a member cannot delete a notification');
select ok(
  not has_function_privilege('authenticated', 'public.create_meetup_reminders(date)', 'execute'),
  'a member cannot send reminders'
);
select ok(
  not has_function_privilege('authenticated', 'public.notify_about_event(uuid[], text, text, text, text, text)', 'execute'),
  'a member cannot notify others'
);

set local role authenticated;
select pg_temp.act_as('cccccccc-0000-0000-0000-000000000004');
select results_eq(
  $$select distinct member_id from public.notifications$$,
  $$values ('cccccccc-0000-0000-0000-000000000004'::uuid)$$,
  'a member sees only their own notifications'
);
update public.notifications set read_at = now();
select is_empty($$select 1 from public.notifications where read_at is null$$, 'a member marks their own as read');
select throws_ok($$update public.notifications set title = 'x'$$, '42501', null, 'a member cannot change the text');

select pg_temp.act_as('cccccccc-0000-0000-0000-000000000009', true);
select is_empty($$select 1 from public.notifications$$, 'a guest sees none');
reset role;
select is_empty(
  $$select 1 from public.notifications where member_id = 'cccccccc-0000-0000-0000-000000000001' and read_at is not null$$,
  'another member''s notifications stay unread'
);

select * from finish();
rollback;
