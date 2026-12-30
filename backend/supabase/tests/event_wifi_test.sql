begin;

create extension if not exists pgtap with schema extensions;

select plan(13);

insert into auth.users (id, instance_id, aud, role, email, raw_app_meta_data, raw_user_meta_data, is_anonymous, created_at, updated_at)
values (
  'eeeeeeee-0000-0000-0000-000000000011', '00000000-0000-0000-0000-000000000000', 'authenticated', 'authenticated',
  'ew-asha@example.com', '{"provider": "github", "providers": ["github"]}', '{"full_name": "ew-asha", "user_name": "ew-asha"}',
  false, now(), now()
);
insert into public.organisers (member_id) values ('eeeeeeee-0000-0000-0000-000000000011');
insert into public.venues (id, name, address, wifi_network, wifi_password) values
  ('ew_hall', 'Ew Hall', 'Kilimani', 'Hall', 'hall-pass'),
  ('ew_other', 'Ew Other', 'Karen', null, null);

create function pg_temp.meetup(p_changes jsonb default '{}') returns jsonb language sql as $$
  select jsonb_build_object(
    'title', 'Compose night', 'description', 'An evening of Compose.', 'chapterId', 'chp_nairobi',
    'startsAt', now() + interval '10 days', 'endsAt', now() + interval '10 days 3 hours',
    'locationType', 'IN_PERSON', 'venueId', 'ew_hall'
  ) || p_changes;
$$;

create temporary table made (name text primary key, id text);
grant all on made to authenticated;

create function public.ew_wifi(p_event_id text) returns text language sql security definer set search_path = '' as $$
  select e.wifi_network || '/' || e.wifi_password from public.events e where e.id = p_event_id;
$$;

create function pg_temp.wifi(p_name text) returns text language sql as $$
  select public.ew_wifi((select id from made where name = p_name));
$$;

select set_config(
  'request.jwt.claims',
  '{"sub": "eeeeeeee-0000-0000-0000-000000000011", "role": "authenticated", "is_anonymous": false}', true
);

select ok(
  not has_function_privilege('authenticated', 'public.save_event_details(text, jsonb)', 'execute'), 'the inner save is internal'
);
select ok(not has_function_privilege('anon', 'public.save_event(text, jsonb)', 'execute'), 'a signed-out caller cannot save');

set local role authenticated;

insert into made select 'one', public.save_event(null, pg_temp.meetup('{"wifi": {"network": "Hall", "password": "hall-pass"}}'));
insert into made select 'two', public.save_event(null, pg_temp.meetup());
select is(pg_temp.wifi('one'), null, 'the venue''s own details are not copied');

select public.save_event((select id from made where name = 'one'), pg_temp.meetup('{"wifi": {"network": " Guest ", "password": "today"}}'));
select is(pg_temp.wifi('one'), 'Guest/today', 'a meetup gets its own Wi-Fi');
select is(pg_temp.wifi('two'), null, 'another meetup at the venue is left alone');
select results_eq(
  $$select wifi_network, wifi_password from public.organiser_venues() where id = 'ew_hall'$$, $$values ('Hall', 'hall-pass')$$,
  'and so is the venue'
);

select public.save_event((select id from made where name = 'one'), pg_temp.meetup('{"title": "Compose evening"}'));
select is(pg_temp.wifi('one'), 'Guest/today', 'a save without Wi-Fi keeps it');

select throws_ok(
  $$select public.save_event((select id from made where name = 'one'), pg_temp.meetup('{"wifi": {"network": "Guest", "password": ""}}'))$$,
  'AN422', null, 'a name needs a password'
);
select throws_ok(
  $$select public.save_event((select id from made where name = 'one'), pg_temp.meetup('{"wifi": {"network": "", "password": "x"}}'))$$,
  'AN422', null, 'a password needs a name'
);
select is(pg_temp.wifi('one'), 'Guest/today', 'a refused save changes nothing');

select public.save_event((select id from made where name = 'one'), pg_temp.meetup('{"venueId": "ew_other"}'));
select is(pg_temp.wifi('one'), null, 'moving to another venue drops the old Wi-Fi');

select public.save_event((select id from made where name = 'two'), pg_temp.meetup('{"wifi": {"network": "Guest", "password": "today"}}'));
select public.save_event((select id from made where name = 'two'), pg_temp.meetup('{"wifi": {"network": "", "password": ""}}'));
select is(pg_temp.wifi('two'), null, 'empty details go back to the venue''s');

select public.save_event(
  (select id from made where name = 'two'),
  pg_temp.meetup('{"locationType": "ONLINE", "joinUrl": "https://meet.example.com", "wifi": {"network": "Guest", "password": "today"}}')
);
select is(pg_temp.wifi('two'), null, 'an online meetup has no Wi-Fi');

select * from finish();
rollback;
