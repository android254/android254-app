# Phase 37: Tasks

```
1. Contract: settle members
2. Seed sample members
   └─> 3. Speaker tag, member ID guard and routing
         ├─> 4. Directory and suggestions: database
         │     └─> 5. Directory and suggestions: endpoints
         └─> 6. Member talks and mentorship: database
               └─> 7. Member talks and mentorship: endpoints
1, 5, 7 ─> 8. Phase checks and the People device check
```

Tasks 2–7 are SQL and TypeScript across several files, so the implementer runs on Sonnet from the start
(`docs/preferences.md` → Escalation). Backend tasks need Docker and the local stack: from `backend/`,
`supabase start -x studio,imgproxy,realtime,storage-api,logflare,vector,supavisor,mailpit,postgres-meta`. The
Supabase CLI is 2.84.2 in `~/.local/bin` (CI's version); keep `config.toml`'s `[inbucket]`. A task that adds an
endpoint or table updates `backend/README.md` in its own commit. Follow `backend/README.md` → "Making a change":
grants are explicit, and every member-data table cascades on member delete.

---

### Task 1: Contract: settle members
**Serves:** R1
**Files:** docs/api/contract.md (edit)

- [x] People table: for `GET /v1/members/directory`, replace **Pending** with Live and state the rules: needs a
      token; leaves out the viewer and members with `showInNetwork` off; `q` matches display name, GitHub handle,
      headline or a topic name, case-insensitively; `tag` is `speaker`, `mentor` or `collaborate`, and an unknown tag
      returns an empty page; `openToWork=true` keeps only members open to work; order is most shared topics, then
      `displayName`, then ID; `limit` default 20, max 100.
- [x] Same table: `GET /v1/me/suggested-members` Live, at most 10, leaving out the viewer, connected members and
      members with `showInNetwork` off, ordered like the directory. `GET /v1/members/{id}/talks` Live: each session
      where the member is a speaker, newest `startsAt` first; `NOT_FOUND` for an unknown ID.
      `POST /v1/members/{id}/mentorship-requests` Live: `201`; `VALIDATION_FAILED` when the member doesn't accept
      mentees or is the viewer; `CONFLICT` when already asked; `NOT_FOUND` for an unknown ID.
- [x] Under the `Member` shape, next to the `tags` note: the server's tags are `speaker` ("Speaker", a member linked to
      a session speaker), `mentor` ("Mentor", follows `acceptsMentees`) and `collaborate` ("Open to collaborate"), in
      that order. Add that `GET /v1/members/{id}` returns `NOT_FOUND` for an ID that isn't a member ID.
- [x] Mark phase 36's `POST /v1/me/connections/{memberId}`, `GET /v1/me/network` and the Home "Jobs shortcut meta" rows
      Live.
- [x] Add a changelog entry at the top, dated 2026-12-23, listing these changes.
- [x] Check: `grep -n "Pending" docs/api/contract.md` shows no members, connections or jobs endpoint outside the
      Changelog.
- [x] Commit: `📝 docs(contract): settle the members endpoints`

### Task 2: Seed sample members
**Serves:** R2
**Files:** backend/supabase/seed.sql (edit), backend/supabase/tests/people_test.sql (edit),
backend/supabase/tests/profile_test.sql (edit)
**Pattern:** how `tests/people_test.sql` creates auth users and members

- [x] In `seed.sql`, insert 6 rows into `auth.users` with fixed UUIDs and matching `public.members` rows (display name,
      GitHub handle, headline, home chapter `chp_nairobi`), all `on conflict do nothing`. Give each 2–5 seeded topics in
      `member_topics`, so shared-topic counts differ.
- [x] Make one member accept mentees, one open to work, one open to collaborate, and one with `show_in_network` false.
      Set `speakers.member_id` for `spk_wanjiru` to one member (an `update … where member_id is null`, so a rerun
      changes nothing).
- [x] `people_test.sql`: change the assertions that count every member (line 67 "a member sees every member", and the
      guest and public counts at 153 and 172) to count only the test's own member IDs, keeping what each asserts.
- [x] `profile_test.sql`: scope the unscoped `update public.members set home_chapter_id = 'chp_nairobi'` (line 24) and
      any count over all members (line 136) to the test's own rows.
- [x] Check: from `backend/`, `supabase db reset && supabase test db` passes. Then run `seed.sql` again with `psql` (local
      `supabase db query -f` fails on multi-statement files) and confirm `select count(*) from public.members` is
      unchanged.
- [x] Commit: `🌱 chore(backend): seed sample members`

