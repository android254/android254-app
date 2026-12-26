begin;

create extension if not exists pgtap with schema extensions;

select plan(13);

insert into auth.users (id, instance_id, aud, role, email, raw_app_meta_data, raw_user_meta_data, is_anonymous, created_at, updated_at)
values
  ('dddddddd-0000-0000-0000-000000000001', '00000000-0000-0000-0000-000000000000', 'authenticated', 'authenticated',
   'amina@example.com', '{"provider": "github", "providers": ["github"]}', '{"full_name": "Amina", "user_name": "amina"}', false, now(), now()),
  ('dddddddd-0000-0000-0000-000000000002', '00000000-0000-0000-0000-000000000000', 'authenticated', 'authenticated',
   'baraka@example.com', '{"provider": "github", "providers": ["github"]}', '{"full_name": "Baraka", "user_name": "baraka"}', false, now(), now()),
  ('dddddddd-0000-0000-0000-000000000003', '00000000-0000-0000-0000-000000000000', 'authenticated', 'authenticated',
   'chebet@example.com', '{"provider": "github", "providers": ["github"]}', '{"full_name": "Chebet", "user_name": "chebet"}', false, now(), now()),
  ('dddddddd-0000-0000-0000-000000000004', '00000000-0000-0000-0000-000000000000', 'authenticated', 'authenticated',
   'guest@example.com', '{}', '{}', true, now(), now());

select ok(not has_function_privilege('anon', 'public.look_up_member_code(text)', 'execute'), 'a signed-out caller cannot look up a code');
select ok(has_function_privilege('authenticated', 'public.look_up_member_code(text)', 'execute'), 'a signed-in caller can look up a code');

create function pg_temp.act_as(p_id text, p_anonymous boolean default false) returns void language sql as $$
  select set_config(
    'request.jwt.claims',
    json_build_object('sub', p_id, 'role', 'authenticated', 'is_anonymous', p_anonymous)::text,
    true
  );
$$;

select pg_temp.act_as('dddddddd-0000-0000-0000-000000000002');
create temp table baraka_code as select public.my_connection_code() as payload;
grant select on baraka_code to authenticated;

select pg_temp.act_as('dddddddd-0000-0000-0000-000000000003');
create temp table chebet_code as select public.my_connection_code() as payload;
grant select on chebet_code to authenticated;

select pg_temp.act_as('dddddddd-0000-0000-0000-000000000001');
create temp table amina_code as select public.my_connection_code() as payload;
grant select on amina_code to authenticated;

set local role authenticated;

select pg_temp.act_as('dddddddd-0000-0000-0000-000000000004', true);
select throws_ok($$select public.look_up_member_code((select payload from baraka_code))$$, '42501', null, 'a guest cannot look up a code');

select pg_temp.act_as('dddddddd-0000-0000-0000-000000000001');
select throws_ok($$select public.look_up_member_code('hello')$$, 'AN422', null, 'a malformed payload is invalid');
select throws_ok($$select public.look_up_member_code((select payload from amina_code))$$, 'AN422', null, 'your own code is rejected');
select throws_ok($$select public.look_up_member_code('kke254:member:' || repeat('0', 24))$$, 'P0002', null, 'an unknown code is not found');
select is(
  public.look_up_member_code((select payload from baraka_code)),
  'dddddddd-0000-0000-0000-000000000002'::uuid,
  'a valid code returns its owner'
);
select is(
  public.look_up_member_code((select payload from chebet_code)),
  'dddddddd-0000-0000-0000-000000000003'::uuid,
  'a second valid code returns its owner'
);

select pg_temp.act_as('dddddddd-0000-0000-0000-000000000002');
create temp table baraka_new_code as select public.reset_my_connection_code() as payload;
grant select on baraka_new_code to authenticated;

select pg_temp.act_as('dddddddd-0000-0000-0000-000000000001');
select throws_ok($$select public.look_up_member_code((select payload from baraka_code))$$, 'P0002', null, 'after a reset the old code is not found');
select is(
  public.look_up_member_code((select payload from baraka_new_code)),
  'dddddddd-0000-0000-0000-000000000002'::uuid,
  'the reset code returns its owner'
);

reset role;

insert into public.member_blocks (blocker_id, blocked_id)
values
  ('dddddddd-0000-0000-0000-000000000001', 'dddddddd-0000-0000-0000-000000000002'),
  ('dddddddd-0000-0000-0000-000000000003', 'dddddddd-0000-0000-0000-000000000001');

set local role authenticated;

select pg_temp.act_as('dddddddd-0000-0000-0000-000000000001');
select throws_ok($$select public.look_up_member_code((select payload from baraka_new_code))$$, 'P0002', null, 'a member who blocked the owner is not found');
select throws_ok($$select public.look_up_member_code((select payload from chebet_code))$$, 'P0002', null, 'a member blocked by the owner is not found');

reset role;

select is(
  (select count(*) from public.connections),
  0::bigint,
  'looking up a code adds no connection'
);

select * from finish();

rollback;
