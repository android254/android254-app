-- Enable Row Level Security automatically on every new table in the public schema, so no table is ever
-- exposed through the Data API without policies.
--
-- Production already has this (applied by hand in the SQL editor on 2026-11-20). Before the first
-- `supabase db push`, mark it as applied there instead of re-running it:
--   supabase migration repair --status applied 20261120140000
--
-- `CREATE TABLE AS` is not in the tag filter: production's Postgres rejected it. Migration 20261123120000
-- replaces this trigger with an unfiltered one that also covers `CREATE TABLE AS`.

create or replace function public.rls_auto_enable()
returns event_trigger
language plpgsql
security definer
set search_path = pg_catalog
as $$
declare
  cmd record;
begin
  for cmd in
    select * from pg_event_trigger_ddl_commands()
    where command_tag in ('CREATE TABLE', 'SELECT INTO')
      and object_type in ('table', 'partitioned table')
  loop
    if cmd.schema_name = 'public' then
      execute format('alter table %s enable row level security', cmd.object_identity);
    end if;
  end loop;
end;
$$;

create event trigger ensure_rls
  on ddl_command_end
  when tag in ('CREATE TABLE', 'SELECT INTO')
  execute function public.rls_auto_enable();
