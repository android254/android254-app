alter table public.events drop constraint events_status_check;
alter table public.events add constraint events_status_check check (status in ('DRAFT', 'SCHEDULED', 'CANCELLED'));
alter table public.events
  add column created_by uuid references public.members (id) on delete set null,
  add column updated_at timestamptz not null default now(),
  add column announced_at timestamptz;

create index events_created_by_idx on public.events (created_by);

create table public.event_topics (
  event_id text not null references public.events (id) on delete cascade,
  topic_id text not null references public.topics (id) on delete cascade,
  primary key (event_id, topic_id)
);

create index event_topics_topic_id_idx on public.event_topics (topic_id);

create table public.event_organisers (
  event_id text not null references public.events (id) on delete cascade,
  member_id uuid not null references public.members (id) on delete cascade,
  primary key (event_id, member_id)
);

create index event_organisers_member_id_idx on public.event_organisers (member_id);

alter table public.event_topics enable row level security;
alter table public.event_organisers enable row level security;
revoke all on public.event_topics, public.event_organisers from anon, authenticated;
grant select on public.event_topics to anon, authenticated;

create function public.is_organiser()
returns boolean
language sql
stable
security definer
set search_path = ''
as $$
  select public.is_member() and exists (select 1 from public.organisers o where o.member_id = auth.uid());
$$;

-- An event nobody organises, such as one added by hand, can be managed by any organiser.
create function public.manages_event(p_event_id text)
returns boolean
language sql
stable
security definer
set search_path = ''
as $$
  select public.is_organiser()
    and exists (select 1 from public.events e where e.id = p_event_id)
    and (
      exists (select 1 from public.event_organisers o where o.event_id = p_event_id and o.member_id = auth.uid())
      or not exists (
        select 1
        from public.event_organisers o
        join public.organisers team on team.member_id = o.member_id
        where o.event_id = p_event_id
      )
    );
$$;

drop policy "Events are public" on public.events;
drop policy "Event sponsors are public" on public.event_sponsors;
drop policy "Sessions are public" on public.sessions;
drop policy "Session speakers are public" on public.session_speakers;

create policy "Published events are public" on public.events
  for select to anon, authenticated using (status <> 'DRAFT');
create policy "Organisers see their drafts" on public.events
  for select to authenticated using (status = 'DRAFT' and public.manages_event(id));

create policy "Sponsors of visible events are public" on public.event_sponsors
  for select to anon, authenticated using (exists (select 1 from public.events e where e.id = event_id));
create policy "Topics of visible events are public" on public.event_topics
  for select to anon, authenticated using (exists (select 1 from public.events e where e.id = event_id));
create policy "Sessions of visible events are public" on public.sessions
  for select to anon, authenticated using (exists (select 1 from public.events e where e.id = event_id));
create policy "Speakers of visible sessions are public" on public.session_speakers
  for select to anon, authenticated using (exists (select 1 from public.sessions s where s.id = session_id));

create function public.refuse_draft_rsvp()
returns trigger
language plpgsql
security definer
set search_path = ''
as $$
begin
  if exists (select 1 from public.events e where e.id = new.event_id and e.status = 'DRAFT') then
    raise exception 'No event with that ID.' using errcode = 'P0002';
  end if;
  return new;
end;
$$;

create trigger refuse_draft_rsvp
  before insert on public.rsvps
  for each row execute function public.refuse_draft_rsvp();

create function public.organiser_team()
returns table (id uuid, display_name text, github_handle text, avatar_url text)
language plpgsql
stable
security definer
set search_path = ''
as $$
#variable_conflict use_column
begin
  if not public.is_organiser() then
    raise exception 'Only organisers can do this.' using errcode = '42501';
  end if;
  return query
    select m.id, m.display_name, m.github_handle, m.avatar_url
    from public.organisers o
    join public.members m on m.id = o.member_id
    order by lower(m.display_name), m.id;
end;
$$;

