begin;

create extension if not exists pgtap with schema extensions;

select plan(13);

insert into auth.users (id, instance_id, aud, role, email, raw_app_meta_data, raw_user_meta_data, is_anonymous, created_at, updated_at)
values
  (
    'bbbbbbbb-0000-0000-0000-000000000001', '00000000-0000-0000-0000-000000000000', 'authenticated', 'authenticated',
    'amina@example.com', '{"provider": "github", "providers": ["github"]}', '{"full_name": "Amina", "user_name": "amina"}', false, now(), now()
  ),
  (
    'bbbbbbbb-0000-0000-0000-000000000002', '00000000-0000-0000-0000-000000000000', 'authenticated', 'authenticated',
    'baraka@example.com', '{"provider": "github", "providers": ["github"]}', '{"full_name": "Baraka", "user_name": "baraka"}', false, now(), now()
  );

insert into public.sponsors (id, name, logo_url) values ('spn_jobs_test', 'Test sponsor', 'https://cdn.example.com/t.png');
insert into public.jobs (id, title, company, location, work_mode, employment_type, apply_url, description)
values
  ('job_a', 'Job A', 'Co', 'Nairobi', 'REMOTE', 'FULL_TIME', 'https://example.com/a', 'A.'),
  ('job_b', 'Job B', 'Co', 'Nairobi', 'REMOTE', 'FULL_TIME', 'https://example.com/b', 'B.');
insert into public.saved_jobs (member_id, job_id)
values
  ('bbbbbbbb-0000-0000-0000-000000000001', 'job_a'),
  ('bbbbbbbb-0000-0000-0000-000000000002', 'job_b');

select throws_ok(
  $$insert into public.jobs (id, title, company, location, work_mode, employment_type, placement, sponsor_id, apply_url, description)
    values ('job_bad1', 'Bad', 'Co', 'Nairobi', 'REMOTE', 'FULL_TIME', 'FEATURED', 'spn_jobs_test', 'https://example.com', 'No salary.')$$,
  '23514', null, 'a featured job without a salary is rejected'
);
select throws_ok(
  $$insert into public.jobs (id, title, company, location, work_mode, employment_type, placement, salary_min_cents, salary_max_cents, apply_url, description)
    values ('job_bad2', 'Bad', 'Co', 'Nairobi', 'REMOTE', 'FULL_TIME', 'FEATURED', 100, 200, 'https://example.com', 'No sponsor.')$$,
  '23514', null, 'a featured job without a sponsor is rejected'
);
select throws_ok(
  $$insert into public.jobs (id, title, company, location, work_mode, employment_type, salary_min_cents, salary_max_cents, apply_url, description)
    values ('job_bad3', 'Bad', 'Co', 'Nairobi', 'REMOTE', 'FULL_TIME', 300, 200, 'https://example.com', 'Inverted.')$$,
  '23514', null, 'a salary minimum above the maximum is rejected'
);
select lives_ok(
  $$insert into public.jobs (id, title, company, location, work_mode, employment_type, placement, sponsor_id, salary_min_cents, salary_max_cents, apply_url, description)
    values ('job_ok', 'Ok', 'Co', 'Nairobi', 'REMOTE', 'FULL_TIME', 'FEATURED', 'spn_jobs_test', 100, 200, 'https://example.com', 'Complete.')$$,
  'a featured job with a salary and a sponsor is accepted'
);

create function pg_temp.act_as(p_id text) returns void language sql as $$
  select set_config(
    'request.jwt.claims',
    json_build_object('sub', p_id, 'role', 'authenticated', 'is_anonymous', false)::text,
    true
  );
$$;

set local role authenticated;

select pg_temp.act_as('bbbbbbbb-0000-0000-0000-000000000001');
select results_eq(
  $$select job_id from public.saved_jobs$$,
  $$values ('job_a'::text)$$,
  'a member sees only their own saved jobs'
);
select lives_ok($$insert into public.saved_jobs (member_id, job_id) values ('bbbbbbbb-0000-0000-0000-000000000001', 'job_b')$$, 'a member saves a job');
select throws_ok(
  $$insert into public.saved_jobs (member_id, job_id) values ('bbbbbbbb-0000-0000-0000-000000000002', 'job_ok')$$,
  '42501', null, 'a member cannot save a job for someone else'
);
select throws_ok($$update public.saved_jobs set job_id = 'job_ok'$$, '42501', null, 'saved jobs cannot be updated');
select throws_ok($$insert into public.jobs (id, title, company, location, work_mode, employment_type, apply_url, description)
  values ('job_x', 'X', 'Co', 'Nairobi', 'REMOTE', 'FULL_TIME', 'https://example.com', 'X.')$$, '42501', null, 'a member cannot write jobs');

reset role;
set local role anon;
select set_config('request.jwt.claims', '{"role": "anon"}', true);

select is((select count(*)::integer from public.jobs where id in ('job_a', 'job_b')), 2, 'anyone can read jobs');
select throws_ok($$select count(*) from public.saved_jobs$$, '42501', null, 'anyone signed out cannot read saved jobs');

reset role;

delete from auth.users where id = 'bbbbbbbb-0000-0000-0000-000000000001';
select is((select count(*)::integer from public.saved_jobs where member_id = 'bbbbbbbb-0000-0000-0000-000000000001'), 0, 'deleting a member removes their saved jobs');
select is((select count(*)::integer from public.saved_jobs), 1, 'other members keep theirs');

select * from finish();

rollback;
