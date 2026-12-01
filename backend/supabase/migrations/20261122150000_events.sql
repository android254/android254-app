create table public.venues (
  id text primary key,
  name text not null,
  address text not null,
  directions text,
  wifi_network text,
  wifi_password text,
  map_url text,
  created_at timestamptz not null default now(),
  check ((wifi_network is null) = (wifi_password is null))
);

create table public.sponsors (
  id text primary key,
  name text not null,
  logo_url text not null,
  website_url text,
  description text,
  created_at timestamptz not null default now()
);

create table public.events (
  id text primary key,
  chapter_id text not null references public.chapters (id) on delete cascade,
  title text not null,
  description text not null,
  starts_at timestamptz not null,
  ends_at timestamptz not null,
  doors_open_at timestamptz not null,
  location_type text not null check (location_type in ('IN_PERSON', 'ONLINE')),
  venue_id text references public.venues (id),
  join_url text,
  capacity integer check (capacity > 0),
  status text not null default 'SCHEDULED' check (status in ('SCHEDULED', 'CANCELLED')),
  cover_image_url text,
  created_at timestamptz not null default now(),
  check (ends_at > starts_at),
  check (
    (location_type = 'IN_PERSON' and venue_id is not null and join_url is null)
    or (location_type = 'ONLINE' and join_url is not null and venue_id is null)
  )
);

create index events_chapter_id_starts_at_idx on public.events (chapter_id, starts_at);

create table public.event_sponsors (
  event_id text not null references public.events (id) on delete cascade,
  sponsor_id text not null references public.sponsors (id) on delete cascade,
  role text not null check (role in ('HOST', 'SUPPORT')),
  primary key (event_id, sponsor_id)
);

create table public.speakers (
  id text primary key,
  name text not null,
  headline text,
  company text,
  avatar_url text,
  bio text,
  member_id uuid references public.members (id) on delete set null,
  created_at timestamptz not null default now()
);

create table public.sessions (
  id text primary key,
  event_id text not null references public.events (id) on delete cascade,
  title text not null,
  description text not null,
  format text not null check (format in ('TALK', 'PANEL', 'WORKSHOP', 'LIGHTNING', 'BREAK')),
  starts_at timestamptz not null,
  ends_at timestamptz not null,
  room text,
  poll_open boolean,
  poll_sponsor_id text references public.sponsors (id) on delete set null,
  created_at timestamptz not null default now(),
  check (ends_at > starts_at),
  check (poll_open is not null or poll_sponsor_id is null)
);

create index sessions_event_id_starts_at_idx on public.sessions (event_id, starts_at);

create table public.session_speakers (
  session_id text not null references public.sessions (id) on delete cascade,
  speaker_id text not null references public.speakers (id) on delete cascade,
  position integer not null default 0,
  primary key (session_id, speaker_id)
);

create table public.rsvps (
  event_id text not null references public.events (id) on delete cascade,
  member_id uuid not null references public.members (id) on delete cascade,
  status text not null check (status in ('GOING', 'WAITLISTED', 'CANCELLED')),
  created_at timestamptz not null default now(),
  updated_at timestamptz not null default now(),
  primary key (event_id, member_id)
);

create index rsvps_event_id_status_idx on public.rsvps (event_id, status, updated_at);

create table public.idempotency_keys (
  member_id uuid not null references public.members (id) on delete cascade,
  key text not null check (length(key) between 1 and 200),
  status integer not null,
  response jsonb not null,
  created_at timestamptz not null default now(),
  primary key (member_id, key)
);

alter table public.venues enable row level security;
alter table public.sponsors enable row level security;
alter table public.events enable row level security;
alter table public.event_sponsors enable row level security;
alter table public.speakers enable row level security;
alter table public.sessions enable row level security;
alter table public.session_speakers enable row level security;
alter table public.rsvps enable row level security;
alter table public.idempotency_keys enable row level security;

create policy "Venues are public" on public.venues for select to anon, authenticated using (true);
create policy "Sponsors are public" on public.sponsors for select to anon, authenticated using (true);
create policy "Events are public" on public.events for select to anon, authenticated using (true);
create policy "Event sponsors are public" on public.event_sponsors for select to anon, authenticated using (true);
create policy "Speakers are public" on public.speakers for select to anon, authenticated using (true);
create policy "Sessions are public" on public.sessions for select to anon, authenticated using (true);
create policy "Session speakers are public" on public.session_speakers for select to anon, authenticated using (true);

create policy "Members see their own RSVPs" on public.rsvps
  for select to authenticated using (member_id = (select auth.uid()) and public.is_member());

create policy "Members see their own idempotency keys" on public.idempotency_keys
  for select to authenticated using (member_id = (select auth.uid()) and public.is_member());

create policy "Members store their own idempotency keys" on public.idempotency_keys
  for insert to authenticated with check (member_id = (select auth.uid()) and public.is_member());

revoke insert, update, delete on public.venues, public.sponsors, public.events, public.event_sponsors,
  public.speakers, public.sessions, public.session_speakers, public.rsvps from anon, authenticated;
