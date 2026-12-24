# Phase 36: Tasks

```
1. Contract: settle Track 3
   ├─> 2. Jobs: schema, seed, tests
   │     └─> 3. Jobs: endpoints
   ├─> 4. Connections: schema, seed, tests
   │     └─> 5. Connections: endpoints
   └─> 6. Talks: schema, seed, tests
         └─> 7. Talks: endpoints
3, 5, 7 ─> 8. App: bind the real repositories and turn on background work
```

Tasks 2–7 are heavy (SQL and TypeScript, 3 or more files each), so the implementer runs on Sonnet from the start
(`docs/preferences.md` → Escalation). Backend tasks need Docker and the local stack:
`supabase start -x studio,imgproxy,realtime,storage-api,logflare,vector,supavisor,mailpit,postgres-meta` from
`backend/`. Close the emulator first. Each backend task updates `backend/README.md` in its own commit.

---

### Task 1: Contract: settle Track 3
**Serves:** R1
**Files:** docs/api/contract.md (edit)

- [x] Jobs: replace both **Open** notes with the rules as they now stand. The backend accepts `employmentType`,
      returns `totalCount` and every `Job` field, and rejects a featured job without `salaryRange` and a sponsor.
- [x] Connections: drop **Pending** from `POST /v1/me/connections/{memberId}` and `GET /v1/me/network`, and drop the
      **Open** note on `GET /v1/me/connections/{memberId}`. Replace the `connection-code` **Open** note with the format
      `kke254:member:<code>`, where `<code>` is a random token the server issues and `reset` replaces. Keep the sponsor
      booth note.
- [x] Talks: on the `PUT` row, say that the app issues the ID and that `PUT` ignores `panelists` (#171). Replace
      **Pending** on editing a `SUBMITTED` talk with the rule: allowed until the close date, `CONFLICT` after it. Turn
      the panel rule, invite expiry, close date, takeaways and submission ID items under "Open questions (Call for
      Speakers)" into confirmed rules, and rename that heading "Call for Speakers rules".
- [x] Add a dated Changelog entry (2026-12-21) that lists these changes and says the jobs, connections and talks
      endpoints are served by the Supabase backend.
- [x] Check: `grep -nE "Open|Pending" docs/api/contract.md` shows nothing in the Community or Talk submissions
      sections apart from sponsor booth sharing.
- [x] Commit: `📝 docs(contract): settle jobs, connections and talks for the real backend`

### Task 2: Jobs: schema, seed and tests
**Serves:** R2, R5
**Files:** backend/supabase/migrations/20261221120000_jobs.sql (new), backend/supabase/seed.sql (edit),
backend/supabase/tests/jobs_test.sql (new), backend/README.md (edit)
**Pattern:** backend/supabase/migrations/20261122150000_events.sql

- [x] Create these tables. Each has RLS, and the `select` policies are as stated:
      - `jobs`: `employment_type`, `seniority`, `work_mode`, `status`, `placement`, `posted_at`, `closes_at`,
        `salary_min_cents` and `salary_max_cents` in KES, `sponsor_id` referencing `sponsors`, and the rest of the
        `Job` fields. Public read.
      - `job_responsibilities` (ordered). Public read.
      - `job_topics`. Public read.
      - `saved_jobs(member_id references members on delete cascade, job_id)`. Members read, insert and delete only
        their own rows.
- [x] Add check constraints: a `FEATURED` job has both salary bounds and a sponsor, and `salary_min_cents <=
      salary_max_cents`.
- [x] Grant `select` on the public tables to `anon` and `authenticated`, and `select, insert, delete` on `saved_jobs`
      to `authenticated` only. Revoke the rest.
- [x] Seed 6 sample jobs in `seed.sql`: 2 featured (with sponsors that already exist in the seed), one `CLOSED`, and a
      mix of work modes and employment types.
- [x] pgTAP `jobs_test.sql`:
      - a featured job without a salary is rejected
      - anon can read jobs but not `saved_jobs`
      - a member sees only their own saved jobs
      - deleting a member removes their saved jobs
      - the grants are as stated
