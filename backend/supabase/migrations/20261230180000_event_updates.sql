-- No policies and no grants: the functions below decide who reads an update, because it can hold details such as a
-- door code.
create table public.event_updates (
  id text primary key default 'upd_' || replace(gen_random_uuid()::text, '-', ''),
  event_id text not null references public.events (id) on delete cascade,
  author_id uuid references public.members (id) on delete set null,
  body text not null check (char_length(body) between 1 and 500),
  request_key text,
  notified_count integer not null default 0,
  created_at timestamptz not null default now(),
  unique (event_id, author_id, request_key)
);

create index event_updates_event_id_idx on public.event_updates (event_id, created_at desc);
create index event_updates_author_id_idx on public.event_updates (author_id);

alter table public.event_updates enable row level security;
revoke all on public.event_updates from anon, authenticated;

alter table public.notifications drop constraint notifications_type_check;
alter table public.notifications add constraint notifications_type_check check (type in (
  'TALK_ACCEPTED', 'MEETUP_REMINDER', 'MENTOR_ASSIGNED', 'RECORDING_AVAILABLE', 'TRENDING_TOPIC',
  'WAITLIST_PROMOTED', 'EVENT_CANCELLED', 'EVENT_ANNOUNCED', 'EVENT_UPDATE', 'RSVP_RECEIVED', 'RATE_MEETUP',
  'CONNECTION_REQUEST', 'GENERAL'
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
        when p_type in ('WAITLIST_PROMOTED', 'EVENT_CANCELLED', 'EVENT_ANNOUNCED', 'EVENT_UPDATE', 'RATE_MEETUP') then s.events
        when p_type = 'RSVP_RECEIVED' then s.rsvps
        else true
      end
      from public.notification_settings s
      where s.member_id = p_member_id
    ),
    true
  );
$$;

-- Running the day is stricter than manages_event: the caller must be one of the meetup's listed organisers.
create function public.runs_event(p_event_id text)
returns boolean
language sql
stable
security definer
set search_path = ''
as $$
  select public.is_organiser()
    and exists (select 1 from public.event_organisers o where o.event_id = p_event_id and o.member_id = auth.uid());
$$;

create function public.run_event_ids()
returns setof text
language sql
stable
security definer
set search_path = ''
as $$
  select o.event_id from public.event_organisers o where o.member_id = auth.uid() and public.is_organiser();
$$;

create function public.running_event_for_update(p_event_id text)
returns public.events
language plpgsql
security definer
set search_path = ''
as $$
declare
  event public.events := public.managed_event_for_update(p_event_id);
begin
  if not public.runs_event(p_event_id) then
    raise exception 'Only this meetup''s own organisers can do this. Edit the meetup to add yourself.' using errcode = '42501';
  end if;
  return event;
end;
$$;

create function public.event_audience(p_event_id text, p_except uuid)
returns uuid[]
language sql
stable
set search_path = ''
as $$
  select array(
    select r.member_id
    from public.rsvps r
    where r.event_id = p_event_id and r.status = 'GOING' and r.member_id is distinct from p_except
  );
$$;

create function public.my_event_updates(p_event_id text)
returns table (id text, body text, created_at timestamptz)
language sql
stable
security definer
set search_path = ''
as $$
  select u.id, u.body, u.created_at
  from public.event_updates u
  where u.event_id = p_event_id
    and public.is_member()
    and (
      public.manages_event(p_event_id)
      or exists (
        select 1 from public.rsvps r
        where r.event_id = p_event_id and r.member_id = auth.uid() and r.status = 'GOING'
      )
    )
  order by u.created_at desc, u.id;
$$;

create function public.event_audience_count(p_event_id text)
returns integer
language sql
stable
security definer
set search_path = ''
as $$
  select case when public.manages_event(p_event_id) then cardinality(public.event_audience(p_event_id, auth.uid())) end;
$$;

-- The event's row is locked, so the same request sent twice at once still makes one update.
create function public.send_event_update(p_event_id text, p_body text, p_request_key text)
returns table (id text, body text, created_at timestamptz, notified_count integer)
language plpgsql
security definer
set search_path = ''
as $$
#variable_conflict use_column
declare
  event public.events := public.running_event_for_update(p_event_id);
  clean_body text := trim(coalesce(p_body, ''));
  saved public.event_updates;
begin
  select * into saved
  from public.event_updates u
  where u.event_id = p_event_id and u.author_id = auth.uid() and u.request_key = p_request_key;

  if saved.id is null then
    if event.status <> 'SCHEDULED' then
      raise exception 'Updates can only be sent for a published meetup.' using errcode = '23505';
    end if;
    if event.ends_at <= now() then
      raise exception 'This meetup has ended.' using errcode = '23505';
    end if;
    if char_length(clean_body) not between 1 and 500 then
      raise exception 'Write an update of up to 500 characters.' using errcode = 'AN422', detail = 'text';
    end if;
    insert into public.event_updates (event_id, author_id, body, request_key)
    values (p_event_id, auth.uid(), clean_body, p_request_key)
    returning * into saved;

    saved.notified_count := public.notify_about_event(
      public.event_audience(p_event_id, auth.uid()),
      'EVENT_UPDATE',
      event.title,
      clean_body,
      p_event_id,
      'update:' || saved.id,
      event.ends_at
    );
    update public.event_updates u set notified_count = saved.notified_count where u.id = saved.id;
  end if;

  return query select saved.id, saved.body, saved.created_at, saved.notified_count;
end;
$$;

revoke execute on function public.runs_event(text) from public, anon;
revoke execute on function public.run_event_ids() from public, anon;
revoke execute on function public.running_event_for_update(text) from public, anon, authenticated;
revoke execute on function public.event_audience(text, uuid) from public, anon, authenticated;
revoke execute on function public.my_event_updates(text) from public, anon;
revoke execute on function public.event_audience_count(text) from public, anon;
revoke execute on function public.send_event_update(text, text, text) from public, anon;
grant execute on function public.runs_event(text) to authenticated;
grant execute on function public.run_event_ids() to authenticated;
grant execute on function public.my_event_updates(text) to authenticated;
grant execute on function public.event_audience_count(text) to authenticated;
grant execute on function public.send_event_update(text, text, text) to authenticated;