create function public.event_organiser_summaries(p_event_ids text[])
returns table (event_id text, id uuid, display_name text, github_handle text, avatar_url text)
language sql
stable
security definer
set search_path = ''
as $$
  select o.event_id, m.id, m.display_name, m.github_handle, m.avatar_url
  from public.event_organisers o
  join public.events e on e.id = o.event_id
  join public.members m on m.id = o.member_id
  where o.event_id = any (p_event_ids)
    and (e.status <> 'DRAFT' or public.manages_event(e.id))
  order by (m.id = e.created_by) desc nulls last, lower(m.display_name), m.id;
$$;

create function public.managed_event_ids()
returns setof text
language sql
stable
security definer
set search_path = ''
as $$
  select e.id from public.events e where public.is_organiser() and public.manages_event(e.id);
$$;

create function public.managed_event_for_update(p_event_id text)
returns public.events
language plpgsql
security definer
set search_path = ''
as $$
declare
  event public.events;
begin
  if not public.is_organiser() then
    raise exception 'Only organisers can do this.' using errcode = '42501';
  end if;
  select * into event from public.events e where e.id = p_event_id for update;
  if not found or (event.status = 'DRAFT' and not public.manages_event(p_event_id)) then
    raise exception 'No event with that ID.' using errcode = 'P0002';
  end if;
  if not public.manages_event(p_event_id) then
    raise exception 'Only this meetup''s organisers can change it.' using errcode = '42501';
  end if;
  return event;
end;
$$;

create function public.save_event(p_event_id text, p_event jsonb)
returns text
language plpgsql
security definer
set search_path = ''
as $$
declare
  saved_id text := p_event_id;
  before public.events;
  clean_title text := trim(coalesce(p_event ->> 'title', ''));
  clean_description text := trim(coalesce(p_event ->> 'description', ''));
  chapter text := p_event ->> 'chapterId';
  starts timestamptz;
  ends timestamptz;
  doors timestamptz;
  kind text := p_event ->> 'locationType';
  link text := nullif(trim(coalesce(p_event ->> 'joinUrl', '')), '');
  venue text := p_event ->> 'venueId';
  new_venue jsonb := p_event -> 'newVenue';
  seats integer;
  topics text[];
  team uuid[];
  owner uuid;
  going integer;
