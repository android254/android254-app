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

insert into public.sponsors (id, name, logo_url, website_url, description) values
  ('spn_mwanga', 'Mwanga Pay', 'https://cdn.example.com/mwanga.png', 'https://mwanga.example.com', 'Mobile payments for small shops.')
on conflict (id) do nothing;

insert into public.jobs (id, title, company, company_logo_url, location, work_mode, employment_type, seniority, status, placement, sponsor_id, salary_min_cents, salary_max_cents, posted_at, closes_at, apply_url, description, detail, company_about) values
  ('job_kasha_android', 'Android engineer', 'Kasha Health', 'https://cdn.example.com/kasha.png', 'Nairobi', 'HYBRID', 'FULL_TIME', 'SENIOR', 'OPEN', 'FEATURED', 'spn_kasha', 15000000, 25000000, now() - interval '2 days', null, 'https://kasha.example.com/careers/android', 'Build the Kasha patient app in Compose.', null, 'Kasha Health builds software for clinics.'),
  ('job_mwanga_kmp', 'Kotlin Multiplatform engineer', 'Mwanga Pay', 'https://cdn.example.com/mwanga.png', 'Remote, East Africa', 'REMOTE', 'FULL_TIME', 'LEAD', 'OPEN', 'FEATURED', 'spn_mwanga', 20000000, 32000000, now() - interval '5 days', null, 'https://mwanga.example.com/careers/kmp', 'Share one payments core across Android and iOS.', 'You will lead a team of four.', 'Mwanga Pay serves 40,000 small shops.'),
  ('job_savanna_junior', 'Junior Android developer', 'Savanna Apps', null, 'Mombasa', 'ONSITE', 'FULL_TIME', 'JUNIOR', 'OPEN', 'STANDARD', null, 6000000, 9000000, now() - interval '1 day', null, 'https://savanna.example.com/jobs/junior-android', 'Grow into a Compose developer with a friendly team.', null, null),
  ('job_baobab_contract', 'Compose UI contractor', 'Baobab Studio', null, 'Nairobi', 'HYBRID', 'CONTRACT', null, 'OPEN', 'STANDARD', null, null, null, now() - interval '9 days', now() + interval '30 days', 'https://baobab.example.com/contract-ui', 'Three months of design system work in Compose.', null, 'Baobab Studio is a small product studio.'),
  ('job_twiga_intern', 'Android intern', 'Twiga Logistics', null, 'Kisumu', 'ONSITE', 'INTERNSHIP', 'JUNIOR', 'OPEN', 'STANDARD', null, 2000000, 3000000, now() - interval '12 days', now() + interval '14 days', 'https://twiga.example.com/intern', 'Six months learning Android on a delivery app.', null, null),
  ('job_zuri_closed', 'Part-time Android mentor', 'Zuri Academy', null, 'Remote', 'REMOTE', 'PART_TIME', 'MID', 'CLOSED', 'STANDARD', null, null, null, now() - interval '40 days', now() - interval '10 days', 'https://zuri.example.com/mentor', 'Mentor learners through their first app.', null, 'Zuri Academy teaches coding to teenagers.')
on conflict (id) do nothing;

insert into public.job_responsibilities (job_id, position, title, detail) values
  ('job_kasha_android', 0, 'Own the Android app', 'Ship the patient app in Compose.'),
  ('job_kasha_android', 1, 'Review pull requests', null),
  ('job_mwanga_kmp', 0, 'Lead the shared core', 'Design the payments module used by both apps.'),
  ('job_savanna_junior', 0, 'Build screens in Compose', null)
on conflict (job_id, position) do nothing;

insert into public.job_topics (job_id, topic_id) values
  ('job_kasha_android', 'top_compose'),
  ('job_kasha_android', 'top_kotlin'),
  ('job_mwanga_kmp', 'top_kmp'),
  ('job_mwanga_kmp', 'top_kotlin'),
  ('job_savanna_junior', 'top_compose'),
  ('job_baobab_contract', 'top_compose'),
  ('job_twiga_intern', 'top_kotlin'),
  ('job_zuri_closed', 'top_coroutines')
on conflict (job_id, topic_id) do nothing;


