begin;
create extension if not exists pgtap with schema extensions;
set search_path = public, extensions;

select plan(8);

insert into auth.users (id, instance_id, aud, role, email, raw_app_meta_data, raw_user_meta_data, is_anonymous, created_at, updated_at)
select
  id::uuid, '00000000-0000-0000-0000-000000000000', 'authenticated', 'authenticated', handle || '@example.com',
  '{"provider": "github", "providers": ["github"]}', json_build_object('full_name', handle, 'user_name', handle), false, now(), now()
from (values
  ('ae000000-0000-0000-0000-000000000001', 'ty-host'),
  ('ae000000-0000-0000-0000-000000000002', 'ty-came'),
  ('ae000000-0000-0000-0000-000000000003', 'ty-rated'),
  ('ae000000-0000-0000-0000-000000000004', 'ty-missed')
) as people (id, handle);

insert into public.events (id, chapter_id, title, description, starts_at, ends_at, doors_open_at, location_type, join_url, capacity, status)
select id, 'chp_nairobi', title, 'Text.', now() + ends - interval '4 hours', now() + ends, now() + ends - interval '5 hours',
  'ONLINE', 'https://meet.example.com/x', null, status
from (values
  ('ty_ended', 'Ended', interval '-1 minute', 'SCHEDULED'),
  ('ty_running', 'Running', interval '1 hour', 'SCHEDULED'),
  ('ty_old', 'Old', interval '-25 hours', 'SCHEDULED'),
  ('ty_cancelled', 'Cancelled', interval '-1 minute', 'CANCELLED')
) as e (id, title, ends, status);
insert into public.event_organisers (event_id, member_id) values ('ty_ended', 'ae000000-0000-0000-0000-000000000001');
insert into public.event_tickets (event_id, member_id, short_code, checked_in_at)
values
  ('ty_ended', 'ae000000-0000-0000-0000-000000000001', 'TYAAAA', now()),
  ('ty_ended', 'ae000000-0000-0000-0000-000000000002', 'TYBBBB', now()),
  ('ty_ended', 'ae000000-0000-0000-0000-000000000003', 'TYCCCC', now()),
  ('ty_ended', 'ae000000-0000-0000-0000-000000000004', 'TYDDDD', null),
  ('ty_running', 'ae000000-0000-0000-0000-000000000002', 'TYEEEE', now()),
  ('ty_old', 'ae000000-0000-0000-0000-000000000002', 'TYFFFF', now()),
  ('ty_cancelled', 'ae000000-0000-0000-0000-000000000002', 'TYGGGG', now());
insert into public.ratings (event_id, member_id, stars) values ('ty_ended', 'ae000000-0000-0000-0000-000000000003', 4);

create function pg_temp.thanked() returns table (handle text, event_id text) language sql as $$
  select m.github_handle, n.target ->> 'id'
  from public.notifications n join public.members m on m.id = n.member_id
  where n.type = 'RATE_MEETUP' and n.target ->> 'id' like 'ty\_%'
  order by 1, 2;
$$;

select public.create_meetup_thank_yous();
select results_eq(
  $$select * from pg_temp.thanked()$$,
  $$values ('ty-came', 'ty_ended')$$,
  'only someone who was checked in, hasn''t rated and didn''t organise it is thanked, for the meetup that just ended'
);
select is(
  (select target from public.notifications where dedupe_key = 'thanks:ty_ended'),
  '{"type": "RATING", "id": "ty_ended"}'::jsonb,
  'it opens the rating'
);

select public.create_meetup_thank_yous();
select is((select count(*)::integer from pg_temp.thanked()), 1, 'running again sends nothing twice');

update public.event_tickets set checked_in_at = now() where short_code = 'TYDDDD';
select public.create_meetup_thank_yous();
select is((select count(*)::integer from pg_temp.thanked()), 2, 'someone checked in late is still thanked');

insert into public.notification_settings (member_id, events) values ('ae000000-0000-0000-0000-000000000002', false);
select ok(not public.wants_push('ae000000-0000-0000-0000-000000000002', 'RATE_MEETUP'), 'turning Events off stops the push');
select ok(public.wants_push('ae000000-0000-0000-0000-000000000004', 'RATE_MEETUP'), 'it is pushed otherwise');

select ok(
  not has_function_privilege('authenticated', 'public.create_meetup_thank_yous()', 'execute'), 'a member cannot send them'
);
select is((select count(*)::integer from cron.job where jobname = 'meetup-thank-yous'), 1, 'it runs on a schedule');

select * from finish();
rollback;
