create table public.member_reports (
  id uuid primary key default gen_random_uuid(),
  reporter_id uuid not null references public.members (id) on delete cascade,
  reported_id uuid not null references public.members (id) on delete cascade,
  reason text not null check (reason in ('SPAM', 'HARASSMENT', 'OTHER')),
  note text check (char_length(note) <= 200),
  created_at timestamptz not null default now(),
  check (reporter_id <> reported_id)
);

alter table public.member_reports enable row level security;

create function public.report_member(p_member_id uuid, p_reason text)
returns boolean
language plpgsql
security definer
set search_path = ''
as $$
declare
  me uuid := auth.uid();
  request_note text;
begin
  if not public.is_member() then
    raise exception 'Not a member' using errcode = '42501';
  end if;
  if p_member_id is null or p_member_id = me then
    raise exception 'You cannot report yourself.' using errcode = 'AN422', detail = 'memberId';
  end if;
  if p_reason is null or p_reason not in ('SPAM', 'HARASSMENT', 'OTHER') then
    raise exception 'Choose a reason for the report.' using errcode = 'AN422', detail = 'reason';
  end if;
  if not exists (select 1 from public.members m where m.id = p_member_id) then
    raise exception 'No member with that ID.' using errcode = 'P0002';
  end if;
  select r.note into request_note
  from public.connection_requests r
  where (r.requester_id = me and r.recipient_id = p_member_id)
     or (r.requester_id = p_member_id and r.recipient_id = me)
  order by r.created_at desc
  limit 1;
  insert into public.member_reports (reporter_id, reported_id, reason, note)
  values (me, p_member_id, p_reason, request_note);
  return true;
end;
$$;

revoke all on public.member_reports from anon, authenticated;

revoke execute on function public.report_member(uuid, text) from public, anon;
grant execute on function public.report_member(uuid, text) to authenticated;
