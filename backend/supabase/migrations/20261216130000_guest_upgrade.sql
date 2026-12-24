-- Linking GitHub to a guest stores the GitHub profile on the identity, not on the user, so the member is built from both.
create or replace function public.create_member_for_user(p_user auth.users)
returns void
language plpgsql
security definer
set search_path = ''
as $$
declare
  github jsonb := (
    select i.identity_data
    from auth.identities i
    where i.user_id = p_user.id and i.provider = 'github'
    order by i.created_at
    limit 1
  );
  meta jsonb := coalesce(github, '{}'::jsonb) || coalesce(p_user.raw_user_meta_data, '{}'::jsonb);
  is_github boolean := github is not null
    or coalesce(p_user.raw_app_meta_data -> 'providers', '[]'::jsonb) ? 'github'
    or coalesce(p_user.raw_app_meta_data ->> 'provider', '') = 'github'
    or coalesce(meta ->> 'iss', '') = 'https://api.github.com';
  handle text := coalesce(
    nullif(trim(meta ->> 'user_name'), ''),
    nullif(trim(meta ->> 'preferred_username'), ''),
    'member-' || left(p_user.id::text, 8)
  );
begin
  if coalesce(p_user.is_anonymous, false) then
    return;
  end if;
  insert into public.members (id, display_name, github_handle, avatar_url, links)
  values (
    p_user.id,
    left(coalesce(nullif(trim(meta ->> 'full_name'), ''), nullif(trim(meta ->> 'name'), ''), handle), 80),
    handle,
    nullif(trim(meta ->> 'avatar_url'), ''),
    case
      when is_github then jsonb_build_array(jsonb_build_object('type', 'GITHUB', 'url', 'https://github.com/' || handle))
      else '[]'::jsonb
    end
  )
  on conflict (id) do nothing;
end;
$$;