- [x] README: add the tables under **Data**, and the SQL for adding a job.
- [x] Check: from `backend/`, `supabase db reset && supabase test db` passes.
- [x] Commit: `✨ feat(backend): jobs and saved jobs tables`

### Task 3: Jobs: endpoints
**Serves:** R2, R5
**Files:** backend/supabase/functions/jobs/index.ts (new), backend/supabase/functions/_shared/jobs.ts (new),
backend/supabase/functions/me/index.ts (edit), backend/supabase/config.toml (edit), backend/scripts/smoke.sh (edit),
backend/README.md (edit)
**Pattern:** backend/supabase/functions/events/index.ts (with `_shared/events.ts` for the JSON shape)

- [x] `_shared/jobs.ts`: `toJob(row)` returns the contract's `Job` JSON. `placement` is `{type: "STANDARD"}` or
      `{type: "FEATURED", sponsor}`, `salaryRange` is `null` or `{min, max}` as Money, and `responsibilities` is `[]`
      when there are none.
- [x] `jobs/index.ts`: `GET /jobs` (handler `searchJobs`) filters by `q` (title or company, case-insensitive), the
      repeated `workMode`, `employmentType` and `topic`, and `featuredOnly`. It returns `VALIDATION_FAILED` with
      `field` for an unknown enum value. It orders featured first, then newest `posted_at`, pages with
      `_shared/paging.ts`, and adds `totalCount`. `GET /jobs/{id}` (handler `getJob`) returns `NOT_FOUND`.
- [x] `me/index.ts`: `GET /me/saved-jobs` (`listMySavedJobs`) returns `{items: [jobId]}`. `PUT` and
      `DELETE /me/saved-jobs/{id}` (`saveJob`, `unsaveJob`) return `204`, or `NOT_FOUND` for an unknown job. `PUT`
      twice is fine.
- [x] Add `[functions.jobs] verify_jwt = false` to `config.toml`.
- [x] Smoke checks:
      - as a guest: list, filter by `featuredOnly=true`, one job, an unknown job gets 404, and saved jobs get 401
      - as a member: save, list saved, unsave
- [x] README: add the four rows to the function table and `jobs` to the production deploy command.
- [x] Check: `supabase functions serve` in one terminal, `scripts/smoke.sh` in another. Both pass.
- [x] Commit: `✨ feat(backend): jobs and saved jobs endpoints`

### Task 4: Connections: schema, seed and tests
**Serves:** R3, R5
**Files:** backend/supabase/migrations/20261221130000_connections.sql (new), backend/supabase/seed.sql (edit),
backend/supabase/tests/connections_test.sql (new), backend/README.md (edit)
**Pattern:** backend/supabase/migrations/20261122150000_events.sql (`rsvp_to_event` for a write that goes only
through a function)

- [x] Create `connections(member_a, member_b, connected_at)`:
      - store each pair once, with `member_a < member_b`
      - both columns reference `members on delete cascade`
      - a member reads the rows they're part of
- [x] Create `connection_codes(member_id primary key references members on delete cascade, code unique, created_at)`.
      A member reads only their own.
- [x] Add `security definer` functions that the endpoints call. They return the error codes the contract names, as in
      `set_my_topics`:
      - `my_connection_code()`: creates the code on first call
      - `reset_my_connection_code()`: issues a new random code
      - `connect_by_code(payload)`: a malformed payload or your own code is `VALIDATION_FAILED`, an unknown code is
        `NOT_FOUND`, and an existing connection is `CONFLICT`
      - `connect_to_member(member_id)`
      - `remove_connection(member_id)`
      - `my_network()`: connection count, shared topic count, members ordered by shared topics, and links between your
        connections
- [x] Grant `select` on both tables and `execute` on the functions to `authenticated` only. No direct
      insert, update or delete.
- [x] Seed a few connections between the seed members.
- [x] pgTAP `connections_test.sql`:
      - a connection is visible to both members and to no one else
      - connecting twice is `CONFLICT`
      - your own code is rejected
      - after a reset, the old code is `NOT_FOUND`
      - either member can remove the connection
      - deleting a member removes their connections and code
      - the grants are as stated
- [x] README: add the tables and functions under **Data**.
- [x] Check: `supabase db reset && supabase test db` passes.
- [x] Commit: `✨ feat(backend): connections and member connection codes`

