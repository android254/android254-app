# Phase 37: Walkthrough

## Summary

- PR: https://github.com/android254/android254-app/pull/270 (merged 2026-12-23, staging deploy passed).
- The API contract now describes the members endpoints as live: the People directory with search, tag and open-to-work filters, suggested members, a member's talks, and mentorship requests.
- The local and staging databases now have six sample members (Nairobi chapter) with different topics: one speaker linked to a session, one mentor, one open to work, one open to collaborate and one hidden from the network.
- A member linked to a session speaker now carries a Speaker tag first on their profile (then Mentor, then Open to collaborate), and a malformed member ID returns "not found" instead of an error.
- The app's People directory and "People you should meet" now have live endpoints (`GET /members/directory`, `GET /me/suggested-members`). The database lists the member directory (search by name, handle, headline or topic; Speaker, Mentor or Open to collaborate tags; open to work), ranked by shared topics, and suggest up to 10 members you aren't connected to.
- A member's profile can show their talks and offer Request mentorship through live endpoints (`GET /members/{id}/talks`, `POST /members/{id}/mentorship-requests`). The database lists talks newest first and records mentorship requests, which only the mentee and mentor can see and which go away when either member is deleted.
- The contract names the server's member tags (Speaker, Mentor, Open to collaborate) and their order, and says a bad member ID gets "not found".

## Needs your decision

1. After a successful mentorship request, the button still reads "Request mentorship"; only a second tap tells you you've already asked.
   Suggested: show a requested state on the button in a People follow-up.

## Deviations from spec

None. Beyond the spec: `request_mentorship` also requires the caller to be a member, and `mentorship_requests` has an index on `mentor_id` (both follow the connections pattern).

## Test it yourself

Setup: the PR merged and its staging deploy passed, then a staging debug build (`./gradlew :androidApp:installStagingDebug`) with demo mode off, signed in.

1. Open People. Expected: the sample members are listed (Wanjiru Kamau, Amani Juma, Njeri Mwangi, Kiprono Chebet, Achieng Otieno), never yourself and never Zawadi Mutua (hidden).
2. Tap the Mentors chip. Expected: only Amani Juma. Tap the Speakers chip. Expected: Wanjiru Kamau.
3. Check "People you should meet". Expected: up to 10 suggestions, none you're already connected to.
4. Open Wanjiru Kamau's profile. Expected: Speaker is the first tag and her talks are listed.
5. On Amani Juma's profile, tap Request mentorship. Expected: it succeeds; a second try says you've already asked.
6. Tap Connect on a member. Expected: they're connected.

## Evidence

Full check (backend): from `backend/`, `supabase db reset && supabase test db`, then `supabase functions serve` and `scripts/smoke.sh`.

| Area | Where | What it covers |
|---|---|---|
| Device (Pixel Fold, staging debug, demo off) | "Test it yourself" steps 1–6, 2026-12-23 | All pass: People lists the 5 visible sample members plus real user Jeremy, never you or Zawadi; Mentors → Amani, Jeremy; Speakers → Wanjiru; suggestions shown; Wanjiru shows Speaker and "Compose state without tears"; Connect → Connected; mentorship → "Mentorship requested", again → "You've already asked Amani"; no FATAL in logcat |
| Android: network | `./gradlew :core:network:testAndroidHostTest` | 156 tests pass, incl. MembersApi contract fixtures (no change needed) |
| Android: People | `./gradlew :feature:people:people-impl:testAndroidHostTest` | 53 tests pass |
| Lint | `scripts/lint.sh` | ktlint and detekt pass |
| Database | `backend/supabase/tests/` (`supabase test db`) | 14 files, 351 tests pass with the seed loaded; seed rerun leaves counts unchanged |
| Directory (database) | `backend/supabase/tests/member_directory_test.sql` | 25 tests: exclusions, each filter, order, paging, suggestions, grants |
| Mentorship (database) | `backend/supabase/tests/mentorship_test.sql` | 17 tests: talks order, request errors, visibility, grants, cascade |
| Edge functions | `backend/scripts/smoke.sh` | 241 checks pass, incl. talks for speaker and non-speaker, mentorship 201/409/422/422/404 and guest 401, speaker tag first, `/members/not-a-uuid` → 404, directory exclusions and tags, `limit=101` → 422, no token → 401, suggestions ≤ 10 and none connected |
| Contract | `docs/api/contract.md` | `grep -n "Pending"` shows no members, connections or jobs endpoint outside the Changelog |

---

*Below this line is for agents.*

## Current state

- Closed 2026-12-23. Shipped: the members endpoints (directory, suggestions, talks, mentorship requests), the speaker tag, the not-found guard for bad member IDs and six sample members. PR #270 merged; the staging deploy passed and the People device check passed on staging.
- Carried over: none.
- Deferred: iOS builds and tests (Xcode uninstalled).
- Open: after a successful mentorship request, the button still reads "Request mentorship" (no requested state).
- No `/donatello:phase-review` was run; archived on the maintainer's yes.
- The staging account used for the device check is connected to Wanjiru Kamau and has a mentorship request to Amani Juma.
- Seeded member UUIDs: `a0000000-0000-4000-8000-00000000000N`; N=1 speaker (Wanjiru Kamau, linked to `spk_wanjiru`), N=2 mentor (Amani Juma), N=3 open to work, N=4 open to collaborate, N=5 hidden, N=6 plain.
- Known issues: this worktree has no `local.properties`; run Gradle with `ANDROID_HOME=$HOME/Library/Android/sdk`. `psql` isn't on PATH; run SQL through the Supabase db Docker container. The staging env file is `~/AndroidStudioProjects/Android254/staging-app.env`.

