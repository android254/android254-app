begin;
create extension if not exists pgtap with schema extensions;
set search_path = public, extensions;

select plan(7);

insert into auth.users (id, instance_id, aud, role, email, raw_app_meta_data, raw_user_meta_data, is_anonymous, created_at, updated_at)
select
  id::uuid, '00000000-0000-0000-0000-000000000000', 'authenticated', 'authenticated', handle || '@example.com',
  '{"provider": "github", "providers": ["github"]}', json_build_object('full_name', handle, 'user_name', handle), false, now(), now()
from (values
  ('ac000000-0000-0000-0000-000000000001', 'sc-speaker'),
  ('ac000000-0000-0000-0000-000000000002', 'sc-cospeaker'),
  ('ac000000-0000-0000-0000-000000000003', 'sc-asha'),
  ('ac000000-0000-0000-0000-000000000004', 'sc-bakari')
) as people (id, handle);

insert into public.events (id, chapter_id, title, description, starts_at, ends_at, doors_open_at, location_type, join_url, capacity, status)
values ('sc_event', 'chp_nairobi', 'Open', 'Text.', now() + interval '3 days', now() + interval '4 days', now() + interval '3 days',
  'ONLINE', 'https://meet.example.com/x', null, 'SCHEDULED');
insert into public.sessions (id, event_id, title, description, format, starts_at, ends_at)
values
  ('sc_talk', 'sc_event', 'Talk', 'Text.', 'TALK', now() + interval '72 hours', now() + interval '73 hours'),
  ('sc_other', 'sc_event', 'Other', 'Text.', 'TALK', now() + interval '73 hours', now() + interval '74 hours');
insert into public.speakers (id, name, member_id)
values
  ('sc_spk_1', 'Speaker', 'ac000000-0000-0000-0000-000000000001'),
  ('sc_spk_2', 'Cospeaker', 'ac000000-0000-0000-0000-000000000002');
insert into public.session_speakers (session_id, speaker_id) values ('sc_talk', 'sc_spk_1'), ('sc_talk', 'sc_spk_2');

create function pg_temp.act_as(p_user text) returns void language sql as $$
  select set_config('request.jwt.claims', json_build_object('sub', p_user, 'role', 'authenticated', 'is_anonymous', false)::text, true);
$$;

select pg_temp.act_as('ac000000-0000-0000-0000-000000000001');
select is(public.session_save_count('sc_talk'), 0, 'nobody saved it yet');

insert into public.saved_sessions (member_id, session_id)
values
  ('ac000000-0000-0000-0000-000000000001', 'sc_talk'),
  ('ac000000-0000-0000-0000-000000000002', 'sc_talk'),
  ('ac000000-0000-0000-0000-000000000003', 'sc_talk'),
  ('ac000000-0000-0000-0000-000000000004', 'sc_talk'),
  ('ac000000-0000-0000-0000-000000000003', 'sc_other');

set local role authenticated;
select is(public.session_save_count('sc_talk'), 2, 'a speaker sees how many people saved it, without the speakers themselves');
select is((select count(*)::integer from public.saved_sessions), 1, 'but still not who, only their own save');
select throws_ok($$select public.session_save_count('sc_other')$$, 'AN403', null, 'nor the number for someone else''s session');

select pg_temp.act_as('ac000000-0000-0000-0000-000000000002');
select is(public.session_save_count('sc_talk'), 2, 'every speaker on a panel sees the same number');

select pg_temp.act_as('ac000000-0000-0000-0000-000000000003');
select throws_ok($$select public.session_save_count('sc_talk')$$, 'AN403', null, 'a member who isn''t speaking can''t see it');
reset role;

select ok(not has_function_privilege('anon', 'public.session_save_count(text)', 'execute'), 'nor can a signed-out caller');

select * from finish();
rollback;
