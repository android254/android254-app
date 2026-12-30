begin;

create extension if not exists pgtap with schema extensions;

select plan(49);

insert into auth.users (id, instance_id, aud, role, email, raw_app_meta_data, raw_user_meta_data, is_anonymous, created_at, updated_at)
select
  id::uuid, '00000000-0000-0000-0000-000000000000', 'authenticated', 'authenticated', handle || '@example.com',
  '{"provider": "github", "providers": ["github"]}', json_build_object('full_name', name, 'user_name', handle), false, now(), now()
from (values
  ('dddddddd-0000-0000-0000-000000000001', 'tk-asha', 'Asha'),
  ('dddddddd-0000-0000-0000-000000000002', 'tk-baraka', 'Baraka'),
  ('dddddddd-0000-0000-0000-000000000003', 'tk-chebet', 'Chebet'),
  ('dddddddd-0000-0000-0000-000000000004', 'tk-daudi', 'Daudi'),
  ('dddddddd-0000-0000-0000-000000000005', 'tk-esther', 'Esther')
) as people (id, handle, name);

delete from public.organisers;
insert into public.organisers (member_id) values
  ('dddddddd-0000-0000-0000-000000000001'),
  ('dddddddd-0000-0000-0000-000000000005');

insert into public.venues (id, name, address) values ('ven_tk', 'Ticket hall', 'Nairobi');
insert into public.events (id, chapter_id, title, description, starts_at, ends_at, doors_open_at, location_type, venue_id, join_url, capacity, status)
values
  ('evt_tk', 'chp_nairobi', 'Ticketed', 'Two seats.', now() + interval '1 day', now() + interval '1 day 3 hours',
    now() + interval '1 day', 'IN_PERSON', 'ven_tk', null, 2, 'SCHEDULED'),
  ('evt_tk_other', 'chp_nairobi', 'Another', 'No limit.', now() + interval '2 days', now() + interval '2 days 3 hours',
    now() + interval '2 days', 'IN_PERSON', 'ven_tk', null, null, 'SCHEDULED'),
  ('evt_tk_online', 'chp_online', 'Online', 'A call.', now() + interval '2 days', now() + interval '2 days 3 hours',
    now() + interval '2 days', 'ONLINE', null, 'https://example.com/call', null, 'SCHEDULED'),
  ('evt_tk_draft', 'chp_nairobi', 'Draft', 'Not yet.', now() + interval '2 days', now() + interval '2 days 3 hours',
    now() + interval '2 days', 'IN_PERSON', 'ven_tk', null, null, 'DRAFT');
insert into public.speakers (id, name, member_id) values ('spk_tk', 'Baraka', 'dddddddd-0000-0000-0000-000000000002');
insert into public.sessions (id, event_id, title, description, format, starts_at, ends_at, room)
values
  ('ses_tk', 'evt_tk', 'Opening', 'Hello.', 'TALK', now() + interval '1 day', now() + interval '1 day 30 minutes', 'Hall A'),
  ('ses_tk_tea', 'evt_tk', 'Tea', 'Tea.', 'BREAK', now() + interval '1 day 30 minutes', now() + interval '1 day 1 hour', 'Lobby');
insert into public.session_speakers (session_id, speaker_id) values ('ses_tk', 'spk_tk');

create function pg_temp.act_as(p_person text, p_anonymous boolean default false) returns void language sql as $$
  select set_config(
    'request.jwt.claims',
    json_build_object('sub', 'dddddddd-0000-0000-0000-00000000000' || p_person, 'role', 'authenticated', 'is_anonymous', p_anonymous)::text,
    true
  );
$$;

create temporary table held (name text primary key, qr text, code text);
grant all on held to authenticated;

select ok(not has_table_privilege('authenticated', 'public.event_tickets', 'select'), 'members cannot read tickets directly');
select ok(not has_table_privilege('authenticated', 'public.event_tickets', 'update'), 'members cannot check themselves in');
select ok(not has_table_privilege('anon', 'public.event_tickets', 'select'), 'a signed-out caller cannot read tickets');
select ok(not has_function_privilege('anon', 'public.my_ticket(text)', 'execute'), 'a signed-out caller has no ticket');
select ok(not has_function_privilege('anon', 'public.check_in(text, text, text, text)', 'execute'), 'a signed-out caller cannot check in');
select ok(
  not has_function_privilege('authenticated', 'public.checked_in_json(public.event_tickets, timestamptz)', 'execute'),
  'the reply helper is internal'
);
select ok(not has_function_privilege('authenticated', 'public.is_on_list(text, uuid)', 'execute'), 'the list check is internal');