begin
  if not public.is_organiser() then
    raise exception 'Only organisers can do this.' using errcode = '42501';
  end if;

  if p_event_id is not null then
    before := public.managed_event_for_update(p_event_id);
    if before.status = 'CANCELLED' then
      raise exception 'A cancelled meetup can''t be changed.' using errcode = '23505';
    end if;
    if before.status = 'SCHEDULED' and before.ends_at <= now() then
      raise exception 'This meetup has ended, so it can''t be changed.' using errcode = '23505';
    end if;
  end if;

  if char_length(clean_title) not between 3 and 120 then
    raise exception 'Use a title of 3 to 120 characters.' using errcode = 'AN422', detail = 'title';
  end if;
  if char_length(clean_description) not between 1 and 5000 then
    raise exception 'Describe the meetup in up to 5,000 characters.' using errcode = 'AN422', detail = 'description';
  end if;
  if not exists (select 1 from public.chapters c where c.id = chapter) then
    raise exception 'Pick a chapter.' using errcode = 'AN422', detail = 'chapterId';
  end if;

  begin
    starts := (p_event ->> 'startsAt')::timestamptz;
    ends := (p_event ->> 'endsAt')::timestamptz;
    doors := coalesce((p_event ->> 'doorsOpenAt')::timestamptz, starts);
  exception when others then
    raise exception 'Use a valid date and time.' using errcode = 'AN422', detail = 'startsAt';
  end;
  if starts is null then
    raise exception 'Pick a date and start time.' using errcode = 'AN422', detail = 'startsAt';
  end if;
  if starts <= now() and starts is distinct from before.starts_at then
    raise exception 'Pick a start time that hasn''t passed.' using errcode = 'AN422', detail = 'startsAt';
  end if;
  if ends is null or ends <= starts then
    raise exception 'The end must be after the start.' using errcode = 'AN422', detail = 'endsAt';
  end if;
  if doors > starts then
    raise exception 'Doors can''t open after the start.' using errcode = 'AN422', detail = 'doorsOpenAt';
  end if;

  if p_event ->> 'capacity' is not null then
    if p_event ->> 'capacity' !~ '^[0-9]{1,5}$' or (p_event ->> 'capacity')::integer < 1 then
      raise exception 'Use a whole number of seats from 1 to 99,999.' using errcode = 'AN422', detail = 'capacity';
    end if;
    seats := (p_event ->> 'capacity')::integer;
  end if;

  if kind = 'ONLINE' then
    if link is null or link !~* '^https://[^\s]+$' then
      raise exception 'Add a link that starts with https://.' using errcode = 'AN422', detail = 'joinUrl';
    end if;
    venue := null;
  elsif kind = 'IN_PERSON' then
    link := null;
    if jsonb_typeof(new_venue) = 'object' then
      if char_length(trim(coalesce(new_venue ->> 'name', ''))) not between 1 and 120 then
        raise exception 'Add the venue''s name.' using errcode = 'AN422', detail = 'venueName';
      end if;
      if char_length(trim(coalesce(new_venue ->> 'address', ''))) not between 1 and 300 then
        raise exception 'Add the venue''s address.' using errcode = 'AN422', detail = 'venueAddress';
      end if;
      if nullif(trim(coalesce(new_venue ->> 'mapUrl', '')), '') !~* '^https://[^\s]+$' then
        raise exception 'Add a map link that starts with https://.' using errcode = 'AN422', detail = 'venueMapUrl';
      end if;
      select v.id into venue
      from public.venues v
      where lower(v.name) = lower(trim(new_venue ->> 'name')) and lower(v.address) = lower(trim(new_venue ->> 'address'))
      order by v.created_at
      limit 1;
      if venue is null then
        venue := 'ven_' || replace(gen_random_uuid()::text, '-', '');
        insert into public.venues (id, name, address, directions, map_url)
        values (
          venue,
          trim(new_venue ->> 'name'),
          trim(new_venue ->> 'address'),
          left(nullif(trim(coalesce(new_venue ->> 'directions', '')), ''), 500),
          nullif(trim(coalesce(new_venue ->> 'mapUrl', '')), '')
        );
      end if;
    elsif venue is null or not exists (select 1 from public.venues v where v.id = venue) then
      raise exception 'Pick a venue.' using errcode = 'AN422', detail = 'venueId';
    end if;
  else
    raise exception 'Choose in person or online.' using errcode = 'AN422', detail = 'locationType';
  end if;

  topics := array(select distinct jsonb_array_elements_text(coalesce(p_event -> 'topicIds', '[]')));
  if cardinality(topics) > 10 then
    raise exception 'Pick up to 10 topics.' using errcode = 'AN422', detail = 'topicIds';
  end if;
  if exists (
    select 1 from unnest(topics) as t
    where not exists (select 1 from public.topics k where k.id = t and not k.is_custom)
  ) then
    raise exception 'Pick topics from the list.' using errcode = 'AN422', detail = 'topicIds';
  end if;

  owner := case when p_event_id is null then auth.uid() else before.created_by end;
  begin
    team := array(select jsonb_array_elements_text(coalesce(p_event -> 'organiserIds', '[]'))::uuid);
  exception when invalid_text_representation then
    raise exception 'Pick organisers from the team.' using errcode = 'AN422', detail = 'organiserIds';
  end;
  if exists (
    select 1 from unnest(team) as t
    where not exists (select 1 from public.organisers o where o.member_id = t)
  ) then
    raise exception 'Pick organisers from the team.' using errcode = 'AN422', detail = 'organiserIds';
  end if;
  -- The person saving and the person who created it stay on, so nobody locks themselves out.
  team := array(select distinct t from unnest(team || auth.uid() || owner) as t where t is not null);

  if p_event_id is null then
    saved_id := 'evt_' || replace(gen_random_uuid()::text, '-', '');
    insert into public.events (
      id, chapter_id, title, description, starts_at, ends_at, doors_open_at, location_type, venue_id, join_url,
      capacity, status, created_by
    )
    values (
      saved_id, chapter, clean_title, clean_description, starts, ends, doors, kind, venue, link, seats, 'DRAFT', owner
    );
  else
    select count(*)::integer into going from public.rsvps r where r.event_id = p_event_id and r.status = 'GOING';
    if seats < going then
      raise exception '% people are already going, so there must be at least that many seats.', going
        using errcode = 'AN422', detail = 'capacity';
    end if;
    update public.events e
    set chapter_id = chapter, title = clean_title, description = clean_description, starts_at = starts, ends_at = ends,
        doors_open_at = doors, location_type = kind, venue_id = venue, join_url = link, capacity = seats,
        updated_at = now()
    where e.id = p_event_id;
    update public.rsvps r
    set status = 'GOING', updated_at = now()
    where r.event_id = p_event_id
      and r.member_id in (
        select w.member_id
        from public.rsvps w
        where w.event_id = p_event_id and w.status = 'WAITLISTED'
        order by w.updated_at, w.member_id
        limit case when seats is null then null else seats - going end
      );
  end if;

  delete from public.event_topics t where t.event_id = saved_id;
  insert into public.event_topics (event_id, topic_id) select saved_id, t from unnest(topics) as t;
  delete from public.event_organisers o where o.event_id = saved_id;
  insert into public.event_organisers (event_id, member_id) select saved_id, t from unnest(team) as t;
  return saved_id;
