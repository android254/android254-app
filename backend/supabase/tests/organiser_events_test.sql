begin;

create extension if not exists pgtap with schema extensions;

select plan(55);

insert into auth.users (id, instance_id, aud, role, email, raw_app_meta_data, raw_user_meta_data, is_anonymous, created_at, updated_at)
select
  id::uuid, '00000000-0000-0000-0000-000000000000', 'authenticated', 'authenticated', handle || '@example.com',
  '{"provider": "github", "providers": ["github"]}', json_build_object('full_name', handle, 'user_name', handle), false, now(), now()
from (values
  ('eeeeeeee-0000-0000-0000-000000000001', 'oe-asha'),
  ('eeeeeeee-0000-0000-0000-000000000002', 'oe-baraka'),
  ('eeeeeeee-0000-0000-0000-000000000003', 'oe-chebet'),
  ('eeeeeeee-0000-0000-0000-000000000004', 'oe-daudi'),
  ('eeeeeeee-0000-0000-0000-000000000005', 'oe-esther')
) as people (id, handle);

delete from public.organisers;
insert into public.organisers (member_id) values
  ('eeeeeeee-0000-0000-0000-000000000001'),
  ('eeeeeeee-0000-0000-0000-000000000002'),
  ('eeeeeeee-0000-0000-0000-000000000003');

update public.members set home_chapter_id = null;
update public.members set home_chapter_id = 'chp_nairobi'
where id in (
  'eeeeeeee-0000-0000-0000-000000000001', 'eeeeeeee-0000-0000-0000-000000000004', 'eeeeeeee-0000-0000-0000-000000000005'
);

insert into public.topics (id, name, is_custom) values ('oe_custom', 'Oe custom topic', true);

create function pg_temp.act_as(p_handle text) returns void language sql as $$
  select set_config(
    'request.jwt.claims',
    json_build_object('sub', 'eeeeeeee-0000-0000-0000-00000000000' || p_handle, 'role', 'authenticated', 'is_anonymous', false)::text,
    true
  );
$$;

create function pg_temp.meetup(p_changes jsonb default '{}') returns jsonb language sql as $$
  select jsonb_build_object(
    'title', 'Compose night', 'description', 'An evening of Compose.', 'chapterId', 'chp_nairobi',
    'startsAt', now() + interval '10 days', 'endsAt', now() + interval '10 days 3 hours',
    'locationType', 'IN_PERSON', 'newVenue', '{"name": "Oe Hall", "address": "Kilimani, Nairobi"}'::jsonb,
    'capacity', 1, 'topicIds', '["top_compose"]'::jsonb,
    'organiserIds', '["eeeeeeee-0000-0000-0000-000000000002"]'::jsonb
  ) || p_changes;
$$;

create temporary table made (name text primary key, id text);
grant all on made to authenticated, anon;

select ok(not has_function_privilege('anon', 'public.save_event(text, jsonb)', 'execute'), 'a signed-out caller cannot save a meetup');
select ok(not has_function_privilege('authenticated', 'public.managed_event_for_update(text)', 'execute'), 'the lock helper is internal');
select ok(not has_table_privilege('authenticated', 'public.events', 'insert'), 'no direct insert into events');
select ok(not has_table_privilege('authenticated', 'public.event_organisers', 'select'), 'no direct read of event_organisers');

set local role authenticated;

select pg_temp.act_as('4');
select throws_ok($$select public.save_event(null, pg_temp.meetup())$$, '42501', null, 'a member who is not an organiser cannot create a meetup');
select throws_ok($$select * from public.organiser_team()$$, '42501', null, 'nor see the team');

