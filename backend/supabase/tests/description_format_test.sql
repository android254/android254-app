begin;

create extension if not exists pgtap with schema extensions;

select plan(24);

insert into auth.users (id, instance_id, aud, role, email, raw_app_meta_data, raw_user_meta_data, is_anonymous, created_at, updated_at)
select
  id::uuid, '00000000-0000-0000-0000-000000000000', 'authenticated', 'authenticated', handle || '@example.com',
  '{"provider": "github", "providers": ["github"]}', json_build_object('full_name', handle, 'user_name', handle), false, now(), now()
from (values
  ('dfdfdfdf-0000-0000-0000-000000000001', 'df-asha'),
  ('dfdfdfdf-0000-0000-0000-000000000002', 'df-baraka'),
  ('dfdfdfdf-0000-0000-0000-000000000003', 'df-chebet')
) as people (id, handle);

delete from public.organisers;
insert into public.organisers (member_id) values ('dfdfdfdf-0000-0000-0000-000000000001');

create function pg_temp.act_as(p_handle text) returns void language sql as $$
  select set_config(
    'request.jwt.claims',
    json_build_object('sub', 'dfdfdfdf-0000-0000-0000-00000000000' || p_handle, 'role', 'authenticated', 'is_anonymous', false)::text,
    true
  );
$$;

create function pg_temp.meetup(p_changes jsonb default '{}') returns jsonb language sql as $$
  select jsonb_build_object(
    'title', 'Compose night', 'description', 'An *evening* of Compose.', 'chapterId', 'chp_nairobi',
    'startsAt', now() + interval '10 days', 'endsAt', now() + interval '10 days 3 hours',
    'locationType', 'ONLINE', 'joinUrl', 'https://example.com/join'
  ) || p_changes;
$$;

create function pg_temp.markdown(p_description text) returns jsonb language sql as $$
  select pg_temp.meetup(jsonb_build_object('description', p_description, 'descriptionFormat', 'MARKDOWN'));
$$;

create temporary table made (name text primary key, id text);
grant all on made to authenticated, anon;

create function pg_temp.saved(p_name text) returns table (description text, format text) language sql as $$
  select e.description, e.description_format from public.events e join made on made.id = e.id where made.name = p_name;
$$;

create function pg_temp.tags(p_name text, p_for_editing boolean default false)
returns table (display_name text, is_linked boolean) language sql as $$
  select t.display_name, t.is_linked
  from public.event_tagged_members(array[(select id from made where name = p_name)], p_for_editing) as t
  order by 1;
$$;

select ok(
  not has_function_privilege('authenticated', 'public.save_event_with_wifi(text, jsonb)', 'execute'), 'the inner save is internal'
);
select ok(not has_function_privilege('anon', 'public.save_event(text, jsonb)', 'execute'), 'a signed-out caller cannot save');
select ok(has_column_privilege('anon', 'public.events', 'description_format', 'select'), 'everyone can read the format');
select is((select count(*)::integer from public.events where description_format <> 'PLAIN'), 0, 'saved descriptions stay plain');

set local role authenticated;
select pg_temp.act_as('2');
select throws_ok($$select public.save_event(null, pg_temp.markdown('Hi'))$$, '42501', null, 'only organisers can save');

select pg_temp.act_as('1');
select lives_ok($$insert into made select 'plain', public.save_event(null, pg_temp.meetup())$$, 'an older app saves without a format');
select results_eq(
  $$select * from pg_temp.saved('plain')$$, $$values ('An *evening* of Compose.', 'PLAIN')$$, 'and its text stays as typed'
);

select lives_ok(
  $$insert into made select 'main', public.save_event(null, pg_temp.markdown(
    E'## Tonight\n\n- **Talks** by [@Ba\\]raka \\[KE\\]](member:dfdfdfdf-0000-0000-0000-000000000002)'
    ' and [@df-chebet](member:dfdfdfdf-0000-0000-0000-000000000003)\n- [Map](https://example.com/a_b)'
  ))$$,
  'an organiser saves formatting, links and tags'
);
select results_eq(
  $$select * from pg_temp.saved('main')$$,
  $$values (
    E'## Tonight\n\n- **Talks** by [@](member:dfdfdfdf-0000-0000-0000-000000000002)'
    ' and [@](member:dfdfdfdf-0000-0000-0000-000000000003)\n- [Map](https://example.com/a_b)', 'MARKDOWN'
  )$$,
  'a tag is saved without the name'
);

select throws_ok(format('select public.save_event(null, pg_temp.markdown(%L))', link), 'AN422', null, 'refuses ' || link)
from (values
  ('[a](javascript:alert(1))'), ('[a]( javascript:alert(1))'), ('[a](<javascript:alert(1)>)'), ('[a](data:text/html,x)'),
  ('[a](/events)'), ('[a](member:someone)')
) as bad (link);
select throws_ok(
  $$select public.save_event(null, pg_temp.meetup('{"descriptionFormat": "HTML"}'))$$, 'AN422', null, 'no other formats'
);
select throws_ok(
  $$select public.save_event(null, pg_temp.markdown(repeat('*', 5001)))$$, 'AN422', null, 'the limit counts the symbols'
);

select is_empty($$select * from public.event_tagged_members(array['evt_nope'])$$, 'no tags without an event');

reset role;
select set_config('request.jwt.claims', '{"role": "anon"}', true);
set local role anon;
select is_empty($$select * from pg_temp.tags('main')$$, 'a draft does not show who is tagged');

reset role;
update public.events set status = 'SCHEDULED' where id = (select id from made where name = 'main');
set local role anon;
select results_eq(
  $$select * from pg_temp.tags('main')$$, $$values ('df-baraka', false), ('df-chebet', false)$$,
  'a signed-out visitor gets names without links'
);

reset role;
insert into public.member_blocks (blocker_id, blocked_id)
values ('dfdfdfdf-0000-0000-0000-000000000002', 'dfdfdfdf-0000-0000-0000-000000000001');
set local role authenticated;
select pg_temp.act_as('3');
select results_eq(
  $$select * from pg_temp.tags('main')$$, $$values ('df-baraka', true), ('df-chebet', true)$$, 'a member gets links'
);
select pg_temp.act_as('1');
select results_eq(
  $$select * from pg_temp.tags('main')$$, $$values ('df-baraka', false), ('df-chebet', true)$$, 'but not to someone who blocked them'
);
select results_eq(
  $$select * from pg_temp.tags('main', true)$$, $$values ('df-baraka', true), ('df-chebet', true)$$, 'except while editing'
);

reset role;
delete from auth.users where id = 'dfdfdfdf-0000-0000-0000-000000000003';
select results_eq($$select display_name from pg_temp.tags('main')$$, $$values ('df-baraka')$$, 'a deleted member is not returned');

select * from finish();
rollback;
