# Phase 36: Walkthrough

## Current state

- Shipped (#265, plus #266 seed reload on each staging deploy and #267 page limit 100): jobs, connections and talk
  submissions served by Supabase on staging; the app binds the real repositories outside demo mode; background work on.
- Device check 2026-12-23 (staging, demo off): jobs, save a job, talk draft and submit pass. Connect not checked: People
  calls `GET /members/directory`, still Pending, and no seeded speaker is a member.
- Closed #108, #115, #171. #120 stays open for directory, suggested members, member talks and mentorship requests.
- Open decisions: seed members (none, so no seeded connections or talks); invite and leave still work on a SUBMITTED
  talk after the close date.
- Open: mark the contract's connect, network and Home "Jobs shortcut meta" rows Live. Production deploy needs the team.
- A test talk, "Device check talk", is on staging under the user's account.
- Environment: Supabase CLI 2.84.2 in `~/.local/bin` (CI's version); the 3.x upgrade is a separate change.
- Carried over: none.
- Deferred: Quick connect screens and the connect device check (next phase, with the members endpoints); sponsor booth
  sharing (#127); talk-decision and panel-invite notifications.

## How to verify

- Task 1: `grep -nE "Open|Pending" docs/api/contract.md` shows nothing in the Community or Talk submissions sections
  apart from sponsor booth sharing. Historical Changelog entries and the notifications **Open:** note still match;
  they are outside this phase.
- Task 2: from `backend/`, `supabase db reset && supabase test db` passes (10 files, 197 tests, `jobs_test.sql`
  included).
- Task 3: from `backend/`, `supabase functions serve` in one terminal and `scripts/smoke.sh` in another (115 passed,
  0 failed). `GET /jobs` returns FEATURED jobs first, then STANDARD, newest first within each.
- Task 4: from `backend/`, `supabase db reset && supabase test db` passes (11 files, 223 tests, 26 in
  `connections_test.sql`).
- Task 5: `supabase functions serve` and `scripts/smoke.sh` pass (168 passed, 0 failed).
- Task 6: `supabase db reset && supabase test db` passes (12 files; 77 tests in `talks_test.sql`).
- Task 7: `supabase db reset && supabase test db` (12 files, 305 tests), then `supabase functions serve` and
  `scripts/smoke.sh` (217 passed, 0 failed).
- Task 8: `./gradlew :shared:testAndroidHostTest`, then `scripts/lint.sh`; both pass. Manual (needs staging and the
  user's OK): a staging debug build with demo mode off shows jobs, saves a job, and saves and submits a talk.
  Connecting waits for `GET /members/directory` or Quick connect.
- Whole phase: on the local stack, `supabase db reset && supabase test db` (306 tests) and `scripts/smoke.sh`
  (217 passed); on staging, `GET /jobs?limit=60` returns the 6 seeded jobs.

## Changes by task

### Task 1: Contract: settle Track 3
- `docs/api/contract.md`: jobs **Open** notes replaced with the rules (`employmentType`, `totalCount`, full `Job`,
  featured needs `salaryRange` and a sponsor); connections **Pending**/**Open** dropped and the code format set to
  `kke254:member:<code>`; talks `PUT` rules, edit-until-close-date rule, and "Call for Speakers rules" heading;
  Changelog entry dated 2026-12-21.
- The `TalkSubmissionStatus` ACCEPTED/DECLINED **Open** note (not named in the task) is now a plain rule, following
  design.md: the organisers' side sets them, and they arrive only in `GET` replies and notifications.
- The panel-rule error is written as `VALIDATION_FAILED` with `field` `panelists`, an inference: design.md only says
  the rule is checked on submit and on invite.
- NOTE: Connect and network rows are not yet marked Live on staging; that follows tasks 4–5. The Home "Jobs shortcut
  meta" row is still Pending for the same reason.

### Task 2: Jobs: schema, seed and tests
- New `backend/supabase/migrations/20261221120000_jobs.sql`: `jobs`, `job_responsibilities`, `job_topics` (public
  read) and `saved_jobs` (own rows only), with the featured and salary checks and explicit grants. `jobs` also carries
  `detail`, `company_about`, `company_logo_url` and `apply_url` to match the contract's `Job`.
- Choices beyond the task: `sponsor_id` is `on delete set null` (deleting a sponsor of a featured job then fails the
  check, loudly); `job_topics.topic_id` references `topics`; salary bounds are both set or both null.
- `seed.sql`: 6 jobs (2 featured, 1 `CLOSED`, mixed modes and types) with responsibilities and topics. Adds sponsor
  `spn_mwanga`, because the seed had only `spn_kasha` and two featured jobs need two sponsors.
- New `backend/supabase/tests/jobs_test.sql` (13 asserts); README **Data** section and the SQL for adding a job.
- NOTE: no direct test that anon can read `job_responsibilities` and `job_topics` (optional).
- Escalated to Sonnet from the start (heavy task).

### Task 3: Jobs: endpoints
- New `_shared/jobs.ts` (`toJob`) and `functions/jobs/index.ts` (`searchJobs`, `getJob`); `me/index.ts` gains
  `listMySavedJobs`, `saveJob`, `unsaveJob`. `config.toml` adds `[functions.jobs] verify_jwt = false`.
- Beyond the task: `config.toml`'s `[inbucket]` was renamed `[local_smtp]` for Supabase CLI 3.7.0; reverted on
  2026-12-23 because CI's pinned CLI 2.84.2 rejects `[local_smtp]` and the staging deploy would fail at link.
- `GET /jobs` also rejects an unknown `topic` ID and a non-boolean `featuredOnly` as `VALIDATION_FAILED` with
  `field`. CLOSED jobs are listed. `toJob` leaves out `jobs.detail`, which the contract's `Job` doesn't have.
- `smoke.sh`: guest checks also run under `--public-only`; checks that need the seed run only locally. README gains
  the four function rows, `jobs` in the production deploy command, and `jobs.ts` in the shared-code list.
- Review round 1 found featured jobs sorted last (the placement sort ran descending) and a smoke check that expected
  the wrong order; both fixed in one round.
- NOTE: featured-first relies on "FEATURED" sorting before "STANDARD"; a third placement value would need a computed
  sort key.
- Escalated to Sonnet from the start (heavy task).

### Task 4: Connections: schema, seed and tests
- New `backend/supabase/migrations/20261221130000_connections.sql`: `connections` (one row per pair,
  `member_a < member_b`) and `connection_codes`, read-only to their members, with `security definer` functions
  `my_connection_code`, `reset_my_connection_code`, `connect_by_code`, `connect_to_member`, `remove_connection` and
  `my_network`, all with `search_path = ''`. `authenticated` only; `anon` gets nothing.
- Codes are `kke254:member:` plus 24 hex characters; both code functions return the full payload.
- Errors follow `set_my_topics`: `AN422` with `qrPayload` or `memberId` in `detail` (VALIDATION_FAILED), `P0002`
  (NOT_FOUND, including removing a connection that doesn't exist), `23505` (CONFLICT), `42501` for guests.
- Connect functions return `(member_id, connected_at)`; `remove_connection` returns void. `my_network()` returns jsonb
  (`connectionCount`, `sharedTopicCount`, `members` as `{memberId, sharedTopics}`, `links`); task 5 loads each member.
- New `connections_test.sql` (26 asserts); README **Data** section.
- Seed not done: `seed.sql` has no members. Seeding three members broke `people_test` and `profile_test`, which
  assume an empty `members` table, so the change was reverted.
- NOTE: `connections_test.sql` asserts only `connectionCount` from `my_network()`; shared topics, ordering and `links`
  are left to task 5.
- Escalated to Sonnet from the start (heavy task).

### Task 5: Connections: endpoints
- New `_shared/connections.ts` (`toConnection`, `toConnectionState`); the eight routes in `me/index.ts`. Both connect
  POSTs reply 201 through `idempotent()` with the full `Member`; `GET /me/network` returns `MemberSummary` members
  with `sharedTopics`, most first, and `links` as `{a, b}`. A malformed member ID is `NOT_FOUND`.
- `smoke.sh`: creates three members (Bola, Chidi, Dara; shared topics 2, 1, 0) and removes them on exit, since the
  seed has none. Covers guest 401s, code read/reset, by-code errors, same-key replay, `CONFLICT` from either side,
  removal, and the network's shared-topic count, ordering and links. `call` takes an optional `Idempotency-Key`.
- README: the eight function rows and the `Idempotency-Key` note.
- NOTE: `/me/network` and `GET /me/connections` skip a member row that no longer loads instead of failing.
- Escalated to Sonnet from the start (heavy task).

### Task 6: Talks: schema, seed and tests
- New `backend/supabase/migrations/20261221140000_talk_submissions.sql`: `talk_submissions`, `talk_submission_topics`,
  `panel_invites` and a single-row `call_for_speakers` (boolean key, seeded in the migration), RLS through two
  `security definer` helpers (`owns_talk_submission`, `is_invited_to_talk`) to avoid policy recursion, and the five
  functions, following task 4's error conventions. A broken panel rule is `AN422` with `detail = 'panelists'`.
- `save_talk_submission(jsonb)` reads the contract's camelCase keys; a missing key keeps the stored value,
  `level: null` clears it, `panelists` is ignored, and `status: DRAFT` on a SUBMITTED talk is `CONFLICT`. Functions
  return table rows, except `leave_panel`, which returns `true`.
- Beyond the task: submit checks the whole panel rule, invite only the upper bounds (more than 4 active, or a second
  moderator); expired PENDING invites aren't active; submit after the close date is `CONFLICT`; `leave_panel` sets the
  invite DECLINED; re-inviting a declined or expired member replaces the invite.
- No `seed.sql` rows: the draft, panel and accepted talk all need a seed member. README says so and gives the
  organiser SQL to accept (with `slot_session_id`) or decline a talk.
- NOTE: editing a SUBMITTED talk leaves `last_saved_at` alone, so "most recently changed first" should order by
  `greatest(last_saved_at, edited_at)` in task 7.
- NOTE: after close, invite and leave still work on a SUBMITTED talk, and leaving can break the panel rule.
- Escalated to Sonnet from the start (heavy task).

### Task 7: Talks: endpoints
- New `_shared/talks.ts` (`toTalkSubmission`, `toPanelInvitation`); the eight routes in `me/index.ts`, mapping errors
  through `failOnConnection` (`AN422`→422 with `field`, `P0002`→404, `23505`→409, `42501`→401). `submit` and
  `POST panelists` honour `Idempotency-Key`; `PUT` uses the path ID over any body `id`.
- The list sorts in TypeScript by the later of `last_saved_at` and `edited_at`, then `id`, and pages with the cursor
  (PostgREST can't order by an expression), so an edited SUBMITTED talk moves up.
- New migration `20261221150000_talk_panel_invites.sql`: security-definer `talk_panel_invites(id)` returns a panel's
  invites to its submitter or an invitee (`authenticated` only), since RLS shows an invitee only their own row.
  `talks_test.sql` gains 5 cases (82 in all). README documents it.
- Contract-silent choices: `slot.startsAt` is the session start, `venueName` is "Online" for an online event, an
  unanswered invite past `expires_at` shows as `EXPIRED`, and declined or expired invitees are left out of `speakers`.
- `smoke.sh` creates its own member and covers guest 401, draft `PUT`/`GET`, submit with a missing field (422 with
  `field`), full submit, a two-panelist panel, and the list order. README gains the eight function rows.
- Review round 1: `loadPanelInvitation` read other panelists with `serviceClient()`; replaced with the RPC above.
  Round 2: README entry for the new function.
- NOTE: the list fetches all of a member's talks before paging; fine at this scale.
- Escalated to Sonnet from the start (heavy task).

### Task 8: App: bind the real repositories and turn on background work
- `RepositoryModule.kt`: `JobRepository`, `ConnectionRepository` and `TalkSubmissionRepository` bind the fake in demo
  mode and the `OfflineFirst…` class otherwise; the empty-list talks fake is gone; the top comment block updated.
- `BackendConfig.BACKGROUND_WORK_ENABLED = true` with its KDoc updated; `BackgroundSchedulingTest` asserts `true`.
- Demo-mode assertions are in `RepositoryModuleTest`. The non-demo assertions are in `androidHostTest`'s
  `DataWiringTest` (not in the task's file list), where `MemberRepository`'s non-demo case already lives, because
  `commonTest` can't supply the Android `Context` the `OfflineFirst…` classes need.
- Manual device step run on 2026-12-23: jobs, save job, talk draft and submit pass; connect deferred (see Deviations).

## Deviations from spec

- R1: the connect and network rows lose **Pending** but are not yet marked Live; that waits for tasks 4–5 on staging.
- R3/R5 (task 4): no seeded connections. The seed has no members, and adding them breaks existing tests that assume
  none; task 5's smoke checks create their own members.
- R4/R5 (task 6): no seeded talks (draft, panel, accepted talk with a slot), for the same reason.
- Task 8 manual: connect not checked on device. The People directory endpoint (`GET /members/directory`) is still
  Pending and seeded speakers aren't members, so there's no profile to connect from. Checked in the Quick connect PR.
