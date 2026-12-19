create table public.organisers (
  member_id uuid primary key references public.members (id) on delete cascade,
  added_at timestamptz not null default now()
);

alter table public.organisers enable row level security;

create policy "Members can see organisers" on public.organisers
  for select to authenticated using (public.is_member());

revoke all on public.organisers from anon, authenticated;
grant select on public.organisers to authenticated;
