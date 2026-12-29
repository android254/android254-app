begin;

create extension if not exists pgtap with schema extensions;

select plan(26);

select results_eq(
  $$select id from public.chapters order by id$$,
  $$values ('chp_nairobi'::text), ('chp_online'::text)$$,
  'the chapters are Nairobi and Online'
);

insert into public.chapters (id, name, city, kind) values ('chp_test', 'Test', 'Test', 'CITY');

insert into auth.users (id, instance_id, aud, role, email, raw_app_meta_data, raw_user_meta_data, is_anonymous, created_at, updated_at)
values
  (
    '11111111-1111-1111-1111-111111111111', '00000000-0000-0000-0000-000000000000', 'authenticated', 'authenticated',
    'wanjiru@example.com', '{"provider": "github", "providers": ["github"]}',
    '{"full_name": "Wanjiru Kamau", "user_name": "wkamau", "avatar_url": "https://avatars.example/wkamau.png"}', false, now(), now()
  ),
  (
    '22222222-2222-2222-2222-222222222222', '00000000-0000-0000-0000-000000000000', 'authenticated', 'authenticated',
    null, '{"provider": "anonymous", "providers": ["anonymous"]}', '{}', true, now(), now()
  ),
  (
    '33333333-3333-3333-3333-333333333333', '00000000-0000-0000-0000-000000000000', 'authenticated', 'authenticated',
    null, '{"provider": "anonymous", "providers": ["anonymous"]}', '{}', true, now(), now()
  );

select results_eq(
  $$select display_name, github_handle, avatar_url from public.members where id = '11111111-1111-1111-1111-111111111111'$$,
  $$values ('Wanjiru Kamau'::text, 'wkamau'::text, 'https://avatars.example/wkamau.png'::text)$$,
  'a GitHub sign-up creates a member from the GitHub profile'
);

select is(
  (select links from public.members where id = '11111111-1111-1111-1111-111111111111'),
  '[{"type": "GITHUB", "url": "https://github.com/wkamau"}]'::jsonb,
  'a GitHub member starts with their GitHub link'
);

select is(
  (select joined_on from public.members where id = '11111111-1111-1111-1111-111111111111'),
  current_date,
  'a new member joined today'
);

select is_empty(
  $$select 1 from public.members where id = '22222222-2222-2222-2222-222222222222'$$,
  'a guest gets no member'
);

update auth.users
set is_anonymous = false,
    raw_app_meta_data = '{"provider": "github", "providers": ["anonymous", "github"]}',
    raw_user_meta_data = '{"name": "Amina Odhiambo", "user_name": "amina"}'
where id = '22222222-2222-2222-2222-222222222222';

select is(
  (select display_name from public.members where id = '22222222-2222-2222-2222-222222222222'),
  'Amina Odhiambo',
  'a guest who links GitHub becomes a member'
);

update public.members set home_chapter_id = 'chp_nairobi' where id = '11111111-1111-1111-1111-111111111111';

set local role authenticated;
select set_config(
  'request.jwt.claims',
  '{"sub": "11111111-1111-1111-1111-111111111111", "role": "authenticated", "is_anonymous": false}',
  true
);

select is((select count(*)::integer from public.members where id in ('11111111-1111-1111-1111-111111111111', '22222222-2222-2222-2222-222222222222', '33333333-3333-3333-3333-333333333333')), 2, 'a member sees every member');

update public.members set display_name = 'Changed' where id = '22222222-2222-2222-2222-222222222222';

select lives_ok(
  $$update public.members set headline = 'Android engineer', home_chapter_id = 'chp_test' where id = '11111111-1111-1111-1111-111111111111'$$,
  'a member updates their own profile'
);

select throws_ok(
  $$update public.members set github_handle = 'someone-else' where id = '11111111-1111-1111-1111-111111111111'$$,
  '42501',
  null,
  'a member cannot change their GitHub handle'
);

select throws_ok(
  $$update public.members set joined_on = '2020-01-01' where id = '11111111-1111-1111-1111-111111111111'$$,
  '42501',
  null,
  'a member cannot change their join date'
);

select lives_ok(
  $$select public.set_my_topics(array['top_compose', 'top_kmp', 'top_compose'])$$,
  'a member sets their topics'
);

