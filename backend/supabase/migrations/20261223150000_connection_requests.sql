alter table public.notifications drop constraint notifications_type_check;
alter table public.notifications add constraint notifications_type_check check (type in (
  'TALK_ACCEPTED', 'MEETUP_REMINDER', 'MENTOR_ASSIGNED', 'RECORDING_AVAILABLE', 'TRENDING_TOPIC',
  'WAITLIST_PROMOTED', 'EVENT_CANCELLED', 'CONNECTION_REQUEST', 'GENERAL'
));

create table public.connection_requests (
  requester_id uuid not null references public.members (id) on delete cascade,
  recipient_id uuid not null references public.members (id) on delete cascade,
  note text check (char_length(note) <= 200),
  status text not null default 'PENDING' check (status in ('PENDING', 'IGNORED')),
  created_at timestamptz not null default now(),
  primary key (requester_id, recipient_id),
  check (requester_id <> recipient_id)
);

create index connection_requests_recipient_id_idx on public.connection_requests (recipient_id);

alter table public.connection_requests enable row level security;

create policy "Members see their own connection requests" on public.connection_requests
  for select to authenticated
  using (
    public.is_member()
    and (requester_id = (select auth.uid()) or recipient_id = (select auth.uid()))
  );

create function public.send_connection_request(p_member_id uuid, p_note text)
returns table (state text, at timestamptz)
language plpgsql
security definer
set search_path = ''
as $$
declare
  me uuid := auth.uid();
  clean_note text := nullif(btrim(coalesce(p_note, '')), '');
  made_at timestamptz;
  sender_name text;
begin
  if not public.is_member() then
    raise exception 'Not a member' using errcode = '42501';
  end if;
  if p_member_id is null or p_member_id = me then
    raise exception 'You cannot connect to yourself.' using errcode = 'AN422', detail = 'memberId';
  end if;
  if char_length(clean_note) > 200 then
    raise exception 'A note can be at most 200 characters.' using errcode = 'AN422', detail = 'note';
  end if;
  if not exists (select 1 from public.members m where m.id = p_member_id) then
    raise exception 'No member with that ID.' using errcode = 'P0002';
  end if;
  if exists (
    select 1 from public.connections c
    where c.member_a = least(me, p_member_id) and c.member_b = greatest(me, p_member_id)
  ) then
    raise exception 'You are already connected.' using errcode = '23505';
  end if;
  if exists (
    select 1 from public.connection_requests r
    where r.requester_id = me and r.recipient_id = p_member_id
  ) then
    raise exception 'You have already asked this member.' using errcode = '23505';
  end if;
  if exists (
    select 1 from public.connection_requests r
    where r.requester_id = p_member_id and r.recipient_id = me
  ) then
    delete from public.connection_requests r
    where r.requester_id = p_member_id and r.recipient_id = me;
    insert into public.connections (member_a, member_b)
    values (least(me, p_member_id), greatest(me, p_member_id))
    returning public.connections.connected_at into made_at;
    return query select 'CONNECTED'::text, made_at;
    return;
  end if;
  insert into public.connection_requests (requester_id, recipient_id, note)
  values (me, p_member_id, clean_note)
  returning public.connection_requests.created_at into made_at;
  select m.display_name into sender_name from public.members m where m.id = me;
  insert into public.notifications (member_id, type, title, body, target, dedupe_key)
  values (
    p_member_id,
    'CONNECTION_REQUEST',
    sender_name || ' wants to connect',
    coalesce(clean_note, 'Open their profile to accept or ignore.'),
    jsonb_build_object('type', 'MEMBER', 'id', me),
    format('connection-request:%s:%s', me, extract(epoch from made_at))
  );
  return query select 'REQUEST_SENT'::text, made_at;
end;
$$;

create function public.withdraw_connection_request(p_member_id uuid)
returns boolean
language plpgsql
security definer
set search_path = ''
as $$
declare
  me uuid := auth.uid();
  removed integer;
begin
  if not public.is_member() then
    raise exception 'Not a member' using errcode = '42501';
  end if;
  delete from public.connection_requests r
  where r.requester_id = me and r.recipient_id = p_member_id;
  get diagnostics removed = row_count;
  if removed = 0 then
    raise exception 'You have no request to that member.' using errcode = 'P0002';
  end if;
  delete from public.notifications n
  where n.member_id = p_member_id
    and n.type = 'CONNECTION_REQUEST'
    and n.target ->> 'id' = me::text
    and n.read_at is null;
  return true;
end;
$$;

create function public.accept_connection_request(p_member_id uuid)
returns table (member_id uuid, connected_at timestamptz)
language plpgsql
security definer
set search_path = ''
as $$
declare
  me uuid := auth.uid();
  removed integer;
  made_at timestamptz;
