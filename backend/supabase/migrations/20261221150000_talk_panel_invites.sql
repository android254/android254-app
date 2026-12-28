create function public.talk_panel_invites(p_id text)
returns table (member_id uuid, role text, status text, expires_at timestamptz, sent_at timestamptz)
language sql
stable
security definer
set search_path = ''
as $$
  select i.member_id, i.role, i.status, i.expires_at, i.sent_at
  from public.panel_invites i
  where i.submission_id = p_id
    and (public.owns_talk_submission(p_id) or public.is_invited_to_talk(p_id))
  order by i.sent_at;
$$;

revoke execute on function public.talk_panel_invites(text) from public, anon;
grant execute on function public.talk_panel_invites(text) to authenticated;
