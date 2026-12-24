begin;

create extension if not exists pgtap with schema extensions;

select plan(25);

insert into auth.users (id, instance_id, aud, role, email, raw_app_meta_data, raw_user_meta_data, is_anonymous, created_at, updated_at)
select
  ('cccccccc-0000-0000-0000-00000000000' || n)::uuid,
  '00000000-0000-0000-0000-000000000000', 'authenticated', 'authenticated',
  'dir' || n || '@example.com',
  '{"provider": "github", "providers": ["github"]}',
  json_build_object('full_name', name, 'user_name', handle),
  false, now(), now()
from (values
  (1, 'Zqx Caller', 'zqx_caller'),
  (2, 'Zqx Alpha', 'zqx_alpha'),
  (3, 'Zqx Beta', 'zqx_beta'),
  (4, 'Zqx Gamma', 'zqx_gamma'),
  (5, 'Zqx Hidden', 'zqx_hidden')
) as t (n, name, handle);

insert into auth.users (id, instance_id, aud, role, email, raw_app_meta_data, raw_user_meta_data, is_anonymous, created_at, updated_at)
select
  ('cccccccc-0000-0000-0000-000000000' || (100 + n))::uuid,
  '00000000-0000-0000-0000-000000000000', 'authenticated', 'authenticated',
  'extra' || n || '@example.com',
  '{"provider": "github", "providers": ["github"]}',
  json_build_object('full_name', 'Zqx Extra ' || n, 'user_name', 'zqx_extra' || n),
  false, now(), now()
from generate_series(1, 12) as n;

update public.members set headline = 'Gradle wizard zqxhead', accepts_mentees = true
  where id = 'cccccccc-0000-0000-0000-000000000002';
update public.members set open_to_work = true
  where id = 'cccccccc-0000-0000-0000-000000000003';
update public.members set open_to_collaborate = true
  where id = 'cccccccc-0000-0000-0000-000000000004';
update public.members set show_in_network = false
  where id = 'cccccccc-0000-0000-0000-000000000005';

insert into public.topics (id, name) values ('top_zqxonly', 'Zqxtopic');

insert into public.member_topics (member_id, topic_id)
values
  ('cccccccc-0000-0000-0000-000000000001', 'top_compose'),
  ('cccccccc-0000-0000-0000-000000000001', 'top_kotlin'),
  ('cccccccc-0000-0000-0000-000000000002', 'top_compose'),
  ('cccccccc-0000-0000-0000-000000000002', 'top_kotlin'),
  ('cccccccc-0000-0000-0000-000000000003', 'top_compose'),
  ('cccccccc-0000-0000-0000-000000000004', 'top_zqxonly'),
  ('cccccccc-0000-0000-0000-000000000005', 'top_compose');

insert into public.connections (member_a, member_b)
values ('cccccccc-0000-0000-0000-000000000001', 'cccccccc-0000-0000-0000-000000000003');

create function pg_temp.act_as(p_id text) returns void language sql as $$
  select set_config(
    'request.jwt.claims',
    json_build_object('sub', p_id, 'role', 'authenticated', 'is_anonymous', false)::text,
    true
  );
$$;

create function pg_temp.dir(p_query text, p_tag text default null, p_open boolean default null)
returns uuid[] language sql as $$
  select coalesce(array_agg(member_id order by ord), '{}')
  from (
    select member_id, row_number() over () as ord
    from public.member_directory(p_query, p_tag, p_open, 0, 100)
  ) d
  where member_id::text like 'cccccccc-0000-0000-0000-00000000000_';
$$;

select ok(not has_function_privilege('anon', 'public.member_directory(text, text, boolean, integer, integer)', 'execute'), 'a signed-out caller cannot read the directory');
select ok(not has_function_privilege('anon', 'public.suggested_members(integer)', 'execute'), 'a signed-out caller cannot read suggestions');
select ok(has_function_privilege('authenticated', 'public.member_directory(text, text, boolean, integer, integer)', 'execute'), 'a signed-in caller can read the directory');
select ok(has_function_privilege('authenticated', 'public.suggested_members(integer)', 'execute'), 'a signed-in caller can read suggestions');

