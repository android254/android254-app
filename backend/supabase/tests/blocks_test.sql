begin;

create extension if not exists pgtap with schema extensions;

select plan(81);

insert into auth.users (id, instance_id, aud, role, email, raw_app_meta_data, raw_user_meta_data, is_anonymous, created_at, updated_at)
values
  ('cccccccc-0000-0000-0000-000000000001', '00000000-0000-0000-0000-000000000000', 'authenticated', 'authenticated',
   'amina@example.com', '{"provider": "github", "providers": ["github"]}', '{"full_name": "Amina", "user_name": "amina"}', false, now(), now()),
  ('cccccccc-0000-0000-0000-000000000002', '00000000-0000-0000-0000-000000000000', 'authenticated', 'authenticated',
   'baraka@example.com', '{"provider": "github", "providers": ["github"]}', '{"full_name": "Baraka", "user_name": "baraka"}', false, now(), now()),
  ('cccccccc-0000-0000-0000-000000000003', '00000000-0000-0000-0000-000000000000', 'authenticated', 'authenticated',
   'chebet@example.com', '{"provider": "github", "providers": ["github"]}', '{"full_name": "Chebet", "user_name": "chebet"}', false, now(), now()),
  ('cccccccc-0000-0000-0000-000000000004', '00000000-0000-0000-0000-000000000000', 'authenticated', 'authenticated',
   'guest@example.com', '{}', '{}', true, now(), now());

insert into public.member_topics (member_id, topic_id)
values ('cccccccc-0000-0000-0000-000000000001', 'top_compose'), ('cccccccc-0000-0000-0000-000000000002', 'top_compose'), ('cccccccc-0000-0000-0000-000000000003', 'top_compose');

update public.members set accepts_mentees = true where id = 'cccccccc-0000-0000-0000-000000000002';

insert into public.events (id, chapter_id, title, description, starts_at, ends_at, doors_open_at, location_type, join_url)
values ('evt_bl', 'chp_nairobi', 'Block meetup', 'd', '2026-03-10 15:00+00', '2026-03-10 18:00+00', '2026-03-10 14:30+00', 'ONLINE', 'https://example.com/b');

insert into public.speakers (id, name, member_id) values ('spk_bl', 'Baraka', 'cccccccc-0000-0000-0000-000000000002');

insert into public.sessions (id, event_id, title, description, format, starts_at, ends_at)
values ('ses_bl', 'evt_bl', 'Blocked talk', 'd', 'TALK', '2026-03-10 15:30+00', '2026-03-10 16:15+00');

insert into public.session_speakers (session_id, speaker_id, position) values ('ses_bl', 'spk_bl', 0);

insert into public.connections (member_a, member_b) values ('cccccccc-0000-0000-0000-000000000001', 'cccccccc-0000-0000-0000-000000000002');
insert into public.connection_requests (requester_id, recipient_id) values ('cccccccc-0000-0000-0000-000000000001', 'cccccccc-0000-0000-0000-000000000002'), ('cccccccc-0000-0000-0000-000000000002', 'cccccccc-0000-0000-0000-000000000001');

select ok(not has_function_privilege('anon', 'public.is_blocked_between(uuid, uuid)', 'execute'), 'a signed-out caller cannot call is_blocked_between');
select ok(not has_function_privilege('anon', 'public.block_member(uuid)', 'execute'), 'a signed-out caller cannot call block_member');
select ok(not has_function_privilege('anon', 'public.unblock_member(uuid)', 'execute'), 'a signed-out caller cannot call unblock_member');
select ok(not has_function_privilege('anon', 'public.my_blocks()', 'execute'), 'a signed-out caller cannot call my_blocks');
select ok(has_function_privilege('authenticated', 'public.block_member(uuid)', 'execute'), 'a signed-in caller can call block_member');
select ok(has_function_privilege('authenticated', 'public.unblock_member(uuid)', 'execute'), 'a signed-in caller can call unblock_member');
select ok(has_function_privilege('authenticated', 'public.my_blocks()', 'execute'), 'a signed-in caller can call my_blocks');
select ok(not has_table_privilege('anon', 'public.member_blocks', 'select'), 'a signed-out caller cannot read blocks');
select ok(not has_table_privilege('authenticated', 'public.member_blocks', 'insert'), 'no direct insert on blocks');
select ok(not has_table_privilege('authenticated', 'public.member_blocks', 'update'), 'no direct update on blocks');
select ok(not has_table_privilege('authenticated', 'public.member_blocks', 'delete'), 'no direct delete on blocks');

