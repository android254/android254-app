create table public.badges (
  id text primary key,
  name text not null,
  locked_text text not null,
  earned_text text not null,
  icon text not null,
  position integer not null,
  is_active boolean not null default true
);

create table public.member_badges (
  member_id uuid not null references public.members (id) on delete cascade,
  badge_id text not null references public.badges (id) on delete cascade,
  earned_at timestamptz not null default now(),
  primary key (member_id, badge_id)
);

create index member_badges_badge_id_idx on public.member_badges (badge_id);

alter table public.badges enable row level security;
alter table public.member_badges enable row level security;

create policy "Members can see active badges" on public.badges
  for select to authenticated using (is_active and public.is_member());

create policy "Members see their own badges" on public.member_badges
  for select to authenticated using (member_id = (select auth.uid()) and public.is_member());

revoke all on public.badges, public.member_badges from anon, authenticated;
grant select on public.badges, public.member_badges to authenticated;

insert into public.badges (id, name, locked_text, earned_text, icon, position, is_active) values
  ('early_adopter', 'Early adopter', 'Join early', 'Joined early', 'ROCKET', 0, false),
  ('first_meetup', 'First meetup', 'Attend your first meetup', 'Attended your first meetup', 'EVENT', 1, true),
  ('compose_champion', 'Compose Champion', 'Attend 10 Compose sessions', '10+ Compose sessions', 'BOLT', 2, true),
  ('meetup_streak', '5-meetup streak', 'Attend 5 meetups in a row', 'Five meetups in a row', 'TRENDING_UP', 3, true),
  ('first_talk', 'First talk', 'Give your first talk', 'Gave your first talk', 'MIC', 4, true),
  ('mentor', 'Mentor', 'Mentor a first-time speaker', 'Mentored a first-time speaker', 'SCHOOL', 5, true),
  ('connector', 'Connector', 'Make 10 connections', 'Made 10 connections', 'GROUPS', 6, true);
