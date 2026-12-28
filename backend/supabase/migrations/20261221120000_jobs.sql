create table public.jobs (
  id text primary key,
  title text not null,
  company text not null,
  company_logo_url text,
  location text not null,
  work_mode text not null check (work_mode in ('ONSITE', 'REMOTE', 'HYBRID')),
  employment_type text not null check (employment_type in ('FULL_TIME', 'PART_TIME', 'CONTRACT', 'INTERNSHIP')),
  seniority text check (seniority in ('JUNIOR', 'MID', 'SENIOR', 'LEAD')),
  status text not null default 'OPEN' check (status in ('OPEN', 'CLOSED')),
  placement text not null default 'STANDARD' check (placement in ('STANDARD', 'FEATURED')),
  sponsor_id text references public.sponsors (id) on delete set null,
  salary_min_cents bigint check (salary_min_cents >= 0),
  salary_max_cents bigint check (salary_max_cents >= 0),
  posted_at timestamptz not null default now(),
  closes_at timestamptz,
  apply_url text not null,
  description text not null,
  detail text,
  company_about text,
  created_at timestamptz not null default now(),
  check ((salary_min_cents is null) = (salary_max_cents is null)),
  check (salary_min_cents is null or salary_min_cents <= salary_max_cents),
  check (placement <> 'FEATURED' or (salary_min_cents is not null and sponsor_id is not null))
);

create index jobs_posted_at_idx on public.jobs (posted_at desc);

create table public.job_responsibilities (
  job_id text not null references public.jobs (id) on delete cascade,
  position integer not null,
  title text not null,
  detail text,
  primary key (job_id, position)
);

create table public.job_topics (
  job_id text not null references public.jobs (id) on delete cascade,
  topic_id text not null references public.topics (id) on delete cascade,
  primary key (job_id, topic_id)
);

create index job_topics_topic_id_idx on public.job_topics (topic_id);

create table public.saved_jobs (
  member_id uuid not null references public.members (id) on delete cascade,
  job_id text not null references public.jobs (id) on delete cascade,
  created_at timestamptz not null default now(),
  primary key (member_id, job_id)
);

alter table public.jobs enable row level security;
alter table public.job_responsibilities enable row level security;
alter table public.job_topics enable row level security;
alter table public.saved_jobs enable row level security;

create policy "Jobs are public" on public.jobs for select to anon, authenticated using (true);
create policy "Job responsibilities are public" on public.job_responsibilities for select to anon, authenticated using (true);
create policy "Job topics are public" on public.job_topics for select to anon, authenticated using (true);

create policy "Members see their own saved jobs" on public.saved_jobs
  for select to authenticated using (member_id = (select auth.uid()) and public.is_member());

create policy "Members save jobs for themselves" on public.saved_jobs
  for insert to authenticated with check (member_id = (select auth.uid()) and public.is_member());

create policy "Members unsave their own jobs" on public.saved_jobs
  for delete to authenticated using (member_id = (select auth.uid()) and public.is_member());

revoke insert, update, delete on public.jobs, public.job_responsibilities, public.job_topics from anon, authenticated;
revoke all on public.saved_jobs from anon;
revoke update on public.saved_jobs from authenticated;

grant select on public.jobs, public.job_responsibilities, public.job_topics to anon, authenticated;
grant select, insert, delete on public.saved_jobs to authenticated;
