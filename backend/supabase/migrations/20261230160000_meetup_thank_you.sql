alter table public.notifications drop constraint notifications_type_check;
alter table public.notifications add constraint notifications_type_check check (type in (
  'TALK_ACCEPTED', 'MEETUP_REMINDER', 'MENTOR_ASSIGNED', 'RECORDING_AVAILABLE', 'TRENDING_TOPIC',
  'WAITLIST_PROMOTED', 'EVENT_CANCELLED', 'EVENT_ANNOUNCED', 'RSVP_RECEIVED', 'RATE_MEETUP', 'CONNECTION_REQUEST', 'GENERAL'
));

create or replace function public.wants_push(p_member_id uuid, p_type text)
returns boolean
language sql
stable
set search_path = ''
as $$
  select coalesce(
    (
      select case
        when p_type = 'MEETUP_REMINDER' then s.meetup_reminders
        when p_type in ('WAITLIST_PROMOTED', 'EVENT_CANCELLED', 'EVENT_ANNOUNCED', 'RATE_MEETUP') then s.events
        when p_type = 'RSVP_RECEIVED' then s.rsvps
        else true
      end
      from public.notification_settings s
      where s.member_id = p_member_id
    ),
    true
  );
$$;

-- Only people checked in are thanked, though anyone going may rate when the door wasn't used. The day's window lets a
-- missed run catch up without writing to people about an old meetup.
create function public.create_meetup_thank_yous()
returns integer
language plpgsql
set search_path = ''
as $$
declare
  created integer;
begin
  insert into public.notifications (member_id, type, title, body, target, dedupe_key)
  select
    t.member_id,
    'RATE_MEETUP',
    'Thanks for coming',
    format('How was %s? Rate the meetup and its talks. Organisers don''t see your name.', e.title),
    jsonb_build_object('type', 'RATING', 'id', e.id),
    'thanks:' || e.id
  from public.events e
  join public.event_tickets t on t.event_id = e.id and t.checked_in_at is not null
  where e.status = 'SCHEDULED'
    and e.ends_at <= now()
    and e.ends_at > now() - interval '1 day'
    and public.may_rate(e, t.member_id)
    and not exists (select 1 from public.ratings r where r.event_id = e.id and r.member_id = t.member_id)
  on conflict (member_id, dedupe_key) do nothing;
  get diagnostics created = row_count;
  return created;
end;
$$;

revoke execute on function public.create_meetup_thank_yous() from public, anon, authenticated;

select cron.schedule('meetup-thank-yous', '*/5 * * * *', $$select public.create_meetup_thank_yous()$$);
