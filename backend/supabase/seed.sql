-- Sample data, loaded by `supabase start`, `supabase db reset` and the staging deploy. Never runs against production.
-- Adding an event here? Add its id to staging/refresh_sample_events.sql too, so staging keeps it upcoming.
-- Add rows here as tables land in migrations/ (chapters, topics, …).

insert into public.venues (id, name, address, directions, wifi_network, wifi_password, map_url) values
  ('ven_westlands', 'Westlands Tech Hub', 'Westlands, Nairobi', 'Lifts on the left after security. Bring an ID.', 'Android254', 'compose2027', null)
on conflict (id) do nothing;

insert into public.sponsors (id, name, logo_url, website_url, description) values
  ('spn_kasha', 'Kasha Health', 'https://cdn.example.com/kasha.png', null, null)
on conflict (id) do nothing;

insert into public.events (id, chapter_id, title, description, starts_at, ends_at, doors_open_at, location_type, venue_id, join_url, capacity, status) values
  (
    'evt_nairobi_past', 'chp_nairobi', 'Nairobi meetup: last month', 'Last month''s Nairobi meetup.',
    date_trunc('day', now()) - interval '30 days' + interval '6 hours',
    date_trunc('day', now()) - interval '30 days' + interval '10 hours',
    date_trunc('day', now()) - interval '30 days' + interval '5 hours 30 minutes',
    'IN_PERSON', 'ven_westlands', null, 100, 'SCHEDULED'
  ),
  (
    'evt_nairobi_next', 'chp_nairobi', 'Nairobi meetup: next month',
    'The monthly Nairobi meetup. Talks, a panel on shared Kotlin code, and time to talk over tea.',
    date_trunc('day', now()) + interval '30 days' + interval '6 hours',
    date_trunc('day', now()) + interval '30 days' + interval '10 hours',
    date_trunc('day', now()) + interval '30 days' + interval '5 hours 30 minutes',
    'IN_PERSON', 'ven_westlands', null, 100, 'SCHEDULED'
  ),
  (
    'evt_nairobi_cancelled', 'chp_nairobi', 'Nairobi workshop (cancelled)', 'A workshop that was called off.',
    date_trunc('day', now()) + interval '14 days' + interval '6 hours',
    date_trunc('day', now()) + interval '14 days' + interval '9 hours',
    date_trunc('day', now()) + interval '14 days' + interval '5 hours 30 minutes',
    'IN_PERSON', 'ven_westlands', null, 40, 'CANCELLED'
  ),
  (
    'evt_online_next', 'chp_online', 'Online: Kotlin Multiplatform hour', 'An hour on sharing code across Android and iOS.',
    date_trunc('day', now()) + interval '10 days' + interval '15 hours',
    date_trunc('day', now()) + interval '10 days' + interval '16 hours',
    date_trunc('day', now()) + interval '10 days' + interval '14 hours 50 minutes',
    'ONLINE', null, 'https://meet.example.com/android254', null, 'SCHEDULED'
  )
on conflict (id) do nothing;

insert into public.event_sponsors (event_id, sponsor_id, role) values
  ('evt_nairobi_next', 'spn_kasha', 'HOST')
on conflict do nothing;

insert into public.speakers (id, name, headline, company, avatar_url, bio, member_id) values
  ('spk_wanjiru', 'Wanjiru Kamau', 'Android lead', 'Safaricom', null, null, null),
  ('spk_brian', 'Brian Otieno', 'Kotlin Multiplatform engineer', 'Twiga', null, null, null),
  ('spk_fatuma', 'Fatuma Ali', 'Mobile engineer', 'Andela', null, null, null)
on conflict (id) do nothing;

insert into public.sessions (id, event_id, title, description, format, starts_at, ends_at, room, poll_open, poll_sponsor_id) values
  (
    'ses_next_opening', 'evt_nairobi_next', 'Compose state without tears', 'Where state lives and why.', 'TALK',
    date_trunc('day', now()) + interval '30 days' + interval '6 hours 15 minutes',
    date_trunc('day', now()) + interval '30 days' + interval '6 hours 45 minutes',
    'Hall A', null, null
  ),
  (
    'ses_next_panel', 'evt_nairobi_next', 'Shared Kotlin code in production', 'A panel on what to share and what not to.', 'PANEL',
    date_trunc('day', now()) + interval '30 days' + interval '7 hours',
    date_trunc('day', now()) + interval '30 days' + interval '7 hours 45 minutes',
    'Hall A', true, 'spn_kasha'
  ),
  (
    'ses_next_break', 'evt_nairobi_next', 'Tea break', 'Time to talk over tea.', 'BREAK',
    date_trunc('day', now()) + interval '30 days' + interval '7 hours 45 minutes',
    date_trunc('day', now()) + interval '30 days' + interval '8 hours 15 minutes',
    null, null, null
  ),
  (
    'ses_next_lightning', 'evt_nairobi_next', 'Lightning round', 'Five-minute talks from the community.', 'LIGHTNING',
    date_trunc('day', now()) + interval '30 days' + interval '8 hours 15 minutes',
    date_trunc('day', now()) + interval '30 days' + interval '9 hours',
    'Hall A', false, null
  )
on conflict (id) do nothing;

insert into public.session_speakers (session_id, speaker_id, position) values
  ('ses_next_opening', 'spk_wanjiru', 0),
  ('ses_next_panel', 'spk_brian', 0),
  ('ses_next_panel', 'spk_fatuma', 1),
  ('ses_next_lightning', 'spk_fatuma', 0)
on conflict do nothing;