## Changes by task

### Task 1: Contract: settle members
- `docs/api/contract.md`: four People rows Live with rules; tag note (speaker, mentor, collaborate order) and non-member-ID `NOT_FOUND` under `Member`; Home "Jobs shortcut meta" Live; changelog entry 2026-12-23.
- People shortcut meta row left Pending (no endpoint, tied to the "184 members" question).
- Reviewer NOTE: directory `limit` max is stated through the `VALIDATION_FAILED` 1–100 range rather than "max 100".

### Task 2: Seed sample members
- `seed.sql`: 6 `auth.users` rows with fixed UUIDs; the `on_auth_user_change` trigger creates the members, so profiles are filled by an update guarded by `headline is null` (rerun is a no-op); topics, flags and the `spk_wanjiru` link.
- `people_test.sql`, `profile_test.sql`: counts and `search_members('wanj')` scoped to each test's own IDs; the `chp_nairobi` trending check became "no custom topic trends", since seeded topics now trend there.
- Reviewer NOTE: the reworked trending check no longer asserts `top_compose` trends (covered elsewhere).

### Task 3: Speaker tag, member ID guard and routing
- New migration `20261223120000_member_speaker_tag.sql`: `member_is_speaker(uuid)` and computed column `is_speaker(members)`, granted to `authenticated` and `anon`; `memberColumns` selects it.
- `_shared/people.ts`: tags ordered speaker, mentor, collaborate; `loadMember` throws `NOT_FOUND` for a non-UUID using `isMemberId` from `connections.ts`. `loadMemberSummaries` builds no tags, so unchanged.
- `members/index.ts` not changed: the directory route ordering moves to task 5. pgTAP (plan 22→25) and two smoke checks added.
- Reviewer NOTE: `people.ts` now imports from `connections.ts`; watch for a circular import.

### Task 4: Directory and suggestions: database
- New migration `20261223130000_member_directory.sql`: `member_directory(...)` and `suggested_members(p_limit default 10)`, both returning `(member_id, shared_topics)`, security invoker, `authenticated` only.
- Order uses `lower(display_name)` like `search_members`; `q` escapes `\`, `%`, `_` so they match literally; suggestions cap the limit at 10 and exclude connections on either side.
- New `member_directory_test.sql` (25 tests).
- Reviewer NOTE: the speaker-tag test relies on seeded member N=1 instead of its own speaker; it breaks if the seed changes.

### Task 5: Directory and suggestions: endpoints
- `members/index.ts`: `/members/directory` (`listDirectory`) registered before `/members/:memberId`; fetches `limit+1` for `nextCursor`, loads members in order via `loadMembers`.
- `me/index.ts`: `/me/suggested-members` (`listSuggestedMembers`) via `signedInMember` and `suggested_members(10)`. `_shared/people.ts` unchanged.
- `smoke.sh` +7 checks; `backend/README.md` function table rows added.
- Reviewer NOTEs: the suggestions smoke check would pass on an empty list; no smoke check for `openToWork` or cursor paging (not asked).

### Task 6: Member talks and mentorship: database
- New migration `20261223140000_member_talks_and_mentorship.sql`: `member_talks(uuid)` (invoker, order `starts_at` desc then id), `mentorship_requests` table (RLS mentee/mentor select, cascade both sides, index on `mentor_id`), `request_mentorship(uuid)` (definer, returns `true`, errors `P0002`/`AN422`/`23505`, plus `42501` via `is_member()`).
- New `mentorship_test.sql` (17 tests, own members, no seed dependency).
- `backend/README.md` has no tables list, so the migration entry sits beside connections and talk submissions.

### Task 7: Member talks and mentorship: endpoints
- `members/index.ts`: `GET /members/:memberId/talks` (existence via a direct `members` query) and `POST /members/:memberId/mentorship-requests` (201, errors through `failOnConnection`: `P0002`→404, `AN422`→422, `23505`→409, `42501`→401). `_shared/people.ts` not needed.
- `smoke.sh` +11 checks (incl. guest 401s and non-UUID talks 404); `backend/README.md` rows added.
- Reviewer NOTE: the seeded speaker has one talk, so the newest-first smoke check is trivial until a second talk is seeded.

### Task 8: Phase checks and the People device check
- No fixes needed; no files changed. Gradle first failed with "SDK location not found"; rerun with `ANDROID_HOME` set (Sonnet) passed.
- Counts: core:network 156, people-impl 53, lint clean, pgTAP 351 / 14 files, smoke 241 passed. `smoke.sh` lives at `backend/scripts/smoke.sh`.
- Follow-up: the contract's Planned areas Mentorship row now points at the Live `POST /v1/members/{id}/mentorship-requests` instead of `POST /v1/mentorship/requests`.
- No reviewer pass, since there was no diff. Manual device check run after merge and staging deploy: all six steps pass (see Evidence).
