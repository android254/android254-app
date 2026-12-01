grant usage on schema public to anon, authenticated;

grant select on public.chapters, public.topics to anon, authenticated;

grant select on public.members, public.member_followed_chapters, public.member_topics to authenticated;

grant insert, delete on public.member_followed_chapters, public.member_topics to authenticated;

grant update (display_name, headline, bio, links, open_to_work, home_chapter_id, onboarding_completed_at)
  on public.members to authenticated;
