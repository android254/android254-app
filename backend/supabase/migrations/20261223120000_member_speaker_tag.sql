create function public.member_is_speaker(p_member_id uuid)
returns boolean
language sql
stable
set search_path = ''
as $$
  select exists (
    select 1
    from public.speakers s
    join public.session_speakers ss on ss.speaker_id = s.id
    where s.member_id = p_member_id
  );
$$;

create function public.is_speaker(public.members)
returns boolean
language sql
stable
set search_path = ''
as $$
  select public.member_is_speaker($1.id);
$$;

revoke execute on function public.member_is_speaker(uuid) from public;
revoke execute on function public.is_speaker(public.members) from public;
grant execute on function public.member_is_speaker(uuid) to authenticated, anon;
grant execute on function public.is_speaker(public.members) to authenticated, anon;
