-- A ticket's ID is random and only its holder ever sees it, so the QR code carries it as proof.
create table public.event_tickets (
  id text primary key default 'tkt_' || replace(gen_random_uuid()::text, '-', ''),
  event_id text not null references public.events (id) on delete cascade,
  member_id uuid not null references public.members (id) on delete cascade,
  short_code text not null check (short_code ~ '^[A-Z0-9]{6}$'),
  created_at timestamptz not null default now(),
  checked_in_at timestamptz,
  checked_in_by uuid references public.members (id) on delete set null,
  unique (event_id, member_id),
  unique (event_id, short_code)
);

create index event_tickets_member_id_idx on public.event_tickets (member_id);
create index event_tickets_checked_in_by_idx on public.event_tickets (checked_in_by);
create index event_tickets_checked_in_idx on public.event_tickets (event_id, checked_in_at desc) where checked_in_at is not null;

alter table public.event_tickets enable row level security;
revoke all on public.event_tickets from anon, authenticated;

-- Six characters that are easy to read out at a door: no 0, 1, I or O.
create function public.new_ticket_code()
returns text
language sql
volatile
set search_path = ''
as $$
  select string_agg(substr('ABCDEFGHJKLMNPQRSTUVWXYZ23456789', get_byte(random.bytes, n) % 32 + 1, 1), '' order by n)
  from (select uuid_send(gen_random_uuid()) as bytes) as random, generate_series(0, 5) as n;
$$;

create function public.is_on_list(p_event_id text, p_member_id uuid)
returns boolean
language sql
stable
security definer
set search_path = ''
as $$
  select exists (
      select 1 from public.events e
      where e.id = p_event_id and e.status = 'SCHEDULED' and e.location_type = 'IN_PERSON'
    )
    and (
      exists (
        select 1 from public.rsvps r
        where r.event_id = p_event_id and r.member_id = p_member_id and r.status = 'GOING'
      )
      or exists (select 1 from public.organisers o where o.member_id = p_member_id)
    );
$$;

create function public.ticket_entry_type(p_event_id text, p_member_id uuid)
returns text
language sql
stable
security definer
set search_path = ''
as $$
  select case
    when exists (select 1 from public.organisers o where o.member_id = p_member_id) then 'ORGANISER'
    when exists (
      select 1
      from public.sessions s
      join public.session_speakers k on k.session_id = s.id
      join public.speakers p on p.id = k.speaker_id
      where s.event_id = p_event_id and p.member_id = p_member_id
    ) then 'SPEAKER'
    else 'GENERAL'
  end;
$$;

-- The ticket is made the first time its holder opens it, so RSVPs from before this migration get one too.
create function public.my_ticket(p_event_id text)
returns table (id text, event_id text, attendee_name text, entry_type text, hall text, qr_payload text, short_code text)
language plpgsql
security definer
set search_path = ''
as $$
#variable_conflict use_column
declare
  me uuid := auth.uid();
begin
  if not public.is_member() then
    raise exception 'Not a member' using errcode = '42501';
  end if;
  if not public.is_on_list(p_event_id, me) then
    raise exception 'No ticket for this event.' using errcode = 'P0002';
  end if;
  while not exists (select 1 from public.event_tickets t where t.event_id = p_event_id and t.member_id = me) loop
    insert into public.event_tickets (event_id, member_id, short_code)
    values (p_event_id, me, public.new_ticket_code())
    on conflict do nothing;
  end loop;
  return query
    select
      t.id,
      t.event_id,
      m.display_name,
      public.ticket_entry_type(p_event_id, me),
      (
        select case when count(distinct s.room) = 1 then min(s.room) end
        from public.sessions s
        where s.event_id = p_event_id and s.format <> 'BREAK'
      ),
      'A254:' || t.id || '-' || t.short_code,
      t.short_code
    from public.event_tickets t
    join public.members m on m.id = t.member_id
    where t.event_id = p_event_id and t.member_id = me;
end;
$$;

create function public.door_event(p_event_id text)
returns public.events
language plpgsql
stable
security definer
set search_path = ''
as $$
declare
  event public.events;
begin
  if not public.is_organiser() then
    raise exception 'Only organisers can do this.' using errcode = '42501';
  end if;
  select * into event from public.events e where e.id = p_event_id and e.status <> 'DRAFT';
  if not found then
    raise exception 'No event with that ID.' using errcode = 'P0002';
  end if;
  return event;
end;
$$;

create function public.instant_text(p_at timestamptz)
returns text
language sql
immutable
set search_path = ''
as $$
  select to_char(p_at at time zone 'UTC', 'YYYY-MM-DD"T"HH24:MI:SS"Z"');
$$;

create function public.checked_in_json(p_ticket public.event_tickets, p_at timestamptz)
returns jsonb
language sql
stable
security definer
set search_path = ''
as $$
  select jsonb_build_object(
    'type', 'CHECKED_IN',
    'attendeeName', m.display_name,
    'attendeeAvatarUrl', m.avatar_url,
    'entryType', public.ticket_entry_type(p_ticket.event_id, p_ticket.member_id),
    'at', public.instant_text(p_at)
  )
  from public.members m
  where m.id = p_ticket.member_id;
$$;

-- The reply already given for this key, if any. Two requests with the same key wait for each other, so a retry can't
-- overtake the request it repeats.
create function public.door_reply(p_key text)
returns jsonb
language plpgsql
security definer
set search_path = ''
as $$
begin
  if p_key is null then
    return null;
  end if;
  perform pg_advisory_xact_lock(hashtextextended(auth.uid()::text || ':' || p_key, 0));
  return (select k.response from public.idempotency_keys k where k.member_id = auth.uid() and k.key = p_key);
