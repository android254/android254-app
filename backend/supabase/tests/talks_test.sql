begin;

create extension if not exists pgtap with schema extensions;

select plan(82);

insert into auth.users (id, instance_id, aud, role, email, raw_app_meta_data, raw_user_meta_data, is_anonymous, created_at, updated_at)
values
  ('cccccccc-0000-0000-0000-000000000001', '00000000-0000-0000-0000-000000000000', 'authenticated', 'authenticated',
   'amina@example.com', '{"provider": "github", "providers": ["github"]}', '{"full_name": "Amina", "user_name": "amina"}', false, now(), now()),
  ('cccccccc-0000-0000-0000-000000000002', '00000000-0000-0000-0000-000000000000', 'authenticated', 'authenticated',
   'baraka@example.com', '{"provider": "github", "providers": ["github"]}', '{"full_name": "Baraka", "user_name": "baraka"}', false, now(), now()),
  ('cccccccc-0000-0000-0000-000000000003', '00000000-0000-0000-0000-000000000000', 'authenticated', 'authenticated',
   'chebet@example.com', '{"provider": "github", "providers": ["github"]}', '{"full_name": "Chebet", "user_name": "chebet"}', false, now(), now()),
  ('cccccccc-0000-0000-0000-000000000004', '00000000-0000-0000-0000-000000000000', 'authenticated', 'authenticated',
   'dalila@example.com', '{"provider": "github", "providers": ["github"]}', '{"full_name": "Dalila", "user_name": "dalila"}', false, now(), now()),
  ('cccccccc-0000-0000-0000-000000000005', '00000000-0000-0000-0000-000000000000', 'authenticated', 'authenticated',
   'eshe@example.com', '{"provider": "github", "providers": ["github"]}', '{"full_name": "Eshe", "user_name": "eshe"}', false, now(), now()),
  ('cccccccc-0000-0000-0000-000000000006', '00000000-0000-0000-0000-000000000000', 'authenticated', 'authenticated',
   'farida@example.com', '{"provider": "github", "providers": ["github"]}', '{"full_name": "Farida", "user_name": "farida"}', false, now(), now()),
  ('cccccccc-0000-0000-0000-000000000007', '00000000-0000-0000-0000-000000000000', 'authenticated', 'authenticated',
   'gathoni@example.com', '{"provider": "github", "providers": ["github"]}', '{"full_name": "Gathoni", "user_name": "gathoni"}', false, now(), now()),
  ('cccccccc-0000-0000-0000-000000000008', '00000000-0000-0000-0000-000000000000', 'authenticated', 'authenticated',
   'guest@example.com', '{}', '{}', true, now(), now());

select ok(not has_function_privilege('anon', 'public.save_talk_submission(jsonb)', 'execute'), 'a signed-out caller cannot save a talk');
select ok(not has_function_privilege('anon', 'public.invite_panelist(text, uuid, text)', 'execute'), 'a signed-out caller cannot invite');
select ok(has_function_privilege('authenticated', 'public.submit_talk_submission(text)', 'execute'), 'a signed-in caller can submit');
select ok(has_function_privilege('authenticated', 'public.respond_to_panel_invite(text, boolean)', 'execute'), 'a signed-in caller can answer an invite');
select ok(not has_table_privilege('authenticated', 'public.talk_submissions', 'insert'), 'no direct insert into talk_submissions');
select ok(not has_table_privilege('authenticated', 'public.talk_submissions', 'update'), 'no direct update of talk_submissions');
select ok(not has_table_privilege('authenticated', 'public.panel_invites', 'delete'), 'no direct delete from panel_invites');
select ok(not has_table_privilege('anon', 'public.talk_submissions', 'select'), 'a signed-out caller cannot read talks');
select ok(has_table_privilege('authenticated', 'public.panel_invites', 'select'), 'a signed-in caller can read invites');
select ok(not has_function_privilege('anon', 'public.talk_panel_invites(text)', 'execute'), 'a signed-out caller cannot read a panel');
select ok(has_function_privilege('authenticated', 'public.talk_panel_invites(text)', 'execute'), 'a signed-in caller can read a panel');
select is(
  (select closes_at from public.call_for_speakers), '2027-02-10 20:59:00+00'::timestamptz,
  'the call closes on 10 Feb 2027 at 23:59 EAT'
);

create function pg_temp.act_as(p_id text, p_anonymous boolean default false) returns void language sql as $$
  select set_config(
    'request.jwt.claims',
    json_build_object('sub', p_id, 'role', 'authenticated', 'is_anonymous', p_anonymous)::text,
    true
  );