### Task 3: Speaker tag, member ID guard and routing
**Serves:** R3
**Files:** backend/supabase/migrations/20261223120000_member_speaker_tag.sql (new),
backend/supabase/functions/_shared/people.ts (edit), backend/supabase/functions/members/index.ts (edit),
backend/supabase/tests/people_test.sql (edit), backend/scripts/smoke.sh (edit)

- [x] Add a migration with a stable SQL function `public.member_is_speaker(p_member_id uuid) returns boolean`: true when a
      `speakers` row with that `member_id` is in `session_speakers`. Grant `execute` to `authenticated` and `anon`.
      Expose it so `loadMember` and every member list can read it (a computed column such as
      `members.is_speaker(members)` that PostgREST can select works).
- [x] In `_shared/people.ts` `memberJson`, build `tags` in the order `speaker` ("Speaker"), `mentor` ("Mentor"),
      `collaborate` ("Open to collaborate"). Apply the same order wherever `MemberSummary` tags are built
      (`_shared/connections.ts` `loadMemberSummaries`, if it builds tags).
- [x] In `members/index.ts`, register `/members/directory` before `/members/:memberId`. In `getMemberProfile` (or
      `loadMember`), return `NOT_FOUND` for an ID that isn't a UUID instead of querying, using the same UUID check as
      `isMemberId` in `_shared/connections.ts`.
- [x] pgTAP in `people_test.sql`: `member_is_speaker` is true for a member linked to a session speaker, false for one
      linked to a speaker with no session, and false for a member with no speaker row.
- [x] `smoke.sh`: `GET /members/<seeded speaker member id>` has `speaker` first in `tags`; `GET /members/not-a-uuid`
      returns 404 `NOT_FOUND`.
- [x] Check: `supabase db reset && supabase test db`, then `supabase functions serve` and `scripts/smoke.sh`; all pass.
- [x] Commit: `✨ feat(backend): speaker tag and a not-found for bad member IDs`

### Task 4: Directory and suggestions: database
**Serves:** R4, R5
**Files:** backend/supabase/migrations/20261223130000_member_directory.sql (new),
backend/supabase/tests/member_directory_test.sql (new)
**Pattern:** `search_members` in migrations/20261215120000_custom_topics_and_profile_fields.sql

- [x] Add `public.member_directory(p_query text, p_tag text, p_open_to_work boolean, p_offset int, p_limit int)`,
      `security invoker`, returning member IDs with their shared-topic count with `auth.uid()`. It leaves out the
      caller and members with `show_in_network` false; `p_query` (null or empty for none) matches `display_name`,
      `github_handle`, `headline` or a topic name with `ilike`; `p_tag` keeps `speaker` (`member_is_speaker`),
      `mentor` (`accepts_mentees`) or `collaborate` (`open_to_collaborate`), and any other non-null tag returns no rows;
      `p_open_to_work` true keeps `open_to_work`. Order: shared topics desc, `display_name`, `id`.
- [x] Add `public.suggested_members(p_limit int default 10)`, `security invoker`: same exclusions plus members connected
      to the caller (either side of `connections`), same order, at most `p_limit` (capped at 10).
- [x] Grant `execute` on both to `authenticated` only. Revoke from `anon` and `public`.
- [x] pgTAP in `member_directory_test.sql`, with its own members: the caller is never listed; a `show_in_network`
      false member is hidden; each filter (`q` by name, by handle, by topic name; each tag; an unknown tag; open to
      work) returns the expected IDs; the order follows shared topics then name; offset and limit page correctly;
      suggestions leave out a connected member and return at most 10; `anon` can't execute either function.
- [x] Check: `supabase db reset && supabase test db` passes.
- [x] Commit: `✨ feat(backend): member directory and suggestions in the database`

### Task 5: Directory and suggestions: endpoints
**Serves:** R4, R5, R8
**Files:** backend/supabase/functions/members/index.ts (edit), backend/supabase/functions/me/index.ts (edit),
backend/supabase/functions/_shared/people.ts (edit), backend/scripts/smoke.sh (edit), backend/README.md (edit)
**Pattern:** `searchMembers` in members/index.ts; paging in `_shared/paging.ts`

- [x] `GET /members/directory`: needs a member's token (`UNAUTHORIZED` otherwise). Read `q`, `tag`, `openToWork`,
      `cursor` and `limit` (default 20, max 100, through `_shared/paging.ts`), call `member_directory`, load the
      members in the returned order with the same `memberJson` as `/members/:id`, and reply
      `{ items, nextCursor }`.
- [x] `GET /me/suggested-members` in `me/index.ts`: needs a member's token; calls `suggested_members` and replies
      `{ "items": [Member] }` in order.
- [x] `smoke.sh`: the directory returns seeded members but never the caller or the hidden seeded member;
      `?tag=mentor` returns only members tagged Mentor; `?tag=speaker` returns the seeded speaker member;
      `?limit=101` → 422; no token → 401. Suggestions return at most 10 and none the caller is connected to.
