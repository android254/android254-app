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
    where command_tag in ('CREATE TABLE', 'CREATE TABLE AS', 'SELECT INTO')
      and object_type in ('table', 'partitioned table')
  loop
    if cmd.schema_name = 'public' then
      execute format('alter table %s enable row level security', cmd.object_identity);
    end if;
  end loop;
end;
$$;

-- Production rejected 'CREATE TABLE AS' in the trigger's tag filter, so the trigger has no filter and the function picks the tags.
drop event trigger if exists ensure_rls;

create event trigger ensure_rls
  on ddl_command_end
  execute function public.rls_auto_enable();