$$;

create function pg_temp.detail_of(p_sql text) returns text language plpgsql as $$
declare
  found_detail text;
begin
  execute p_sql;
  return null;
exception when others then
  get stacked diagnostics found_detail = pg_exception_detail;
  return found_detail;
end;
$$;

set local role authenticated;

select pg_temp.act_as('cccccccc-0000-0000-0000-000000000008', true);
select throws_ok($$select public.save_talk_submission('{"id": "tsb_guest", "format": "LIGHTNING"}')$$, '42501', null, 'a guest cannot save a talk');

select pg_temp.act_as('cccccccc-0000-0000-0000-000000000001');
select lives_ok(
  $$select public.save_talk_submission('{"id": "tsb_one", "format": "FULL_SESSION", "title": "Compose state"}')$$,
  'a draft is created under the ID the app sends'
);
select is((select title from public.talk_submissions where id = 'tsb_one'), 'Compose state', 'the draft keeps its title');
select lives_ok(
  $$select public.save_talk_submission('{"id": "tsb_one", "format": "FULL_SESSION", "title": "Compose state, simply", "topicIds": ["top_compose"]}')$$,
  'the draft is updated'
);
select results_eq(
  $$select title, status from public.talk_submissions where id = 'tsb_one'$$,
  $$values ('Compose state, simply', 'DRAFT')$$,
  'the update changed the same draft'
);
select is((select count(*)::integer from public.talk_submissions), 1, 'one draft exists after two saves');
select throws_ok($$select public.save_talk_submission('{"id": "tsb_bad", "format": "TALK"}')$$, 'AN422', null, 'an unknown format is invalid');
select is(pg_temp.detail_of($$select public.save_talk_submission('{"id": "tsb_bad", "format": "TALK"}')$$), 'format', 'the bad field is named');

select pg_temp.act_as('cccccccc-0000-0000-0000-000000000002');
select throws_ok(
  $$select public.save_talk_submission('{"id": "tsb_one", "format": "FULL_SESSION", "title": "Mine now"}')$$,
  'P0002', null, 'another member cannot overwrite a talk'
);
select throws_ok($$select public.submit_talk_submission('tsb_one')$$, 'P0002', null, 'another member cannot submit a talk');
select is_empty($$select 1 from public.talk_submissions$$, 'another member cannot read a talk');
select is_empty($$select 1 from public.talk_submission_topics$$, 'another member cannot read its topics');

select pg_temp.act_as('cccccccc-0000-0000-0000-000000000001');
select lives_ok(
  $$select public.save_talk_submission('{"id": "tsb_missing", "format": "LIGHTNING"}')$$, 'a bare draft is saved'
);
select is(pg_temp.detail_of($$select public.submit_talk_submission('tsb_missing')$$), 'title', 'the title is the first missing field');
select public.save_talk_submission('{"id": "tsb_missing", "title": "Quick tour"}');
select is(pg_temp.detail_of($$select public.submit_talk_submission('tsb_missing')$$), 'abstract', 'then the abstract');
select public.save_talk_submission('{"id": "tsb_missing", "abstract": "What it is."}');
select is(pg_temp.detail_of($$select public.submit_talk_submission('tsb_missing')$$), 'outline', 'then the outline');
select public.save_talk_submission('{"id": "tsb_missing", "outline": "One\nTwo"}');
select is(pg_temp.detail_of($$select public.submit_talk_submission('tsb_missing')$$), 'level', 'then the level');
select public.save_talk_submission('{"id": "tsb_missing", "level": "BEGINNER"}');
select is(pg_temp.detail_of($$select public.submit_talk_submission('tsb_missing')$$), 'topicIds', 'then the topics');
select public.save_talk_submission('{"id": "tsb_missing", "topicIds": ["top_compose"]}');
select lives_ok($$select public.submit_talk_submission('tsb_missing')$$, 'a complete talk is submitted');
select is(
  (select status from public.talk_submissions where id = 'tsb_missing'), 'SUBMITTED', 'the talk is now submitted'
);
select throws_ok($$select public.submit_talk_submission('tsb_missing')$$, '23505', null, 'submitting twice is a conflict');
select throws_ok(
  $$select public.save_talk_submission('{"id": "tsb_missing", "status": "DRAFT"}')$$,
  '23505', null, 'a submitted talk cannot go back to a draft'
);

