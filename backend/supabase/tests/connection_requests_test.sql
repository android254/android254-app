begin;

create extension if not exists pgtap with schema extensions;

select plan(60);

insert into auth.users (id, instance_id, aud, role, email, raw_app_meta_data, raw_user_meta_data, is_anonymous, created_at, updated_at)
values
  ('cccccccc-0000-0000-0000-000000000001', '00000000-0000-0000-0000-000000000000', 'authenticated', 'authenticated',
   'amina@example.com', '{"provider": "github", "providers": ["github"]}', '{"full_name": "Amina", "user_name": "amina"}', false, now(), now()),
  ('cccccccc-0000-0000-0000-000000000002', '00000000-0000-0000-0000-000000000000', 'authenticated', 'authenticated',
   'baraka@example.com', '{"provider": "github", "providers": ["github"]}', '{"full_name": "Baraka", "user_name": "baraka"}', false, now(), now()),
  ('cccccccc-0000-0000-0000-000000000003', '00000000-0000-0000-0000-000000000000', 'authenticated', 'authenticated',
   'chebet@example.com', '{"provider": "github", "providers": ["github"]}', '{"full_name": "Chebet", "user_name": "chebet"}', false, now(), now()),
  ('cccccccc-0000-0000-0000-000000000004', '00000000-0000-0000-0000-000000000000', 'authenticated', 'authenticated',
   'guest@example.com', '{}', '{}', true, now(), now()),
  ('cccccccc-0000-0000-0000-000000000005', '00000000-0000-0000-0000-000000000000', 'authenticated', 'authenticated',
   'dedan@example.com', '{"provider": "github", "providers": ["github"]}', '{"full_name": "Dedan", "user_name": "dedan"}', false, now(), now());

insert into public.member_topics (member_id, topic_id)
values
  ('cccccccc-0000-0000-0000-000000000001', 'top_compose'),
  ('cccccccc-0000-0000-0000-000000000001', 'top_kotlin'),
  ('cccccccc-0000-0000-0000-000000000002', 'top_compose'),
  ('cccccccc-0000-0000-0000-000000000002', 'top_kotlin'),
  ('cccccccc-0000-0000-0000-000000000003', 'top_compose');

select ok(not has_function_privilege('anon', 'public.send_connection_request(uuid, text)', 'execute'), 'a signed-out caller cannot send');
select ok(not has_function_privilege('anon', 'public.withdraw_connection_request(uuid)', 'execute'), 'a signed-out caller cannot withdraw');
select ok(not has_function_privilege('anon', 'public.accept_connection_request(uuid)', 'execute'), 'a signed-out caller cannot accept');
select ok(not has_function_privilege('anon', 'public.ignore_connection_request(uuid)', 'execute'), 'a signed-out caller cannot ignore');
select ok(not has_function_privilege('anon', 'public.restore_connection_request(uuid)', 'execute'), 'a signed-out caller cannot restore');
select ok(not has_function_privilege('anon', 'public.my_connection_requests()', 'execute'), 'a signed-out caller cannot list');
select ok(has_function_privilege('authenticated', 'public.send_connection_request(uuid, text)', 'execute'), 'a signed-in caller can send');
select ok(not has_function_privilege('authenticated', 'public.connect_to_member(uuid)', 'execute'), 'connecting by ID is not callable');
select ok(not has_table_privilege('anon', 'public.connection_requests', 'select'), 'a signed-out caller cannot read requests');
select ok(not has_table_privilege('authenticated', 'public.connection_requests', 'insert'), 'no direct insert into requests');
select ok(not has_table_privilege('authenticated', 'public.connection_requests', 'update'), 'no direct update of requests');
select ok(not has_table_privilege('authenticated', 'public.connection_requests', 'delete'), 'no direct delete from requests');

create function pg_temp.act_as(p_id text, p_anonymous boolean default false) returns void language sql as $$
  select set_config(
    'request.jwt.claims',
    json_build_object('sub', p_id, 'role', 'authenticated', 'is_anonymous', p_anonymous)::text,
    true
  );
$$;

set local role authenticated;

select pg_temp.act_as('cccccccc-0000-0000-0000-000000000004', true);
select throws_ok($$select * from public.send_connection_request('cccccccc-0000-0000-0000-000000000001', null)$$, '42501', null, 'a guest cannot send');
select throws_ok($$select public.withdraw_connection_request('cccccccc-0000-0000-0000-000000000001')$$, '42501', null, 'a guest cannot withdraw');
select throws_ok($$select * from public.accept_connection_request('cccccccc-0000-0000-0000-000000000001')$$, '42501', null, 'a guest cannot accept');
select throws_ok($$select public.ignore_connection_request('cccccccc-0000-0000-0000-000000000001')$$, '42501', null, 'a guest cannot ignore');
select throws_ok($$select public.restore_connection_request('cccccccc-0000-0000-0000-000000000001')$$, '42501', null, 'a guest cannot restore');
select throws_ok($$select public.my_connection_requests()$$, '42501', null, 'a guest cannot list');

