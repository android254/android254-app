create table public.saved_sessions (
  member_id uuid not null references public.members (id) on delete cascade,
  session_id text not null references public.sessions (id) on delete cascade,
  created_at timestamptz not null default now(),
  primary key (member_id, session_id)
);

create index saved_sessions_session_id_idx on public.saved_sessions (session_id);

alter table public.saved_sessions enable row level security;

create policy "Members see their own saved sessions" on public.saved_sessions
  for select to authenticated using (member_id = (select auth.uid()) and public.is_member());

create policy "Members save sessions for themselves" on public.saved_sessions
  for insert to authenticated with check (
    member_id = (select auth.uid())
    and public.is_member()
    and exists (select 1 from public.sessions s where s.id = session_id)
  );

create policy "Members unsave their own sessions" on public.saved_sessions
  for delete to authenticated using (member_id = (select auth.uid()) and public.is_member());

revoke all on public.saved_sessions from anon, authenticated;
grant select, insert, delete on public.saved_sessions to authenticated;
