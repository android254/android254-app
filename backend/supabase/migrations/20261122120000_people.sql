create table public.chapters (
  id text primary key,
  name text not null,
  city text,
  kind text not null check (kind in ('CITY', 'ONLINE')),
  created_at timestamptz not null default now()
);

create table public.topics (
  id text primary key,
  name text not null,
  category text check (category in ('STACK', 'ARCHITECTURE', 'EMERGING')),
  description text,
  created_at timestamptz not null default now()
);

create table public.members (
  id uuid primary key references auth.users (id) on delete cascade,
  display_name text not null check (length(trim(display_name)) between 1 and 80),
  github_handle text not null,
  avatar_url text,
  headline text check (length(headline) <= 120),
  bio text check (length(bio) <= 1000),
  home_chapter_id text references public.chapters (id) on delete set null,
  links jsonb not null default '[]'::jsonb check (jsonb_typeof(links) = 'array'),
  open_to_work boolean not null default false,
  joined_on date not null default current_date,
  onboarding_completed_at timestamptz,
  created_at timestamptz not null default now(),
  updated_at timestamptz not null default now()
);

create index members_home_chapter_id_idx on public.members (home_chapter_id);
create index members_display_name_idx on public.members (lower(display_name));

create table public.member_followed_chapters (
  member_id uuid not null references public.members (id) on delete cascade,
  chapter_id text not null references public.chapters (id) on delete cascade,
  created_at timestamptz not null default now(),
  primary key (member_id, chapter_id)
);

create table public.member_topics (
  member_id uuid not null references public.members (id) on delete cascade,
  topic_id text not null references public.topics (id) on delete cascade,
  created_at timestamptz not null default now(),
  primary key (member_id, topic_id)
);

create index member_topics_topic_id_idx on public.member_topics (topic_id);

alter table public.chapters enable row level security;
alter table public.topics enable row level security;
alter table public.members enable row level security;
alter table public.member_followed_chapters enable row level security;
alter table public.member_topics enable row level security;

create function public.touch_updated_at()
returns trigger
language plpgsql
set search_path = ''
as $$
begin
  new.updated_at = now();
  return new;
end;
$$;

create trigger members_touch_updated_at
  before update on public.members
  for each row execute function public.touch_updated_at();

create function public.create_member_for_user(p_user auth.users)
returns void
language plpgsql
security definer
set search_path = ''
as $$
declare
  meta jsonb := coalesce(p_user.raw_user_meta_data, '{}'::jsonb);
  is_github boolean := coalesce(p_user.raw_app_meta_data -> 'providers', '[]'::jsonb) ? 'github'
    or coalesce(p_user.raw_app_meta_data ->> 'provider', '') = 'github'
    or coalesce(meta ->> 'iss', '') = 'https://api.github.com';
  handle text := coalesce(
    nullif(trim(meta ->> 'user_name'), ''),
    nullif(trim(meta ->> 'preferred_username'), ''),
    'member-' || left(p_user.id::text, 8)
  );
begin
  if coalesce(p_user.is_anonymous, false) then
    return;
  end if;
  insert into public.members (id, display_name, github_handle, avatar_url, links)
  values (
    p_user.id,
    left(coalesce(nullif(trim(meta ->> 'full_name'), ''), nullif(trim(meta ->> 'name'), ''), handle), 80),
    handle,
    nullif(trim(meta ->> 'avatar_url'), ''),
    case
      when is_github then jsonb_build_array(jsonb_build_object('type', 'GITHUB', 'url', 'https://github.com/' || handle))
      else '[]'::jsonb
    end
  )
  on conflict (id) do nothing;
end;
$$;

create function public.handle_auth_user_change()
returns trigger
language plpgsql
security definer
set search_path = ''
as $$
begin
  perform public.create_member_for_user(new);
  return new;
end;
$$;

create trigger on_auth_user_change
  after insert or update of is_anonymous, raw_user_meta_data on auth.users
  for each row execute function public.handle_auth_user_change();

create function public.ensure_my_member()
returns void
language plpgsql
security definer
set search_path = ''
as $$
declare
  u auth.users;
begin
  select * into u from auth.users where id = auth.uid();
  if found then
    perform public.create_member_for_user(u);
  end if;
end;
$$;

select public.create_member_for_user(u) from auth.users u where not coalesce(u.is_anonymous, false);