- [x] `backend/README.md`: add both endpoints to the function table.
- [x] Check: `supabase functions serve` and `scripts/smoke.sh` pass.
- [x] Commit: `✨ feat(backend): serve the member directory and suggestions`

### Task 6: Member talks and mentorship: database
**Serves:** R6, R7, R8
**Files:** backend/supabase/migrations/20261223140000_member_talks_and_mentorship.sql (new),
backend/supabase/tests/mentorship_test.sql (new), backend/README.md (edit)
**Pattern:** migrations/20261221130000_connections.sql (RLS, grants, cascade, error codes)

- [x] Add `public.member_talks(p_member_id uuid)`, `security invoker`, returning `session_id`, `event_id`, `title`,
      `event_title`, `starts_at` and `minutes` for each session where a `speakers` row with that `member_id` speaks,
      ordered by `starts_at` desc. Grant `execute` to `authenticated`.
- [x] Create `mentorship_requests(mentee_id uuid references members on delete cascade, mentor_id uuid references members
      on delete cascade, created_at timestamptz default now(), primary key (mentee_id, mentor_id),
      check (mentee_id <> mentor_id))`. RLS: a member selects rows where they are mentee or mentor. Grant `select` to
      `authenticated`; no direct insert.
- [x] Add `public.request_mentorship(p_mentor_id uuid)`, `security definer`, `set search_path = ''`: raises `P0002`
      (not found) for an unknown member, `AN422` when the mentor is the caller or doesn't accept mentees, `23505` when
      the pair exists; otherwise inserts the row. Grant `execute` to `authenticated` only.
- [x] pgTAP in `mentorship_test.sql`: `member_talks` returns a speaker member's sessions newest first and nothing for a
      non-speaker; each `request_mentorship` error; a successful request is readable by both members and not by a
      third; the grants; deleting either member removes the row.
- [x] `backend/README.md`: add `mentorship_requests` to the tables list.
- [x] Check: `supabase db reset && supabase test db` passes.
- [x] Commit: `✨ feat(backend): member talks and mentorship requests in the database`

### Task 7: Member talks and mentorship: endpoints
**Serves:** R6, R7, R8
**Files:** backend/supabase/functions/members/index.ts (edit), backend/supabase/functions/_shared/people.ts (edit),
backend/scripts/smoke.sh (edit), backend/README.md (edit)
**Pattern:** `failOnConnection` in `_shared/connections.ts` for mapping database errors

- [ ] `GET /members/:memberId/talks`: needs a token; `NOT_FOUND` for a non-UUID or unknown member; otherwise
      `{ "items": [MemberTalk] }` from `member_talks`, with `startsAt` as ISO-8601 UTC.
- [ ] `POST /members/:memberId/mentorship-requests`: needs a token; calls `request_mentorship` and replies `201` with an
      empty body. Map `P0002` → 404 `NOT_FOUND`, `AN422` → 422 `VALIDATION_FAILED`, `23505` → 409 `CONFLICT`.
- [ ] `smoke.sh`: the seeded speaker member's talks are non-empty and newest first; a non-speaker's are empty; a
      mentorship request to the seeded mentor → 201, again → 409, to a member who doesn't accept mentees → 422, to
      yourself → 422, to an unknown UUID → 404.
- [ ] `backend/README.md`: add both endpoints to the function table.
- [ ] Check: `supabase db reset && supabase test db`, then `supabase functions serve` and `scripts/smoke.sh`; all pass.
- [ ] Commit: `✨ feat(backend): serve member talks and mentorship requests`

### Task 8: Phase checks and the People device check
**Serves:** R9
**Files:** none expected; fix only what the checks find

- [ ] Run `./gradlew :core:network:testAndroidHostTest` and `./gradlew :feature:people:people-impl:testAndroidHostTest`,
      then `scripts/lint.sh`. Send the output to a scratchpad log and grep it for failures. If a `MembersApi`
      contract test's fixture no longer matches the contract (for example the tag order), update the fixture.
- [ ] Run the whole backend once more: `supabase db reset && supabase test db` and `scripts/smoke.sh`, and record the
      counts in the walkthrough.
- [ ] Manual (ask before running on a device; needs the PR merged and its staging deploy passed): a staging debug build
      with demo mode off lists the sample members on People, the Mentors and Speakers chips filter them, People you
      should meet shows suggestions, the seeded speaker's profile shows talks, Request mentorship on the seeded mentor
      succeeds, and Connect connects.
- [ ] Commit (only if a fix was needed): `🐛 fix(people): <what the checks found>`
