begin;
create extension if not exists pgtap with schema extensions;
set search_path = public, extensions;

select no_plan();

insert into auth.users (id, instance_id, aud, role, email, raw_app_meta_data, raw_user_meta_data, is_anonymous, created_at, updated_at)
select
  id::uuid, '00000000-0000-0000-0000-000000000000', 'authenticated', 'authenticated', handle || '@example.com',
  '{"provider": "github", "providers": ["github"]}', json_build_object('full_name', handle, 'user_name', handle), false, now(), now()
from (values
  ('eeeeeeee-0000-0000-0000-000000000001', 'push-asha'),
  ('eeeeeeee-0000-0000-0000-000000000002', 'push-bakari')
) as people (id, handle);

create function pg_temp.act_as(p_user text, p_anonymous boolean default false)
returns void
language sql
as $$
  select set_config('request.jwt.claims', json_build_object('sub', p_user, 'role', 'authenticated', 'is_anonymous', p_anonymous)::text, true);
$$;

create function pg_temp.notify(p_member text, p_type text, p_key text, p_age interval default '0')
returns void
language sql
as $$
  insert into public.notifications (member_id, type, title, body, dedupe_key, created_at)
  values (p_member::uuid, p_type, 'Title', 'Body', p_key, now() - p_age);
$$;

create function pg_temp.status(p_key text)
returns text
language sql
as $$
  select push_status from public.notifications where dedupe_key = p_key;
$$;

update public.notifications set push_status = 'SKIPPED' where push_status = 'WAITING';

set local role authenticated;
select pg_temp.act_as('eeeeeeee-0000-0000-0000-000000000001');
create temporary table registered as select public.register_device('token-shared', 'ANDROID') as id;
select is(public.register_device('token-shared', 'ANDROID'), (select id from registered), 'the same token keeps its ID');
select throws_ok($$select public.register_device('token-x', 'WINDOWS')$$, '23514', null, 'an unknown platform is rejected');
select throws_ok(
  $$insert into public.devices (member_id, token, platform) values ('eeeeeeee-0000-0000-0000-000000000002', 'x', 'ANDROID')$$,
  '42501', null, 'a member cannot add a device for someone else'
);

select pg_temp.act_as('eeeeeeee-0000-0000-0000-000000000002');
select is_empty($$select 1 from public.devices$$, 'a member does not see another member''s device');
delete from public.devices;
select public.register_device('token-bakari', 'ANDROID');
reset role;
select is((select count(*)::integer from public.devices where token = 'token-shared'), 1, 'nor can they remove it');

set local role authenticated;
select pg_temp.act_as('eeeeeeee-0000-0000-0000-000000000002');
select public.register_device('token-shared', 'ANDROID');
reset role;
select results_eq(
  $$select member_id from public.devices where token = 'token-shared'$$,
  $$values ('eeeeeeee-0000-0000-0000-000000000002'::uuid)$$,
  'a shared phone moves to whoever registers it last'
);

set local role authenticated;
select pg_temp.act_as('eeeeeeee-0000-0000-0000-000000000001', true);
select throws_ok($$select public.register_device('token-guest', 'ANDROID')$$, '42501', null, 'a guest cannot register a device');
reset role;

select pg_temp.notify('eeeeeeee-0000-0000-0000-000000000001', 'GENERAL', 'no-device');
select pg_temp.notify('eeeeeeee-0000-0000-0000-000000000002', 'GENERAL', 'too-old', '25 hours');
select pg_temp.notify('eeeeeeee-0000-0000-0000-000000000002', 'GENERAL', 'ready');
create temporary table claimed as select * from public.claim_pushes();
select results_eq(
  $$select n.dedupe_key, c.tokens from claimed c join public.notifications n on n.id = c.id$$,
  $$values ('ready', array['token-bakari', 'token-shared'])$$,
  'a waiting push is claimed with every device of its member'
);
select is(pg_temp.status('no-device'), 'SKIPPED', 'a member with no device is skipped');
select is(pg_temp.status('too-old'), 'SKIPPED', 'a push waiting for more than a day is skipped');
select is_empty($$select * from public.claim_pushes()$$, 'a claimed push is not claimed twice');

