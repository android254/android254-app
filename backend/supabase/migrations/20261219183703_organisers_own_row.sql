drop policy "Members can see organisers" on public.organisers;

create policy "Organisers can see their own row" on public.organisers
  for select to authenticated using (member_id = (select auth.uid()) and public.is_member());
