-- Android254 meets in Nairobi and online, so the other city chapters go.
-- Deleting a chapter deletes its events, so members and events move to Nairobi first.
update public.members
set home_chapter_id = 'chp_nairobi'
where home_chapter_id in ('chp_mombasa', 'chp_kisumu', 'chp_kampala');

update public.events
set chapter_id = 'chp_nairobi'
where chapter_id in ('chp_mombasa', 'chp_kisumu', 'chp_kampala');

delete from public.chapters
where id in ('chp_mombasa', 'chp_kisumu', 'chp_kampala');
