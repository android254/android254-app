begin;

create extension if not exists pgtap with schema extensions;

select plan(34);

insert into auth.users (id, instance_id, aud, role, email, raw_app_meta_data, raw_user_meta_data, is_anonymous, created_at, updated_at)
values
  (
    '11111111-1111-1111-1111-111111111111', '00000000-0000-0000-0000-000000000000', 'authenticated', 'authenticated',
    'wanjiru@example.com', '{"provider": "github", "providers": ["github"]}',
    '{"full_name": "Wanjiru Kamau", "user_name": "wkamau"}', false, now(), now()
  ),
  (
    '22222222-2222-2222-2222-222222222222', '00000000-0000-0000-0000-000000000000', 'authenticated', 'authenticated',
    'amina@example.com', '{"provider": "github", "providers": ["github"]}',
    '{"full_name": "Amina Odhiambo", "user_name": "amina"}', false, now(), now()
  ),
  (
    '33333333-3333-3333-3333-333333333333', '00000000-0000-0000-0000-000000000000', 'authenticated', 'authenticated',
    null, '{"provider": "anonymous", "providers": ["anonymous"]}', '{}', true, now(), now()
  );

update public.members set home_chapter_id = 'chp_nairobi'
where id in ('11111111-1111-1111-1111-111111111111', '22222222-2222-2222-2222-222222222222');

insert into public.member_badges (member_id, badge_id) values
  ('22222222-2222-2222-2222-222222222222', 'first_meetup');

-- Wanjiru creates topics

set local role authenticated;
select set_config('request.jwt.claims', '{"sub": "11111111-1111-1111-1111-111111111111", "role": "authenticated", "is_anonymous": false}', true);

select lives_ok(
  $$select public.set_my_topics(array['top_compose'], array['  Ktor   plugins ', 'ktor plugins', 'JETPACK compose'])$$,
  'a member saves listed and new topics together'
);

select results_eq(
  $$select t.name, t.is_custom from public.member_topics mt join public.topics t on t.id = mt.topic_id
    where mt.member_id = '11111111-1111-1111-1111-111111111111' order by t.name$$,
  $$values ('Jetpack Compose'::text, false), ('Ktor plugins'::text, true)$$,
  'names are tidied, repeated names become one topic, and a listed name picks the listed topic'
);

select throws_ok($$select public.set_my_topics('{}', array['a'])$$, 'AN422', 'A topic name is 2 to 30 characters.', 'a 1-character name is rejected');
select throws_ok($$select public.set_my_topics('{}', array[repeat('a', 31)])$$, 'AN422', 'A topic name is 2 to 30 characters.', 'a 31-character name is rejected');
select lives_ok($$select public.set_my_topics(array['top_compose'], array['Ktor plugins', repeat('a', 30)])$$, 'a 30-character name is allowed');
select throws_ok($$select public.set_my_topics('{}', array['!!!'])$$, 'AN422', 'Use letters or numbers in a topic name.', 'a name without letters or digits is rejected');
select throws_ok($$select public.set_my_topics('{}', array[U&'Kot\202Elin'])$$, 'AN422', 'Use letters or numbers in a topic name.', 'hidden characters are rejected');
select throws_ok($$select public.set_my_topics('{}', array['https://spam.example'])$$, 'AN422', 'A topic name cannot be a link.', 'a link is rejected');
select throws_ok($$select public.set_my_topics('{}', array['buy-now.com'])$$, 'AN422', 'A topic name cannot be a link.', 'a .com address is rejected');
select lives_ok($$select public.set_my_topics(array['top_compose'], array['Ktor plugins', 'Node.js', 'ASP.NET', 'Socket.io'])$$, 'names with a dot are allowed');

select throws_ok(
  $$select public.set_my_topics('{}', (select array_agg('Topic ' || n) from generate_series(1, 11) as n))$$,
  'AN422', 'You can have up to 10 topics of your own.', 'an 11th created topic is rejected'
);

select is(
  (select count(*)::integer from public.member_topics where member_id = '11111111-1111-1111-1111-111111111111'),
  5,
  'a rejected save leaves the topics as they were'
);

