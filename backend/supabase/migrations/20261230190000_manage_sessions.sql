-- For anything that changes a meetup's programme: locks the meetup, and refuses one that was cancelled or has ended.
create function public.programme_event_for_update(p_event_id text)
returns public.events
language plpgsql
security definer
set search_path = ''
as $$
declare
  event public.events := public.running_event_for_update(p_event_id);
begin
  if event.status = 'CANCELLED' then
    raise exception 'A cancelled meetup can''t be changed.' using errcode = '23505';
  end if;
  if event.status = 'SCHEDULED' and event.ends_at <= now() then
    raise exception 'This meetup has ended, so it can''t be changed.' using errcode = '23505';
  end if;
  return event;
end;
$$;

create function public.eat_time(p_at timestamptz)
returns text
language sql
immutable
set search_path = ''
as $$
  select to_char(p_at at time zone 'Africa/Nairobi', 'FMHH12:MI AM');
$$;

-- Each speaker is `{speakerId}`, `{memberId}` or `{name, headline}`. A member keeps one speaker row across meetups.
create function public.save_session_speakers(p_session_id text, p_speakers jsonb)
returns void
language plpgsql
security definer
set search_path = ''
as $$
declare
  item jsonb;
  member public.members;
  picked text;
  ids text[] := '{}';
begin
  if jsonb_typeof(p_speakers) is distinct from 'array' then
    p_speakers := '[]';
  end if;
  if jsonb_array_length(p_speakers) > 10 then
    raise exception 'Add up to 10 speakers.' using errcode = 'AN422', detail = 'speakers';
  end if;

  for item in select value from jsonb_array_elements(p_speakers) loop
    picked := null;
    if item ->> 'speakerId' is not null then
      select s.id into picked from public.speakers s where s.id = item ->> 'speakerId';
    elsif item ->> 'memberId' is not null then
      select * into member from public.members m where m.id::text = item ->> 'memberId';
      if member.id is not null then
        select s.id into picked from public.speakers s where s.member_id = member.id order by s.created_at, s.id limit 1;
        if picked is null then
          picked := 'spk_' || replace(gen_random_uuid()::text, '-', '');
          insert into public.speakers (id, name, headline, avatar_url, bio, member_id)
          values (picked, member.display_name, member.headline, member.avatar_url, member.bio, member.id);
        end if;
      end if;
    elsif char_length(trim(coalesce(item ->> 'name', ''))) between 1 and 80
      and char_length(trim(coalesce(item ->> 'headline', ''))) <= 120 then
      picked := 'spk_' || replace(gen_random_uuid()::text, '-', '');
      insert into public.speakers (id, name, headline)
      values (picked, trim(item ->> 'name'), nullif(trim(coalesce(item ->> 'headline', '')), ''));
    end if;
    if picked is null then
      raise exception 'Pick a member, or add the speaker''s name.' using errcode = 'AN422', detail = 'speakers';
    end if;
    if picked <> all (ids) then
      ids := ids || picked;
    end if;
  end loop;

  delete from public.session_speakers k where k.session_id = p_session_id;
  insert into public.session_speakers (session_id, speaker_id, position)
  select p_session_id, id, place - 1 from unnest(ids) with ordinality as picked_ids (id, place);
end;
$$;

-- Speakers are public, so one added here goes away with their last session. It waits for the end of the transaction,
-- because saving a session replaces its speakers.
create function public.remove_unused_speaker()
returns trigger
language plpgsql
security definer
set search_path = ''
as $$
begin
  delete from public.speakers s
  where s.id = old.speaker_id
    and s.id ~ '^spk_[0-9a-f]{32}$'
    and not exists (select 1 from public.session_speakers k where k.speaker_id = s.id);
  return null;
end;
$$;

create constraint trigger remove_unused_speaker
  after delete on public.session_speakers
  deferrable initially deferred
  for each row execute function public.remove_unused_speaker();

create function public.save_session(p_event_id text, p_session_id text, p_session jsonb)
returns text
language plpgsql
security definer
set search_path = ''
as $$
declare
  event public.events := public.programme_event_for_update(p_event_id);
  saved_id text := p_session_id;
  clean_title text := trim(coalesce(p_session ->> 'title', ''));
  clean_description text := trim(coalesce(p_session ->> 'description', ''));
  clean_room text := nullif(trim(coalesce(p_session ->> 'room', '')), '');
  kind text := p_session ->> 'format';
  starts timestamptz;
  ends timestamptz;
  clash public.sessions;
