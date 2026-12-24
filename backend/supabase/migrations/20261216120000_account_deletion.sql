create function public.delete_my_account()
returns void
language plpgsql
security definer
set search_path = ''
as $$
declare
  me uuid := auth.uid();
  upcoming_event_id text;
begin
  if not public.is_member() then
    raise exception 'Not a member' using errcode = '42501';
  end if;

  -- Deleting the account removes its RSVPs without filling the spots, so each one is cancelled first.
  for upcoming_event_id in
    select r.event_id
    from public.rsvps r
    join public.events e on e.id = r.event_id
    where r.member_id = me and r.status = 'GOING' and e.status = 'SCHEDULED' and e.ends_at > now()
    order by r.event_id
  loop
    perform public.cancel_rsvp(upcoming_event_id);
  end loop;

  delete from auth.users where id = me;
end;
$$;

revoke execute on function public.delete_my_account() from public, anon;
grant execute on function public.delete_my_account() to authenticated;