end;
$$;

-- The check-in and its reply are saved together, so a retry after a lost reply gets the first answer.
create function public.check_in(p_event_id text, p_type text, p_value text, p_key text default null)
returns jsonb
language plpgsql
security definer
set search_path = ''
as $$
declare
  event public.events := public.door_event(p_event_id);
  ticket public.event_tickets;
  reply jsonb := public.door_reply(p_key);
  code text;
begin
  if reply is not null then
    return reply;
  end if;
  if event.location_type = 'ONLINE' then
    raise exception 'An online event has no door check-in.' using errcode = '23505';
  end if;
  if p_type = 'QR_PAYLOAD' and p_value ~ '^A254:tkt_[0-9a-f]{32}-[A-Z0-9]{6}$' then
    code := right(p_value, 6);
    select * into ticket
    from public.event_tickets t
    where t.id = substr(p_value, 6, 36) and t.short_code = code and t.event_id = p_event_id
    for update;
  elsif p_type = 'SHORT_CODE' and p_value ~ '^[A-Z0-9]{6}$' then
    code := p_value;
    select * into ticket from public.event_tickets t where t.short_code = code and t.event_id = p_event_id for update;
  else
    raise exception 'This is not an Android254 ticket.' using errcode = '22023';
  end if;

  if ticket.checked_in_at is not null then
    select jsonb_build_object(
      'type', 'ALREADY_CHECKED_IN',
      'attendeeName', m.display_name,
      'attendeeAvatarUrl', m.avatar_url,
      'firstCheckedInAt', public.instant_text(ticket.checked_in_at)
    ) into reply
    from public.members m
    where m.id = ticket.member_id;
  elsif ticket.id is null or not public.is_on_list(p_event_id, ticket.member_id) then
    reply := jsonb_build_object('type', 'NOT_ON_LIST', 'scannedCode', code);
  else
    update public.event_tickets t
    set checked_in_at = clock_timestamp(), checked_in_by = auth.uid()
    where t.id = ticket.id
    returning * into ticket;
    reply := public.checked_in_json(ticket, ticket.checked_in_at);
  end if;

  if p_key is not null then
    insert into public.idempotency_keys (member_id, key, status, response) values (auth.uid(), p_key, 200, reply);
  end if;
  return reply;
end;
$$;

create function public.undo_last_check_in(p_event_id text, p_key text default null)
returns jsonb
language plpgsql
security definer
set search_path = ''
as $$
declare
  event public.events := public.door_event(p_event_id);
  ticket public.event_tickets;
  reply jsonb := public.door_reply(p_key);
begin
  if reply is not null then
    return reply;
  end if;
  select * into ticket
  from public.event_tickets t
  where t.event_id = event.id and t.checked_in_at is not null
  order by t.checked_in_at desc, t.id
  limit 1
  for update;
  if not found then
    raise exception 'There is no check-in to undo.' using errcode = '23505';
  end if;
  update public.event_tickets t set checked_in_at = null, checked_in_by = null where t.id = ticket.id;
  reply := public.checked_in_json(ticket, ticket.checked_in_at);
  if p_key is not null then
    insert into public.idempotency_keys (member_id, key, status, response) values (auth.uid(), p_key, 200, reply);
  end if;
  return reply;
end;
$$;

create function public.check_in_summary(p_event_id text)
returns table (event_id text, checked_in integer, capacity integer)
language plpgsql
stable
security definer
set search_path = ''
as $$
#variable_conflict use_column
declare
  event public.events := public.door_event(p_event_id);
begin
  return query
    select event.id, count(*)::integer, event.capacity
    from public.event_tickets t
    where t.event_id = event.id and t.checked_in_at is not null;
end;
$$;

create function public.recent_check_ins(p_event_id text, p_limit integer, p_offset integer)
returns setof jsonb
language plpgsql
stable
security definer
set search_path = ''
as $$
declare
  event public.events := public.door_event(p_event_id);
begin
  return query
    select public.checked_in_json(t, t.checked_in_at)
    from public.event_tickets t
    where t.event_id = event.id and t.checked_in_at is not null
    order by t.checked_in_at desc, t.id
    limit p_limit
    offset p_offset;
end;
$$;

revoke execute on function public.new_ticket_code() from public, anon, authenticated;
revoke execute on function public.is_on_list(text, uuid) from public, anon, authenticated;
revoke execute on function public.ticket_entry_type(text, uuid) from public, anon, authenticated;
revoke execute on function public.door_event(text) from public, anon, authenticated;
revoke execute on function public.instant_text(timestamptz) from public, anon, authenticated;
revoke execute on function public.checked_in_json(public.event_tickets, timestamptz) from public, anon, authenticated;
revoke execute on function public.door_reply(text) from public, anon, authenticated;
revoke execute on function public.my_ticket(text) from public, anon;
revoke execute on function public.check_in(text, text, text, text) from public, anon;
revoke execute on function public.undo_last_check_in(text, text) from public, anon;
revoke execute on function public.check_in_summary(text) from public, anon;
revoke execute on function public.recent_check_ins(text, integer, integer) from public, anon;
grant execute on function public.my_ticket(text) to authenticated;
grant execute on function public.check_in(text, text, text, text) to authenticated;
grant execute on function public.undo_last_check_in(text, text) to authenticated;
grant execute on function public.check_in_summary(text) to authenticated;
grant execute on function public.recent_check_ins(text, integer, integer) to authenticated;