create function pg_temp.act_as(p_id text, p_anonymous boolean default false) returns void language sql as $$
  select set_config(
    'request.jwt.claims',
    json_build_object('sub', p_id, 'role', 'authenticated', 'is_anonymous', p_anonymous)::text,
    true
  );
$$;

create function pg_temp.leaks(p_other uuid) returns text language plpgsql as $$
declare
  found_in text[] := '{}';
begin
  if exists (select 1 from public.member_directory(null, null, null, 0, 100) d where d.member_id = p_other) then
    found_in := array_append(found_in, 'directory');
  end if;
  if exists (select 1 from public.suggested_members(10) s where s.member_id = p_other) then
    found_in := array_append(found_in, 'suggested');
  end if;
  if exists (select 1 from public.search_members('', 100, 0) s where s.id = p_other) then
    found_in := array_append(found_in, 'search');
  end if;
  if exists (select 1 from public.members m where m.id = p_other) then
    found_in := array_append(found_in, 'members');
  end if;
  if exists (select 1 from public.member_talks(p_other)) then
    found_in := array_append(found_in, 'talks');
  end if;
  if exists (
    select 1 from jsonb_array_elements(public.my_network() -> 'members') e where (e ->> 'memberId')::uuid = p_other
  ) then
    found_in := array_append(found_in, 'network');
  end if;
  if exists (
    select 1 from jsonb_array_elements(public.my_connection_requests() -> 'received') e where (e ->> 'memberId')::uuid = p_other
  ) then
    found_in := array_append(found_in, 'requests');
  end if;
  return array_to_string(found_in, ',');
end;
$$;
grant execute on function pg_temp.leaks(uuid) to authenticated;

select pg_temp.act_as('cccccccc-0000-0000-0000-000000000002');
create temp table baraka_code as select public.my_connection_code() as payload;
grant select on baraka_code to authenticated;
select pg_temp.act_as('cccccccc-0000-0000-0000-000000000001');
create temp table amina_code as select public.my_connection_code() as payload;
grant select on amina_code to authenticated;

set local role authenticated;