select pg_temp.act_as('cccccccc-0000-0000-0000-000000000001');
select throws_ok($$select * from public.send_connection_request('cccccccc-0000-0000-0000-000000000001', null)$$, 'AN422', null, 'asking yourself is invalid');
select throws_ok($$select * from public.send_connection_request('cccccccc-0000-0000-0000-0000000000ff', null)$$, 'P0002', null, 'an unknown member is not found');
select throws_ok(
  $$select * from public.send_connection_request('cccccccc-0000-0000-0000-000000000002', repeat('x', 201))$$,
  'AN422', null, 'a note over 200 characters is invalid'
);
select row_eq(
  $$select state from public.send_connection_request('cccccccc-0000-0000-0000-000000000002', '  Met you at the Compose meetup.  ')$$,
  row('REQUEST_SENT'::text),
  'a member sends a request'
);
select throws_ok(
  $$select * from public.send_connection_request('cccccccc-0000-0000-0000-000000000002', null)$$,
  '23505', null, 'asking twice is a conflict'
);
select is(
  (select r.note from public.connection_requests r where r.recipient_id = 'cccccccc-0000-0000-0000-000000000002'),
  'Met you at the Compose meetup.',
  'the note is trimmed'
);
select is(
  (select count(*)::integer from public.connection_requests),
  1,
  'the sender sees their own request'
);
select is(
  (select public.my_connection_requests() ->> 'sentCount'), '1', 'the sender counts one sent request'
);
select is(
  (select jsonb_array_length(public.my_connection_requests() -> 'received')), 0, 'the sender has nothing received'
);

select row_eq(
  $$select state from public.send_connection_request('cccccccc-0000-0000-0000-000000000003', '   ')$$,
  row('REQUEST_SENT'::text),
  'a blank note still sends'
);
select is(
  (select r.note from public.connection_requests r where r.recipient_id = 'cccccccc-0000-0000-0000-000000000003'),
  null,
  'a blank note is stored as null'
);

