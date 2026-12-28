begin;

create extension if not exists pgtap with schema extensions;

select plan(5);

insert into auth.users (id, instance_id, aud, role, email, raw_app_meta_data, raw_user_meta_data, is_anonymous, created_at, updated_at)
values (
  'abababab-0000-0000-0000-000000000001', '00000000-0000-0000-0000-000000000000', 'authenticated', 'authenticated',
  'zawadi@example.com', '{"provider": "github", "providers": ["github"]}', '{"full_name": "Zawadi", "user_name": "zawadi"}', false, now(), now()
);

select results_eq(
  $$select public, file_size_limit, allowed_mime_types from storage.buckets where id = 'avatars'$$,
  $$values (true, 1048576::bigint, array['image/jpeg', 'image/png', 'image/webp'])$$,
  'photos are public, small and only pictures'
);
select ok(has_table_privilege('service_role', 'public.members', 'update'), 'the function can save a photo address');

set local role authenticated;
select set_config(
  'request.jwt.claims',
  '{"sub": "abababab-0000-0000-0000-000000000001", "role": "authenticated", "is_anonymous": false}',
  true
);

select throws_ok(
  $$update public.members set avatar_url = 'https://evil.example/x.png' where id = 'abababab-0000-0000-0000-000000000001'$$,
  '42501', null, 'a member cannot set their own photo address'
);
select throws_ok(
  $$insert into storage.objects (bucket_id, name) values ('avatars', 'abababab-0000-0000-0000-000000000001/x.png')$$,
  '42501', null, 'a member cannot put a file in the bucket directly'
);

set local role anon;
select is_empty($$select 1 from storage.objects where bucket_id = 'avatars'$$, 'nobody can list the photos');

select * from finish();

rollback;