begin
  if not public.is_member() then
    raise exception 'Not a member' using errcode = '42501';
  end if;
  delete from public.connection_requests r
  where r.requester_id = p_member_id and r.recipient_id = me;
  get diagnostics removed = row_count;
  if removed = 0 then
    raise exception 'That member has not asked to connect.' using errcode = 'P0002';
  end if;
  insert into public.connections (member_a, member_b)
  values (least(me, p_member_id), greatest(me, p_member_id))
  on conflict do nothing;
  select c.connected_at into made_at
  from public.connections c
  where c.member_a = least(me, p_member_id) and c.member_b = greatest(me, p_member_id);
  return query select p_member_id, made_at;
end;
$$;

create function public.ignore_connection_request(p_member_id uuid)
returns boolean
language plpgsql
security definer
set search_path = ''
as $$
declare
  changed integer;
begin
  if not public.is_member() then
    raise exception 'Not a member' using errcode = '42501';
  end if;
  update public.connection_requests r
  set status = 'IGNORED'
  where r.requester_id = p_member_id and r.recipient_id = auth.uid() and r.status = 'PENDING';
  get diagnostics changed = row_count;
  if changed = 0 then
    raise exception 'That member has no pending request to you.' using errcode = 'P0002';
  end if;
  return true;
end;
$$;

create function public.restore_connection_request(p_member_id uuid)
returns boolean
language plpgsql
security definer
set search_path = ''
as $$
declare
  changed integer;
begin
  if not public.is_member() then
    raise exception 'Not a member' using errcode = '42501';
  end if;
  update public.connection_requests r
  set status = 'PENDING'
  where r.requester_id = p_member_id and r.recipient_id = auth.uid() and r.status = 'IGNORED';
  get diagnostics changed = row_count;
  if changed = 0 then
    raise exception 'That member has no ignored request to you.' using errcode = 'P0002';
  end if;
  return true;
end;
$$;

create function public.my_connection_requests()
returns jsonb
language plpgsql
stable
security definer
set search_path = ''
as $$
declare
  me uuid := auth.uid();
begin
  if not public.is_member() then
    raise exception 'Not a member' using errcode = '42501';
  end if;
  return jsonb_build_object(
    'received', coalesce((
      select jsonb_agg(
        jsonb_build_object(
          'memberId', r.requester_id,
          'note', r.note,
          'sentAt', r.created_at,
          'sharedTopics', coalesce((
            select jsonb_agg(t.name order by t.name)
            from public.member_topics mt_me
            join public.member_topics mt_other
              on mt_other.topic_id = mt_me.topic_id and mt_other.member_id = r.requester_id
            join public.topics t on t.id = mt_me.topic_id
            where mt_me.member_id = me
          ), '[]'::jsonb)
        )
        order by r.created_at desc, r.requester_id
      )
      from public.connection_requests r
      where r.recipient_id = me and r.status = 'PENDING'
    ), '[]'::jsonb),
    'sentCount', (select count(*) from public.connection_requests r where r.requester_id = me)
  );
end;
$$;

create or replace function public.connect_by_code(p_payload text)
returns table (member_id uuid, connected_at timestamptz)
language plpgsql
security definer
set search_path = ''
as $$
declare
  code_text text;
  owner uuid;
begin
  if not public.is_member() then
    raise exception 'Not a member' using errcode = '42501';
  end if;
  code_text := substring(coalesce(p_payload, '') from '^kke254:member:([0-9a-f]{24})$');
  if code_text is null then
    raise exception 'That is not a member code.' using errcode = 'AN422', detail = 'qrPayload';
  end if;
  select c.member_id into owner from public.connection_codes c where c.code = code_text;
  if owner is null then
    raise exception 'No member has that code.' using errcode = 'P0002';
  end if;
  if owner = auth.uid() then
    raise exception 'That is your own code.' using errcode = 'AN422', detail = 'qrPayload';
  end if;
  return query select * from public.connect_to_member(owner);
  delete from public.connection_requests r
  where (r.requester_id = auth.uid() and r.recipient_id = owner)
     or (r.requester_id = owner and r.recipient_id = auth.uid());
end;
$$;

revoke all on public.connection_requests from anon, authenticated;
grant select on public.connection_requests to authenticated;

revoke execute on function public.connect_to_member(uuid) from public, anon, authenticated;
revoke execute on function public.send_connection_request(uuid, text) from public, anon;
revoke execute on function public.withdraw_connection_request(uuid) from public, anon;
revoke execute on function public.accept_connection_request(uuid) from public, anon;
revoke execute on function public.ignore_connection_request(uuid) from public, anon;
revoke execute on function public.restore_connection_request(uuid) from public, anon;
revoke execute on function public.my_connection_requests() from public, anon;
grant execute on function public.send_connection_request(uuid, text) to authenticated;
grant execute on function public.withdraw_connection_request(uuid) to authenticated;
grant execute on function public.accept_connection_request(uuid) to authenticated;
grant execute on function public.ignore_connection_request(uuid) to authenticated;
grant execute on function public.restore_connection_request(uuid) to authenticated;
grant execute on function public.my_connection_requests() to authenticated;
