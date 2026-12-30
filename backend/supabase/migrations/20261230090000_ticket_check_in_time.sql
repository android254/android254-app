-- The ticket says when its holder was checked in, so their phone can show it. Adding a column to what a function
-- returns means dropping it first.
drop function public.my_ticket(text);

create function public.my_ticket(p_event_id text)
returns table (
  id text,
  event_id text,
  attendee_name text,
  entry_type text,
  hall text,
  qr_payload text,
  short_code text,
  checked_in_at text
)
language plpgsql
security definer
set search_path = ''
as $$
#variable_conflict use_column
declare
  me uuid := auth.uid();
begin
  if not public.is_member() then
    raise exception 'Not a member' using errcode = '42501';
  end if;
  if not public.is_on_list(p_event_id, me) then
    raise exception 'No ticket for this event.' using errcode = 'P0002';
  end if;
  while not exists (select 1 from public.event_tickets t where t.event_id = p_event_id and t.member_id = me) loop
    insert into public.event_tickets (event_id, member_id, short_code)
    values (p_event_id, me, public.new_ticket_code())
    on conflict do nothing;
  end loop;
  return query
    select
      t.id,
      t.event_id,
      m.display_name,
      public.ticket_entry_type(p_event_id, me),
      (
        select case when count(distinct s.room) = 1 then min(s.room) end
        from public.sessions s
        where s.event_id = p_event_id and s.format <> 'BREAK'
      ),
      'A254:' || t.id || '-' || t.short_code,
      t.short_code,
      public.instant_text(t.checked_in_at)
    from public.event_tickets t
    join public.members m on m.id = t.member_id
    where t.event_id = p_event_id and t.member_id = me;
end;
$$;

revoke execute on function public.my_ticket(text) from public, anon;
grant execute on function public.my_ticket(text) to authenticated;
