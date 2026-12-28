-- Anyone can open a photo by its address. Only the `me` function adds or removes one, so there are no policies.
insert into storage.buckets (id, name, public, file_size_limit, allowed_mime_types)
values ('avatars', 'avatars', true, 1048576, array['image/jpeg', 'image/png', 'image/webp'])
on conflict (id) do update
  set public = excluded.public,
      file_size_limit = excluded.file_size_limit,
      allowed_mime_types = excluded.allowed_mime_types;

-- Members can't write their own photo address, so it can only ever point at GitHub or this bucket.
grant select, update on public.members to service_role;