select pg_temp.act_as('cccccccc-0000-0000-0000-000000000002');
select is(
  (select count(*)::integer from public.notifications where type = 'CONNECTION_REQUEST'),
  1,
  'the recipient got one notification'
);
select is(
  (select n.title || '|' || n.body || '|' || (n.target ->> 'type') || '|' || (n.target ->> 'id') from public.notifications n where n.type = 'CONNECTION_REQUEST'),
  'Amina wants to connect|Met you at the Compose meetup.|MEMBER|cccccccc-0000-0000-0000-000000000001',
  'the notification names the sender, shows the note and targets the sender'
);
select is(
  (select public.my_connection_requests() #>> '{received,0,memberId}'),
  'cccccccc-0000-0000-0000-000000000001',
  'the recipient lists the request'
);
select is(
  (select public.my_connection_requests() #>> '{received,0,sharedTopics}'),
  (select jsonb_agg(t.name order by t.name)::text from public.topics t where t.id in ('top_compose', 'top_kotlin')),
  'shared topics are the names both follow, in name order'
);

select pg_temp.act_as('cccccccc-0000-0000-0000-000000000003');
select is(
  (select public.my_connection_requests() #>> '{received,0,note}'), null, 'a request without a note lists a null note'
);
select is(
  (select public.my_connection_requests() #>> '{received,0,sharedTopics}'),
  '["' || (select name from public.topics where id = 'top_compose') || '"]',
  'one shared topic'
);
select lives_ok(
  $$select public.ignore_connection_request('cccccccc-0000-0000-0000-000000000001')$$,
  'the recipient ignores a request'
);
select is(
  (select jsonb_array_length(public.my_connection_requests() -> 'received')), 0, 'an ignored request leaves the recipient list'
);
select throws_ok(
  $$select public.ignore_connection_request('cccccccc-0000-0000-0000-000000000001')$$,
  'P0002', null, 'ignoring an ignored request is not found'
);
select is(
  (select public.restore_connection_request('cccccccc-0000-0000-0000-000000000001')), true, 'undo restores it'
);
select throws_ok(
  $$select public.restore_connection_request('cccccccc-0000-0000-0000-000000000001')$$,
  'P0002', null, 'restoring a pending request is not found'
);
select throws_ok(
  $$select public.withdraw_connection_request('cccccccc-0000-0000-0000-000000000001')$$,
  'P0002', null, 'a recipient cannot withdraw'
);

select pg_temp.act_as('cccccccc-0000-0000-0000-000000000001');
select is(
  (select public.withdraw_connection_request('cccccccc-0000-0000-0000-000000000003')), true, 'the sender withdraws'
);
select throws_ok(
  $$select public.withdraw_connection_request('cccccccc-0000-0000-0000-000000000003')$$,
  'P0002', null, 'withdrawing twice is not found'
);
reset role;
select is_empty(
  $$select 1 from public.notifications where member_id = 'cccccccc-0000-0000-0000-000000000003' and type = 'CONNECTION_REQUEST'$$,
  'withdrawing deletes the unread notification'
);
set local role authenticated;
select pg_temp.act_as('cccccccc-0000-0000-0000-000000000001');

select pg_temp.act_as('cccccccc-0000-0000-0000-000000000002');
select throws_ok(
  $$select * from public.accept_connection_request('cccccccc-0000-0000-0000-000000000003')$$,
  'P0002', null, 'accepting a request that does not exist is not found'
);
select row_eq(
  $$select member_id from public.accept_connection_request('cccccccc-0000-0000-0000-000000000001')$$,
  row('cccccccc-0000-0000-0000-000000000001'::uuid),
  'the recipient accepts'
);
select is(
  (select count(*)::integer from public.connections), 1, 'accepting connects the two'
);
select is(
  (select count(*)::integer from public.connection_requests), 0, 'accepting removes the request'
);
select throws_ok(
  $$select * from public.send_connection_request('cccccccc-0000-0000-0000-000000000001', null)$$,
  '23505', null, 'asking a connection is a conflict'
);

select pg_temp.act_as('cccccccc-0000-0000-0000-000000000003');
select lives_ok(
  $$select * from public.send_connection_request('cccccccc-0000-0000-0000-000000000005', null)$$,
  'a request to a member who will ask back'
);
select pg_temp.act_as('cccccccc-0000-0000-0000-000000000005');
select row_eq(
  $$select state from public.send_connection_request('cccccccc-0000-0000-0000-000000000003', null)$$,
  row('CONNECTED'::text),
  'asking someone who already asked you connects the two'
);
select is(
  (select count(*)::integer from public.connection_requests), 0, 'the reverse request is gone'
);

reset role;
select pg_temp.act_as('cccccccc-0000-0000-0000-000000000003');
insert into public.connection_requests (requester_id, recipient_id, status)
values ('cccccccc-0000-0000-0000-000000000002', 'cccccccc-0000-0000-0000-000000000003', 'IGNORED');
set local role authenticated;
select row_eq(
  $$select state from public.send_connection_request('cccccccc-0000-0000-0000-000000000002', null)$$,
  row('CONNECTED'::text),
  'an ignored reverse request also connects the two'
);

reset role;
delete from public.connections;
delete from public.connection_requests;
insert into public.connection_requests (requester_id, recipient_id, status, created_at)
values
  ('cccccccc-0000-0000-0000-000000000001', 'cccccccc-0000-0000-0000-000000000003', 'PENDING', now() - interval '2 days'),
  ('cccccccc-0000-0000-0000-000000000002', 'cccccccc-0000-0000-0000-000000000003', 'PENDING', now() - interval '1 day'),
  ('cccccccc-0000-0000-0000-000000000005', 'cccccccc-0000-0000-0000-000000000003', 'IGNORED', now()),
  ('cccccccc-0000-0000-0000-000000000003', 'cccccccc-0000-0000-0000-000000000002', 'PENDING', now());
set local role authenticated;

select pg_temp.act_as('cccccccc-0000-0000-0000-000000000003');
select is(
  (select jsonb_path_query_array(public.my_connection_requests() -> 'received', '$[*].memberId')::text),
  '["cccccccc-0000-0000-0000-000000000002", "cccccccc-0000-0000-0000-000000000001"]',
  'received requests are newest first and leave out ignored ones'
);
select is(
  (select public.my_connection_requests() ->> 'sentCount'), '1', 'sent count covers requests the viewer sent'
);

select pg_temp.act_as('cccccccc-0000-0000-0000-000000000005');
select is(
  (select public.my_connection_requests() ->> 'sentCount'), '1', 'an ignored request still counts as sent'
);
select is(
  (select count(*)::integer from public.connection_requests where requester_id = 'cccccccc-0000-0000-0000-000000000005' and status = 'IGNORED'),
  1,
  'the sender still sees their ignored request'
);

select pg_temp.act_as('cccccccc-0000-0000-0000-000000000003');
select row_eq(
  $$select member_id from public.accept_connection_request('cccccccc-0000-0000-0000-000000000005')$$,
  row('cccccccc-0000-0000-0000-000000000005'::uuid),
  'an ignored request can still be accepted'
);

select pg_temp.act_as('cccccccc-0000-0000-0000-000000000001');
create temp table amina_code as select public.my_connection_code() as payload;
grant select on amina_code to authenticated;
select pg_temp.act_as('cccccccc-0000-0000-0000-000000000003');
select lives_ok($$select * from public.connect_by_code((select payload from amina_code))$$, 'a scan connects at once');
select is(
  (select count(*)::integer from public.connection_requests where requester_id = 'cccccccc-0000-0000-0000-000000000001'),
  0,
  'a scan clears the request between the two'
);

select * from finish();

rollback;
