-- A session lasts at least 5 minutes, as `change_session_times` already asks. The rest is `save_session` as it was.
create or replace function public.save_session(p_event_id text, p_session_id text, p_session jsonb)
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
  if ends - starts < interval '5 minutes' then
    raise exception 'A session lasts at least 5 minutes.' using errcode = 'AN422', detail = 'endsAt';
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
