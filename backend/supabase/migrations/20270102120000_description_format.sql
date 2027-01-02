alter table public.events
  add column description_format text not null default 'PLAIN',
  add constraint events_description_format_check check (description_format in ('PLAIN', 'MARKDOWN'));

grant select (description_format) on public.events to anon, authenticated;

alter function public.save_event(text, jsonb) rename to save_event_with_wifi;
revoke execute on function public.save_event_with_wifi(text, jsonb) from public, anon, authenticated;

-- Without `descriptionFormat`, a meetup keeps the one it has, or the one it's copied from, so older apps don't change it.
create function public.save_event(p_event_id text, p_event jsonb)
returns text
language plpgsql
security definer
set search_path = ''
as $$
declare
  saved_id text;
  description text := coalesce(p_event ->> 'description', '');
  format text := coalesce(
    p_event ->> 'descriptionFormat',
    (select e.description_format from public.events e where e.id = coalesce(p_event_id, p_event ->> 'copiedFromEventId')),
    'PLAIN'
  );
begin
  if format not in ('PLAIN', 'MARKDOWN') then
    raise exception 'Use PLAIN or MARKDOWN.' using errcode = 'AN422', detail = 'descriptionFormat';
  end if;
  if format = 'MARKDOWN' then
    -- Only the ID of a tagged member is saved. The name is looked up when it's read, so it goes when the account does.
    description := regexp_replace(
      description,
      '\[@(?:[^]\\]|\\.)*\]\(member:([0-9a-f]{8}(?:-[0-9a-f]{4}){3}-[0-9a-f]{12})\)',
      '[@](member:\1)',
      'g'
    );
    if description ~ '(?<!\\)\]\((?!https?://[^\s)]|member:[0-9a-f]{8}(-[0-9a-f]{4}){3}-[0-9a-f]{12}\))' then
      raise exception 'Use links that start with https:// or http://.' using errcode = 'AN422', detail = 'description';
    end if;
  end if;

  saved_id := public.save_event_with_wifi(p_event_id, p_event || jsonb_build_object('description', description));
  update public.events e set description_format = format where e.id = saved_id and e.description_format <> format;
  return saved_id;
end;
$$;

revoke execute on function public.save_event(text, jsonb) from public, anon;
grant execute on function public.save_event(text, jsonb) to authenticated;

-- The members tagged in these descriptions. A deleted member has no row. Only a member gets links, and not to someone
-- they blocked or who blocked them, except while editing, so that saving doesn't lose the tag.
create function public.event_tagged_members(p_event_ids text[], p_for_editing boolean default false)
returns table (event_id text, member_id uuid, display_name text, is_linked boolean)
language sql
stable
security definer
set search_path = ''
as $$
  select distinct
    e.id,
    m.id,
    m.display_name,
    public.is_member()
      and ((p_for_editing and public.manages_event(e.id)) or not public.is_blocked_between(auth.uid(), m.id))
  from public.events e
  cross join lateral regexp_matches(
    e.description, '\[@\]\(member:([0-9a-f]{8}(?:-[0-9a-f]{4}){3}-[0-9a-f]{12})\)', 'g'
  ) as tag
  join public.members m on m.id = tag[1]::uuid
  where e.id = any (p_event_ids)
    and e.description_format = 'MARKDOWN'
    and (e.status <> 'DRAFT' or public.manages_event(e.id));
$$;

revoke execute on function public.event_tagged_members(text[], boolean) from public;
grant execute on function public.event_tagged_members(text[], boolean) to anon, authenticated;
