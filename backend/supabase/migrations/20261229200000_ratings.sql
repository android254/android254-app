-- One row per member for the meetup itself (no session) and for each of its talks. The meetup's row can hold only a
-- comment or the first-meetup answer, so its stars are optional.
create table public.ratings (
  id uuid primary key default gen_random_uuid(),
  event_id text not null references public.events (id) on delete cascade,
  session_id text references public.sessions (id) on delete cascade,
  member_id uuid not null references public.members (id) on delete cascade,
  stars smallint check (stars between 1 and 5),
  comment text check (length(comment) between 1 and 600),
  comment_status text not null default 'PENDING' check (comment_status in ('PENDING', 'APPROVED', 'HIDDEN')),
  first_meetup boolean,
  created_at timestamptz not null default now(),
  updated_at timestamptz not null default now(),
  unique nulls not distinct (event_id, session_id, member_id),
  check (session_id is null or (stars is not null and first_meetup is null))
);

create index ratings_session_id_idx on public.ratings (session_id);
create index ratings_member_id_idx on public.ratings (member_id);

-- Nobody reads the table directly, organisers included, because a row says who wrote it.
alter table public.ratings enable row level security;
revoke all on public.ratings from anon, authenticated;

-- Who came: the people checked in at the door, or everyone going when the door wasn't used.
create function public.event_attendees(p_event_id text)
returns setof uuid
language sql
stable
security definer
set search_path = ''
as $$
  select t.member_id
  from public.event_tickets t
  where t.event_id = p_event_id and t.checked_in_at is not null
  union
  select r.member_id
  from public.rsvps r
  where r.event_id = p_event_id
    and r.status = 'GOING'
    and not exists (
      select 1 from public.event_tickets t where t.event_id = p_event_id and t.checked_in_at is not null
    );
$$;

-- The end of the first Friday, in Nairobi, that leaves at least three days to rate.
create function public.rating_closes_at(p_event public.events)
returns timestamptz
language sql
immutable
set search_path = ''
as $$
  select (d.earliest + (12 - extract(isodow from d.earliest)::integer) % 7 + 1)::timestamp at time zone 'Africa/Nairobi'
  from (select (p_event.ends_at at time zone 'Africa/Nairobi')::date + 3 as earliest) as d;
$$;

create function public.speaks_at(p_session_id text, p_member_id uuid)
returns boolean
language sql
stable
security definer
set search_path = ''
as $$
  select exists (
    select 1
    from public.session_speakers k
    join public.speakers p on p.id = k.speaker_id
    where k.session_id = p_session_id and p.member_id = p_member_id
  );
$$;

create function public.may_rate(p_event public.events, p_member_id uuid)
returns boolean
language sql
stable
security definer
set search_path = ''
as $$
  select p_event.status = 'SCHEDULED'
    and now() >= p_event.ends_at
    and now() < public.rating_closes_at(p_event)
    and p_member_id in (select public.event_attendees(p_event.id))
    and not exists (
      select 1 from public.event_organisers o where o.event_id = p_event.id and o.member_id = p_member_id
    );
$$;

create function public.published_event(p_event_id text)
returns public.events
language plpgsql
stable
security definer
set search_path = ''
as $$
declare
  event public.events;
begin
  if not public.is_member() then
    raise exception 'Not a member' using errcode = '42501';
  end if;
  select * into event from public.events e where e.id = p_event_id and e.status <> 'DRAFT';
  if not found then
    raise exception 'No event with that ID.' using errcode = 'P0002';
  end if;
  return event;
end;
$$;

create function public.my_ratings(p_event_id text)
returns jsonb
language plpgsql
stable
security definer
set search_path = ''
as $$
declare
  event public.events := public.published_event(p_event_id);
  me uuid := auth.uid();
begin
  return jsonb_build_object(
    'eventId', event.id,
    'eventTitle', event.title,
    'eventStartsAt', public.instant_text(event.starts_at),
    'canRate', public.may_rate(event, me),
    'closesAt', public.instant_text(public.rating_closes_at(event)),
    'rating', (
      select jsonb_build_object('stars', r.stars, 'comment', r.comment, 'firstMeetup', r.first_meetup)
      from public.ratings r
      where r.event_id = event.id and r.session_id is null and r.member_id = me
    ),
    'sessions', coalesce((
      select jsonb_agg(
        jsonb_build_object(
          'sessionId', s.id,
          'title', s.title,
          'startsAt', public.instant_text(s.starts_at),
          'speakerNames', coalesce((
            select jsonb_agg(p.name order by k.position, p.name)
            from public.session_speakers k
            join public.speakers p on p.id = k.speaker_id
            where k.session_id = s.id
          ), '[]'::jsonb),
          'rating', case when r.id is not null then jsonb_build_object('stars', r.stars, 'comment', r.comment) end
        )
        order by s.starts_at, s.id
      )
      from public.sessions s
      left join public.ratings r on r.session_id = s.id and r.member_id = me
      where s.event_id = event.id and s.format <> 'BREAK' and not public.speaks_at(s.id, me)
    ), '[]'::jsonb)
  );
