-- Only a number leaves here, so a speaker never learns who saved their session. Speakers' own saves aren't counted.
create function public.session_save_count(p_session_id text)
returns integer
language plpgsql
stable
security definer
set search_path = ''
as $$
begin
  if not public.speaks_at(p_session_id, auth.uid()) then
    raise exception 'Only the session''s speakers can see how many people saved it.' using errcode = 'AN403';
  end if;
  return (
    select count(*)
    from public.saved_sessions saved
    where saved.session_id = p_session_id and not public.speaks_at(p_session_id, saved.member_id)
  );
end;
$$;

revoke execute on function public.session_save_count(text) from public, anon;
grant execute on function public.session_save_count(text) to authenticated;