begin
  if p_session_id is not null
    and not exists (select 1 from public.sessions s where s.id = p_session_id and s.event_id = p_event_id) then
    raise exception 'No session with that ID.' using errcode = 'P0002';
  end if;
  if char_length(clean_title) not between 3 and 120 then
    raise exception 'Use a title of 3 to 120 characters.' using errcode = 'AN422', detail = 'title';
  end if;
  if char_length(clean_description) > 5000 then
    raise exception 'Describe the session in up to 5,000 characters.' using errcode = 'AN422', detail = 'description';
  end if;
  if char_length(clean_room) > 60 then
    raise exception 'Use a room name of up to 60 characters.' using errcode = 'AN422', detail = 'room';
  end if;
  if kind is null or kind not in ('TALK', 'PANEL', 'WORKSHOP', 'LIGHTNING') then
    raise exception 'Pick what kind of session it is.' using errcode = 'AN422', detail = 'format';
  end if;

  begin
    starts := (p_session ->> 'startsAt')::timestamptz;
    ends := (p_session ->> 'endsAt')::timestamptz;
  exception when others then
    raise exception 'Use a valid time.' using errcode = 'AN422', detail = 'startsAt';
  end;
  if starts is null or starts < event.doors_open_at or starts >= event.ends_at then
    raise exception 'Start it between % and %, while the meetup is on.', public.eat_time(event.doors_open_at), public.eat_time(event.ends_at)
      using errcode = 'AN422', detail = 'startsAt';
  end if;
  if ends is null or ends <= starts then
    raise exception 'The end must be after the start.' using errcode = 'AN422', detail = 'endsAt';
  end if;
  if ends > event.ends_at then
    raise exception 'The meetup ends at %.', public.eat_time(event.ends_at) using errcode = 'AN422', detail = 'endsAt';
  end if;
  select * into clash
  from public.sessions s
  where s.event_id = p_event_id and s.id is distinct from p_session_id and s.starts_at < ends and s.ends_at > starts
  order by s.starts_at, s.id
  limit 1;
  if clash.id is not null then
    raise exception '“%” is on from % to %. Pick another time.', clash.title, public.eat_time(clash.starts_at), public.eat_time(clash.ends_at)
      using errcode = 'AN422', detail = 'overlap';
  end if;

  if p_session_id is null then
    saved_id := 'ses_' || replace(gen_random_uuid()::text, '-', '');
    insert into public.sessions (id, event_id, title, description, format, starts_at, ends_at, room)
    values (saved_id, p_event_id, clean_title, clean_description, kind, starts, ends, clean_room);
  else
    update public.sessions s
    set title = clean_title, description = clean_description, format = kind, starts_at = starts, ends_at = ends,
        room = clean_room
    where s.id = p_session_id;
  end if;
  perform public.save_session_speakers(saved_id, p_session -> 'speakers');
  return saved_id;
end;
$$;

create function public.remove_session(p_event_id text, p_session_id text)
returns void
language plpgsql
security definer
set search_path = ''
as $$
begin
  perform public.programme_event_for_update(p_event_id);
  delete from public.sessions s where s.id = p_session_id and s.event_id = p_event_id;
  if not found then
    raise exception 'No session with that ID.' using errcode = 'P0002';
  end if;
end;
$$;

-- Swaps two sessions that follow each other. The pair keeps its start, its end and the gap between them, so nothing
-- else moves. Asking again for an order they already have changes nothing, which makes a retry safe.
create function public.place_session(p_event_id text, p_session_id text, p_other_id text, p_before boolean)
returns void
language plpgsql
security definer
set search_path = ''
as $$
declare
  event public.events := public.programme_event_for_update(p_event_id);
  earlier public.sessions;
  later public.sessions;
  gap interval;
begin
  select * into earlier
  from public.sessions s
  where s.event_id = p_event_id and s.id in (p_session_id, p_other_id)
  order by s.starts_at, s.id
  limit 1;
  select * into later
  from public.sessions s
  where s.event_id = p_event_id and s.id in (p_session_id, p_other_id) and s.id <> earlier.id;
  if later.id is null then
    raise exception 'No session with that ID.' using errcode = 'P0002';
  end if;
  if (earlier.id = p_session_id) = p_before then
    return;
  end if;
  if exists (
    select 1
    from public.sessions s
    where s.event_id = p_event_id
      and (s.starts_at, s.id) > (earlier.starts_at, earlier.id)
      and (s.starts_at, s.id) < (later.starts_at, later.id)
  ) then
    raise exception 'The programme has changed. Check it and try again.' using errcode = '23505';
  end if;
  if event.status = 'SCHEDULED' and earlier.starts_at <= now() then
    raise exception '“%” has already started, so it can''t change places.', earlier.title using errcode = '23505';
  end if;

  gap := greatest(later.starts_at - earlier.ends_at, interval '0');
  update public.sessions s
  set starts_at = earlier.starts_at, ends_at = earlier.starts_at + (later.ends_at - later.starts_at)
  where s.id = later.id;
  update public.sessions s
  set starts_at = earlier.starts_at + (later.ends_at - later.starts_at) + gap,
      ends_at = earlier.starts_at + (later.ends_at - later.starts_at) + gap + (earlier.ends_at - earlier.starts_at)
  where s.id = earlier.id;
end;
$$;

-- A meetup that moves to another date or time takes its programme with it.
create function public.move_sessions_with_event()
returns trigger
language plpgsql
security definer
set search_path = ''
as $$
begin
  update public.sessions s
  set starts_at = s.starts_at + (new.starts_at - old.starts_at), ends_at = s.ends_at + (new.starts_at - old.starts_at)
  where s.event_id = new.id;
  return null;
end;
$$;

create trigger move_sessions_with_event
  after update of starts_at on public.events
  for each row when (old.starts_at is distinct from new.starts_at)
  execute function public.move_sessions_with_event();

revoke execute on function public.programme_event_for_update(text) from public, anon, authenticated;
revoke execute on function public.eat_time(timestamptz) from public, anon, authenticated;
revoke execute on function public.save_session_speakers(text, jsonb) from public, anon, authenticated;
revoke execute on function public.remove_unused_speaker() from public, anon, authenticated;
revoke execute on function public.move_sessions_with_event() from public, anon, authenticated;
revoke execute on function public.save_session(text, text, jsonb) from public, anon;
revoke execute on function public.remove_session(text, text) from public, anon;
revoke execute on function public.place_session(text, text, text, boolean) from public, anon;
grant execute on function public.save_session(text, text, jsonb) to authenticated;
grant execute on function public.remove_session(text, text) to authenticated;
grant execute on function public.place_session(text, text, text, boolean) to authenticated;