select pg_temp.act_as('1');
select results_eq(
  $$select github_handle from public.organiser_team()$$, $$values ('oe-asha'), ('oe-baraka'), ('oe-chebet')$$,
  'an organiser sees the team to pick from'
);
select lives_ok($$insert into made select 'main', public.save_event(null, pg_temp.meetup())$$, 'an organiser creates a meetup');
select results_eq(
  $$select status, capacity from public.events where id = (select id from made where name = 'main')$$,
  $$values ('DRAFT', 1)$$, 'it starts as a draft'
);
select results_eq(
  $$select github_handle from public.event_organiser_summaries(array[(select id from made where name = 'main')])$$,
  $$values ('oe-asha'), ('oe-baraka')$$, 'with its creator first, then the organisers they picked'
);
select results_eq(
  $$select topic_id from public.event_topics where event_id = (select id from made where name = 'main')$$,
  $$values ('top_compose')$$, 'and its topics'
);
select lives_ok($$insert into made select 'second', public.save_event(null, pg_temp.meetup('{"capacity": null}'))$$, 'a second meetup');
select is(
  (select count(*)::integer from public.venues where name = 'Oe Hall'), 1, 'the same new venue is only added once'
);

select throws_ok($$select public.save_event(null, pg_temp.meetup('{"title": " "}'))$$, 'AN422', null, 'a title is needed');
select throws_ok(
  $$select public.save_event(null, pg_temp.meetup(jsonb_build_object('startsAt', now() - interval '1 day')))$$,
  'AN422', null, 'the start cannot be in the past'
);
select throws_ok(
  $$select public.save_event(null, pg_temp.meetup(jsonb_build_object('endsAt', now() + interval '9 days')))$$,
  'AN422', null, 'the end comes after the start'
);
select throws_ok($$select public.save_event(null, pg_temp.meetup('{"startsAt": "soon"}'))$$, 'AN422', null, 'a date has to be a date');
select throws_ok($$select public.save_event(null, pg_temp.meetup('{"capacity": 0}'))$$, 'AN422', null, 'at least one seat');
select throws_ok(
  $$select public.save_event(null, pg_temp.meetup('{"locationType": "ONLINE", "joinUrl": "javascript:alert(1)"}'))$$,
  'AN422', null, 'an online meetup needs an https link'
);
select throws_ok($$select public.save_event(null, pg_temp.meetup('{"topicIds": ["oe_custom"]}'))$$, 'AN422', null, 'only topics from our list');
select throws_ok(
  $$select public.save_event(null, pg_temp.meetup('{"organiserIds": ["eeeeeeee-0000-0000-0000-000000000004"]}'))$$,
  'AN422', null, 'only organisers can be picked'
);

select pg_temp.act_as('2');
select ok(public.manages_event((select id from made where name = 'main')), 'a picked organiser manages the meetup');
select lives_ok(
  $$select public.save_event((select id from made where name = 'main'), pg_temp.meetup('{"title": "Compose evening", "organiserIds": []}'))$$,
  'and can edit it'
);
select results_eq(
  $$select github_handle from public.event_organiser_summaries(array[(select id from made where name = 'main')])$$,
  $$values ('oe-asha'), ('oe-baraka')$$, 'the creator and the person saving always stay on'
);

select pg_temp.act_as('3');
select is_empty($$select 1 from public.events where id = (select id from made where name = 'main')$$, 'another organiser cannot see the draft');
select throws_ok(
  $$select public.save_event((select id from made where name = 'main'), pg_temp.meetup())$$, 'P0002', null, 'nor edit it'
);
select ok(
  not (select id from made where name = 'main') in (select public.managed_event_ids()), 'and it is not in their list'
);

select pg_temp.act_as('4');
select is_empty($$select 1 from public.events where id = (select id from made where name = 'main')$$, 'members cannot see a draft');
select is_empty($$select 1 from public.event_topics where event_id = (select id from made where name = 'main')$$, 'nor its topics');
select is_empty(
  $$select 1 from public.event_organiser_summaries(array[(select id from made where name = 'main')])$$, 'nor its organisers'
);
select throws_ok($$select public.rsvp_to_event((select id from made where name = 'main'))$$, 'P0002', null, 'nor RSVP to it');

