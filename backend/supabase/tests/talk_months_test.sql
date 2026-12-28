begin;

create extension if not exists pgtap with schema extensions;

select plan(21);

insert into auth.users (id, instance_id, aud, role, email, raw_app_meta_data, raw_user_meta_data, is_anonymous, created_at, updated_at)
values
  ('dddddddd-0000-0000-0000-000000000001', '00000000-0000-0000-0000-000000000000', 'authenticated', 'authenticated',
   'zuri@example.com', '{"provider": "github", "providers": ["github"]}', '{"full_name": "Zuri", "user_name": "zuri"}', false, now(), now());

create function pg_temp.act_as(p_id text) returns void language sql as $$
  select set_config(
    'request.jwt.claims', json_build_object('sub', p_id, 'role', 'authenticated', 'is_anonymous', false)::text, true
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

create function pg_temp.month_ahead(p_months integer) returns text language sql as $$
  select to_char(date_trunc('month', now() at time zone 'Africa/Nairobi') + make_interval(months => p_months), 'YYYY-MM');
$$;

create function pg_temp.first_open() returns text language sql as $$
  select m from public.open_talk_months() m order by m limit 1;
$$;

create function pg_temp.save(p_month text) returns text language sql as $$
  select format(
    'select public.save_talk_submission(%L)',
    jsonb_build_object('id', 'tsb_month', 'format', 'FULL_SESSION', 'preferredMonth', p_month)
  );
$$;

select ok(not has_function_privilege('anon', 'public.open_talk_months()', 'execute'), 'a signed-out caller cannot read the months');
select ok(has_function_privilege('authenticated', 'public.open_talk_months()', 'execute'), 'a signed-in caller can read the months');
select ok(not has_table_privilege('authenticated', 'public.closed_talk_months', 'select'), 'members do not read the closed months directly');
select ok(not has_table_privilege('authenticated', 'public.closed_talk_months', 'insert'), 'members cannot close a month');
select results_eq('select month from public.closed_talk_months order by month', array[11, 12], 'November and December are closed');

select is((select count(*)::integer from public.open_talk_months()), 10, 'ten of the next twelve months are open');
select is_empty(
  $$select 1 from public.open_talk_months() m where right(m, 2) in ('11', '12')$$, 'no closed month is offered'
);
select is_empty(
  $$select 1 from public.open_talk_months() m where m <= pg_temp.month_ahead(0) or m > pg_temp.month_ahead(12)$$,
  'only the next twelve months are offered'
);

insert into public.closed_talk_months
select extract(month from to_date(pg_temp.first_open(), 'YYYY-MM'))::integer;
select is((select count(*)::integer from public.open_talk_months()), 9, 'closing another month takes it out');
delete from public.closed_talk_months where month not in (11, 12);

set local role authenticated;
select pg_temp.act_as('dddddddd-0000-0000-0000-000000000001');

select lives_ok(pg_temp.save(null), 'a talk can be for any month');
select is((select preferred_month from public.talk_submissions where id = 'tsb_month'), null, 'any month is saved as null');
select lives_ok(pg_temp.save(pg_temp.first_open()), 'an open month is saved');
select is(
  (select to_char(preferred_month, 'YYYY-MM') from public.talk_submissions where id = 'tsb_month'), pg_temp.first_open(), 'the talk has its month'
);
select lives_ok(
  $$select public.save_talk_submission('{"id": "tsb_month", "title": "Ktor in anger"}')$$, 'an app that does not send a month can still save'
);
select is(
  (select to_char(preferred_month, 'YYYY-MM') from public.talk_submissions where id = 'tsb_month'), pg_temp.first_open(), 'and the month stays'
);
select is(
  pg_temp.detail_of(pg_temp.save((extract(year from now()) + 1)::integer || '-12')), 'preferredMonth', 'a closed month is refused'
);
select is(pg_temp.detail_of(pg_temp.save(pg_temp.month_ahead(0))), 'preferredMonth', 'this month is refused');
select is(pg_temp.detail_of(pg_temp.save('soon')), 'preferredMonth', 'a month that is not one is refused');

select public.save_talk_submission(jsonb_build_object(
  'id', 'tsb_month', 'abstract', 'What broke.', 'outline', 'Timeouts', 'level', 'INTERMEDIATE',
  'topicIds', (select jsonb_build_array(id) from public.topics limit 1)
));
reset role;
update public.talk_submissions set preferred_month = '2020-01-01' where id = 'tsb_month';
set local role authenticated;

select is(
  pg_temp.detail_of($$select public.submit_talk_submission('tsb_month')$$), 'preferredMonth', 'a month that has passed is asked for again on submit'
);
select public.save_talk_submission('{"id": "tsb_month", "preferredMonth": null}');
select lives_ok($$select public.submit_talk_submission('tsb_month')$$, 'the talk is submitted');

reset role;
update public.talk_submissions set preferred_month = '2020-01-01' where id = 'tsb_month';
set local role authenticated;
select lives_ok(
  $$select public.save_talk_submission('{"id": "tsb_month", "title": "Ktor, calmly", "preferredMonth": "2020-01", "status": {"type": "SUBMITTED"}}')$$,
  'a submitted talk can still be edited after its month'
);

select * from finish();

rollback;