select pg_temp.act_as('cccccccc-0000-0000-0000-000000000004', true);
select throws_ok($$select public.block_member('cccccccc-0000-0000-0000-000000000001')$$, '42501', null, 'a guest cannot block');
select throws_ok($$select public.unblock_member('cccccccc-0000-0000-0000-000000000001')$$, '42501', null, 'a guest cannot unblock');
select throws_ok($$select * from public.my_blocks()$$, '42501', null, 'a guest cannot list blocks');
select pg_temp.act_as('cccccccc-0000-0000-0000-000000000001');
select isnt(pg_temp.leaks('cccccccc-0000-0000-0000-000000000002'::uuid), '', 'before a block the member is visible');
select throws_ok($$select public.block_member('cccccccc-0000-0000-0000-000000000001')$$, 'AN422', null, 'blocking yourself is invalid');
select throws_ok($$select public.block_member('cccccccc-0000-0000-0000-0000000000ff')$$, 'P0002', null, 'blocking an unknown member is not found');
select throws_ok($$select public.unblock_member('cccccccc-0000-0000-0000-000000000002')$$, 'P0002', null, 'unblocking a member you did not block is not found');
select is(public.block_member('cccccccc-0000-0000-0000-000000000002'), true, 'a member blocks another');
select throws_ok($$select public.block_member('cccccccc-0000-0000-0000-000000000002')$$, '23505', null, 'blocking twice is a conflict');
select is((select count(*)::integer from public.my_blocks()), 1, 'the blocker lists one block');
select is((select member_id from public.my_blocks()), 'cccccccc-0000-0000-0000-000000000002'::uuid, 'the list names the blocked member');
reset role;
select is_empty($$select 1 from public.connections where member_a = 'cccccccc-0000-0000-0000-000000000001' or member_b = 'cccccccc-0000-0000-0000-000000000001'$$, 'blocking removes the connection');
select is_empty($$select 1 from public.connection_requests where requester_id in ('cccccccc-0000-0000-0000-000000000001', 'cccccccc-0000-0000-0000-000000000002')$$, 'blocking removes requests both ways');
insert into public.connections (member_a, member_b) values ('cccccccc-0000-0000-0000-000000000001', 'cccccccc-0000-0000-0000-000000000002');
insert into public.connection_requests (requester_id, recipient_id) values ('cccccccc-0000-0000-0000-000000000001', 'cccccccc-0000-0000-0000-000000000002'), ('cccccccc-0000-0000-0000-000000000002', 'cccccccc-0000-0000-0000-000000000001');
set local role authenticated;
select pg_temp.act_as('cccccccc-0000-0000-0000-000000000001');
select is(pg_temp.leaks('cccccccc-0000-0000-0000-000000000002'::uuid), '', 'the blocker sees the blocked member nowhere');
select is((select public.my_connection_requests() ->> 'sentCount'), '0', 'a request to a blocked member is not counted');
select throws_ok($$select * from public.connect_by_code((select payload from baraka_code))$$, 'P0002', null, 'the blocker cannot scan the blocked member');
select throws_ok($$select * from public.send_connection_request('cccccccc-0000-0000-0000-000000000002', null)$$, 'P0002', null, 'the blocker cannot ask the blocked member');
select throws_ok($$select public.request_mentorship('cccccccc-0000-0000-0000-000000000002')$$, 'P0002', null, 'the blocker cannot ask the blocked member for mentorship');
select is((select count(*)::integer from public.members where id = 'cccccccc-0000-0000-0000-000000000001'), 1, 'the blocker still sees themselves');
select pg_temp.act_as('cccccccc-0000-0000-0000-000000000002');
select is(pg_temp.leaks('cccccccc-0000-0000-0000-000000000001'::uuid), '', 'the blocked member sees the blocker nowhere');
select is((select public.my_connection_requests() ->> 'sentCount'), '0', 'a request to a blocker is not counted');
select throws_ok($$select * from public.connect_by_code((select payload from amina_code))$$, 'P0002', null, 'the blocked member cannot scan the blocker');
select throws_ok($$select * from public.send_connection_request('cccccccc-0000-0000-0000-000000000001', null)$$, 'P0002', null, 'the blocked member cannot ask the blocker');
select is((select count(*)::integer from public.members where id = 'cccccccc-0000-0000-0000-000000000002'), 1, 'the blocked member still sees themselves');
select is_empty($$select 1 from public.my_blocks()$$, 'the blocked member has no blocks of their own');
select throws_ok($$select public.unblock_member('cccccccc-0000-0000-0000-000000000001')$$, 'P0002', null, 'only the blocker can unblock');
select pg_temp.act_as('cccccccc-0000-0000-0000-000000000003');
select isnt(pg_temp.leaks('cccccccc-0000-0000-0000-000000000001'::uuid), '', 'a third member still sees the blocker');
select isnt(pg_temp.leaks('cccccccc-0000-0000-0000-000000000002'::uuid), '', 'a third member still sees the blocked member');
reset role;
delete from public.connections;
delete from public.connection_requests;
set local role authenticated;
select pg_temp.act_as('cccccccc-0000-0000-0000-000000000001');
select is(public.unblock_member('cccccccc-0000-0000-0000-000000000002'), true, 'the blocker unblocks');
select throws_ok($$select public.unblock_member('cccccccc-0000-0000-0000-000000000002')$$, 'P0002', null, 'unblocking twice is not found');
select is_empty($$select 1 from public.my_blocks()$$, 'the list is empty after unblocking');
select isnt(pg_temp.leaks('cccccccc-0000-0000-0000-000000000002'::uuid), '', 'unblocking restores visibility to the blocker');
select pg_temp.act_as('cccccccc-0000-0000-0000-000000000002');
select isnt(pg_temp.leaks('cccccccc-0000-0000-0000-000000000001'::uuid), '', 'unblocking restores visibility to the other member');
select is(public.block_member('cccccccc-0000-0000-0000-000000000001'), true, 'the other member can block in turn');
select is(pg_temp.leaks('cccccccc-0000-0000-0000-000000000001'::uuid), '', 'the new blocker sees the other member nowhere');
select throws_ok($$select * from public.send_connection_request('cccccccc-0000-0000-0000-000000000001', null)$$, 'P0002', null, 'the new blocker cannot ask the other member');
select pg_temp.act_as('cccccccc-0000-0000-0000-000000000001');
select is(pg_temp.leaks('cccccccc-0000-0000-0000-000000000002'::uuid), '', 'the newly blocked member sees the blocker nowhere');
select throws_ok($$select * from public.send_connection_request('cccccccc-0000-0000-0000-000000000002', null)$$, 'P0002', null, 'the newly blocked member cannot ask the blocker');
select throws_ok($$select * from public.connect_by_code((select payload from baraka_code))$$, 'P0002', null, 'the newly blocked member cannot scan the blocker');
select pg_temp.act_as('cccccccc-0000-0000-0000-000000000002');
select is(public.unblock_member('cccccccc-0000-0000-0000-000000000001'), true, 'the reverse block is lifted');
select pg_temp.act_as('cccccccc-0000-0000-0000-000000000001');
select isnt(pg_temp.leaks('cccccccc-0000-0000-0000-000000000002'::uuid), '', 'both can see each other again');