create function public.is_member()
returns boolean
language sql
stable
set search_path = ''
as $$
  select auth.uid() is not null and coalesce((auth.jwt() ->> 'is_anonymous')::boolean, false) = false;
$$;

create function public.chapters_with_counts()
returns table (id text, name text, city text, kind text, member_count integer)
language sql
stable
security definer
set search_path = ''
as $$
  select c.id, c.name, c.city, c.kind, count(m.id)::integer
  from public.chapters c
  left join public.members m on m.home_chapter_id = c.id
  group by c.id
  order by c.name;
$$;

create function public.chapter_trending_topics(p_chapter_id text, p_limit integer default 10)
returns table (topic_id text, member_count integer)
language sql
stable
security definer
set search_path = ''
as $$
  select mt.topic_id, count(*)::integer
  from public.member_topics mt
  join public.members m on m.id = mt.member_id
  where m.home_chapter_id = p_chapter_id
  group by mt.topic_id
  order by count(*) desc, mt.topic_id
  limit greatest(1, least(p_limit, 50));
$$;

create function public.set_my_topics(p_topic_ids text[])
returns void
language plpgsql
security invoker
set search_path = ''
as $$
begin
  if not public.is_member() then
    raise exception 'Not a member' using errcode = '42501';
  end if;
  delete from public.member_topics where member_id = auth.uid();
  insert into public.member_topics (member_id, topic_id)
  select distinct auth.uid(), t from unnest(p_topic_ids) as t;
end;
$$;

create function public.search_members(p_query text, p_limit integer, p_offset integer)
returns setof public.members
language sql
stable
security invoker
set search_path = ''
as $$
  select m.*
  from public.members m
  where m.display_name ilike '%' || p_query || '%' escape ''
     or m.github_handle ilike '%' || p_query || '%' escape ''
  order by lower(m.display_name), m.id
  limit p_limit offset p_offset;
$$;

revoke execute on function public.create_member_for_user(auth.users) from public, anon, authenticated;
revoke execute on function public.handle_auth_user_change() from public, anon, authenticated;
revoke execute on function public.touch_updated_at() from public, anon, authenticated;
revoke execute on function public.ensure_my_member() from public, anon;
revoke execute on function public.set_my_topics(text[]) from public, anon;
revoke execute on function public.search_members(text, integer, integer) from public, anon;
grant execute on function public.ensure_my_member() to authenticated;
grant execute on function public.set_my_topics(text[]) to authenticated;
grant execute on function public.search_members(text, integer, integer) to authenticated;
grant execute on function public.chapters_with_counts() to anon, authenticated;
grant execute on function public.chapter_trending_topics(text, integer) to anon, authenticated;

create policy "Chapters are public" on public.chapters
  for select to anon, authenticated using (true);

create policy "Topics are public" on public.topics
  for select to anon, authenticated using (true);

create policy "Members can see members" on public.members
  for select to authenticated using (public.is_member());

create policy "Members update themselves" on public.members
  for update to authenticated
  using (id = (select auth.uid()) and public.is_member())
  with check (id = (select auth.uid()));

revoke insert, update, delete on public.members from anon, authenticated;
grant update (display_name, headline, bio, links, open_to_work, home_chapter_id, onboarding_completed_at)
  on public.members to authenticated;

revoke insert, update, delete on public.chapters, public.topics from anon, authenticated;

create policy "Members can see followed chapters" on public.member_followed_chapters
  for select to authenticated using (public.is_member());

create policy "Members follow chapters for themselves" on public.member_followed_chapters
  for insert to authenticated with check (member_id = (select auth.uid()) and public.is_member());

create policy "Members unfollow chapters for themselves" on public.member_followed_chapters
  for delete to authenticated using (member_id = (select auth.uid()));

create policy "Members can see member topics" on public.member_topics
  for select to authenticated using (public.is_member());

create policy "Members pick topics for themselves" on public.member_topics
  for insert to authenticated with check (member_id = (select auth.uid()) and public.is_member());

create policy "Members drop topics for themselves" on public.member_topics
  for delete to authenticated using (member_id = (select auth.uid()));

revoke update on public.member_followed_chapters, public.member_topics from anon, authenticated;
revoke insert, delete on public.member_followed_chapters, public.member_topics from anon;