revoke update, delete on public.idempotency_keys from anon, authenticated;
revoke select, insert on public.rsvps, public.idempotency_keys from anon;

grant select on public.venues, public.sponsors, public.events, public.event_sponsors, public.speakers,
  public.sessions, public.session_speakers to anon, authenticated;
grant select on public.rsvps to authenticated;
grant select, insert on public.idempotency_keys to authenticated;

create function public.event_counts(p_event_ids text[])
returns table (event_id text, going_count integer, session_count integer)
language sql
stable
security definer
set search_path = ''
as $$
  select
    e.id,
    (select count(*)::integer from public.rsvps r where r.event_id = e.id and r.status = 'GOING'),
    (select count(*)::integer from public.sessions s where s.event_id = e.id)
  from public.events e
  where e.id = any (p_event_ids);
$$;

create function public.my_rsvp(p_event_id text)
returns table (event_id text, status text, waitlist_position integer, updated_at timestamptz)
language plpgsql
stable
security definer
set search_path = ''
as $$
declare
  event_created_at timestamptz;
  mine public.rsvps;
begin
  if not public.is_member() then
    raise exception 'Not a member' using errcode = '42501';
  end if;
  select e.created_at into event_created_at from public.events e where e.id = p_event_id;
  if not found then
    raise exception 'No event with that ID.' using errcode = 'P0002';
  end if;
  select * into mine from public.rsvps r where r.event_id = p_event_id and r.member_id = auth.uid();
  if not found then
    return query select p_event_id, 'NOT_RESPONDED'::text, null::integer, event_created_at;
    return;
  end if;
  return query select
    p_event_id,
    mine.status,
    case
      when mine.status = 'WAITLISTED' then (
        select count(*)::integer
        from public.rsvps w
        where w.event_id = p_event_id
          and w.status = 'WAITLISTED'
          and (w.updated_at, w.member_id) <= (mine.updated_at, mine.member_id)
      )
    end,
    mine.updated_at;
end;
$$;

create function public.rsvp_to_event(p_event_id text)
returns void
language plpgsql
security definer
set search_path = ''
as $$
declare
  event public.events;
  current_status text;
  going integer;
begin
  if not public.is_member() then
    raise exception 'Not a member' using errcode = '42501';
  end if;
  select * into event from public.events e where e.id = p_event_id for update;
  if not found then
    raise exception 'No event with that ID.' using errcode = 'P0002';
  end if;
  if event.status = 'CANCELLED' then
    raise exception 'The event is cancelled.' using errcode = '22023';
  end if;
  select r.status into current_status from public.rsvps r where r.event_id = p_event_id and r.member_id = auth.uid();
  if current_status in ('GOING', 'WAITLISTED') then
    raise exception 'You have already RSVP''d.' using errcode = '23505';
  end if;
  select count(*)::integer into going from public.rsvps r where r.event_id = p_event_id and r.status = 'GOING';
  insert into public.rsvps (event_id, member_id, status)
  values (
    p_event_id,
    auth.uid(),
    case when event.capacity is null or going < event.capacity then 'GOING' else 'WAITLISTED' end
  )
  on conflict (event_id, member_id) do update
    set status = excluded.status, updated_at = now();
end;
$$;

create function public.cancel_rsvp(p_event_id text)
returns void
language plpgsql
security definer
set search_path = ''
as $$
declare
  previous_status text;
begin
  if not public.is_member() then
    raise exception 'Not a member' using errcode = '42501';
  end if;
  perform 1 from public.events e where e.id = p_event_id for update;
  if not found then
    raise exception 'No event with that ID.' using errcode = 'P0002';
  end if;
  select r.status into previous_status from public.rsvps r where r.event_id = p_event_id and r.member_id = auth.uid();
  insert into public.rsvps (event_id, member_id, status)
  values (p_event_id, auth.uid(), 'CANCELLED')
  on conflict (event_id, member_id) do update
    set status = 'CANCELLED', updated_at = case when public.rsvps.status = 'CANCELLED' then public.rsvps.updated_at else now() end;
  if previous_status = 'GOING' then
    update public.rsvps
    set status = 'GOING', updated_at = now()
    where (event_id, member_id) = (
      select w.event_id, w.member_id
      from public.rsvps w
      where w.event_id = p_event_id and w.status = 'WAITLISTED'
      order by w.updated_at, w.member_id
      limit 1
    );
  end if;
end;
$$;

revoke execute on function public.event_counts(text[]) from public;
revoke execute on function public.my_rsvp(text) from public, anon;
revoke execute on function public.rsvp_to_event(text) from public, anon;
revoke execute on function public.cancel_rsvp(text) from public, anon;
grant execute on function public.event_counts(text[]) to anon, authenticated;
grant execute on function public.my_rsvp(text) to authenticated;
grant execute on function public.rsvp_to_event(text) to authenticated;
grant execute on function public.cancel_rsvp(text) to authenticated;
