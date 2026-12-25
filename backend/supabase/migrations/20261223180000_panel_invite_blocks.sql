create or replace function public.invite_panelist(p_id text, p_member_id uuid, p_role text)
returns public.panel_invites
language plpgsql
security definer
set search_path = ''
as $$
declare
  s public.talk_submissions;
  invite public.panel_invites;
begin
  if not public.is_member() then
    raise exception 'Not a member' using errcode = '42501';
  end if;
  select * into s from public.talk_submissions t where t.id = p_id and t.member_id = auth.uid() for update;
  if not found then
    raise exception 'No talk with that ID.' using errcode = 'P0002';
  end if;
  if s.format <> 'PANEL' then
    raise exception 'Only a panel has panelists.' using errcode = 'AN422', detail = 'format';
  end if;
  if p_role is null or p_role not in ('MODERATOR', 'PANELIST') then
    raise exception 'Pick a role.' using errcode = 'AN422', detail = 'role';
  end if;
  if p_member_id is null or p_member_id = auth.uid()
     or not exists (select 1 from public.members m where m.id = p_member_id)
     or public.is_blocked_between(auth.uid(), p_member_id) then
    raise exception 'No member with that ID.' using errcode = 'AN422', detail = 'memberId';
  end if;
  if s.status not in ('DRAFT', 'SUBMITTED') then
    raise exception 'This talk can no longer change its panel.' using errcode = '23505';
  end if;

  if exists (
    select 1 from public.panel_invites i
    where i.submission_id = p_id and i.member_id = p_member_id
      and (i.status = 'ACCEPTED' or (i.status = 'PENDING' and i.expires_at > now()))
  ) then
    raise exception 'That member is already invited.' using errcode = '23505';
  end if;

  insert into public.panel_invites (submission_id, member_id, role)
  values (p_id, p_member_id, p_role)
  on conflict (submission_id, member_id) do update
    set role = excluded.role, status = 'PENDING', sent_at = now(), expires_at = now() + interval '7 days'
  returning * into invite;

  if public.talk_panel_is_overfull(p_id) then
    raise exception 'A panel has one moderator and at most 4 panelists.' using errcode = 'AN422', detail = 'panelists';
  end if;
  return invite;
end;
$$;

revoke execute on function public.invite_panelist(text, uuid, text) from public, anon;
grant execute on function public.invite_panelist(text, uuid, text) to authenticated;

create or replace function public.block_member(p_member_id uuid)
returns boolean
language plpgsql
security definer
set search_path = ''
as $$
declare
  me uuid := auth.uid();
begin
  if not public.is_member() then
    raise exception 'Not a member' using errcode = '42501';
  end if;
  if p_member_id is null or p_member_id = me then
    raise exception 'You cannot block yourself.' using errcode = 'AN422', detail = 'memberId';
  end if;
  if not exists (select 1 from public.members m where m.id = p_member_id) then
    raise exception 'No member with that ID.' using errcode = 'P0002';
  end if;
  if exists (
    select 1 from public.member_blocks mb where mb.blocker_id = me and mb.blocked_id = p_member_id
  ) then
    raise exception 'You have already blocked this member.' using errcode = '23505';
  end if;
  delete from public.connections c
  where c.member_a = least(me, p_member_id) and c.member_b = greatest(me, p_member_id);
  delete from public.connection_requests r
  where (r.requester_id = me and r.recipient_id = p_member_id)
     or (r.requester_id = p_member_id and r.recipient_id = me);
  delete from public.panel_invites i
  using public.talk_submissions s
  where s.id = i.submission_id
    and i.status = 'PENDING'
    and ((s.member_id = me and i.member_id = p_member_id)
      or (s.member_id = p_member_id and i.member_id = me));
  insert into public.member_blocks (blocker_id, blocked_id) values (me, p_member_id);
  return true;
end;
$$;

revoke execute on function public.block_member(uuid) from public, anon;
grant execute on function public.block_member(uuid) to authenticated;