set local role authenticated;
select pg_temp.act_as('cccccccc-0000-0000-0000-000000000001');

select ok(
  not exists (select 1 from public.member_directory('zqx', null, null, 0, 100) where member_id = 'cccccccc-0000-0000-0000-000000000001'),
  'the caller is never listed'
);
select ok(
  not exists (select 1 from public.member_directory('zqx', null, null, 0, 100) where member_id = 'cccccccc-0000-0000-0000-000000000005'),
  'a member hidden from the network is not listed'
);
select is(pg_temp.dir('zqx alpha'), array['cccccccc-0000-0000-0000-000000000002']::uuid[], 'q matches a display name');
select is(pg_temp.dir('zqx_alp'), array['cccccccc-0000-0000-0000-000000000002']::uuid[], 'q matches a GitHub handle, treating _ literally');
select is(pg_temp.dir('zqx%'), '{}'::uuid[], 'q treats % literally');
select is(pg_temp.dir('zqxhead'), array['cccccccc-0000-0000-0000-000000000002']::uuid[], 'q matches a headline');
select is(pg_temp.dir('zqxtopic'), array['cccccccc-0000-0000-0000-000000000004']::uuid[], 'q matches a topic name');
select is(pg_temp.dir('ZQX ALPHA'), array['cccccccc-0000-0000-0000-000000000002']::uuid[], 'q ignores case');
select is(pg_temp.dir('zqx', 'mentor'), array['cccccccc-0000-0000-0000-000000000002']::uuid[], 'tag mentor keeps members accepting mentees');
select is(pg_temp.dir('zqx', 'collaborate'), array['cccccccc-0000-0000-0000-000000000004']::uuid[], 'tag collaborate keeps members open to collaborate');
select ok(
  exists (select 1 from public.member_directory(null, 'speaker', null, 0, 100) where member_id = 'a0000000-0000-4000-8000-000000000001'),
  'tag speaker keeps the seeded speaker'
);
select is((select count(*)::integer from public.member_directory(null, 'bogus', null, 0, 100)), 0, 'an unknown tag returns nothing');
select is(pg_temp.dir('zqx', null, true), array['cccccccc-0000-0000-0000-000000000003']::uuid[], 'open to work keeps members open to work');
select is(
  pg_temp.dir('zqx'),
  array['cccccccc-0000-0000-0000-000000000002', 'cccccccc-0000-0000-0000-000000000003', 'cccccccc-0000-0000-0000-000000000004']::uuid[],
  'order is shared topics, then name'
);
select is(
  (select array_agg(member_id) from public.member_directory('zqx', null, null, 1, 1)),
  array['cccccccc-0000-0000-0000-000000000003']::uuid[],
  'offset and limit return the second member'
);
select is((select count(*)::integer from public.member_directory('zqx', null, null, 0, 2)), 2, 'limit caps the page');
select is(
  (select shared_topics from public.member_directory('zqx alpha', null, null, 0, 10)), 2,
  'the shared topic count is returned'
);
select is((select count(*)::integer from public.member_directory('', null, null, 0, 100)) > 15, true, 'an empty q lists everyone visible');

select ok(
  not exists (
    select 1 from public.suggested_members()
    where member_id in ('cccccccc-0000-0000-0000-000000000003', 'cccccccc-0000-0000-0000-000000000001', 'cccccccc-0000-0000-0000-000000000005')
  ),
  'suggestions leave out a connected member, the caller and a hidden member'
);
select is((select count(*)::integer from public.suggested_members()), 10, 'suggestions default to 10');
select is((select count(*)::integer from public.suggested_members(50)), 10, 'suggestions never exceed 10');

select * from finish();
rollback;
