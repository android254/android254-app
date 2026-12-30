-- Moves everything that starts at or after a time, and lets the meetup end later when what moved no longer fits.
create function public.move_later_sessions(p_event_id text, p_from timestamptz, p_by interval)
returns void
language plpgsql
security definer
set search_path = ''
as $$
begin
  update public.sessions s
  set starts_at = s.starts_at + p_by, ends_at = s.ends_at + p_by
  where s.event_id = p_event_id and s.starts_at >= p_from and p_by <> interval '0';

  update public.events e
  set ends_at = last.ends_at, updated_at = now()
  from (select max(s.ends_at) as ends_at from public.sessions s where s.event_id = p_event_id) last
  where e.id = p_event_id and last.ends_at > e.ends_at;
end;
$$;

create function public.check_break(p_title text, p_minutes integer)
returns void
language plpgsql
immutable
set search_path = ''
as $$
begin
  if char_length(trim(coalesce(p_title, ''))) not between 3 and 120 then
    raise exception 'Use a title of 3 to 120 characters.' using errcode = 'AN422', detail = 'title';
  end if;
  if p_minutes is null or p_minutes not between 5 and 180 then
    raise exception 'A break lasts 5 to 180 minutes.' using errcode = 'AN422', detail = 'minutes';
  end if;
end;
$$;

-- Adds a break after one item of the programme, or before all of them when `p_after_id` is null. What comes later moves
-- only by what doesn't fit in the gap that was there.
create function public.add_break(p_event_id text, p_after_id text, p_title text, p_minutes integer)
returns text
language plpgsql
security definer
set search_path = ''
as $$
declare
  event public.events := public.programme_event_for_update(p_event_id);
  running boolean := event.status = 'SCHEDULED' and event.starts_at <= now();
  previous public.sessions;
  following public.sessions;
  saved_id text := 'ses_' || replace(gen_random_uuid()::text, '-', '');
  starts timestamptz;
  ends timestamptz;
begin
  perform public.check_break(p_title, p_minutes);
  if p_after_id is not null then
    select * into previous from public.sessions s where s.id = p_after_id and s.event_id = p_event_id;
    if previous.id is null then
      raise exception 'No session with that ID.' using errcode = 'P0002';
    end if;
  end if;
  select * into following
  from public.sessions s
  where s.event_id = p_event_id and (previous.id is null or (s.starts_at, s.id) > (previous.starts_at, previous.id))
  order by s.starts_at, s.id
  limit 1;
  if event.status = 'SCHEDULED' and following.starts_at <= now() then
    raise exception '“%” has already started, so a break can''t go before it.', following.title using errcode = '23505';
  end if;

  starts := coalesce(previous.ends_at, least(event.starts_at, following.starts_at));
  if running then
    starts := greatest(starts, date_trunc('minute', now()));
  end if;
  ends := starts + make_interval(mins => p_minutes);
  if following.id is not null then
    perform public.move_later_sessions(p_event_id, following.starts_at, greatest(ends - following.starts_at, interval '0'));
  end if;
  insert into public.sessions (id, event_id, title, description, format, starts_at, ends_at)
  values (saved_id, p_event_id, trim(p_title), '', 'BREAK', starts, ends);
  perform public.move_later_sessions(p_event_id, ends, interval '0');
  return saved_id;
end;
$$;

create function public.break_for_update(p_event_id text, p_break_id text)
returns public.sessions
language plpgsql
security definer
set search_path = ''
as $$
declare
  event public.events := public.programme_event_for_update(p_event_id);
  found_break public.sessions;
begin
  select * into found_break
  from public.sessions s
  where s.id = p_break_id and s.event_id = p_event_id and s.format = 'BREAK';
  if found_break.id is null then
    raise exception 'No break with that ID.' using errcode = 'P0002';
  end if;
  if event.status = 'SCHEDULED' and found_break.ends_at <= now() then
    raise exception 'This break is over, so it can''t be changed.' using errcode = '23505';
  end if;
  return found_break;
end;
$$;

-- A longer break uses up the gap after it before anything moves. A shorter one brings what comes later forward, but
-- never to before now.
create function public.update_break(p_event_id text, p_break_id text, p_title text, p_minutes integer)
returns void
language plpgsql
security definer
set search_path = ''
as $$
declare
  current_break public.sessions := public.break_for_update(p_event_id, p_break_id);
  next_start timestamptz;
  ends timestamptz;
  shift interval;
begin
  perform public.check_break(p_title, p_minutes);
  ends := current_break.starts_at + make_interval(mins => p_minutes);
  if current_break.starts_at <= now()
    and exists (select 1 from public.events e where e.id = p_event_id and e.status = 'SCHEDULED') then
    ends := greatest(ends, least(date_trunc('minute', now()) + interval '1 minute', current_break.ends_at));
  end if;
  select min(s.starts_at) into next_start
  from public.sessions s
  where s.event_id = p_event_id and s.id <> p_break_id and s.starts_at >= current_break.ends_at;
  shift := case
    when ends < current_break.ends_at then ends - current_break.ends_at
    else greatest(ends - next_start, interval '0')
  end;

  update public.sessions s set title = trim(p_title), ends_at = ends where s.id = p_break_id;
  perform public.move_later_sessions(p_event_id, current_break.ends_at, coalesce(shift, interval '0'));
end;
$$;

create function public.remove_break(p_event_id text, p_break_id text)
returns void
language plpgsql
security definer
set search_path = ''
as $$
declare
  current_break public.sessions := public.break_for_update(p_event_id, p_break_id);
  freed_from timestamptz := current_break.starts_at;
begin
  if exists (select 1 from public.events e where e.id = p_event_id and e.status = 'SCHEDULED') then
    freed_from := greatest(freed_from, least(date_trunc('minute', now()) + interval '1 minute', current_break.ends_at));
  end if;
  delete from public.sessions s where s.id = p_break_id;
  perform public.move_later_sessions(p_event_id, current_break.ends_at, freed_from - current_break.ends_at);
end;
$$;

revoke execute on function public.move_later_sessions(text, timestamptz, interval) from public, anon, authenticated;
revoke execute on function public.check_break(text, integer) from public, anon, authenticated;
revoke execute on function public.break_for_update(text, text) from public, anon, authenticated;
revoke execute on function public.add_break(text, text, text, integer) from public, anon;
revoke execute on function public.update_break(text, text, text, integer) from public, anon;
revoke execute on function public.remove_break(text, text) from public, anon;
grant execute on function public.add_break(text, text, text, integer) to authenticated;
grant execute on function public.update_break(text, text, text, integer) to authenticated;
grant execute on function public.remove_break(text, text) to authenticated;
