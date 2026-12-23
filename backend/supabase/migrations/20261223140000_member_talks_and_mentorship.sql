create function public.member_talks(p_member_id uuid)
returns table (
  session_id text,
  event_id text,
  title text,
  event_title text,
  starts_at timestamptz,
  minutes integer
)
language sql
stable
security invoker
set search_path = ''
as $$
  select
    s.id,
    s.event_id,
    s.title,
    e.title,
    s.starts_at,
    (extract(epoch from (s.ends_at - s.starts_at)) / 60)::integer
  from public.sessions s
  join public.events e on e.id = s.event_id
  where exists (
    select 1
    from public.session_speakers ss
    join public.speakers sp on sp.id = ss.speaker_id
    where ss.session_id = s.id and sp.member_id = p_member_id
  )
  order by s.starts_at desc, s.id;
$$;

create table public.mentorship_requests (
  mentee_id uuid not null references public.members (id) on delete cascade,
  mentor_id uuid not null references public.members (id) on delete cascade,
  created_at timestamptz not null default now(),
  primary key (mentee_id, mentor_id),
  check (mentee_id <> mentor_id)
);

create index mentorship_requests_mentor_id_idx on public.mentorship_requests (mentor_id);

alter table public.mentorship_requests enable row level security;

create policy "Members see their own mentorship requests" on public.mentorship_requests
  for select to authenticated
  using (public.is_member() and (mentee_id = (select auth.uid()) or mentor_id = (select auth.uid())));

create function public.request_mentorship(p_mentor_id uuid)
returns boolean
language plpgsql
security definer
set search_path = ''
as $$
declare
  me uuid := auth.uid();
  accepting boolean;
begin
  if not public.is_member() then
    raise exception 'Not a member' using errcode = '42501';
  end if;
  select m.accepts_mentees into accepting from public.members m where m.id = p_mentor_id;
  if not found then
    raise exception 'No member with that ID.' using errcode = 'P0002';
  end if;
  if p_mentor_id = me then
    raise exception 'You cannot ask yourself for mentorship.' using errcode = 'AN422', detail = 'memberId';
  end if;
  if not accepting then
    raise exception 'That member does not accept mentees.' using errcode = 'AN422', detail = 'memberId';
  end if;
  if exists (
    select 1 from public.mentorship_requests r where r.mentee_id = me and r.mentor_id = p_mentor_id
  ) then
    raise exception 'You have already asked this member.' using errcode = '23505';
  end if;
  insert into public.mentorship_requests (mentee_id, mentor_id) values (me, p_mentor_id);
  return true;
end;
$$;

revoke all on public.mentorship_requests from anon, authenticated;
grant select on public.mentorship_requests to authenticated;

revoke execute on function public.member_talks(uuid) from public, anon;
revoke execute on function public.request_mentorship(uuid) from public, anon;
grant execute on function public.member_talks(uuid) to authenticated;
grant execute on function public.request_mentorship(uuid) to authenticated;