### Task 5: Connections: endpoints
**Serves:** R3, R5
**Files:** backend/supabase/functions/_shared/connections.ts (new), backend/supabase/functions/me/index.ts (edit),
backend/scripts/smoke.sh (edit), backend/README.md (edit)
**Pattern:** backend/supabase/functions/events/index.ts (the RSVP handlers, with `_shared/idempotency.ts`)

- [x] `_shared/connections.ts`:
      - `toConnection(row)` returns `{member, connectedAt}`, with the full `Member` from `_shared/people.ts`
      - `toConnectionState` returns `{type: "NOT_CONNECTED"}` or `{type: "CONNECTED", since}`
- [x] Add these routes to `me/index.ts`:
      - `GET /me/connections` (paged, newest first)
      - `GET /me/connections/{memberId}`: `NOT_FOUND` for an unknown member
      - `POST /me/connections` with `{qrPayload}`: `201`
      - `POST /me/connections/{memberId}`: `201`, and it replays through `Idempotency-Key`
      - `DELETE /me/connections/{memberId}`: `204`
      - `GET /me/network`
      - `GET /me/connection-code`
      - `POST /me/connection-code/reset`
- [x] Smoke checks:
      - as a guest: `GET /me/connections` gets 401
      - as a member: read the code, reset it, connect to a seed member by ID (the same key twice gives the same
        reply), check the state, read the network, remove the connection
- [x] README: add the eight rows to the function table.
- [x] Check: `supabase functions serve` and `scripts/smoke.sh` pass.
- [x] Commit: `✨ feat(backend): connections, network and connection code endpoints`

### Task 6: Talks: schema, seed and tests
**Serves:** R4, R5
**Files:** backend/supabase/migrations/20261221140000_talk_submissions.sql (new), backend/supabase/seed.sql (edit),
backend/supabase/tests/talks_test.sql (new), backend/README.md (edit)
**Pattern:** backend/supabase/migrations/20261122150000_events.sql

- [x] Create these tables:
      - `talk_submissions`:
        - `id text primary key`, issued by the app
        - `member_id references members on delete cascade`
        - the `TalkSubmission` fields
        - `status`, `last_saved_at`, `submitted_at`, `edited_at`
        - nullable `slot_session_id` referencing `sessions`
      - `talk_submission_topics`
      - `panel_invites(submission_id, member_id, role, status, sent_at, expires_at)`:
        - `member_id references members on delete cascade`
        - `expires_at` defaults to `sent_at + 7 days`
      - `call_for_speakers(closes_at)`: one row, `2027-02-10 23:59 Africa/Nairobi`
- [x] Add RLS:
      - a member reads their own submissions, and the submissions they're invited to
      - a member reads the invites on their own submissions, and their own invites
      - writes go only through functions
- [x] Add `security definer` functions:
      - `save_talk_submission(json)`:
        - creates or updates a draft, and never touches panelists
        - edits a `SUBMITTED` talk and sets `edited_at`, or returns `CONFLICT` after `closes_at`
        - `NOT_FOUND` for another member's ID
      - `submit_talk_submission(id)`: returns `VALIDATION_FAILED` with `field` set to the first missing field, in the
        order `title`, `abstract`, `outline`, `level`, `topicIds`, `panelists`
      - `invite_panelist(id, member_id, role)`
      - `leave_panel(id)`
      - `respond_to_panel_invite(id, accept)`: `CONFLICT` when the invite has expired or was already answered
