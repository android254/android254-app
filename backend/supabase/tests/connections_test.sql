begin;

create extension if not exists pgtap with schema extensions;

select plan(26);

insert into auth.users (id, instance_id, aud, role, email, raw_app_meta_data, raw_user_meta_data, is_anonymous, created_at, updated_at)
values
  ('bbbbbbbb-0000-0000-0000-000000000001', '00000000-0000-0000-0000-000000000000', 'authenticated', 'authenticated',
   'amina@example.com', '{"provider": "github", "providers": ["github"]}', '{"full_name": "Amina", "user_name": "amina"}', false, now(), now()),
  ('bbbbbbbb-0000-0000-0000-000000000002', '00000000-0000-0000-0000-000000000000', 'authenticated', 'authenticated',
   'baraka@example.com', '{"provider": "github", "providers": ["github"]}', '{"full_name": "Baraka", "user_name": "baraka"}', false, now(), now()),
  ('bbbbbbbb-0000-0000-0000-000000000003', '00000000-0000-0000-0000-000000000000', 'authenticated', 'authenticated',
   'chebet@example.com', '{"provider": "github", "providers": ["github"]}', '{"full_name": "Chebet", "user_name": "chebet"}', false, now(), now()),
  ('bbbbbbbb-0000-0000-0000-000000000004', '00000000-0000-0000-0000-000000000000', 'authenticated', 'authenticated',
   'guest@example.com', '{}', '{}', true, now(), now());

insert into public.member_topics (member_id, topic_id)
values
  ('bbbbbbbb-0000-0000-0000-000000000001', 'top_compose'),
  ('bbbbbbbb-0000-0000-0000-000000000001', 'top_kotlin'),
  ('bbbbbbbb-0000-0000-0000-000000000002', 'top_compose'),
  ('bbbbbbbb-0000-0000-0000-000000000002', 'top_kotlin'),
  ('bbbbbbbb-0000-0000-0000-000000000003', 'top_compose');

select ok(not has_function_privilege('anon', 'public.connect_by_code(text)', 'execute'), 'a signed-out caller cannot connect');
select ok(not has_function_privilege('anon', 'public.my_connection_code()', 'execute'), 'a signed-out caller cannot read a code');
select ok(has_function_privilege('authenticated', 'public.my_network()', 'execute'), 'a signed-in caller can read the network');
select ok(not has_table_privilege('authenticated', 'public.connections', 'insert'), 'no direct insert into connections');
select ok(not has_table_privilege('authenticated', 'public.connections', 'delete'), 'no direct delete from connections');
select ok(not has_table_privilege('authenticated', 'public.connection_codes', 'update'), 'no direct update of codes');
select ok(not has_table_privilege('anon', 'public.connections', 'select'), 'a signed-out caller cannot read connections');

create function pg_temp.act_as(p_id text, p_anonymous boolean default false) returns void language sql as $$
  select set_config(
    'request.jwt.claims',
    json_build_object('sub', p_id, 'role', 'authenticated', 'is_anonymous', p_anonymous)::text,
    true
  );
$$;

set local role authenticated;

select pg_temp.act_as('bbbbbbbb-0000-0000-0000-000000000004', true);
select throws_ok($$select public.my_connection_code()$$, '42501', null, 'a guest cannot read a code');

select pg_temp.act_as('bbbbbbbb-0000-0000-0000-000000000002');
create temp table baraka_code as select public.my_connection_code() as payload;
grant select on baraka_code to authenticated;
select matches((select payload from baraka_code), '^kke254:member:[0-9a-f]{24}$', 'a code has the agreed format');
select is(public.my_connection_code(), (select payload from baraka_code), 'reading the code again gives the same code');

select pg_temp.act_as('bbbbbbbb-0000-0000-0000-000000000001');
select throws_ok($$select public.connect_by_code('hello')$$, 'AN422', null, 'a malformed payload is invalid');
select throws_ok($$select public.connect_by_code('kke254:member:' || repeat('0', 24))$$, 'P0002', null, 'an unknown code is not found');
select lives_ok(
  $$select public.connect_by_code((select payload from baraka_code))$$,
  'a member connects with a code'
);
select throws_ok($$select public.connect_to_member('bbbbbbbb-0000-0000-0000-000000000002')$$, '23505', null, 'connecting twice is a conflict');
select throws_ok($$select public.connect_by_code((select payload from baraka_code))$$, '23505', null, 'connecting twice by code is a conflict');
select throws_ok($$select public.connect_to_member('bbbbbbbb-0000-0000-0000-000000000001')$$, 'AN422', null, 'connecting to yourself is invalid');
select throws_ok($$select public.connect_to_member('bbbbbbbb-0000-0000-0000-0000000000ff')$$, 'P0002', null, 'an unknown member is not found');
select lives_ok($$select public.connect_to_member('bbbbbbbb-0000-0000-0000-000000000003')$$, 'a member connects by ID');

select throws_ok(
  $$select public.connect_by_code(public.my_connection_code())$$,
  'AN422', null, 'your own code is rejected'
);

select is(
  (select public.my_network() ->> 'connectionCount'), '2', 'the network counts both connections'
);

select pg_temp.act_as('bbbbbbbb-0000-0000-0000-000000000003');
select results_eq(
  $$select member_a::text || '/' || member_b::text from public.connections order by 1$$,
  $$values ('bbbbbbbb-0000-0000-0000-000000000001/bbbbbbbb-0000-0000-0000-000000000003')$$,
  'a connection is visible to its members and to no one else'
);

select pg_temp.act_as('bbbbbbbb-0000-0000-0000-000000000002');
select lives_ok($$select public.remove_connection('bbbbbbbb-0000-0000-0000-000000000001')$$, 'the other member can remove it');
select throws_ok($$select public.remove_connection('bbbbbbbb-0000-0000-0000-000000000001')$$, 'P0002', null, 'removing it again is not found');

select pg_temp.act_as('bbbbbbbb-0000-0000-0000-000000000002');
create temp table baraka_new_code as select public.reset_my_connection_code() as payload;
grant select on baraka_new_code to authenticated;
select pg_temp.act_as('bbbbbbbb-0000-0000-0000-000000000001');
select throws_ok($$select public.connect_by_code((select payload from baraka_code))$$, 'P0002', null, 'after a reset the old code is not found');

reset role;

delete from auth.users where id = 'bbbbbbbb-0000-0000-0000-000000000001';
select is_empty(
  $$select 1 from public.connections where member_a = 'bbbbbbbb-0000-0000-0000-000000000001' or member_b = 'bbbbbbbb-0000-0000-0000-000000000001'$$,
  'deleting a member removes their connections'
);
delete from auth.users where id = 'bbbbbbbb-0000-0000-0000-000000000002';
select is_empty(
  $$select 1 from public.connection_codes where member_id = 'bbbbbbbb-0000-0000-0000-000000000002'$$,
  'deleting a member removes their code'
);

select * from finish();

rollback;
