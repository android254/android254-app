create table public.connections (
  member_a uuid not null references public.members (id) on delete cascade,
  member_b uuid not null references public.members (id) on delete cascade,
  connected_at timestamptz not null default now(),
  primary key (member_a, member_b),
  check (member_a < member_b)
);

create index connections_member_b_idx on public.connections (member_b);

create table public.connection_codes (
  member_id uuid primary key references public.members (id) on delete cascade,
  code text not null unique,
  created_at timestamptz not null default now()
);

alter table public.connections enable row level security;
alter table public.connection_codes enable row level security;

create policy "Members see their own connections" on public.connections
  for select to authenticated
  using (public.is_member() and (member_a = (select auth.uid()) or member_b = (select auth.uid())));

create policy "Members see their own connection code" on public.connection_codes
  for select to authenticated using (member_id = (select auth.uid()) and public.is_member());

create function public.new_connection_code()
returns text
language sql
volatile
set search_path = ''
as $$
  select left(replace(gen_random_uuid()::text, '-', ''), 24);
$$;

create function public.my_connection_code()
returns text
language plpgsql
security definer
set search_path = ''
as $$
declare
  current_code text;
begin
  if not public.is_member() then
    raise exception 'Not a member' using errcode = '42501';
  end if;
  insert into public.connection_codes (member_id, code)
  values (auth.uid(), public.new_connection_code())
  on conflict (member_id) do nothing;
  select c.code into current_code from public.connection_codes c where c.member_id = auth.uid();
  return 'kke254:member:' || current_code;
end;
$$;

create function public.reset_my_connection_code()
returns text
language plpgsql
security definer
set search_path = ''
as $$
declare
  fresh text := public.new_connection_code();
begin
  if not public.is_member() then
    raise exception 'Not a member' using errcode = '42501';
  end if;
  insert into public.connection_codes (member_id, code)
  values (auth.uid(), fresh)
  on conflict (member_id) do update set code = excluded.code, created_at = now();
  return 'kke254:member:' || fresh;
end;
$$;

create function public.connect_to_member(p_member_id uuid)
returns table (member_id uuid, connected_at timestamptz)
language plpgsql
security definer
set search_path = ''
as $$
declare
  me uuid := auth.uid();
  first_member uuid;
  second_member uuid;
  made_at timestamptz;
begin
  if not public.is_member() then
    raise exception 'Not a member' using errcode = '42501';
  end if;
  if p_member_id is null or p_member_id = me then
    raise exception 'You cannot connect to yourself.' using errcode = 'AN422', detail = 'memberId';
  end if;
  if not exists (select 1 from public.members m where m.id = p_member_id) then
    raise exception 'No member with that ID.' using errcode = 'P0002';
  end if;
  first_member := least(me, p_member_id);
  second_member := greatest(me, p_member_id);
  insert into public.connections (member_a, member_b)
  values (first_member, second_member)
  on conflict do nothing
  returning public.connections.connected_at into made_at;
  if made_at is null then
    raise exception 'You are already connected.' using errcode = '23505';
  end if;
  return query select p_member_id, made_at;
end;
$$;

create function public.connect_by_code(p_payload text)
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
end;
$$;

create function public.remove_connection(p_member_id uuid)
returns void
language plpgsql
security definer
set search_path = ''
as $$
declare
  removed integer;
begin
  if not public.is_member() then
    raise exception 'Not a member' using errcode = '42501';
  end if;
  delete from public.connections c
  where c.member_a = least(auth.uid(), p_member_id) and c.member_b = greatest(auth.uid(), p_member_id);
  get diagnostics removed = row_count;
  if removed = 0 then
    raise exception 'You are not connected to that member.' using errcode = 'P0002';
  end if;
end;
$$;

create function public.my_network()
returns jsonb
language plpgsql
stable
security definer
set search_path = ''
as $$
declare
  me uuid := auth.uid();
  result jsonb;
begin
  if not public.is_member() then
    raise exception 'Not a member' using errcode = '42501';
  end if;
  with mine as (
    select case when c.member_a = me then c.member_b else c.member_a end as other_id
    from public.connections c
    where c.member_a = me or c.member_b = me
  ),
  shared as (
    select mine.other_id, count(mt_other.topic_id)::integer as shared_topics
    from mine
    left join public.member_topics mt_me on mt_me.member_id = me
    left join public.member_topics mt_other
      on mt_other.member_id = mine.other_id and mt_other.topic_id = mt_me.topic_id
    group by mine.other_id
  ),
  shared_topic_ids as (
    select distinct mt_me.topic_id
    from mine
    join public.member_topics mt_me on mt_me.member_id = me
    join public.member_topics mt_other on mt_other.member_id = mine.other_id and mt_other.topic_id = mt_me.topic_id
  )
  select jsonb_build_object(
    'connectionCount', (select count(*) from mine),
    'sharedTopicCount', (select count(*) from shared_topic_ids),
    'members', coalesce((
      select jsonb_agg(jsonb_build_object('memberId', s.other_id, 'sharedTopics', s.shared_topics)
        order by s.shared_topics desc, lower(m.display_name), s.other_id)
      from shared s join public.members m on m.id = s.other_id
    ), '[]'::jsonb),
    'links', coalesce((
      select jsonb_agg(jsonb_build_object('a', c.member_a, 'b', c.member_b) order by c.member_a, c.member_b)
      from public.connections c
      where c.member_a in (select other_id from mine) and c.member_b in (select other_id from mine)
    ), '[]'::jsonb)
  ) into result;
  return result;
end;
$$;

revoke all on public.connections, public.connection_codes from anon, authenticated;
grant select on public.connections, public.connection_codes to authenticated;

revoke execute on function public.new_connection_code() from public, anon, authenticated;
revoke execute on function public.my_connection_code() from public, anon;
revoke execute on function public.reset_my_connection_code() from public, anon;
revoke execute on function public.connect_to_member(uuid) from public, anon;
revoke execute on function public.connect_by_code(text) from public, anon;
revoke execute on function public.remove_connection(uuid) from public, anon;
revoke execute on function public.my_network() from public, anon;
grant execute on function public.my_connection_code() to authenticated;
grant execute on function public.reset_my_connection_code() to authenticated;
grant execute on function public.connect_to_member(uuid) to authenticated;
grant execute on function public.connect_by_code(text) to authenticated;
grant execute on function public.remove_connection(uuid) to authenticated;
grant execute on function public.my_network() to authenticated;