- [x] The panel rule is one moderator (the submitter's `own_role`, or one `MODERATOR` invite) and 2 to 4 active
      panelists (`PENDING` or `ACCEPTED`). Enforce it in `submit_talk_submission` and `invite_panelist`.
- [x] Grants: `select` on the tables and `execute` on the functions to `authenticated` only.
- [x] Seed for the first seed member: one draft, one submitted panel with two invites, and one accepted talk with a
      slot on a seed session.
- [x] pgTAP `talks_test.sql`:
      - `PUT` creates, then updates, a draft
      - `PUT` leaves panelists unchanged
      - editing a submitted talk sets `edited_at`
      - after the close date (set `closes_at` in the past in the test), an edit is `CONFLICT`
      - each missing submit field is reported
      - the panel rule holds on submit and on invite
      - an expired invite can't be answered
      - another member can't read a submission
      - deleting a member removes their talks and invites
      - the grants are as stated
- [x] README: add the tables under **Data**, and the SQL organisers run to accept a talk (with a slot) or decline it.
- [x] Check: `supabase db reset && supabase test db` passes.
- [x] Commit: `✨ feat(backend): talk submissions and panel invites tables`

### Task 7: Talks: endpoints
**Serves:** R4, R5
**Files:** backend/supabase/functions/_shared/talks.ts (new), backend/supabase/functions/me/index.ts (edit),
backend/scripts/smoke.sh (edit), backend/README.md (edit)
**Pattern:** backend/supabase/functions/events/index.ts

- [x] `_shared/talks.ts`:
      - `toTalkSubmission(row)` returns the contract's `TalkSubmission`. Its `status` is one of the four cases. `slot`
        is `{eventId, sessionId, eventTitle, startsAt, venueName}` or `null`. `panelists` nests the full `Member`.
      - `toPanelInvitation(row)` returns the contract's `PanelInvitation`. The submitter is listed first in
        `speakers`, as `ACCEPTED`.
- [x] Add these routes to `me/index.ts`:
      - `GET /me/talk-submissions` (paged, most recently changed first)
      - `GET /me/talk-submissions/{id}`
      - `PUT /me/talk-submissions/{id}`
      - `POST /me/talk-submissions/{id}/submit`
      - `POST /me/talk-submissions/{id}/panelists`: `201`
      - `DELETE /me/talk-submissions/{id}/panelists/me`: `204`
      - `GET /me/panel-invites/{submissionId}`
      - `POST /me/panel-invites/{submissionId}/response`
- [x] Smoke checks:
      - as a guest: the list gets 401
      - as a member: `PUT` a new draft with a fresh ID, `GET` it, submit it with a missing field and expect 422 with
        that `field`, fill it in and submit, then list it
- [x] README: add the eight rows to the function table.
- [x] Check: `supabase functions serve` and `scripts/smoke.sh` pass.
- [x] Commit: `✨ feat(backend): talk submissions and panel invites endpoints`

### Task 8: App: bind the real repositories and turn on background work
**Serves:** R6, R7
**Files:** shared/src/commonMain/kotlin/di/RepositoryModule.kt (edit),
shared/src/commonTest/kotlin/di/RepositoryModuleTest.kt (edit), shared/src/commonMain/kotlin/di/BackendConfig.kt (edit),
shared/src/androidHostTest/kotlin/work/BackgroundSchedulingTest.kt (edit)
**Pattern:** the `MemberRepository` binding in shared/src/commonMain/kotlin/di/RepositoryModule.kt

- [x] Bind `JobRepository`, `ConnectionRepository` and `TalkSubmissionRepository` the same way as `MemberRepository`:
      the fake when `DemoModeSwitch` is on, otherwise `get<OfflineFirst…Repository>()`. This drops the
      empty-list fake for talks.
- [x] Update the comment block at the top of `repositoryModule` so it lists the real repositories correctly. This
      edits an existing comment and adds none.
- [x] `RepositoryModuleTest`: for each of the three, assert that demo mode resolves the fake and that non-demo mode
      resolves the `OfflineFirst…` class. Follow the test's existing cases for `MemberRepository`.
- [x] `BackendConfig.BACKGROUND_WORK_ENABLED = true`. Update its KDoc so it stays true, and change
      `BackgroundSchedulingTest`'s assertion to `true`.
- [x] Check: `./gradlew :shared:testAndroidHostTest`, then `scripts/lint.sh`. Send the output to a scratchpad log and
      grep it for failures.
- [x] Manual (ask before running on a device): a staging debug build with demo mode off shows the seed jobs, saves a
      job, connects to a member, and saves and submits a talk. This works once tasks 2–7 are on staging.
      Connect deferred to the Quick connect PR (see Deviations).
- [x] Commit: `✨ feat(community): jobs, connections and talks on the real API`
