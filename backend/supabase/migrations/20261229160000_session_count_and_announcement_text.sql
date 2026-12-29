create or replace function public.event_counts(p_event_ids text[])
returns table (event_id text, going_count integer, session_count integer)
language sql
stable
security definer
set search_path = ''
as $$
  select
    e.id,
    (select count(*)::integer from public.rsvps r where r.event_id = e.id and r.status = 'GOING'),
    (select count(*)::integer from public.sessions s where s.event_id = e.id and s.format <> 'BREAK')
  from public.events e
  where e.id = any (p_event_ids);
$$;

create or replace function public.announce_event(p_event_id text)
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
    event.title,
    format(
      'New meetup on %s at %s, %s. RSVP to save your spot.',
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
