create function public.delete_talk_submission(p_id text)
returns boolean
language plpgsql
security definer
set search_path = ''
as $$
declare
  s public.talk_submissions;
begin
  if not public.is_member() then
    raise exception 'Not a member' using errcode = '42501';
  end if;
  select * into s from public.talk_submissions t where t.id = p_id and t.member_id = auth.uid() for update;
  if not found then
    raise exception 'No talk with that ID.' using errcode = 'P0002';
  end if;
  if s.status = 'ACCEPTED' then
    raise exception 'An accepted talk cannot be deleted.' using errcode = '23505';
  end if;
  delete from public.talk_submissions t where t.id = p_id;
  return true;
end;
$$;

revoke execute on function public.delete_talk_submission(text) from public, anon;
grant execute on function public.delete_talk_submission(text) to authenticated;