select throws_ok(
  $$select public.set_my_topics((select array_agg('top_' || n) from generate_series(1, 51) as n))$$,
  'AN422', 'Pick at most 50 topics.', 'a 51st topic is rejected'
);

select throws_ok($$insert into public.topics (id, name, is_custom) values ('top_x', 'X', true)$$, '42501', null, 'a member cannot insert a topic directly');
select throws_ok(
  $$insert into public.member_topics (member_id, topic_id) values ('11111111-1111-1111-1111-111111111111', 'top_kmp')$$,
  '42501', null, 'a member cannot skip set_my_topics'
);

-- Amina shares one of them

select set_config('request.jwt.claims', '{"sub": "22222222-2222-2222-2222-222222222222", "role": "authenticated", "is_anonymous": false}', true);

select lives_ok($$select public.set_my_topics(array['top_compose'], array['KTOR PLUGINS'])$$, 'another member types the same name in capitals');
select is((select count(*)::integer from public.topics where name_key = 'ktor plugins'), 1, 'both members share one topic');

select set_config('request.jwt.claims', '{"sub": "11111111-1111-1111-1111-111111111111", "role": "authenticated", "is_anonymous": false}', true);

select lives_ok($$select public.set_my_topics(array['top_compose'])$$, 'the old request, with only topic IDs, still works');
select is((select count(*)::integer from public.topics where name_key = 'node.js'), 0, 'a created topic nobody has is deleted');
select is((select count(*)::integer from public.topics where name_key = 'ktor plugins'), 1, 'a created topic someone else has stays');

select is_empty(
  $$select t.topic_id from public.chapter_trending_topics('chp_nairobi') t
    join public.topics p on p.id = t.topic_id where p.is_custom$$,
  'created topics do not trend'
);

-- Profile fields and search

select lives_ok(
  $$update public.members set location = 'Nairobi', show_in_network = false, open_to_collaborate = true, accepts_mentees = true
    where id = '11111111-1111-1111-1111-111111111111'$$,
  'a member sets their location and visibility'
);
select is((select count(*)::integer from public.search_members('wanj', 20, 0) where id in ('11111111-1111-1111-1111-111111111111', '22222222-2222-2222-2222-222222222222')), 1, 'a hidden member still finds themselves');

select set_config('request.jwt.claims', '{"sub": "22222222-2222-2222-2222-222222222222", "role": "authenticated", "is_anonymous": false}', true);
select is((select count(*)::integer from public.search_members('wanj', 20, 0) where id in ('11111111-1111-1111-1111-111111111111', '22222222-2222-2222-2222-222222222222')), 0, 'a hidden member is not found by others');

-- Badges

select is((select count(*)::integer from public.badges), 6, 'members see the six active badges');
select is((select count(*)::integer from public.badges where id = 'early_adopter'), 0, 'Early adopter is turned off');
select is((select count(*)::integer from public.member_badges), 1, 'a member sees the badge they earned');
select throws_ok(
  $$insert into public.member_badges (member_id, badge_id) values ('22222222-2222-2222-2222-222222222222', 'mentor')$$,
  '42501', null, 'a member cannot award themselves a badge'
);

select set_config('request.jwt.claims', '{"sub": "11111111-1111-1111-1111-111111111111", "role": "authenticated", "is_anonymous": false}', true);
select is((select count(*)::integer from public.member_badges), 0, 'a member does not see other members'' badges');

-- Guests and the public

select set_config('request.jwt.claims', '{"sub": "33333333-3333-3333-3333-333333333333", "role": "authenticated", "is_anonymous": true}', true);
select throws_ok($$select public.set_my_topics('{}', array['Guest topic'])$$, '42501', null, 'a guest cannot create a topic');
select is((select count(*)::integer from public.topics where is_custom), 0, 'a guest cannot see created topics');

reset role;
set local role anon;
select set_config('request.jwt.claims', '{"role": "anon"}', true);
select is((select count(*)::integer from public.topics where is_custom), 0, 'the public cannot see created topics');
select throws_ok($$select count(*) from public.badges$$, '42501', null, 'the public cannot read badges');

reset role;

delete from auth.users where id = '22222222-2222-2222-2222-222222222222';
select is((select count(*)::integer from public.topics where is_custom), 0, 'deleting the last member who has a created topic deletes it');

select * from finish();

rollback;