select is(
  (select array_agg(topic_id order by topic_id) from public.member_topics where member_id = '11111111-1111-1111-1111-111111111111'),
  array['top_compose', 'top_kmp'],
  'set_my_topics replaces the topics, without duplicates'
);

select throws_ok(
  $$select public.set_my_topics(array['top_unknown'])$$,
  '23503',
  null,
  'an unknown topic is rejected'
);

select throws_ok(
  $$insert into public.member_topics (member_id, topic_id) values ('22222222-2222-2222-2222-222222222222', 'top_compose')$$,
  '42501',
  null,
  'a member cannot pick topics for someone else'
);

select lives_ok(
  $$insert into public.member_followed_chapters (member_id, chapter_id) values ('11111111-1111-1111-1111-111111111111', 'chp_online')$$,
  'a member follows a chapter'
);

select is(
  (select count(*)::integer from public.search_members('wanj', 20, 0) where id in ('11111111-1111-1111-1111-111111111111', '22222222-2222-2222-2222-222222222222', '33333333-3333-3333-3333-333333333333')),
  1,
  'search finds a member by name'
);

reset role;

select is(
  (select display_name from public.members where id = '22222222-2222-2222-2222-222222222222'),
  'Amina Odhiambo',
  'a member cannot change someone else'
);

select is(
  (select member_count from public.chapters_with_counts() where id = 'chp_test'),
  1,
  'chapter counts include members whose home chapter it is'
);

select results_eq(
  $$select topic_id, member_count from public.chapter_trending_topics('chp_test')$$,
  $$values ('top_compose'::text, 1), ('top_kmp'::text, 1)$$,
  'trending topics count the chapter members who picked them'
);

set local role authenticated;
select set_config(
  'request.jwt.claims',
  '{"sub": "33333333-3333-3333-3333-333333333333", "role": "authenticated", "is_anonymous": true}',
  true
);

select is((select count(*)::integer from public.members where id in ('11111111-1111-1111-1111-111111111111', '22222222-2222-2222-2222-222222222222', '33333333-3333-3333-3333-333333333333')), 0, 'a guest cannot see members');

select throws_ok(
  $$select public.set_my_topics(array['top_compose'])$$,
  '42501',
  null,
  'a guest cannot set topics'
);

reset role;
set local role anon;
select set_config('request.jwt.claims', '{"role": "anon"}', true);

select results_eq(
  $$select (select count(*)::integer from public.chapters), (select count(*)::integer from public.topics)$$,
  $$values (3, 15)$$,
  'anyone can read chapters and topics'
);

select is((select count(*)::integer from public.members where id in ('11111111-1111-1111-1111-111111111111', '22222222-2222-2222-2222-222222222222', '33333333-3333-3333-3333-333333333333')), 0, 'the public cannot see members');

reset role;

insert into public.events (id, chapter_id, title, description, starts_at, ends_at, doors_open_at, location_type, join_url)
values ('evt_speaker_tag', 'chp_nairobi', 'Speaker tag', 'Speaker tag', now() + interval '1 day', now() + interval '2 days', now() + interval '1 day', 'ONLINE', 'https://meet.example.com/tag');

insert into public.sessions (id, event_id, title, description, format, starts_at, ends_at)
values ('ses_speaker_tag', 'evt_speaker_tag', 'Speaker tag', 'Speaker tag', 'TALK', now() + interval '1 day', now() + interval '2 days');

insert into public.speakers (id, name, member_id) values
  ('spk_tag_booked', 'Booked', '11111111-1111-1111-1111-111111111111'),
  ('spk_tag_unbooked', 'Unbooked', '22222222-2222-2222-2222-222222222222');

insert into public.session_speakers (session_id, speaker_id) values ('ses_speaker_tag', 'spk_tag_booked');

select is(public.member_is_speaker('11111111-1111-1111-1111-111111111111'), true, 'a member linked to a session speaker is a speaker');
select is(public.member_is_speaker('22222222-2222-2222-2222-222222222222'), false, 'a member linked to a speaker with no session is not a speaker');
select is(public.member_is_speaker('33333333-3333-3333-3333-333333333333'), false, 'a member with no speaker row is not a speaker');

select * from finish();

rollback;