set local role authenticated;

select pg_temp.act_as('2');
select throws_ok($$select public.my_ticket('evt_tk')$$, 'P0002', null, 'no ticket before an RSVP');
select public.rsvp_to_event('evt_tk');
insert into held select 'baraka', qr_payload, short_code from public.my_ticket('evt_tk');
select results_eq(
  $$select event_id, attendee_name, entry_type, hall from public.my_ticket('evt_tk')$$,
  $$values ('evt_tk'::text, 'Baraka'::text, 'SPEAKER'::text, 'Hall A'::text)$$,
  'a speaker who is going gets a speaker ticket with the hall'
);
select matches((select code from held where name = 'baraka'), '^[A-HJ-NP-Z2-9]{6}$', 'the code is six easy characters');
select is((select short_code from public.my_ticket('evt_tk')), (select code from held where name = 'baraka'), 'the ticket stays the same');
select public.rsvp_to_event('evt_tk_online');
select throws_ok($$select public.my_ticket('evt_tk_online')$$, 'P0002', null, 'an online event has no ticket');

select pg_temp.act_as('3');
select public.rsvp_to_event('evt_tk');
insert into held select 'chebet', qr_payload, short_code from public.my_ticket('evt_tk');
select is((select entry_type from public.my_ticket('evt_tk')), 'GENERAL', 'everyone else gets general admission');
select isnt(
  (select code from held where name = 'chebet'), (select code from held where name = 'baraka'), 'two people have different codes'
);

select pg_temp.act_as('4');
select public.rsvp_to_event('evt_tk');
select throws_ok($$select public.my_ticket('evt_tk')$$, 'P0002', null, 'a waitlisted member has no ticket');
select throws_ok($$select public.check_in('evt_tk', 'SHORT_CODE', 'ABC234')$$, '42501', null, 'a member cannot check people in');
select throws_ok($$select public.check_in_summary('evt_tk')$$, '42501', null, 'a member cannot see the count');
select throws_ok($$select public.recent_check_ins('evt_tk', 10, 0)$$, '42501', null, 'a member cannot see who arrived');
select throws_ok($$select public.undo_last_check_in('evt_tk')$$, '42501', null, 'a member cannot undo a check-in');

select pg_temp.act_as('3');
select public.cancel_rsvp('evt_tk');
select throws_ok($$select public.my_ticket('evt_tk')$$, 'P0002', null, 'cancelling the RSVP takes the ticket away');
select pg_temp.act_as('4');
insert into held select 'daudi', qr_payload, short_code from public.my_ticket('evt_tk');
select ok((select code is not null from held where name = 'daudi'), 'moving up from the waitlist gives a ticket');
select throws_ok($$select public.my_ticket('evt_nope')$$, 'P0002', null, 'an unknown event has no ticket');

select pg_temp.act_as('1');
select is((select entry_type from public.my_ticket('evt_tk')), 'ORGANISER', 'an organiser gets a ticket without an RSVP');
select throws_ok($$select public.my_ticket('evt_tk_draft')$$, 'P0002', null, 'a draft has no tickets');
select throws_ok($$select public.check_in('evt_nope', 'SHORT_CODE', 'ABC234')$$, 'P0002', null, 'an unknown event has no door');
select throws_ok($$select public.check_in('evt_tk_draft', 'SHORT_CODE', 'ABC234')$$, 'P0002', null, 'a draft has no door');
select throws_ok($$select public.check_in('evt_tk_online', 'SHORT_CODE', 'ABC234')$$, '23505', null, 'an online event has no door');
select throws_ok($$select public.check_in('evt_tk', 'QR_PAYLOAD', 'https://example.com')$$, '22023', null, 'another QR code is not a ticket');
select throws_ok($$select public.check_in('evt_tk', 'SHORT_CODE', 'abc')$$, '22023', null, 'a malformed code is rejected');
select throws_ok($$select public.undo_last_check_in('evt_tk')$$, '23505', null, 'there is nothing to undo yet');
select is(
  public.check_in('evt_tk', 'SHORT_CODE', '000000'),
  '{"type": "NOT_ON_LIST", "scannedCode": "000000"}'::jsonb,
  'an unknown code is not on the list'
);
select is(
  public.check_in('evt_tk', 'QR_PAYLOAD', (select qr from held where name = 'chebet')) ->> 'type',
  'NOT_ON_LIST',
  'a ticket stops working when its RSVP is cancelled'
);
select is(
  public.check_in('evt_tk_other', 'QR_PAYLOAD', (select qr from held where name = 'baraka')) ->> 'type',
  'NOT_ON_LIST',
  'a ticket for another event is not on the list'
);

