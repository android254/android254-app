begin;
create extension if not exists pgtap with schema extensions;
set search_path = public, extensions;

select no_plan();

insert into auth.users (id, instance_id, aud, role, email, raw_app_meta_data, raw_user_meta_data, is_anonymous, created_at, updated_at)
select
  id::uuid, '00000000-0000-0000-0000-000000000000', 'authenticated', 'authenticated', handle || '@example.com',
  '{"provider": "github", "providers": ["github"]}', json_build_object('full_name', handle, 'user_name', handle), false, now(), now()
from (values
  ('ad000000-0000-0000-0000-000000000001', 'rn-host'),
  ('ad000000-0000-0000-0000-000000000002', 'rn-other-organiser'),
  ('ad000000-0000-0000-0000-000000000003', 'rn-asha'),
  ('ad000000-0000-0000-0000-000000000004', 'rn-bakari'),
  ('ad000000-0000-0000-0000-000000000005', 'rn-chebet')
) as people (id, handle);
insert into public.organisers (member_id)
values ('ad000000-0000-0000-0000-000000000001'), ('ad000000-0000-0000-0000-000000000002');

insert into public.events (id, chapter_id, title, description, starts_at, ends_at, doors_open_at, location_type, join_url, capacity, status)
values
  ('rn_listed', 'chp_nairobi', 'Listed', 'Text.', now() + interval '3 days', now() + interval '4 days', now() + interval '3 days',
    'ONLINE', 'https://meet.example.com/x', 2, 'SCHEDULED'),
  ('rn_unlisted', 'chp_nairobi', 'Unlisted', 'Text.', now() + interval '3 days', now() + interval '4 days', now() + interval '3 days',
    'ONLINE', 'https://meet.example.com/x', null, 'SCHEDULED'),
  ('rn_over', 'chp_nairobi', 'Over', 'Text.', now() - interval '3 days', now() - interval '2 days', now() - interval '3 days',
    'ONLINE', 'https://meet.example.com/x', null, 'SCHEDULED');
insert into public.event_organisers (event_id, member_id) values ('rn_listed', 'ad000000-0000-0000-0000-000000000001');

create function pg_temp.act_as(p_user text) returns void language sql as $$
  select set_config('request.jwt.claims', json_build_object('sub', p_user, 'role', 'authenticated', 'is_anonymous', false)::text, true);
$$;

create function pg_temp.rsvp(p_user text, p_event text) returns void language plpgsql as $$
begin
  perform pg_temp.act_as(p_user);
  perform public.rsvp_to_event(p_event);
end;
$$;

create function pg_temp.told(p_event text) returns table (handle text, body text) language sql as $$
  select m.github_handle, n.body
  from public.notifications n join public.members m on m.id = n.member_id
  where n.type = 'RSVP_RECEIVED' and n.target ->> 'id' = p_event
  order by 1;
$$;

select pg_temp.rsvp('ad000000-0000-0000-0000-000000000003', 'rn_listed');
select results_eq(
  $$select * from pg_temp.told('rn_listed')$$,
  $$values ('rn-host', '1 person RSVP''d to Listed today.')$$,
  'only the meetup''s own organiser is told'
);
select ok(
  (select push_after > now() from public.notifications where dedupe_key like 'rsvps:rn_listed:%'),
  'the first push waits a little, to group a burst'
);

update public.notifications set push_status = 'SENT', read_at = now() where dedupe_key like 'rsvps:rn_listed:%';
select throws_ok(
  $$select pg_temp.rsvp('ad000000-0000-0000-0000-000000000003', 'rn_listed')$$, '23505', null, 'a repeated RSVP is refused'
);
select pg_temp.act_as('ad000000-0000-0000-0000-000000000003');
select public.cancel_rsvp('rn_listed');
select pg_temp.rsvp('ad000000-0000-0000-0000-000000000003', 'rn_listed');
select ok(
  (select push_status = 'SENT' and read_at is not null from public.notifications where dedupe_key like 'rsvps:rn_listed:%'),
  'cancelling and coming back is not news'
);

select pg_temp.rsvp('ad000000-0000-0000-0000-000000000004', 'rn_listed');
select results_eq(
  $$select * from pg_temp.told('rn_listed')$$,
  $$values ('rn-host', '2 people RSVP''d to Listed today.')$$,
  'the next RSVP grows the same notification'
);
select ok(
  (
    select push_status = 'WAITING' and read_at is null and push_after = least(
      now() + interval '1 hour',
      ((now() at time zone 'Africa/Nairobi')::date + 1)::timestamp at time zone 'Africa/Nairobi'
    )
    from public.notifications where dedupe_key like 'rsvps:rn_listed:%'
  ),
  'it is unread again, and pushed at most an hour later'
);

select pg_temp.rsvp('ad000000-0000-0000-0000-000000000005', 'rn_listed');
select results_eq(
  $$select * from pg_temp.told('rn_listed')$$,
  $$values ('rn-host', '2 people RSVP''d to Listed today.')$$,
  'joining the waitlist tells nobody'
);

select pg_temp.rsvp('ad000000-0000-0000-0000-000000000003', 'rn_unlisted');
select results_eq(
  $$select handle from pg_temp.told('rn_unlisted') where handle like 'rn-%'$$,
  $$values ('rn-host'), ('rn-other-organiser')$$,
  'every organiser is told when a meetup lists none'
);
select is_empty(
  $$select 1 from pg_temp.told('rn_unlisted') t where not exists (
    select 1 from public.organisers o join public.members m on m.id = o.member_id where m.github_handle = t.handle
  )$$,
  'and nobody else'
);

select pg_temp.rsvp('ad000000-0000-0000-0000-000000000003', 'rn_over');
select is_empty($$select * from pg_temp.told('rn_over')$$, 'a meetup that is over tells nobody');

insert into public.devices (member_id, token, platform) values ('ad000000-0000-0000-0000-000000000001', 'rn-token', 'ANDROID');
select is_empty(
  $$select 1 from public.claim_pushes(1000) c where c.target ->> 'id' = 'rn_listed'$$,
  'a push that is waiting to be grouped is not sent yet'
);
update public.notifications set push_after = now() where dedupe_key like 'rsvps:rn_listed:%';
select is(
  (select count(*)::integer from public.claim_pushes(1000) c where c.target ->> 'id' = 'rn_listed'), 1, 'it is sent when its time comes'
);
update public.notifications set push_claimed_at = null where dedupe_key like 'rsvps:rn_listed:%';
insert into public.notification_settings (member_id, rsvps) values ('ad000000-0000-0000-0000-000000000001', false);
select is_empty(
  $$select 1 from public.claim_pushes(1000) c where c.target ->> 'id' = 'rn_listed'$$,
  'an organiser who turned RSVPs off gets no push'
);
select isnt_empty($$select 1 from pg_temp.told('rn_listed') where handle = 'rn-host'$$, 'but it stays in the inbox');

select ok(not has_function_privilege('authenticated', 'public.event_team(text)', 'execute'), 'members cannot list a team');

select * from finish();
rollback;
