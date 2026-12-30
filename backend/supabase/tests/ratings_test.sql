begin;

create extension if not exists pgtap with schema extensions;

select plan(50);

insert into auth.users (id, instance_id, aud, role, email, raw_app_meta_data, raw_user_meta_data, is_anonymous, created_at, updated_at)
select
  ('eeeeeeee-0000-0000-0000-00000000000' || n)::uuid, '00000000-0000-0000-0000-000000000000', 'authenticated', 'authenticated',
  'rt-' || n || '@example.com', '{"provider": "github", "providers": ["github"]}',
  json_build_object('full_name', 'Person ' || n, 'user_name', 'rt-' || n), false, now(), now()
from generate_series(1, 9) as n;

-- 1 organises the meetup, 2 is on the team but not on this meetup, 3 speaks, 4 to 8 came, 9 went home.
delete from public.organisers;
insert into public.organisers (member_id) values
  ('eeeeeeee-0000-0000-0000-000000000001'),
  ('eeeeeeee-0000-0000-0000-000000000002');

insert into public.venues (id, name, address) values ('ven_rt', 'Rating hall', 'Nairobi');
insert into public.events (id, chapter_id, title, description, starts_at, ends_at, doors_open_at, location_type, venue_id, status)
values
  ('evt_rt', 'chp_nairobi', 'Ended', 'Done.', now() - interval '4 hours', now() - interval '1 hour', now() - interval '4 hours', 'IN_PERSON', 'ven_rt', 'SCHEDULED'),
  ('evt_rt_now', 'chp_nairobi', 'Still on', 'On.', now() - interval '1 hour', now() + interval '1 hour', now() - interval '1 hour', 'IN_PERSON', 'ven_rt', 'SCHEDULED'),
  ('evt_rt_old', 'chp_nairobi', 'Long ago', 'Old.', now() - interval '15 days', now() - interval '14 days 1 minute', now() - interval '15 days', 'IN_PERSON', 'ven_rt', 'SCHEDULED'),
  ('evt_rt_off', 'chp_nairobi', 'Cancelled', 'Off.', now() - interval '4 hours', now() - interval '1 hour', now() - interval '4 hours', 'IN_PERSON', 'ven_rt', 'CANCELLED'),
  ('evt_rt_door', 'chp_nairobi', 'Used the door', 'Door.', now() - interval '4 hours', now() - interval '1 hour', now() - interval '4 hours', 'IN_PERSON', 'ven_rt', 'SCHEDULED');
insert into public.event_organisers (event_id, member_id)
select e, 'eeeeeeee-0000-0000-0000-000000000001' from unnest(array['evt_rt', 'evt_rt_now', 'evt_rt_old', 'evt_rt_off', 'evt_rt_door']) as e
on conflict do nothing;
insert into public.speakers (id, name, member_id) values ('spk_rt', 'Person 3', 'eeeeeeee-0000-0000-0000-000000000003');
insert into public.sessions (id, event_id, title, description, format, starts_at, ends_at)
values
  ('ses_rt', 'evt_rt', 'The talk', 'Talk.', 'TALK', now() - interval '4 hours', now() - interval '3 hours'),
  ('ses_rt_tea', 'evt_rt', 'Tea', 'Tea.', 'BREAK', now() - interval '3 hours', now() - interval '2 hours');
insert into public.session_speakers (session_id, speaker_id) values ('ses_rt', 'spk_rt');
insert into public.rsvps (event_id, member_id, status)
select e, ('eeeeeeee-0000-0000-0000-00000000000' || n)::uuid, 'GOING'
from unnest(array['evt_rt', 'evt_rt_now', 'evt_rt_old', 'evt_rt_off', 'evt_rt_door']) as e, unnest(array[1, 3, 4, 5, 6, 7, 8]) as n;
insert into public.rsvps (event_id, member_id, status) values ('evt_rt', 'eeeeeeee-0000-0000-0000-000000000009', 'CANCELLED');
insert into public.event_tickets (event_id, member_id, short_code, checked_in_at)
values ('evt_rt_door', 'eeeeeeee-0000-0000-0000-000000000004', 'AAAAA2', now() - interval '4 hours');

create function pg_temp.act_as(p_person integer, p_anonymous boolean default false) returns void language sql as $$
  select set_config(
    'request.jwt.claims',
    json_build_object('sub', 'eeeeeeee-0000-0000-0000-00000000000' || p_person, 'role', 'authenticated', 'is_anonymous', p_anonymous)::text,
    true
  );
$$;

create function pg_temp.rate(
  p_event text, p_stars integer, p_comment text default null, p_talk_stars integer default null,
  p_talk_comment text default null, p_first boolean default null, p_talk text default 'ses_rt'
) returns void language sql as $$
  select public.save_ratings(p_event, p_stars, p_comment, p_first, case
    when p_talk_stars is null then '[]'::jsonb
    else jsonb_build_array(jsonb_build_object('sessionId', p_talk, 'stars', p_talk_stars, 'comment', p_talk_comment))
  end);