insert into held select 'reply', public.check_in('evt_tk', 'QR_PAYLOAD', (select qr from held where name = 'baraka'), 'key-1')::text, null;
select ok(
  (select qr::jsonb @> '{"type": "CHECKED_IN", "attendeeName": "Baraka", "entryType": "SPEAKER"}' from held where name = 'reply'),
  'scanning a ticket checks its holder in'
);
select matches((select qr::jsonb ->> 'at' from held where name = 'reply'), '^\d{4}-\d\d-\d\dT\d\d:\d\d:\d\dZ$', 'the time is in UTC');
select is(
  public.check_in('evt_tk', 'SHORT_CODE', (select code from held where name = 'baraka'), 'key-1'),
  (select qr::jsonb from held where name = 'reply'),
  'a retry with the same key gets the first reply, even when the code is typed'
);
select is(
  public.check_in('evt_tk', 'QR_PAYLOAD', (select qr from held where name = 'baraka'), 'key-2') ->> 'type',
  'ALREADY_CHECKED_IN',
  'a second scan says they are already in'
);
select is(
  public.check_in('evt_tk', 'SHORT_CODE', (select code from held where name = 'daudi'), 'key-3') ->> 'type',
  'CHECKED_IN',
  'a typed code works too'
);
select results_eq(
  $$select checked_in, capacity from public.check_in_summary('evt_tk')$$, $$values (2, 2)$$, 'each person is counted once'
);
select results_eq(
  $$select r ->> 'attendeeName' from public.recent_check_ins('evt_tk', 10, 0) as r$$,
  $$values ('Daudi'), ('Baraka')$$,
  'recent check-ins are newest first'
);

select pg_temp.act_as('2');
select is(
  (select checked_in_at from public.my_ticket('evt_tk')),
  (select qr::jsonb ->> 'at' from held where name = 'reply'),
  'the ticket says when its holder was checked in'
);
select pg_temp.act_as('1');
select is((select checked_in_at from public.my_ticket('evt_tk')), null, 'a ticket nobody scanned has no check-in time');

select pg_temp.act_as('5');
select is(public.undo_last_check_in('evt_tk', 'undo-1') ->> 'attendeeName', 'Daudi', 'undo takes back the last check-in');
select pg_temp.act_as('4');
select is((select checked_in_at from public.my_ticket('evt_tk')), null, 'an undo clears the time on the ticket');
select pg_temp.act_as('5');
select is(public.undo_last_check_in('evt_tk', 'undo-1') ->> 'attendeeName', 'Daudi', 'retrying the undo does not undo another');
select is((select checked_in from public.check_in_summary('evt_tk')), 1, 'only one check-in was undone');
select is(
  public.check_in('evt_tk', 'SHORT_CODE', (select code from held where name = 'daudi')) ->> 'type',
  'CHECKED_IN',
  'someone can be checked in again after an undo'
);

select pg_temp.act_as('2', true);
select throws_ok($$select public.my_ticket('evt_tk')$$, '42501', null, 'a guest has no ticket');

reset role;
delete from auth.users where id = 'dddddddd-0000-0000-0000-000000000002';
select is_empty(
  $$select 1 from public.event_tickets where member_id = 'dddddddd-0000-0000-0000-000000000002'$$,
  'deleting an account deletes its tickets'
);

select * from finish();
rollback;