insert into auth.users (id, instance_id, aud, role, email, raw_app_meta_data, raw_user_meta_data, is_anonymous, created_at, updated_at)
values
  (
    'a0000000-0000-4000-8000-000000000001', '00000000-0000-0000-0000-000000000000', 'authenticated', 'authenticated',
    'wanjiru-k@example.com', '{"provider": "github", "providers": ["github"]}',
    '{"full_name": "Wanjiru Kamau", "user_name": "wanjiru-k"}', false, now(), now()
  ),
  (
    'a0000000-0000-4000-8000-000000000002', '00000000-0000-0000-0000-000000000000', 'authenticated', 'authenticated',
    'amani-juma@example.com', '{"provider": "github", "providers": ["github"]}',
    '{"full_name": "Amani Juma", "user_name": "amani-juma"}', false, now(), now()
  ),
  (
    'a0000000-0000-4000-8000-000000000003', '00000000-0000-0000-0000-000000000000', 'authenticated', 'authenticated',
    'njeri-mwangi@example.com', '{"provider": "github", "providers": ["github"]}',
    '{"full_name": "Njeri Mwangi", "user_name": "njeri-mwangi"}', false, now(), now()
  ),
  (
    'a0000000-0000-4000-8000-000000000004', '00000000-0000-0000-0000-000000000000', 'authenticated', 'authenticated',
    'kiprono-chebet@example.com', '{"provider": "github", "providers": ["github"]}',
    '{"full_name": "Kiprono Chebet", "user_name": "kiprono-chebet"}', false, now(), now()
  ),
  (
    'a0000000-0000-4000-8000-000000000005', '00000000-0000-0000-0000-000000000000', 'authenticated', 'authenticated',
    'zawadi-mutua@example.com', '{"provider": "github", "providers": ["github"]}',
    '{"full_name": "Zawadi Mutua", "user_name": "zawadi-mutua"}', false, now(), now()
  ),
  (
    'a0000000-0000-4000-8000-000000000006', '00000000-0000-0000-0000-000000000000', 'authenticated', 'authenticated',
    'achieng-otieno@example.com', '{"provider": "github", "providers": ["github"]}',
    '{"full_name": "Achieng Otieno", "user_name": "achieng-otieno"}', false, now(), now()
  )
on conflict (id) do nothing;

update public.members m
set headline = v.headline,
    home_chapter_id = 'chp_nairobi',
    open_to_work = v.open_to_work,
    open_to_collaborate = v.open_to_collaborate,
    accepts_mentees = v.accepts_mentees,
    show_in_network = v.show_in_network
from (values
  ('a0000000-0000-4000-8000-000000000001'::uuid, 'Android lead at Safaricom', false, false, false, true),
  ('a0000000-0000-4000-8000-000000000002'::uuid, 'Staff engineer who likes mentoring', false, false, true, true),
  ('a0000000-0000-4000-8000-000000000003'::uuid, 'Android engineer, looking for my next role', true, false, false, true),
  ('a0000000-0000-4000-8000-000000000004'::uuid, 'Kotlin Multiplatform tinkerer', false, true, false, true),
  ('a0000000-0000-4000-8000-000000000005'::uuid, 'Keeps a low profile', false, false, false, false),
  ('a0000000-0000-4000-8000-000000000006'::uuid, 'Performance and Room enthusiast', false, false, false, true)
) as v (id, headline, open_to_work, open_to_collaborate, accepts_mentees, show_in_network)
where m.id = v.id and m.headline is null;

insert into public.member_topics (member_id, topic_id)
select v.member_id::uuid, v.topic_id
from (values
  ('a0000000-0000-4000-8000-000000000001', 'top_compose'),
  ('a0000000-0000-4000-8000-000000000001', 'top_kotlin'),
  ('a0000000-0000-4000-8000-000000000001', 'top_coroutines'),
  ('a0000000-0000-4000-8000-000000000001', 'top_architecture'),
  ('a0000000-0000-4000-8000-000000000002', 'top_architecture'),
  ('a0000000-0000-4000-8000-000000000002', 'top_testing'),
  ('a0000000-0000-4000-8000-000000000002', 'top_di'),
  ('a0000000-0000-4000-8000-000000000003', 'top_compose'),
  ('a0000000-0000-4000-8000-000000000003', 'top_kotlin'),
  ('a0000000-0000-4000-8000-000000000003', 'top_testing'),
  ('a0000000-0000-4000-8000-000000000004', 'top_kmp'),
  ('a0000000-0000-4000-8000-000000000004', 'top_cmp'),
  ('a0000000-0000-4000-8000-000000000004', 'top_kotlin'),
  ('a0000000-0000-4000-8000-000000000004', 'top_ktor'),
  ('a0000000-0000-4000-8000-000000000004', 'top_di'),
  ('a0000000-0000-4000-8000-000000000005', 'top_compose'),
  ('a0000000-0000-4000-8000-000000000005', 'top_ai_on_device'),
  ('a0000000-0000-4000-8000-000000000006', 'top_compose'),
  ('a0000000-0000-4000-8000-000000000006', 'top_room_sqldelight'),
  ('a0000000-0000-4000-8000-000000000006', 'top_performance')
) as v (member_id, topic_id)
on conflict do nothing;

update public.speakers
set member_id = 'a0000000-0000-4000-8000-000000000001'
where id = 'spk_wanjiru' and member_id is null;
