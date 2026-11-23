begin;

create extension if not exists pgtap with schema extensions;

select plan(5);

create table public.rls_probe_create (id integer);
create table public.rls_probe_create_as as select 1 as id;
select 1 as id into public.rls_probe_select_into;
create table public.rls_probe_partitioned (id integer) partition by range (id);
create table extensions.rls_probe_other_schema (id integer);

select ok(
  (select relrowsecurity from pg_class where oid = 'public.rls_probe_create'::regclass),
  'CREATE TABLE in public enables RLS'
);

select ok(
  (select relrowsecurity from pg_class where oid = 'public.rls_probe_create_as'::regclass),
  'CREATE TABLE AS in public enables RLS'
);

select ok(
  (select relrowsecurity from pg_class where oid = 'public.rls_probe_select_into'::regclass),
  'SELECT INTO in public enables RLS'
);

select ok(
  (select relrowsecurity from pg_class where oid = 'public.rls_probe_partitioned'::regclass),
  'a partitioned table in public enables RLS'
);

select ok(
  not (select relrowsecurity from pg_class where oid = 'extensions.rls_probe_other_schema'::regclass),
  'a table outside public is left alone'
);

select * from finish();

rollback;
