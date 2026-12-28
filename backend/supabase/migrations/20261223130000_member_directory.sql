create function public.member_directory(
  p_query text,
  p_tag text,
  p_open_to_work boolean,
  p_offset integer,
  p_limit integer
)
returns table (member_id uuid, shared_topics integer)
language sql
stable
security invoker
set search_path = ''
as $$
  select m.id, (
    select count(*)::integer
    from public.member_topics theirs
    join public.member_topics mine on mine.topic_id = theirs.topic_id and mine.member_id = auth.uid()
    where theirs.member_id = m.id
  ) as shared_topics
  from public.members m
  where m.id <> auth.uid()
    and m.show_in_network
    and (
      coalesce(p_query, '') = ''
      or m.display_name ilike '%' || replace(replace(replace(p_query, '\', '\\'), '%', '\%'), '_', '\_') || '%'
      or m.github_handle ilike '%' || replace(replace(replace(p_query, '\', '\\'), '%', '\%'), '_', '\_') || '%'
      or m.headline ilike '%' || replace(replace(replace(p_query, '\', '\\'), '%', '\%'), '_', '\_') || '%'
      or exists (
        select 1
        from public.member_topics mt
        join public.topics t on t.id = mt.topic_id
        where mt.member_id = m.id
          and t.name ilike '%' || replace(replace(replace(p_query, '\', '\\'), '%', '\%'), '_', '\_') || '%'
      )
    )
    and (
      p_tag is null
      or (p_tag = 'speaker' and public.member_is_speaker(m.id))
      or (p_tag = 'mentor' and m.accepts_mentees)
      or (p_tag = 'collaborate' and m.open_to_collaborate)
    )
    and (not coalesce(p_open_to_work, false) or m.open_to_work)
  order by shared_topics desc, lower(m.display_name), m.id
  limit p_limit offset p_offset;
$$;

create function public.suggested_members(p_limit integer default 10)
returns table (member_id uuid, shared_topics integer)
language sql
stable
security invoker
set search_path = ''
as $$
  select m.id, (
    select count(*)::integer
    from public.member_topics theirs
    join public.member_topics mine on mine.topic_id = theirs.topic_id and mine.member_id = auth.uid()
    where theirs.member_id = m.id
  ) as shared_topics
  from public.members m
  where m.id <> auth.uid()
    and m.show_in_network
    and not exists (
      select 1
      from public.connections c
      where (c.member_a = auth.uid() and c.member_b = m.id)
         or (c.member_b = auth.uid() and c.member_a = m.id)
    )
  order by shared_topics desc, lower(m.display_name), m.id
  limit least(greatest(coalesce(p_limit, 10), 0), 10);
$$;

revoke execute on function public.member_directory(text, text, boolean, integer, integer) from public, anon;
revoke execute on function public.suggested_members(integer) from public, anon;
grant execute on function public.member_directory(text, text, boolean, integer, integer) to authenticated;
grant execute on function public.suggested_members(integer) to authenticated;