select public.finish_push((select id from claimed), 'SENT', array['token-shared']);
select is(pg_temp.status('ready'), 'SENT', 'a sent push is done');
select is_empty($$select 1 from public.devices where token = 'token-shared'$$, 'a dead token is deleted');

select pg_temp.notify('eeeeeeee-0000-0000-0000-000000000002', 'MEETUP_REMINDER', 'expired');
select pg_temp.notify('eeeeeeee-0000-0000-0000-000000000002', 'MEETUP_REMINDER', 'in-time');
update public.notifications set push_expires_at = now() where dedupe_key = 'expired';
update public.notifications set push_expires_at = now() + interval '1 hour' where dedupe_key = 'in-time';
select results_eq(
  $$select expires_at from public.claim_pushes()$$,
  $$values (now() + interval '1 hour')$$,
  'a reminder is claimed with its expiry'
);
select is(pg_temp.status('expired'), 'SKIPPED', 'an expired reminder is skipped');

insert into public.notification_settings (member_id, meetup_reminders, events)
values ('eeeeeeee-0000-0000-0000-000000000002', false, true);
select pg_temp.notify('eeeeeeee-0000-0000-0000-000000000002', 'MEETUP_REMINDER', 'reminder-off');
select pg_temp.notify('eeeeeeee-0000-0000-0000-000000000002', 'EVENT_CANCELLED', 'event-on');
select is((select count(*)::integer from public.claim_pushes()), 1, 'only the kind that is on is sent');
select is(pg_temp.status('reminder-off'), 'SKIPPED', 'a kind that is off is skipped');
select isnt_empty($$select 1 from public.notifications where dedupe_key = 'reminder-off'$$, 'it stays in the inbox');

select public.finish_push(id, 'RETRY') from public.notifications where dedupe_key = 'event-on';
select is(pg_temp.status('event-on'), 'WAITING', 'a failed push is tried again');
select is((select count(*)::integer from public.claim_pushes()), 1, 'the next run claims it');
update public.notifications set push_attempts = 5 where dedupe_key = 'event-on';
select public.finish_push(id, 'RETRY') from public.notifications where dedupe_key = 'event-on';
select is(pg_temp.status('event-on'), 'FAILED', 'after 5 tries it gives up');

select pg_temp.notify('eeeeeeee-0000-0000-0000-000000000002', 'GENERAL', 'no-sender');
select lives_ok($$select public.request_push_sending()$$, 'a project with no sender set up does nothing');

select ok(not has_function_privilege('authenticated', 'public.claim_pushes(integer)', 'execute'), 'a member cannot claim pushes');
select ok(not has_function_privilege('authenticated', 'public.finish_push(uuid, text, text[])', 'execute'), 'a member cannot finish pushes');
select ok(not has_function_privilege('authenticated', 'public.request_push_sending()', 'execute'), 'a member cannot start the sender');
select ok(has_function_privilege('service_role', 'public.claim_pushes(integer)', 'execute'), 'the sender can claim pushes');
select ok(not has_table_privilege('anon', 'public.devices', 'select'), 'a signed-out caller cannot read devices');
select ok(not has_table_privilege('authenticated', 'public.devices', 'update'), 'a member cannot change a device directly');
select ok(not has_table_privilege('anon', 'public.notification_settings', 'select'), 'a signed-out caller cannot read settings');

set local role authenticated;
select pg_temp.act_as('eeeeeeee-0000-0000-0000-000000000001');
select is_empty($$select 1 from public.notification_settings$$, 'a member does not see another member''s settings');
select throws_ok(
  $$insert into public.notification_settings (member_id) values ('eeeeeeee-0000-0000-0000-000000000002')$$,
  '42501', null, 'a member cannot set them either'
);
select pg_temp.act_as('eeeeeeee-0000-0000-0000-000000000002');
select public.delete_my_account();
reset role;
select is_empty(
  $$select 1 from public.devices where token = 'token-bakari'$$,
  'deleting the account removes its devices'
);

select * from finish();
rollback;
