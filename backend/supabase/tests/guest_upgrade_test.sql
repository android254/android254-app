begin;

create extension if not exists pgtap with schema extensions;

select plan(3);

insert into auth.users (id, instance_id, aud, role, email, raw_app_meta_data, raw_user_meta_data, is_anonymous, created_at, updated_at)
values (
  '44444444-4444-4444-4444-444444444444', '00000000-0000-0000-0000-000000000000', 'authenticated', 'authenticated',
  null, '{}', '{}', true, now(), now()
);

insert into auth.identities (provider_id, user_id, provider, identity_data, created_at, updated_at)
values (
  '4444', '44444444-4444-4444-4444-444444444444', 'github',
  '{"iss": "https://api.github.com", "sub": "4444", "full_name": "Amina Odhiambo", "user_name": "amina", "avatar_url": "https://avatars.example/amina.png"}',
  now(), now()
);

select is_empty(
  $$select 1 from public.members where id = '44444444-4444-4444-4444-444444444444'$$,
  'a guest has no member until the link finishes'
);

update auth.users set is_anonymous = false where id = '44444444-4444-4444-4444-444444444444';

select results_eq(
  $$select display_name, github_handle, avatar_url from public.members where id = '44444444-4444-4444-4444-444444444444'$$,
  $$values ('Amina Odhiambo'::text, 'amina'::text, 'https://avatars.example/amina.png'::text)$$,
  'a linked guest gets their GitHub name, handle and photo'
);

select is(
  (select links from public.members where id = '44444444-4444-4444-4444-444444444444'),
  '[{"type": "GITHUB", "url": "https://github.com/amina"}]'::jsonb,
  'a linked guest starts with their GitHub link'
);

select * from finish();

rollback;
