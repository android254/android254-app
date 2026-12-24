begin;

create extension if not exists pgtap with schema extensions;

select plan(17);

insert into auth.users (id, instance_id, aud, role, email, raw_app_meta_data, raw_user_meta_data, is_anonymous, created_at, updated_at)
values
  ('cccccccc-0000-0000-0000-000000000001', '00000000-0000-0000-0000-000000000000', 'authenticated', 'authenticated',
   'mentee@example.com', '{"provider": "github", "providers": ["github"]}', '{"full_name": "Mentee", "user_name": "mentee"}', false, now(), now()),
  ('cccccccc-0000-0000-0000-000000000002', '00000000-0000-0000-0000-000000000000', 'authenticated', 'authenticated',
   'mentor@example.com', '{"provider": "github", "providers": ["github"]}', '{"full_name": "Mentor", "user_name": "mentor"}', false, now(), now()),
  ('cccccccc-0000-0000-0000-000000000003', '00000000-0000-0000-0000-000000000000', 'authenticated', 'authenticated',
   'third@example.com', '{"provider": "github", "providers": ["github"]}', '{"full_name": "Third", "user_name": "third"}', false, now(), now()),
  ('cccccccc-0000-0000-0000-000000000004', '00000000-0000-0000-0000-000000000000', 'authenticated', 'authenticated',
   'closed@example.com', '{"provider": "github", "providers": ["github"]}', '{"full_name": "Closed", "user_name": "closed"}', false, now(), now());

update public.members set accepts_mentees = true where id = 'cccccccc-0000-0000-0000-000000000002';

insert into public.events (id, chapter_id, title, description, starts_at, ends_at, doors_open_at, location_type, join_url)
values
  ('evt_mt_old', 'chp_nairobi', 'Old meetup', 'd', '2026-01-10 15:00+00', '2026-01-10 18:00+00', '2026-01-10 14:30+00', 'ONLINE', 'https://example.com/a'),
  ('evt_mt_new', 'chp_nairobi', 'New meetup', 'd', '2026-03-10 15:00+00', '2026-03-10 18:00+00', '2026-03-10 14:30+00', 'ONLINE', 'https://example.com/b');

insert into public.speakers (id, name, member_id)
values ('spk_mt_mentor', 'Mentor', 'cccccccc-0000-0000-0000-000000000002');

insert into public.sessions (id, event_id, title, description, format, starts_at, ends_at)
values
  ('ses_mt_old', 'evt_mt_old', 'Older talk', 'd', 'TALK', '2026-01-10 15:30+00', '2026-01-10 16:00+00'),
  ('ses_mt_new', 'evt_mt_new', 'Newer talk', 'd', 'TALK', '2026-03-10 15:30+00', '2026-03-10 16:15+00');

insert into public.session_speakers (session_id, speaker_id, position)
values ('ses_mt_old', 'spk_mt_mentor', 0), ('ses_mt_new', 'spk_mt_mentor', 0);

select ok(not has_function_privilege('anon', 'public.member_talks(uuid)', 'execute'), 'a signed-out caller cannot read talks');
select ok(has_function_privilege('authenticated', 'public.member_talks(uuid)', 'execute'), 'a signed-in caller can read talks');
select ok(not has_function_privilege('anon', 'public.request_mentorship(uuid)', 'execute'), 'a signed-out caller cannot ask for mentorship');
select ok(has_function_privilege('authenticated', 'public.request_mentorship(uuid)', 'execute'), 'a signed-in caller can ask for mentorship');
select ok(not has_table_privilege('authenticated', 'public.mentorship_requests', 'insert'), 'no direct insert into mentorship_requests');
select ok(not has_table_privilege('anon', 'public.mentorship_requests', 'select'), 'a signed-out caller cannot read requests');

create function pg_temp.act_as(p_id text) returns void language sql as $$
  select set_config(
    'request.jwt.claims',
    json_build_object('sub', p_id, 'role', 'authenticated', 'is_anonymous', false)::text,
    true
  );
$$;

set local role authenticated;

select pg_temp.act_as('cccccccc-0000-0000-0000-000000000001');

select results_eq(
  $$select session_id, event_title, minutes from public.member_talks('cccccccc-0000-0000-0000-000000000002')$$,
  $$values ('ses_mt_new'::text, 'New meetup'::text, 45), ('ses_mt_old'::text, 'Old meetup'::text, 30)$$,
  'a speaker member talks come newest first'
);
select is_empty(
  $$select * from public.member_talks('cccccccc-0000-0000-0000-000000000003')$$,
  'a member who is not a speaker has no talks'
);

select throws_ok($$select public.request_mentorship('cccccccc-0000-0000-0000-0000000000ff')$$, 'P0002', null, 'an unknown member is not found');
select throws_ok($$select public.request_mentorship('cccccccc-0000-0000-0000-000000000001')$$, 'AN422', null, 'asking yourself is invalid');
select throws_ok($$select public.request_mentorship('cccccccc-0000-0000-0000-000000000004')$$, 'AN422', null, 'a member who does not accept mentees is invalid');
select is(public.request_mentorship('cccccccc-0000-0000-0000-000000000002'), true, 'a member asks a mentor');
select throws_ok($$select public.request_mentorship('cccccccc-0000-0000-0000-000000000002')$$, '23505', null, 'asking twice is a conflict');

select pg_temp.act_as('cccccccc-0000-0000-0000-000000000002');
select is((select count(*)::integer from public.mentorship_requests), 1, 'the mentor reads the request');

select pg_temp.act_as('cccccccc-0000-0000-0000-000000000003');
select is_empty($$select 1 from public.mentorship_requests$$, 'a third member cannot read the request');

reset role;

insert into public.mentorship_requests (mentee_id, mentor_id)
values ('cccccccc-0000-0000-0000-000000000003', 'cccccccc-0000-0000-0000-000000000002');

delete from auth.users where id = 'cccccccc-0000-0000-0000-000000000001';
select is_empty(
  $$select 1 from public.mentorship_requests where mentee_id = 'cccccccc-0000-0000-0000-000000000001'$$,
  'deleting the mentee removes the request'
);
delete from auth.users where id = 'cccccccc-0000-0000-0000-000000000002';
select is_empty(
  $$select 1 from public.mentorship_requests where mentor_id = 'cccccccc-0000-0000-0000-000000000002'$$,
  'deleting the mentor removes the request'
);

select * from finish();

rollback;