select is(
  (select edited_at from public.talk_submissions where id = 'tsb_missing'), null::timestamptz, 'a fresh submission has no edit time'
);
select lives_ok(
  $$select public.save_talk_submission('{"id": "tsb_missing", "title": "Quick tour, revised"}')$$,
  'a submitted talk is edited while the call is open'
);
select results_eq(
  $$select status, edited_at is not null, title from public.talk_submissions where id = 'tsb_missing'$$,
  $$values ('SUBMITTED', true, 'Quick tour, revised')$$,
  'the edit keeps it submitted and sets the edit time'
);
select is(
  pg_temp.detail_of($$select public.save_talk_submission('{"id": "tsb_missing", "abstract": ""}')$$),
  'abstract', 'an edit that empties a submit field is invalid'
);

select lives_ok(
  $$select public.save_talk_submission('{"id": "tsb_panel", "format": "PANEL", "title": "Panels", "abstract": "A.", "outline": "B", "level": "INTERMEDIATE", "topicIds": ["top_compose"]}')$$,
  'a panel draft is saved'
);
select is(pg_temp.detail_of($$select public.submit_talk_submission('tsb_panel')$$), 'panelists', 'a panel with no panelists cannot be submitted');
select lives_ok($$select public.invite_panelist('tsb_panel', 'cccccccc-0000-0000-0000-000000000002', 'PANELIST')$$, 'a panelist is invited');
select is(
  (select expires_at - sent_at from public.panel_invites where member_id = 'cccccccc-0000-0000-0000-000000000002'), interval '7 days',
  'an invite expires 7 days after it is sent'
);
select lives_ok(
  $$select public.save_talk_submission('{"id": "tsb_panel", "format": "PANEL", "title": "Panels, again", "panelists": []}')$$,
  'saving the draft again works'
);
select is((select count(*)::integer from public.panel_invites where submission_id = 'tsb_panel'), 1, 'a save leaves the panelists alone');
select is(pg_temp.detail_of($$select public.submit_talk_submission('tsb_panel')$$), 'panelists', 'one panelist and no moderator is not a panel');
select throws_ok($$select public.invite_panelist('tsb_panel', 'cccccccc-0000-0000-0000-000000000002', 'PANELIST')$$, '23505', null, 'inviting the same member twice is a conflict');
select throws_ok($$select public.invite_panelist('tsb_panel', 'cccccccc-0000-0000-0000-000000000001', 'PANELIST')$$, 'AN422', null, 'you cannot invite yourself');
select throws_ok($$select public.invite_panelist('tsb_panel', 'cccccccc-0000-0000-0000-0000000000ff', 'PANELIST')$$, 'AN422', null, 'an unknown member is invalid');
select throws_ok($$select public.invite_panelist('tsb_one', 'cccccccc-0000-0000-0000-000000000002', 'PANELIST')$$, 'AN422', null, 'a talk that is not a panel takes no invites');
select lives_ok($$select public.invite_panelist('tsb_panel', 'cccccccc-0000-0000-0000-000000000003', 'MODERATOR')$$, 'a moderator is invited');
select lives_ok($$select public.submit_talk_submission('tsb_panel')$$, 'a panel with a moderator and two panelists is submitted');
select lives_ok($$select public.invite_panelist('tsb_panel', 'cccccccc-0000-0000-0000-000000000004', 'PANELIST')$$, 'a third panelist is invited');
select lives_ok($$select public.invite_panelist('tsb_panel', 'cccccccc-0000-0000-0000-000000000005', 'PANELIST')$$, 'a fourth panelist is invited');
select is(
  pg_temp.detail_of($$select public.invite_panelist('tsb_panel', 'cccccccc-0000-0000-0000-000000000006', 'PANELIST')$$),
  'panelists', 'a fifth panelist breaks the panel rule'
);
select is(
  pg_temp.detail_of($$select public.invite_panelist('tsb_panel', 'cccccccc-0000-0000-0000-000000000007', 'MODERATOR')$$),
  'panelists', 'a second moderator breaks the panel rule'
);

select lives_ok(
  $$select public.save_talk_submission('{"id": "tsb_own_mod", "format": "PANEL", "ownRole": "MODERATOR", "title": "Mine"}')$$,
  'a panel led by its submitter is saved'
);
select is(
  pg_temp.detail_of($$select public.invite_panelist('tsb_own_mod', 'cccccccc-0000-0000-0000-000000000002', 'MODERATOR')$$),
  'panelists', 'an invited moderator on top of the submitter breaks the rule'
);
select lives_ok($$select public.invite_panelist('tsb_own_mod', 'cccccccc-0000-0000-0000-000000000002', 'PANELIST')$$, 'a panelist joins a panel led by the submitter');

