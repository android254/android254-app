begin;
create extension if not exists pgtap with schema extensions;
set search_path = public, extensions;

select plan(8);

insert into auth.users (id, instance_id, aud, role, email, raw_app_meta_data, raw_user_meta_data, is_anonymous, created_at, updated_at)
select
  id::uuid, '00000000-0000-0000-0000-000000000000', 'authenticated', 'authenticated', handle || '@example.com',
  '{"provider": "github", "providers": ["github"]}', json_build_object('full_name', handle, 'user_name', handle), false, now(), now()
from (values
  ('af000000-0000-0000-0000-000000000001', 'ss-asha'),
  ('af000000-0000-0000-0000-000000000002', 'ss-bakari')
) as people (id, handle);

insert into public.events (id, chapter_id, title, description, starts_at, ends_at, doors_open_at, location_type, join_url, capacity, status)
values
  ('ss_open', 'chp_nairobi', 'Open', 'Text.', now() + interval '3 days', now() + interval '4 days', now() + interval '3 days',
    'ONLINE', 'https://meet.example.com/x', null, 'SCHEDULED'),
  ('ss_draft', 'chp_nairobi', 'Draft', 'Text.', now() + interval '3 days', now() + interval '4 days', now() + interval '3 days',
    'ONLINE', 'https://meet.example.com/x', null, 'DRAFT');
insert into public.sessions (id, event_id, title, description, format, starts_at, ends_at)
values
  ('ss_talk', 'ss_open', 'Talk', 'Text.', 'TALK', now() + interval '3 days', now() + interval '73 hours'),
  ('ss_hidden', 'ss_draft', 'Hidden', 'Text.', 'TALK', now() + interval '3 days', now() + interval '73 hours');

create function pg_temp.act_as(p_user text, p_anonymous boolean default false) returns void language sql as $$
  select set_config('request.jwt.claims', json_build_object('sub', p_user, 'role', 'authenticated', 'is_anonymous', p_anonymous)::text, true);
$$;

set local role authenticated;
select pg_temp.act_as('af000000-0000-0000-0000-000000000001');
select lives_ok(
  $$insert into public.saved_sessions (member_id, session_id) values ('af000000-0000-0000-0000-000000000001', 'ss_talk')$$,
  'a member saves a session'
);
select throws_ok(
  $$insert into public.saved_sessions (member_id, session_id) values ('af000000-0000-0000-0000-000000000002', 'ss_talk')$$,
  '42501', null, 'not for someone else'
);
select throws_ok(
  $$insert into public.saved_sessions (member_id, session_id) values ('af000000-0000-0000-0000-000000000001', 'ss_hidden')$$,
  '42501', null, 'nor a draft''s session'
);

select pg_temp.act_as('af000000-0000-0000-0000-000000000002');
select is_empty($$select 1 from public.saved_sessions$$, 'another member doesn''t see it');
delete from public.saved_sessions;
select pg_temp.act_as('af000000-0000-0000-0000-000000000001');
select isnt_empty($$select 1 from public.saved_sessions$$, 'nor can they remove it');

select pg_temp.act_as('af000000-0000-0000-0000-000000000001', true);
select is_empty($$select 1 from public.saved_sessions$$, 'a guest has none');
reset role;

select ok(not has_table_privilege('anon', 'public.saved_sessions', 'select'), 'a signed-out caller cannot read them');

delete from public.sessions where id = 'ss_talk';
select is_empty($$select 1 from public.saved_sessions where session_id = 'ss_talk'$$, 'a removed session leaves no saves behind');

select * from finish();
rollback;
