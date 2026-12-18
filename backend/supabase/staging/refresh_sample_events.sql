do $$
declare
  sample_ids constant text[] := array['evt_nairobi_past', 'evt_nairobi_next', 'evt_nairobi_cancelled', 'evt_online_next'];
  next_start timestamptz;
  shift interval;
begin
  select starts_at into next_start from public.events where id = 'evt_nairobi_next';

  if next_start is null or next_start >= now() + interval '7 days' then
    return;
  end if;

  shift := make_interval(days => (now() at time zone 'UTC')::date + 30 - (next_start at time zone 'UTC')::date);

  update public.events
  set starts_at = starts_at + shift, ends_at = ends_at + shift, doors_open_at = doors_open_at + shift
  where id = any (sample_ids);

  update public.sessions
  set starts_at = starts_at + shift, ends_at = ends_at + shift
  where event_id = any (sample_ids);
end;
$$;
