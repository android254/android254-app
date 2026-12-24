alter table public.topics
  add column is_custom boolean not null default false,
  add column name_key text not null generated always as (lower(regexp_replace(trim(name), '\s+', ' ', 'g'))) stored;

create unique index topics_name_key_idx on public.topics (name_key);

drop policy "Topics are public" on public.topics;

create policy "Our topics are public" on public.topics
  for select to anon, authenticated using (not is_custom);

create policy "Members can see created topics" on public.topics
  for select to authenticated using (public.is_member());

create or replace function public.chapter_trending_topics(p_chapter_id text, p_limit integer default 10)
returns table (topic_id text, member_count integer)
language sql
stable
security definer
set search_path = ''
as $$
  select mt.topic_id, count(*)::integer
  from public.member_topics mt
  join public.members m on m.id = mt.member_id
  join public.topics t on t.id = mt.topic_id
  where m.home_chapter_id = p_chapter_id and not t.is_custom
  group by mt.topic_id
  order by count(*) desc, mt.topic_id
  limit greatest(1, least(p_limit, 50));
$$;

create function public.delete_unused_custom_topic()
returns trigger
language plpgsql
security definer
set search_path = ''
as $$
begin
  -- The lock waits for a member who is picking this topic right now, so the delete below sees their pick.
  perform 1 from public.topics where id = old.topic_id and is_custom for update;
  if found then
    delete from public.topics t
    where t.id = old.topic_id
      and not exists (select 1 from public.member_topics mt where mt.topic_id = t.id);
  end if;
  return null;
end;
$$;

create trigger member_topics_delete_unused_custom_topic
  after delete on public.member_topics
  for each row execute function public.delete_unused_custom_topic();

drop function public.set_my_topics(text[]);

create function public.set_my_topics(p_topic_ids text[], p_new_topics text[] default '{}')
returns void
language plpgsql
security definer
set search_path = ''
as $$
declare
  me uuid := auth.uid();
  raw text;
  clean text;
  found_id text;
  ids text[] := coalesce(p_topic_ids, '{}');
begin
  if not public.is_member() then
    raise exception 'Not a member' using errcode = '42501';
  end if;

  if cardinality(ids) + cardinality(coalesce(p_new_topics, '{}')) > 50 then
    raise exception 'Pick at most 50 topics.' using errcode = 'AN422', detail = 'topicIds';
  end if;

  foreach raw in array coalesce(p_new_topics, '{}') loop
    clean := regexp_replace(trim(coalesce(raw, '')), '\s+', ' ', 'g');
    if char_length(clean) not between 2 and 30 then
      raise exception 'A topic name is 2 to 30 characters.' using errcode = 'AN422', detail = 'newTopics';
    end if;
    if clean !~ '[[:alnum:]]' or clean ~ '[[:cntrl:]​-‏‪-‮⁠-⁩﻿]' then
      raise exception 'Use letters or numbers in a topic name.' using errcode = 'AN422', detail = 'newTopics';
    end if;
    if clean ~* '(://|\mwww\.|\.[a-z]{2,}/|\.com\M)' then
      raise exception 'A topic name cannot be a link.' using errcode = 'AN422', detail = 'newTopics';
    end if;

    insert into public.topics (id, name, is_custom)
    values ('top_' || replace(gen_random_uuid()::text, '-', ''), clean, true)
    on conflict (name_key) do nothing;

    select t.id into strict found_id from public.topics t where t.name_key = lower(clean) for key share;
    ids := array_append(ids, found_id);
  end loop;

  if (select count(*) from public.topics t where t.id = any (ids) and t.is_custom) > 10 then
    raise exception 'You can have up to 10 topics of your own.' using errcode = 'AN422', detail = 'newTopics';
  end if;

  insert into public.member_topics (member_id, topic_id)
  select distinct me, t from unnest(ids) as t
  on conflict (member_id, topic_id) do nothing;

  delete from public.member_topics where member_id = me and topic_id <> all (ids);
end;
$$;

revoke execute on function public.delete_unused_custom_topic() from public, anon, authenticated;
revoke execute on function public.set_my_topics(text[], text[]) from public, anon;
grant execute on function public.set_my_topics(text[], text[]) to authenticated;

-- set_my_topics is now the only way to change topics, so its limits always apply.
drop policy "Members pick topics for themselves" on public.member_topics;
drop policy "Members drop topics for themselves" on public.member_topics;
revoke insert, delete on public.member_topics from authenticated;

alter table public.members
  add column location text check (char_length(location) <= 80),
  add column show_in_network boolean not null default true,
  add column open_to_collaborate boolean not null default false,
  add column accepts_mentees boolean not null default false;

grant update (location, show_in_network, open_to_collaborate, accepts_mentees) on public.members to authenticated;

create or replace function public.search_members(p_query text, p_limit integer, p_offset integer)
returns setof public.members
language sql
stable
security invoker
set search_path = ''
as $$
  select m.*
  from public.members m
  where (m.display_name ilike '%' || p_query || '%' escape ''
     or m.github_handle ilike '%' || p_query || '%' escape '')
    and (m.show_in_network or m.id = auth.uid())
  order by lower(m.display_name), m.id
  limit p_limit offset p_offset;
$$;