select is(
  (select count(*)::integer from public.panel_invites where submission_id = 'tsb_panel'), 4,
  'the submitter reads the invites on their own panel'
);
select is((select count(*)::integer from public.talk_panel_invites('tsb_panel')), 4, 'the submitter reads the whole panel');

select pg_temp.act_as('cccccccc-0000-0000-0000-000000000002');
select is((select count(*)::integer from public.talk_submissions), 2, 'an invited member reads the panels they are invited to');
select is(
  (select count(*)::integer from public.panel_invites where submission_id = 'tsb_panel'), 1,
  'an invited member reads only their own invite'
);
select is((select count(*)::integer from public.talk_panel_invites('tsb_panel')), 4, 'an invited member reads the whole panel');
select is(
  (select count(*)::integer from public.talk_submission_topics where submission_id = 'tsb_panel'), 1,
  'an invited member reads the topics of the panel'
);

select pg_temp.act_as('cccccccc-0000-0000-0000-000000000007');
select is_empty($$select 1 from public.talk_submissions$$, 'a stranger reads no talks');
select is_empty($$select 1 from public.panel_invites$$, 'a stranger reads no invites');
select is_empty($$select 1 from public.talk_panel_invites('tsb_panel')$$, 'a stranger reads no panel');
select throws_ok($$select public.respond_to_panel_invite('tsb_panel', true)$$, 'P0002', null, 'an uninvited member cannot answer');
select throws_ok($$select public.leave_panel('tsb_panel')$$, 'P0002', null, 'an uninvited member cannot leave');

select pg_temp.act_as('cccccccc-0000-0000-0000-000000000003');
select lives_ok($$select public.respond_to_panel_invite('tsb_panel', true)$$, 'an invite is accepted');
select is(
  (select status from public.panel_invites where member_id = 'cccccccc-0000-0000-0000-000000000003' and submission_id = 'tsb_panel'), 'ACCEPTED', 'the invite is now accepted'
);
select throws_ok($$select public.respond_to_panel_invite('tsb_panel', false)$$, '23505', null, 'an answered invite cannot be answered again');

select pg_temp.act_as('cccccccc-0000-0000-0000-000000000004');
select lives_ok($$select public.leave_panel('tsb_panel')$$, 'a panelist leaves');
select throws_ok($$select public.leave_panel('tsb_panel')$$, 'P0002', null, 'leaving twice is not found');

reset role;
update public.panel_invites set expires_at = now() - interval '1 minute'
where submission_id = 'tsb_panel' and member_id = 'cccccccc-0000-0000-0000-000000000005';
set local role authenticated;

select pg_temp.act_as('cccccccc-0000-0000-0000-000000000005');
select throws_ok($$select public.respond_to_panel_invite('tsb_panel', true)$$, '23505', null, 'an expired invite cannot be answered');

reset role;
update public.call_for_speakers set closes_at = now() - interval '1 day';
set local role authenticated;

select pg_temp.act_as('cccccccc-0000-0000-0000-000000000001');
select throws_ok(
  $$select public.save_talk_submission('{"id": "tsb_missing", "title": "Too late"}')$$,
  '23505', null, 'editing a submitted talk after the close date is a conflict'
);
select lives_ok(
  $$select public.save_talk_submission('{"id": "tsb_one", "title": "Still a draft"}')$$,
  'a draft can still be saved after the close date'
);
select throws_ok($$select public.submit_talk_submission('tsb_one')$$, '23505', null, 'a talk cannot be submitted after the close date');

reset role;

delete from auth.users where id = 'cccccccc-0000-0000-0000-000000000003';
select is_empty(
  $$select 1 from public.panel_invites where member_id = 'cccccccc-0000-0000-0000-000000000003'$$,
  'deleting a member removes their invites'
);
delete from auth.users where id = 'cccccccc-0000-0000-0000-000000000001';
select is_empty(
  $$select 1 from public.talk_submissions where member_id = 'cccccccc-0000-0000-0000-000000000001'$$,
  'deleting a member removes their talks'
);
select is_empty(
  $$select 1 from public.panel_invites where submission_id in ('tsb_panel', 'tsb_own_mod')$$,
  'deleting a member removes the invites on their talks'
);
select is_empty(
  $$select 1 from public.talk_submission_topics where submission_id in ('tsb_one', 'tsb_missing', 'tsb_panel')$$,
  'deleting a member removes the topics of their talks'
);

select * from finish();

rollback;