reset role;
insert into public.connection_requests (requester_id, recipient_id, note) values ('cccccccc-0000-0000-0000-000000000001', 'cccccccc-0000-0000-0000-000000000002', 'Met at the meetup');
select ok(not has_function_privilege('anon', 'public.report_member(uuid, text)', 'execute'), 'a signed-out caller cannot call report_member');
select ok(has_function_privilege('authenticated', 'public.report_member(uuid, text)', 'execute'), 'a signed-in caller can call report_member');
select ok(not has_table_privilege('anon', 'public.member_reports', 'select'), 'a signed-out caller cannot read reports');
set local role authenticated;
select pg_temp.act_as('cccccccc-0000-0000-0000-000000000004', true);
select throws_ok($$select public.report_member('cccccccc-0000-0000-0000-000000000001', 'SPAM')$$, '42501', null, 'a guest cannot report');
select pg_temp.act_as('cccccccc-0000-0000-0000-000000000001');
select throws_ok($$select public.report_member('cccccccc-0000-0000-0000-000000000001', 'SPAM')$$, 'AN422', null, 'reporting yourself is invalid');
select throws_ok($$select public.report_member('cccccccc-0000-0000-0000-000000000002', 'RUDE')$$, 'AN422', null, 'an unknown reason is invalid');
select throws_ok($$select public.report_member('cccccccc-0000-0000-0000-0000000000ff', 'SPAM')$$, 'P0002', null, 'reporting an unknown member is not found');
select is(public.report_member('cccccccc-0000-0000-0000-000000000002', 'HARASSMENT'), true, 'a member reports another');
select is(public.report_member('cccccccc-0000-0000-0000-000000000003', 'OTHER'), true, 'a member reports a member with no request between them');
reset role;
select is((select reason from public.member_reports where reporter_id = 'cccccccc-0000-0000-0000-000000000001' and reported_id = 'cccccccc-0000-0000-0000-000000000002'), 'HARASSMENT', 'the report stores its reason');
select is((select note from public.member_reports where reporter_id = 'cccccccc-0000-0000-0000-000000000001' and reported_id = 'cccccccc-0000-0000-0000-000000000002'), 'Met at the meetup', 'the report copies the note of the request between them');
select is((select note from public.member_reports where reporter_id = 'cccccccc-0000-0000-0000-000000000001' and reported_id = 'cccccccc-0000-0000-0000-000000000003'), null, 'a report with no request between them has no note');
set local role authenticated;
select pg_temp.act_as('cccccccc-0000-0000-0000-000000000001');
select throws_ok($$select 1 from public.member_reports$$, '42501', null, 'a signed-in member cannot read reports');

create function pg_temp.invite_error(p_id text, p_member uuid) returns text language plpgsql as $$
declare
  msg text;
  det text;
  code text;
begin
  perform public.invite_panelist(p_id, p_member, 'PANELIST');
  return 'no error';
exception when others then
  get stacked diagnostics msg = message_text, det = pg_exception_detail, code = returned_sqlstate;
  return code || '|' || msg || '|' || coalesce(det, '');
end;
$$;
grant execute on function pg_temp.invite_error(text, uuid) to authenticated;