end;
$$;

create function public.publish_event(p_event_id text)
returns void
language plpgsql
security definer
set search_path = ''
as $$
declare
  event public.events := public.managed_event_for_update(p_event_id);
begin
  if event.status <> 'DRAFT' then
    raise exception 'This meetup is already published.' using errcode = '23505';
  end if;
  if event.starts_at <= now() then
    raise exception 'Pick a start time that hasn''t passed.' using errcode = 'AN422', detail = 'startsAt';
  end if;
  update public.events e set status = 'SCHEDULED', updated_at = now() where e.id = p_event_id;
end;
$$;

create function public.cancel_event(p_event_id text)
returns void
language plpgsql
security definer
set search_path = ''
as $$
declare
  event public.events := public.managed_event_for_update(p_event_id);
begin
  if event.status = 'DRAFT' then
    raise exception 'A draft can be removed instead.' using errcode = '23505';
  end if;
  if event.status = 'CANCELLED' then
    raise exception 'This meetup is already cancelled.' using errcode = '23505';
  end if;
  if event.ends_at <= now() then
    raise exception 'This meetup has ended, so it can''t be cancelled.' using errcode = '23505';
  end if;
  update public.events e set status = 'CANCELLED', updated_at = now() where e.id = p_event_id;
end;
$$;

create function public.remove_event(p_event_id text)
returns void
language plpgsql
security definer
set search_path = ''
as $$
begin
  perform public.managed_event_for_update(p_event_id);
  if exists (
    select 1 from public.rsvps r where r.event_id = p_event_id and r.status in ('GOING', 'WAITLISTED')
  ) then
    raise exception 'People have RSVP''d, so cancel this meetup instead.' using errcode = '23505';
  end if;
  delete from public.notifications n where n.target ->> 'type' = 'EVENT' and n.target ->> 'id' = p_event_id;
  delete from public.events e where e.id = p_event_id;
end;
$$;

create function public.announce_event(p_event_id text)
returns integer
language plpgsql
security definer
set search_path = ''
as $$
declare
  event public.events := public.managed_event_for_update(p_event_id);
  place text;
