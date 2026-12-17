create extension if not exists pg_net with schema extensions;

create table public.devices (
  id uuid primary key default gen_random_uuid(),
  member_id uuid not null references public.members (id) on delete cascade,
  token text not null unique check (length(token) between 1 and 4096),
  platform text not null check (platform in ('ANDROID', 'IOS')),
  created_at timestamptz not null default now(),
  updated_at timestamptz not null default now()
);

create index devices_member_id_idx on public.devices (member_id);

alter table public.devices enable row level security;

create policy "Members see their own devices" on public.devices
  for select to authenticated using (member_id = (select auth.uid()) and public.is_member());

create policy "Members remove their own devices" on public.devices
  for delete to authenticated using (member_id = (select auth.uid()) and public.is_member());

revoke all on public.devices from anon, authenticated;
grant select, delete on public.devices to authenticated;

create table public.notification_settings (
  member_id uuid primary key references public.members (id) on delete cascade,
  meetup_reminders boolean not null default true,
  events boolean not null default true,
  updated_at timestamptz not null default now()
);

alter table public.notification_settings enable row level security;

create policy "Members see their own notification settings" on public.notification_settings
  for select to authenticated using (member_id = (select auth.uid()) and public.is_member());

create policy "Members create their own notification settings" on public.notification_settings
  for insert to authenticated with check (member_id = (select auth.uid()) and public.is_member());

create policy "Members change their own notification settings" on public.notification_settings
  for update to authenticated
  using (member_id = (select auth.uid()) and public.is_member())
  with check (member_id = (select auth.uid()));

revoke all on public.notification_settings from anon, authenticated;
grant select, insert, update on public.notification_settings to authenticated;

-- Notifications from before this migration are never pushed.
alter table public.notifications
  add column push_status text not null default 'SKIPPED' check (push_status in ('WAITING', 'SENT', 'SKIPPED', 'FAILED')),
  add column push_attempts integer not null default 0,
  add column push_claimed_at timestamptz;
alter table public.notifications alter column push_status set default 'WAITING';

create index notifications_push_waiting_idx on public.notifications (created_at) where push_status = 'WAITING';

create function public.register_device(p_token text, p_platform text)
returns uuid
language plpgsql
security definer
set search_path = ''
as $$
declare
  device_id uuid;
begin
  if not public.is_member() then
    raise exception 'Not a member' using errcode = '42501';
  end if;
  insert into public.devices (member_id, token, platform)
  values (auth.uid(), p_token, p_platform)
  on conflict (token) do update
    set member_id = excluded.member_id, platform = excluded.platform, updated_at = now()
  returning id into device_id;
  return device_id;
end;
$$;

create function public.wants_push(p_member_id uuid, p_type text)
returns boolean
language sql
stable
set search_path = ''
as $$
  select coalesce(
    (
      select case
        when p_type = 'MEETUP_REMINDER' then s.meetup_reminders
        when p_type in ('WAITLIST_PROMOTED', 'EVENT_CANCELLED') then s.events
        else true
      end
      from public.notification_settings s
      where s.member_id = p_member_id
    ),
    true
  );
$$;

create function public.claim_pushes(p_limit integer default 100)
returns table (id uuid, type text, title text, body text, target jsonb, tokens text[])
language plpgsql
security definer
set search_path = ''
as $$
#variable_conflict use_column
begin
  update public.notifications n
  set push_status = 'SKIPPED'
  where n.push_status = 'WAITING'
    and (
      n.created_at < now() - interval '1 day'
      or not public.wants_push(n.member_id, n.type)
      or not exists (select 1 from public.devices d where d.member_id = n.member_id)
    );

  return query
  with claimed as (
    update public.notifications n
    set push_claimed_at = now(), push_attempts = n.push_attempts + 1
    where n.id in (
      select w.id
      from public.notifications w
      where w.push_status = 'WAITING'
        and (w.push_claimed_at is null or w.push_claimed_at < now() - interval '5 minutes')
      order by w.created_at
      limit p_limit
      for update skip locked
    )
    returning n.id, n.member_id, n.type, n.title, n.body, n.target
  )
  select c.id, c.type, c.title, c.body, c.target,
    array(select d.token from public.devices d where d.member_id = c.member_id order by d.created_at)
  from claimed c;
end;
$$;

create function public.finish_push(p_id uuid, p_outcome text, p_dead_tokens text[] default '{}')
returns void
language plpgsql
security definer
set search_path = ''
as $$
begin
  if p_outcome not in ('SENT', 'SKIPPED', 'RETRY') then
    raise exception 'Unknown outcome %', p_outcome using errcode = '22023';
  end if;
  delete from public.devices d where d.token = any (p_dead_tokens);
  update public.notifications n
  set
    push_status = case
      when p_outcome <> 'RETRY' then p_outcome
      when n.push_attempts >= 5 then 'FAILED'
      else 'WAITING'
    end,
    push_claimed_at = null
  where n.id = p_id and n.push_status = 'WAITING';
end;
$$;

-- The sender's address and secret live in the Vault, so each project has its own. Without them nothing is sent.
create function public.request_push_sending()
returns void
language plpgsql
set search_path = ''
as $$
declare
  sender_url text;
  sender_secret text;
begin
  if not exists (select 1 from public.notifications n where n.push_status = 'WAITING') then
    return;
  end if;
  select s.decrypted_secret into sender_url from vault.decrypted_secrets s where s.name = 'push_sender_url';
  select s.decrypted_secret into sender_secret from vault.decrypted_secrets s where s.name = 'push_sender_secret';
  if sender_url is null or sender_secret is null then
    return;
  end if;
  perform net.http_post(
    url := sender_url,
    body := '{}'::jsonb,
    headers := jsonb_build_object('Content-Type', 'application/json', 'X-Push-Secret', sender_secret),
    timeout_milliseconds := 30000
  );
end;
$$;

revoke execute on function public.register_device(text, text) from public, anon;
grant execute on function public.register_device(text, text) to authenticated;
revoke execute on function public.wants_push(uuid, text) from public, anon, authenticated;
revoke execute on function public.claim_pushes(integer) from public, anon, authenticated;
grant execute on function public.claim_pushes(integer) to service_role;
revoke execute on function public.finish_push(uuid, text, text[]) from public, anon, authenticated;
grant execute on function public.finish_push(uuid, text, text[]) to service_role;
revoke execute on function public.request_push_sending() from public, anon, authenticated;

select cron.schedule('send-pushes', '* * * * *', $$select public.request_push_sending()$$);