end;
$$;

-- The latest meetup the member came to and hasn't said anything about yet, or null.
create function public.meetup_to_rate()
returns jsonb
language plpgsql
stable
security definer
set search_path = ''
as $$
declare
  waiting text;
begin
  if not public.is_member() then
    raise exception 'Not a member' using errcode = '42501';
  end if;
  select e.id into waiting
  from public.events e
  where e.status = 'SCHEDULED'
    and e.ends_at between now() - interval '14 days' and now()
    and public.may_rate(e, auth.uid())
    and not exists (select 1 from public.ratings r where r.event_id = e.id and r.member_id = auth.uid())
  order by e.ends_at desc, e.id
  limit 1;
  if waiting is null then
    return null;
  end if;
  return public.my_ratings(waiting);
end;
$$;

create function public.rateable_event(p_event_id text)
returns public.events
language plpgsql
stable
security definer
set search_path = ''
as $$
declare
  event public.events := public.published_event(p_event_id);
begin
  if event.status = 'CANCELLED' or now() < event.ends_at then
    raise exception 'You can rate this meetup once it has ended.' using errcode = '23505';
  end if;
  if now() >= public.rating_closes_at(event) then
    raise exception 'Ratings for this meetup have closed.' using errcode = '23505';
  end if;
  if not public.may_rate(event, auth.uid()) then
    raise exception 'Only people who came to this meetup can rate it.' using errcode = 'AN403';
  end if;
  return event;
end;
$$;

-- Changing the comment sends it back for screening under a new ID, so an organiser can't approve words they haven't
-- seen. Changing only the stars keeps both.
create function public.put_rating(
  p_event_id text, p_session_id text, p_stars integer, p_comment text, p_first_meetup boolean
)
returns void
language plpgsql
security definer
set search_path = ''
as $$
declare
  words text := nullif(btrim(p_comment, E' \t\r\n'), '');
begin
  if p_stars not between 1 and 5 or (p_session_id is not null and p_stars is null) then
    raise exception 'Pick 1 to 5 stars.' using errcode = 'AN422', detail = 'stars';
  end if;
  if length(words) > 600 then
    raise exception 'Use up to 600 characters.' using errcode = 'AN422', detail = 'comment';
  end if;
  insert into public.ratings as r (event_id, session_id, member_id, stars, comment, first_meetup)
  values (p_event_id, p_session_id, auth.uid(), p_stars, words, p_first_meetup)
  on conflict (event_id, session_id, member_id) do update
  set id = case when r.comment is not distinct from excluded.comment then r.id else excluded.id end,
    stars = excluded.stars,
    comment = excluded.comment,
    comment_status = case when r.comment is not distinct from excluded.comment then r.comment_status else 'PENDING' end,
    first_meetup = excluded.first_meetup,
    updated_at = now();
end;
$$;

-- Saves the whole form at once. Whatever it leaves out is taken back.
create function public.save_ratings(
  p_event_id text, p_stars integer, p_comment text, p_first_meetup boolean, p_sessions jsonb
)
returns void
language plpgsql
security definer
set search_path = ''
as $$
declare
  event public.events := public.rateable_event(p_event_id);
  talk record;
begin
  delete from public.ratings r
  where r.event_id = event.id
    and r.member_id = auth.uid()
    and (r.session_id is null or r.session_id not in (select t ->> 'sessionId' from jsonb_array_elements(p_sessions) as t))
    and (
      r.session_id is not null
      or (p_stars is null and nullif(btrim(p_comment, E' \t\r\n'), '') is null and p_first_meetup is null)
    );

  if p_stars is not null or nullif(btrim(p_comment, E' \t\r\n'), '') is not null or p_first_meetup is not null then
    perform public.put_rating(event.id, null, p_stars, p_comment, p_first_meetup);
  end if;

  for talk in
    select t ->> 'sessionId' as id, (t ->> 'stars')::integer as stars, t ->> 'comment' as comment
    from jsonb_array_elements(p_sessions) as t
  loop
    if not exists (
      select 1 from public.sessions s where s.id = talk.id and s.event_id = event.id and s.format <> 'BREAK'
    ) then
      raise exception 'No talk with that ID.' using errcode = 'P0002';
    end if;
    if public.speaks_at(talk.id, auth.uid()) then
      raise exception 'You can''t rate your own talk.' using errcode = 'AN403';
    end if;
    perform public.put_rating(event.id, talk.id, talk.stars, talk.comment, null);
  end loop;
