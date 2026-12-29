begin;

create extension if not exists pgtap with schema extensions;

select plan(12);

insert into auth.users (id, instance_id, aud, role, email, raw_app_meta_data, raw_user_meta_data, is_anonymous, created_at, updated_at)
values
  ('dddddddd-0000-0000-0000-000000000001', '00000000-0000-0000-0000-000000000000', 'authenticated', 'authenticated',
   'amina@example.com', '{"provider": "github", "providers": ["github"]}', '{"full_name": "Amina", "user_name": "amina"}', false, now(), now()),
  ('dddddddd-0000-0000-0000-000000000002', '00000000-0000-0000-0000-000000000000', 'authenticated', 'authenticated',
   'baraka@example.com', '{"provider": "github", "providers": ["github"]}', '{"full_name": "Baraka", "user_name": "baraka"}', false, now(), now()),
  ('dddddddd-0000-0000-0000-000000000003', '00000000-0000-0000-0000-000000000000', 'authenticated', 'authenticated',
   'guest@example.com', '{}', '{}', true, now(), now());

insert into public.talk_submissions (id, member_id, title, format, status, submitted_at)
values
  ('del_draft', 'dddddddd-0000-0000-0000-000000000001', 'Draft', 'LIGHTNING', 'DRAFT', null),
  ('del_sent', 'dddddddd-0000-0000-0000-000000000001', 'Sent', 'PANEL', 'SUBMITTED', now()),
  ('del_declined', 'dddddddd-0000-0000-0000-000000000001', 'Declined', 'LIGHTNING', 'DECLINED', now()),
  ('del_accepted', 'dddddddd-0000-0000-0000-000000000001', 'Accepted', 'LIGHTNING', 'ACCEPTED', now());

insert into public.panel_invites (submission_id, member_id, role)
values ('del_sent', 'dddddddd-0000-0000-0000-000000000002', 'PANELIST');

create function pg_temp.act_as(p_id text, p_anonymous boolean default false) returns void language sql as $$
  select set_config(
    'request.jwt.claims',
    json_build_object('sub', p_id, 'role', 'authenticated', 'is_anonymous', p_anonymous)::text,
    true
  );
$$;

select ok(not has_function_privilege('anon', 'public.delete_talk_submission(text)', 'execute'), 'a signed-out caller cannot delete a talk');
select ok(has_function_privilege('authenticated', 'public.delete_talk_submission(text)', 'execute'), 'a signed-in caller can delete a talk');
select ok(not has_table_privilege('authenticated', 'public.talk_submissions', 'delete'), 'no direct delete from talk_submissions');

set local role authenticated;

select pg_temp.act_as('dddddddd-0000-0000-0000-000000000003', true);
select throws_ok($$select public.delete_talk_submission('del_draft')$$, '42501', null, 'a guest cannot delete a talk');

select pg_temp.act_as('dddddddd-0000-0000-0000-000000000002');
select throws_ok($$select public.delete_talk_submission('del_draft')$$, 'P0002', null, 'another member''s talk is not found');
select throws_ok($$select public.delete_talk_submission('del_sent')$$, 'P0002', null, 'an invited speaker cannot delete the panel');

select pg_temp.act_as('dddddddd-0000-0000-0000-000000000001');
select lives_ok($$select public.delete_talk_submission('del_draft')$$, 'a draft can be deleted');
select lives_ok($$select public.delete_talk_submission('del_sent')$$, 'a submitted talk can be deleted');
select lives_ok($$select public.delete_talk_submission('del_declined')$$, 'a declined talk can be deleted');
select throws_ok($$select public.delete_talk_submission('del_accepted')$$, '23505', null, 'an accepted talk stays');

reset role;

select results_eq(
  $$select id from public.talk_submissions where member_id = 'dddddddd-0000-0000-0000-000000000001'$$,
  array['del_accepted'],
  'only the accepted talk is left'
);
select is_empty(
  $$select 1 from public.panel_invites where submission_id = 'del_sent'$$,
  'deleting a panel removes its invites'
);

select * from finish();

rollback;
