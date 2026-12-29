create function public.look_up_member_code(p_payload text)
returns uuid
language plpgsql
security definer
set search_path = ''
as $$
declare
  code_text text;
  owner uuid;
begin
  if not public.is_member() then
    raise exception 'Not a member' using errcode = '42501';
  end if;
  code_text := substring(coalesce(p_payload, '') from '^kke254:member:([0-9a-f]{24})$');
  if code_text is null then
    raise exception 'That is not a member code.' using errcode = 'AN422', detail = 'qrPayload';
  end if;
  select c.member_id into owner from public.connection_codes c where c.code = code_text;
  if owner is null or public.is_blocked_between(auth.uid(), owner) then
    raise exception 'No member has that code.' using errcode = 'P0002';
  end if;
  if owner = auth.uid() then
    raise exception 'That is your own code.' using errcode = 'AN422', detail = 'qrPayload';
  end if;
  return owner;
end;
$$;

revoke execute on function public.look_up_member_code(text) from public, anon;
grant execute on function public.look_up_member_code(text) to authenticated;