$$;

create temporary table seen (name text primary key, id uuid);
grant all on seen to authenticated;

select ok(not has_table_privilege('authenticated', 'public.ratings', 'select'), 'nobody can read who rated what');
select ok(not has_table_privilege('authenticated', 'public.ratings', 'insert'), 'ratings are only written through the function');
select ok(not has_table_privilege('anon', 'public.ratings', 'select'), 'a signed-out caller cannot read ratings');
select ok(not has_function_privilege('anon', 'public.feedback(text, text)', 'execute'), 'a signed-out caller cannot read feedback');
select ok(not has_function_privilege('authenticated', 'public.event_attendees(text)', 'execute'), 'the attendee list is internal');

set local role authenticated;

select pg_temp.act_as(4, true);
select throws_ok($$select public.my_ratings('evt_rt')$$, '42501', null, 'a guest has no ratings');

select pg_temp.act_as(4);
select is((public.my_ratings('evt_rt') ->> 'canRate')::boolean, true, 'someone who was going can rate once it ends');
select is(jsonb_array_length(public.my_ratings('evt_rt') -> 'sessions'), 1, 'talks can be rated and breaks cannot');
select is(public.my_ratings('evt_rt') -> 'rating', 'null'::jsonb, 'there is no rating to begin with');
select is((public.my_ratings('evt_rt_now') ->> 'canRate')::boolean, false, 'a meetup cannot be rated before it ends');
select is(public.my_ratings('evt_rt') #> '{sessions,0,speakerNames}', '["Person 3"]'::jsonb, 'a talk names its speakers');
select throws_ok($$select pg_temp.rate('evt_rt_now', 5)$$, '23505', null, 'rating early is refused');
select throws_ok($$select pg_temp.rate('evt_rt_old', 5)$$, '23505', null, 'rating closes');
select throws_ok($$select pg_temp.rate('evt_rt_off', 5)$$, '23505', null, 'a cancelled meetup cannot be rated');
select throws_ok($$select pg_temp.rate('evt_nope', 5)$$, 'P0002', null, 'an unknown meetup cannot be rated');
select throws_ok($$select pg_temp.rate('evt_rt', null, null, 5, null, null, 'ses_rt_tea')$$, 'P0002', null, 'a break cannot be rated');
select throws_ok($$select pg_temp.rate('evt_rt', 6)$$, 'AN422', null, 'six stars are refused');
select throws_ok(
  $$select public.save_ratings('evt_rt', null, null, null, '[{"sessionId": "ses_rt", "comment": "No stars"}]')$$,
  'AN422', null, 'a talk comment needs stars'
);
select throws_ok($$select pg_temp.rate('evt_rt', 5, repeat('a', 601))$$, 'AN422', null, 'a comment has a length limit');
select is(public.meetup_to_rate() ->> 'eventId', 'evt_rt', 'the latest meetup is waiting to be rated');
select lives_ok($$select pg_temp.rate('evt_rt_door', 4)$$, 'someone checked in can rate');

select pg_temp.act_as(5);
select throws_ok($$select pg_temp.rate('evt_rt_door', 4)$$, 'AN403', null, 'someone who never arrived cannot rate when the door was used');
select pg_temp.act_as(9);
select throws_ok($$select pg_temp.rate('evt_rt', 4)$$, 'AN403', null, 'someone who cancelled cannot rate');
select is(public.meetup_to_rate(), null, 'someone who cancelled is not asked to rate');
select pg_temp.act_as(1);
select throws_ok($$select pg_temp.rate('evt_rt', 5)$$, 'AN403', null, 'an organiser cannot rate their own meetup');
select pg_temp.act_as(3);
select throws_ok($$select pg_temp.rate('evt_rt', null, null, 5)$$, 'AN403', null, 'a speaker cannot rate their own talk');
select is(jsonb_array_length(public.my_ratings('evt_rt') -> 'sessions'), 0, 'a speaker is not asked about their own talk');

select pg_temp.act_as(4);
select pg_temp.rate('evt_rt', null, '  More chairs  ', null, null, true);
select is(
  public.my_ratings('evt_rt') -> 'rating',
  '{"stars": null, "comment": "More chairs", "firstMeetup": true}'::jsonb,
  'a comment alone is saved and trimmed'
);
select is(public.meetup_to_rate(), null, 'a meetup is not asked about twice');
select pg_temp.rate('evt_rt', 3, 'More chairs', 5, 'Loved the demo', true);
select is(public.my_ratings('evt_rt') -> 'rating' ->> 'stars', '3', 'a rating can be changed');
select pg_temp.act_as(5);
select pg_temp.rate('evt_rt', 5, null, 4, '   ');
select pg_temp.act_as(6);
select pg_temp.rate('evt_rt', 5, null, 4, 'Rude words');
select pg_temp.act_as(7);
select pg_temp.rate('evt_rt', 5, null, 5);

select pg_temp.act_as(1);
select is(public.feedback('evt_rt', null) -> 'ready', 'false'::jsonb, 'four ratings are not enough');
select is(public.feedback('evt_rt', null) -> 'comments', '[]'::jsonb, 'comments are held back until there are five');
select pg_temp.act_as(8);
select pg_temp.rate('evt_rt', 4, null, 3);
select throws_ok($$select public.feedback('evt_rt', null)$$, 'AN403', null, 'an attendee cannot see the feedback');
select pg_temp.act_as(2);
select throws_ok($$select public.feedback('evt_rt', null)$$, 'AN403', null, 'an organiser of other meetups cannot see the feedback');

select pg_temp.act_as(1);
select ok(
  public.feedback('evt_rt', null) @> '{"ready": true, "average": 4.4, "ratingCount": 5, "attendedCount": 7, "firstMeetupCount": 1}',
  'the organiser sees the average, the ratings and who came'
);
select is(
  public.feedback('evt_rt', null) -> 'distribution',
  '[{"stars": 5, "count": 3}, {"stars": 4, "count": 1}, {"stars": 3, "count": 1}, {"stars": 2, "count": 0}, {"stars": 1, "count": 0}]'::jsonb,
  'the organiser sees how the stars spread'
);
select is(
  (select array_agg(k order by k) from jsonb_object_keys(public.feedback('evt_rt', null) -> 'comments' -> 0) as k),
  array['id', 'status', 'text'],
  'a comment says nothing about who wrote it'
);
select is(jsonb_array_length(public.feedback('evt_rt', 'ses_rt') -> 'comments'), 2, 'the organiser sees talk comments to screen');
insert into seen
select c ->> 'text', (c ->> 'id')::uuid from jsonb_array_elements(public.feedback('evt_rt', 'ses_rt') -> 'comments') as c;

select pg_temp.act_as(3);
select throws_ok($$select public.feedback('evt_rt', null)$$, 'AN403', null, 'a speaker cannot see the feedback on the whole meetup');
select ok(
  public.feedback('evt_rt', 'ses_rt') @> '{"ready": true, "average": 4.2, "comments": []}',
  'a speaker sees their stars, and no comments before screening'
);
select throws_ok(
  $$select public.screen_comment('ses_rt', (select id from seen where name = 'Loved the demo'), 'APPROVED')$$,
  'P0002', null, 'a speaker cannot approve comments'
);
select pg_temp.act_as(1);
select throws_ok(
  $$select public.screen_comment('ses_rt', (select id from seen where name = 'Loved the demo'), 'MAYBE')$$,
  'AN422', null, 'a comment is approved or hidden'
);
select public.screen_comment('ses_rt', (select id from seen where name = 'Loved the demo'), 'APPROVED');
select public.screen_comment('ses_rt', (select id from seen where name = 'Rude words'), 'HIDDEN');
select pg_temp.act_as(3);
select is(
  (select array_agg(c ->> 'text') from jsonb_array_elements(public.feedback('evt_rt', 'ses_rt') -> 'comments') as c),
  array['Loved the demo'],
  'the speaker sees approved comments only'
);

select pg_temp.act_as(4);
select pg_temp.rate('evt_rt', 3, 'More chairs', 5, 'Something else', true);
select pg_temp.act_as(3);
select is(public.feedback('evt_rt', 'ses_rt') -> 'comments', '[]'::jsonb, 'a changed comment is screened again');
select pg_temp.act_as(1);
select throws_ok(
  $$select public.screen_comment('ses_rt', (select id from seen where name = 'Loved the demo'), 'APPROVED')$$,
  'P0002', null, 'approving the old words does not approve the new ones'
);

select pg_temp.act_as(4);
select pg_temp.rate('evt_rt', null, null, 5, 'Something else');
select is(public.my_ratings('evt_rt') -> 'rating', 'null'::jsonb, 'the meetup''s rating can be taken back');
select is(public.my_ratings('evt_rt') #>> '{sessions,0,rating,stars}', '5', 'taking one back keeps the others');
select pg_temp.rate('evt_rt', 3);
select is(public.my_ratings('evt_rt') #> '{sessions,0,rating}', 'null'::jsonb, 'a talk left out of the form is taken back');

reset role;
select results_eq(
  $$
    select public.rating_closes_at(jsonb_populate_record(null::public.events, jsonb_build_object('ends_at', d.ended)))
    from (values (1, '2027-01-24T13:30:00+03:00'), (2, '2027-01-23T22:00:00+03:00'), (3, '2027-01-27T20:00:00+03:00')) as d (n, ended)
    order by d.n
  $$,
  $$values ('2027-01-30T00:00:00+03:00'::timestamptz), ('2027-01-30T00:00:00+03:00'), ('2027-02-06T00:00:00+03:00')$$,
  'rating stays open until the end of Friday, or the next one when that is under three days away'
);
delete from auth.users where id = 'eeeeeeee-0000-0000-0000-000000000005';
select is_empty(
  $$select 1 from public.ratings where member_id = 'eeeeeeee-0000-0000-0000-000000000005'$$,
  'deleting an account deletes its ratings'
);

select * from finish();
rollback;