select pg_temp.act_as('1');
select throws_ok($$select public.announce_event((select id from made where name = 'main'))$$, '23505', null, 'a draft cannot be announced');
select throws_ok($$select public.cancel_event((select id from made where name = 'main'))$$, '23505', null, 'nor cancelled');
select lives_ok($$select public.publish_event((select id from made where name = 'main'))$$, 'the organiser publishes it');
select throws_ok($$select public.publish_event((select id from made where name = 'main'))$$, '23505', null, 'only once');

select pg_temp.act_as('3');
select throws_ok(
  $$select public.cancel_event((select id from made where name = 'main'))$$, '42501', null,
  'an organiser who was not picked cannot cancel it'
);

select pg_temp.act_as('4');
select isnt_empty($$select 1 from public.events where id = (select id from made where name = 'main')$$, 'members see it once published');
select lives_ok($$select public.rsvp_to_event((select id from made where name = 'main'))$$, 'and can RSVP');
select pg_temp.act_as('5');
select lives_ok($$select public.rsvp_to_event((select id from made where name = 'main'))$$, 'the next one waits');

select pg_temp.act_as('1');
select is(public.announce_event((select id from made where name = 'main')), 2, 'announcing tells the chapter, not the announcer');
select throws_ok($$select public.announce_event((select id from made where name = 'main'))$$, '23505', null, 'only once');
select throws_ok(
  $$select public.remove_event((select id from made where name = 'main'))$$, '23505', null, 'it cannot be removed once people have RSVP''d'
);
select lives_ok(
  $$select public.save_event((select id from made where name = 'main'), pg_temp.meetup('{"capacity": 2}'))$$, 'more seats are added'
);
select throws_ok(
  $$select public.save_event((select id from made where name = 'main'), pg_temp.meetup('{"capacity": 1}'))$$,
  'AN422', null, 'but not fewer than the people going'
);
reset role;
select is(
  (select count(*)::integer from public.rsvps where event_id = (select id from made where name = 'main') and status = 'GOING'),
  2, 'the waitlist fills the new seat'
);
select results_eq(
  $$select distinct title, body from public.notifications where type = 'EVENT_ANNOUNCED' and title like 'Compose%'$$,
  $$select 'Compose evening', format(
      'New meetup on %s at %s, at Oe Hall. RSVP to save your spot.',
      public.event_day_text(now() + interval '10 days'), public.event_time_text(now() + interval '10 days')
    )$$,
  'the announcement has the meetup''s name, then when and where it is'
);
insert into public.notification_settings (member_id, events) values ('eeeeeeee-0000-0000-0000-000000000004', false);
select ok(
  not public.wants_push('eeeeeeee-0000-0000-0000-000000000004', 'EVENT_ANNOUNCED'),
  'turning event pushes off covers announcements'
);
set local role authenticated;

select pg_temp.act_as('2');
select lives_ok($$select public.cancel_event((select id from made where name = 'main'))$$, 'a picked organiser cancels it');
select throws_ok(
  $$select public.save_event((select id from made where name = 'main'), pg_temp.meetup())$$, '23505', null,
  'a cancelled meetup cannot be edited'
);
reset role;
select is(
  (select count(*)::integer from public.notifications
   where type = 'EVENT_CANCELLED' and target ->> 'id' = (select id from made where name = 'main')),
  2, 'and everyone going is told'
);
set local role authenticated;

select pg_temp.act_as('1');
select lives_ok($$select public.publish_event((select id from made where name = 'second'))$$, 'the second meetup is published');
select lives_ok($$select public.announce_event((select id from made where name = 'second'))$$, 'and announced');
select lives_ok($$select public.remove_event((select id from made where name = 'second'))$$, 'and removed while nobody has RSVP''d');
reset role;
select is_empty(
  $$select 1 from public.notifications where target ->> 'id' = (select id from made where name = 'second')$$,
  'its announcement goes too'
);

delete from public.organisers where member_id in ('eeeeeeee-0000-0000-0000-000000000001', 'eeeeeeee-0000-0000-0000-000000000002');
set local role authenticated;
select pg_temp.act_as('3');
select ok(public.manages_event((select id from made where name = 'main')), 'any organiser takes over once its own have left the team');
reset role;

select * from finish();
rollback;
