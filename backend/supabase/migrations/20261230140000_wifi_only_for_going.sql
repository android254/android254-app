-- Everything but the Wi-Fi stays public. A column added to these tables later needs its own grant.
revoke select on public.events, public.venues from anon, authenticated;

grant select (
  id, chapter_id, title, description, starts_at, ends_at, doors_open_at, location_type, venue_id, join_url, capacity,
  status, cover_image_url, created_at, created_by, updated_at, announced_at
) on public.events to anon, authenticated;

grant select (id, name, address, directions, map_url, created_at) on public.venues to anon, authenticated;

create function public.my_event_wifi(p_event_ids text[])
returns table (event_id text, network text, password text)
language sql
stable
security definer
set search_path = ''
as $$
  select
    e.id,
    coalesce(e.wifi_network, v.wifi_network),
    coalesce(e.wifi_password, v.wifi_password)
  from public.events e
  join public.venues v on v.id = e.venue_id
  where e.id = any (p_event_ids)
    and e.location_type = 'IN_PERSON'
    and coalesce(e.wifi_network, v.wifi_network) is not null
    and (
      public.manages_event(e.id)
      or (
        e.status <> 'DRAFT'
        and (
          public.is_organiser()
          or exists (
            select 1 from public.rsvps r
            where r.event_id = e.id and r.member_id = auth.uid() and r.status = 'GOING'
          )
        )
      )
    );
$$;

revoke execute on function public.my_event_wifi(text[]) from public, anon;
grant execute on function public.my_event_wifi(text[]) to authenticated;

create function public.organiser_venues()
returns table (
  id text,
  name text,
  address text,
  directions text,
  wifi_network text,
  wifi_password text,
  map_url text
)
language sql
stable
security definer
set search_path = ''
as $$
  select v.id, v.name, v.address, v.directions, v.wifi_network, v.wifi_password, v.map_url
  from public.venues v
  where public.is_organiser()
  order by v.name, v.id;
$$;

revoke execute on function public.organiser_venues() from public, anon;
grant execute on function public.organiser_venues() to authenticated;