end;
$$;

-- Nothing shows until 5 people have rated, so nobody can work out who said what. Comments come in an order that says
-- nothing about who wrote them or when.
create function public.feedback(p_event_id text, p_session_id text)
returns jsonb
language plpgsql
stable
security definer
set search_path = ''
as $$
declare
  event public.events := public.published_event(p_event_id);
  manager boolean := public.manages_event(p_event_id);
  ratings_count integer;
begin
  if p_session_id is not null and not exists (
    select 1 from public.sessions s where s.id = p_session_id and s.event_id = p_event_id and s.format <> 'BREAK'
  ) then
    raise exception 'No talk with that ID.' using errcode = 'P0002';
  end if;
  if not manager and (p_session_id is null or not public.speaks_at(p_session_id, auth.uid())) then
    raise exception 'Only this meetup''s organisers and speakers can see feedback.' using errcode = 'AN403';
  end if;

  select count(*) into ratings_count
  from public.ratings r
  where r.event_id = event.id and r.session_id is not distinct from p_session_id and r.stars is not null;

  if ratings_count < 5 then
    return jsonb_build_object(
      'ready', false, 'average', null, 'ratingCount', null, 'attendedCount', null, 'firstMeetupCount', null,
      'distribution', '[]'::jsonb, 'comments', '[]'::jsonb
    );
  end if;

  return jsonb_build_object(
    'ready', true,
    'average', (
      select round(avg(r.stars), 1)
      from public.ratings r
      where r.event_id = event.id and r.session_id is not distinct from p_session_id
    ),
    'ratingCount', ratings_count,
    'attendedCount', (select count(*) from public.event_attendees(event.id)),
    'firstMeetupCount', case when p_session_id is null then (
      select count(*) from public.ratings r where r.event_id = event.id and r.first_meetup
    ) end,
    'distribution', (
      select jsonb_agg(jsonb_build_object('stars', n.stars, 'count', (
        select count(*)
        from public.ratings r
        where r.event_id = event.id and r.session_id is not distinct from p_session_id and r.stars = n.stars
      )) order by n.stars desc)
      from generate_series(1, 5) as n (stars)
    ),
    'comments', coalesce((
      select jsonb_agg(
        jsonb_build_object(
          'id', r.id,
          'text', r.comment,
          'status', case when p_session_id is not null and manager then r.comment_status end
        )
        order by md5(r.id::text)
      )
      from public.ratings r
      where r.event_id = event.id
        and r.session_id is not distinct from p_session_id
        and r.comment is not null
        and (manager or r.comment_status = 'APPROVED')
    ), '[]'::jsonb)
  );
end;
$$;

create function public.screen_comment(p_session_id text, p_comment_id uuid, p_status text)
returns void
language plpgsql
security definer
set search_path = ''
as $$
declare
  p_event_id text := (select s.event_id from public.sessions s where s.id = p_session_id);
begin
  if p_event_id is null or not public.manages_event(p_event_id) then
    raise exception 'No talk of your meetups with that ID.' using errcode = 'P0002';
  end if;
  if p_status is null or p_status not in ('APPROVED', 'HIDDEN') then
    raise exception 'Use APPROVED or HIDDEN.' using errcode = 'AN422', detail = 'status';
  end if;
  update public.ratings r
  set comment_status = p_status
  where r.id = p_comment_id and r.session_id = p_session_id and r.comment is not null;
  if not found then
    raise exception 'No comment with that ID.' using errcode = 'P0002';
  end if;
end;
$$;

revoke execute on function public.event_attendees(text) from public, anon, authenticated;
revoke execute on function public.rating_closes_at(public.events) from public, anon, authenticated;
revoke execute on function public.speaks_at(text, uuid) from public, anon, authenticated;
revoke execute on function public.may_rate(public.events, uuid) from public, anon, authenticated;
revoke execute on function public.published_event(text) from public, anon, authenticated;
revoke execute on function public.rateable_event(text) from public, anon, authenticated;
revoke execute on function public.put_rating(text, text, integer, text, boolean) from public, anon, authenticated;
revoke execute on function public.my_ratings(text) from public, anon;
revoke execute on function public.meetup_to_rate() from public, anon;
revoke execute on function public.save_ratings(text, integer, text, boolean, jsonb) from public, anon;
revoke execute on function public.feedback(text, text) from public, anon;
revoke execute on function public.screen_comment(text, uuid, text) from public, anon;
grant execute on function public.my_ratings(text) to authenticated;
grant execute on function public.meetup_to_rate() to authenticated;
grant execute on function public.save_ratings(text, integer, text, boolean, jsonb) to authenticated;
grant execute on function public.feedback(text, text) to authenticated;
grant execute on function public.screen_comment(text, uuid, text) to authenticated;
