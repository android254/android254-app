alter table public.events
  add column wifi_network text,
  add column wifi_password text,
  add constraint events_wifi_check check ((wifi_network is null) = (wifi_password is null));

alter function public.save_event(text, jsonb) rename to save_event_details;
revoke execute on function public.save_event_details(text, jsonb) from public, anon, authenticated;

-- Without `wifi`, a meetup keeps its own Wi-Fi while it stays at the same venue, so older apps don't clear it.
create function public.save_event(p_event_id text, p_event jsonb)
returns text
language plpgsql
security definer
set search_path = ''
as $$
declare
  saved_id text;
  venue_before text;
  network text := trim(coalesce(p_event #>> '{wifi,network}', ''));
  password text := trim(coalesce(p_event #>> '{wifi,password}', ''));
begin
  select e.venue_id into venue_before from public.events e where e.id = p_event_id;
  saved_id := public.save_event_details(p_event_id, p_event);

  if jsonb_typeof(p_event -> 'wifi') is distinct from 'object' then
    update public.events e
    set wifi_network = null, wifi_password = null
    where e.id = saved_id and e.venue_id is distinct from venue_before;
    return saved_id;
  end if;

  if (network = '' and password <> '') or char_length(network) > 32 then
    raise exception 'Add a Wi-Fi name of up to 32 characters.' using errcode = 'AN422', detail = 'wifiNetwork';
  end if;
  if (password = '' and network <> '') or char_length(password) > 63 then
    raise exception 'Add a Wi-Fi password of up to 63 characters.' using errcode = 'AN422', detail = 'wifiPassword';
  end if;

  update public.events e
  set wifi_network = case when own.is_set then network end,
      wifi_password = case when own.is_set then password end
  from (
    select network <> '' and v.id is not null
      and (v.wifi_network, v.wifi_password) is distinct from (network, password) as is_set
    from public.events saved
    left join public.venues v on v.id = saved.venue_id
    where saved.id = saved_id
  ) as own
  where e.id = saved_id;
  return saved_id;
end;
$$;

revoke execute on function public.save_event(text, jsonb) from public, anon;
grant execute on function public.save_event(text, jsonb) to authenticated;
