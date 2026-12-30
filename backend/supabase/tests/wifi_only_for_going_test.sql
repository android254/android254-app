begin;

create extension if not exists pgtap with schema extensions;

select plan(17);

insert into auth.users (id, instance_id, aud, role, email, raw_app_meta_data, raw_user_meta_data, is_anonymous, created_at, updated_at)
select
  ('eeeeeeee-0000-0000-0001-00000000001' || n)::uuid, '00000000-0000-0000-0000-000000000000', 'authenticated', 'authenticated',
  'wg-' || n || '@example.com', '{"provider": "github", "providers": ["github"]}',
  jsonb_build_object('full_name', 'wg-' || n, 'user_name', 'wg-' || n), false, now(), now()
from generate_series(1, 5) as n;

-- 1 organises the meetup, 2 organises others, 3 is going, 4 is on the waitlist, 5 hasn't answered.
insert into public.organisers (member_id) values
  ('eeeeeeee-0000-0000-0001-000000000011'), ('eeeeeeee-0000-0000-0001-000000000012');

insert into public.venues (id, name, address, wifi_network, wifi_password) values
  ('wg_hall', 'Wg Hall', 'Kilimani', 'Hall', 'hall-pass'),
  ('wg_bare', 'Wg Bare', 'Karen', null, null);

insert into public.events (id, chapter_id, title, description, starts_at, ends_at, doors_open_at, location_type, venue_id, status, wifi_network, wifi_password)
select id, 'chp_nairobi', id, id, now() + interval '1 day', now() + interval '1 day 3 hours', now() + interval '1 day', 'IN_PERSON', venue, status, network, password
from (values
  ('wg_own', 'wg_hall', 'SCHEDULED', 'Guest', 'today'),
  ('wg_venue', 'wg_hall', 'SCHEDULED', null, null),
  ('wg_none', 'wg_bare', 'SCHEDULED', null, null),
  ('wg_draft', 'wg_hall', 'DRAFT', null, null)
) as t (id, venue, status, network, password);

insert into public.event_organisers (event_id, member_id)
select id, 'eeeeeeee-0000-0000-0001-000000000011' from (values ('wg_own'), ('wg_venue'), ('wg_none'), ('wg_draft')) as t (id);

insert into public.rsvps (event_id, member_id, status)
select id, 'eeeeeeee-0000-0000-0001-000000000013', 'GOING' from (values ('wg_own'), ('wg_venue'), ('wg_none')) as t (id);
insert into public.rsvps (event_id, member_id, status) values
  ('wg_own', 'eeeeeeee-0000-0000-0001-000000000014', 'WAITLISTED');

create function pg_temp.sign_in(p_n integer) returns void language sql as $$
  select set_config(
    'request.jwt.claims',
    jsonb_build_object('sub', 'eeeeeeee-0000-0000-0001-00000000001' || p_n, 'role', 'authenticated', 'is_anonymous', false)::text, true
  );
$$;

create function pg_temp.seen() returns text language sql as $$
  select coalesce(string_agg(event_id || ':' || network || '/' || password, ' ' order by event_id), 'nothing')
  from public.my_event_wifi(array['wg_own', 'wg_venue', 'wg_none', 'wg_draft']);
$$;

select ok(not has_column_privilege('anon', 'public.events', 'wifi_password', 'select'), 'visitors cannot read a meetup''s password');
select ok(not has_column_privilege('authenticated', 'public.events', 'wifi_password', 'select'), 'nor can members');
select ok(not has_column_privilege('anon', 'public.venues', 'wifi_password', 'select'), 'visitors cannot read a venue''s password');
select ok(not has_column_privilege('authenticated', 'public.venues', 'wifi_password', 'select'), 'nor can members');
select ok(not has_function_privilege('anon', 'public.my_event_wifi(text[])', 'execute'), 'a signed-out caller cannot ask');
select ok(not has_function_privilege('anon', 'public.organiser_venues()', 'execute'), 'nor for the venues');

select is(
  (
    select count(*)::integer from information_schema.columns c
    where c.table_schema = 'public' and c.table_name in ('events', 'venues') and c.column_name not like 'wifi%' and c.column_name not like 'live%'
      and not has_column_privilege('anon', 'public.' || c.table_name, c.column_name, 'select')
  ), 0, 'every other column stays public'
);

set local role anon;
select isnt_empty($$select id, title, venue_id from public.events where id = 'wg_own'$$, 'visitors still read the meetup');
select isnt_empty($$select id, name, address from public.venues where id = 'wg_hall'$$, 'and its venue');

set local role authenticated;

select pg_temp.sign_in(3);
select is(pg_temp.seen(), 'wg_own:Guest/today wg_venue:Hall/hall-pass', 'someone going sees it, and not for a draft');
select is_empty($$select 1 from public.organiser_venues()$$, 'members cannot list the venues'' Wi-Fi');

select pg_temp.sign_in(4);
select is(pg_temp.seen(), 'nothing', 'the waitlist does not see it');

select pg_temp.sign_in(5);
select is(pg_temp.seen(), 'nothing', 'nor does anyone else');

select pg_temp.sign_in(2);
select is(pg_temp.seen(), 'wg_own:Guest/today wg_venue:Hall/hall-pass', 'another organiser sees it, but not for a draft');

select pg_temp.sign_in(1);
select is(
  pg_temp.seen(), 'wg_draft:Hall/hall-pass wg_own:Guest/today wg_venue:Hall/hall-pass', 'its organiser sees it for a draft too'
);
select is(
  (select wifi_network || '/' || wifi_password from public.organiser_venues() where id = 'wg_hall'), 'Hall/hall-pass',
  'organisers see the venues'' Wi-Fi'
);

reset role;
update public.rsvps set status = 'CANCELLED' where event_id = 'wg_own' and member_id = 'eeeeeeee-0000-0000-0001-000000000013';
set local role authenticated;
select pg_temp.sign_in(3);
select is(pg_temp.seen(), 'wg_venue:Hall/hall-pass', 'cancelling takes it away');

select * from finish();
rollback;