begin
  if event.status <> 'SCHEDULED' then
    raise exception 'Only a published meetup can be announced.' using errcode = '23505';
  end if;
  if event.starts_at <= now() then
    raise exception 'This meetup has already started.' using errcode = '23505';
  end if;
  if event.announced_at is not null then
    raise exception 'This meetup has already been announced.' using errcode = '23505';
  end if;
  select v.name into place from public.venues v where v.id = event.venue_id;
  update public.events e set announced_at = now() where e.id = p_event_id;
  return public.notify_about_event(
    array(
      select m.id
      from public.members m
      where m.id <> auth.uid()
        and (
          m.home_chapter_id = event.chapter_id
          or exists (
            select 1 from public.member_followed_chapters f
            where f.member_id = m.id and f.chapter_id = event.chapter_id
          )
        )
    ),
    'EVENT_ANNOUNCED',
    'New meetup: ' || event.title,
    format(
      '%s at %s, %s. RSVP to save your spot.',
      public.event_day_text(event.starts_at),
      public.event_time_text(event.starts_at),
      coalesce('at ' || place, 'online')
    ),
    p_event_id,
    'announced:' || p_event_id,
    event.starts_at
  );
end;
$$;

alter table public.notifications drop constraint notifications_type_check;
alter table public.notifications add constraint notifications_type_check check (type in (
  'TALK_ACCEPTED', 'MEETUP_REMINDER', 'MENTOR_ASSIGNED', 'RECORDING_AVAILABLE', 'TRENDING_TOPIC',
  'WAITLIST_PROMOTED', 'EVENT_CANCELLED', 'EVENT_ANNOUNCED', 'CONNECTION_REQUEST', 'GENERAL'
));

create or replace function public.wants_push(p_member_id uuid, p_type text)
returns boolean
language sql
stable
set search_path = ''
as $$
  select coalesce(
    (
      select case
        when p_type = 'MEETUP_REMINDER' then s.meetup_reminders
        when p_type in ('WAITLIST_PROMOTED', 'EVENT_CANCELLED', 'EVENT_ANNOUNCED') then s.events
        else true
      end
      from public.notification_settings s
      where s.member_id = p_member_id
    ),
    true
  );
$$;

-- Anyone can open a poster by its address. Only the `organiser` function adds or removes one, so there are no policies.
insert into storage.buckets (id, name, public, file_size_limit, allowed_mime_types)
values ('event-posters', 'event-posters', true, 2097152, array['image/jpeg', 'image/png', 'image/webp'])
on conflict (id) do update
  set public = excluded.public,
      file_size_limit = excluded.file_size_limit,
      allowed_mime_types = excluded.allowed_mime_types;

grant select, update on public.events to service_role;

revoke execute on function public.is_organiser() from public, anon;
revoke execute on function public.manages_event(text) from public, anon;
revoke execute on function public.refuse_draft_rsvp() from public, anon, authenticated;
revoke execute on function public.organiser_team() from public, anon;
revoke execute on function public.event_organiser_summaries(text[]) from public;
revoke execute on function public.managed_event_ids() from public, anon;
revoke execute on function public.managed_event_for_update(text) from public, anon, authenticated;
revoke execute on function public.save_event(text, jsonb) from public, anon;
revoke execute on function public.publish_event(text) from public, anon;
revoke execute on function public.cancel_event(text) from public, anon;
revoke execute on function public.remove_event(text) from public, anon;
revoke execute on function public.announce_event(text) from public, anon;
grant execute on function public.is_organiser() to authenticated;
grant execute on function public.manages_event(text) to authenticated;
grant execute on function public.organiser_team() to authenticated;
grant execute on function public.event_organiser_summaries(text[]) to anon, authenticated;
grant execute on function public.managed_event_ids() to authenticated;
grant execute on function public.save_event(text, jsonb) to authenticated;
grant execute on function public.publish_event(text) to authenticated;
grant execute on function public.cancel_event(text) to authenticated;
grant execute on function public.remove_event(text) to authenticated;
grant execute on function public.announce_event(text) to authenticated;
