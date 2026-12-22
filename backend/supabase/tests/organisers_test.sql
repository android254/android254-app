begin;

create extension if not exists pgtap with schema extensions;

select plan(10);

insert into auth.users (id, instance_id, aud, role, email, raw_app_meta_data, raw_user_meta_data, is_anonymous, created_at, updated_at)
select
  id::uuid, '00000000-0000-0000-0000-000000000000', 'authenticated', 'authenticated', handle || '@example.com',
  '{"provider": "github", "providers": ["github"]}', json_build_object('full_name', handle, 'user_name', handle), false, now(), now()
from (values
  ('ffffffff-0000-0000-0000-000000000001', 'organiser-asha'),
  ('ffffffff-0000-0000-0000-000000000002', 'member-bakari'),
  ('ffffffff-0000-0000-0000-000000000003', 'organiser-chebet')
) as people (id, handle);
insert into auth.users (id, instance_id, aud, role, email, raw_app_meta_data, raw_user_meta_data, is_anonymous, created_at, updated_at)
values (
  'ffffffff-0000-0000-0000-000000000009', '00000000-0000-0000-0000-000000000000', 'authenticated', 'authenticated',
  null, '{"provider": "anonymous", "providers": ["anonymous"]}', '{}', true, now(), now()
);

delete from public.organisers;
insert into public.organisers (member_id) values
  ('ffffffff-0000-0000-0000-000000000001'),
  ('ffffffff-0000-0000-0000-000000000003');

create function pg_temp.act_as(p_user text, p_anonymous boolean default false) returns void language sql as $$
  select set_config('request.jwt.claims', json_build_object('sub', p_user, 'role', 'authenticated', 'is_anonymous', p_anonymous)::text, true);
$$;

set local role authenticated;
select pg_temp.act_as('ffffffff-0000-0000-0000-000000000002');
select is_empty($$select 1 from public.organisers$$, 'a member cannot see who the organisers are');
select throws_ok(
  $$insert into public.organisers (member_id) values ('ffffffff-0000-0000-0000-000000000002')$$,
  '42501', null, 'a member cannot make themselves an organiser'
);
select throws_ok(
  $$update public.organisers set member_id = 'ffffffff-0000-0000-0000-000000000002'$$,
  '42501', null, 'nor take over an organiser''s row'
);
select throws_ok($$delete from public.organisers$$, '42501', null, 'nor remove an organiser');

select pg_temp.act_as('ffffffff-0000-0000-0000-000000000001');
select results_eq(
  $$select member_id from public.organisers$$,
  $$values ('ffffffff-0000-0000-0000-000000000001'::uuid)$$,
  'an organiser sees only their own row'
);
select throws_ok(
  $$insert into public.organisers (member_id) values ('ffffffff-0000-0000-0000-000000000002')$$,
  '42501', null, 'an organiser cannot add another one'
);

select pg_temp.act_as('ffffffff-0000-0000-0000-000000000009', true);
select is_empty($$select 1 from public.organisers$$, 'a guest sees none');

reset role;
select ok(not has_table_privilege('anon', 'public.organisers', 'select'), 'a signed-out caller cannot read organisers');

set local role authenticated;
select pg_temp.act_as('ffffffff-0000-0000-0000-000000000001');
select lives_ok($$select public.delete_my_account()$$, 'an organiser deletes their account');
reset role;
select is_empty(
  $$select 1 from public.organisers where member_id = 'ffffffff-0000-0000-0000-000000000001'$$,
  'their role goes with it'
);

select * from finish();
rollback;