reset role;
insert into public.talk_submissions (id, member_id, title, format, own_role, status)
values
  ('tsb_amina', 'cccccccc-0000-0000-0000-000000000001', 'Amina panel', 'PANEL', 'MODERATOR', 'DRAFT'),
  ('tsb_chebet', 'cccccccc-0000-0000-0000-000000000003', 'Chebet panel', 'PANEL', 'MODERATOR', 'DRAFT');
set local role authenticated;
select pg_temp.act_as('cccccccc-0000-0000-0000-000000000001');
select lives_ok($$select public.invite_panelist('tsb_amina', 'cccccccc-0000-0000-0000-000000000002', 'PANELIST')$$, 'an unblocked member is invited to a panel');
select lives_ok($$select public.invite_panelist('tsb_amina', 'cccccccc-0000-0000-0000-000000000003', 'PANELIST')$$, 'Amina invites Chebet, a pending invite a block should cancel');
select pg_temp.act_as('cccccccc-0000-0000-0000-000000000003');
select lives_ok($$select public.invite_panelist('tsb_chebet', 'cccccccc-0000-0000-0000-000000000001', 'PANELIST')$$, 'an unblocked member is invited to a panel the other way');
select pg_temp.act_as('cccccccc-0000-0000-0000-000000000001');
select is(public.block_member('cccccccc-0000-0000-0000-000000000003'), true, 'Amina blocks Chebet');
select throws_ok($$select public.invite_panelist('tsb_amina', 'cccccccc-0000-0000-0000-000000000003', 'PANELIST')$$, 'AN422', 'No member with that ID.', 'the blocker cannot invite the member they blocked to a panel');
select pg_temp.act_as('cccccccc-0000-0000-0000-000000000003');
select throws_ok($$select public.invite_panelist('tsb_chebet', 'cccccccc-0000-0000-0000-000000000001', 'PANELIST')$$, 'AN422', 'No member with that ID.', 'a blocked member cannot invite the member who blocked them to a panel');
select is(pg_temp.invite_error('tsb_chebet', 'cccccccc-0000-0000-0000-000000000001'), pg_temp.invite_error('tsb_chebet', 'cccccccc-0000-0000-0000-0000000000ff'), 'a blocker looks like an unknown member when inviting to a panel');
select pg_temp.act_as('cccccccc-0000-0000-0000-000000000001');
select is(pg_temp.invite_error('tsb_amina', 'cccccccc-0000-0000-0000-000000000003'), pg_temp.invite_error('tsb_amina', 'cccccccc-0000-0000-0000-0000000000ff'), 'a blocked member looks like an unknown member when invited to a panel');
select throws_ok($$select public.respond_to_panel_invite('tsb_chebet', true)$$, 'P0002', null, 'Amina cannot accept the panel invite Chebet sent before the block');
reset role;
select is_empty($$select 1 from public.panel_invites where (submission_id = 'tsb_amina' and member_id = 'cccccccc-0000-0000-0000-000000000003') or (submission_id = 'tsb_chebet' and member_id = 'cccccccc-0000-0000-0000-000000000001')$$, 'blocking cancels pending panel invites between the pair, both ways');
set local role authenticated;
select pg_temp.act_as('cccccccc-0000-0000-0000-000000000003');
select throws_ok($$select public.respond_to_panel_invite('tsb_amina', true)$$, 'P0002', null, 'Chebet cannot accept the panel invite Amina sent before the block');
select pg_temp.act_as('cccccccc-0000-0000-0000-000000000001');
select is(public.unblock_member('cccccccc-0000-0000-0000-000000000003'), true, 'Amina unblocks Chebet');
select lives_ok($$select public.invite_panelist('tsb_amina', 'cccccccc-0000-0000-0000-000000000003', 'PANELIST')$$, 'once unblocked, the panel invite works again');
select pg_temp.act_as('cccccccc-0000-0000-0000-000000000002');
select lives_ok($$select public.respond_to_panel_invite('tsb_amina', true)$$, 'Baraka accepts the panel invite');
select pg_temp.act_as('cccccccc-0000-0000-0000-000000000001');
select is(public.block_member('cccccccc-0000-0000-0000-000000000002'), true, 'Amina blocks Baraka, who has accepted her panel');
reset role;
select is((select status from public.panel_invites where submission_id = 'tsb_amina' and member_id = 'cccccccc-0000-0000-0000-000000000002'), 'ACCEPTED', 'blocking leaves an accepted panelist on the panel');

select * from finish();

rollback;
