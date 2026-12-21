# Phase 36: Walkthrough

## Current state

- Tasks 1–3 done and committed. Next: Task 4 (connections schema).
- Environment: Docker Desktop and Supabase CLI 3.7.0 installed 2026-12-21. Task 3 renamed `[inbucket]` to
  `[local_smtp]` in `backend/supabase/config.toml`, so the local stack runs from `backend/` again.
- Open: task 6 must report the panel rule as `VALIDATION_FAILED` with `field` `panelists`, as the contract now says.
- Open: when tasks 2–5 land, flip the Home "Jobs shortcut meta" row and the connect and network rows to Live.

## How to verify

- Task 1: `grep -nE "Open|Pending" docs/api/contract.md` shows nothing in the Community or Talk submissions sections
  apart from sponsor booth sharing. Historical Changelog entries and the notifications **Open:** note still match;
  they are outside this phase.
- Task 2: from `backend/`, `supabase db reset && supabase test db` passes (10 files, 197 tests, `jobs_test.sql`
  included).
- Task 3: from `backend/`, `supabase functions serve` in one terminal and `scripts/smoke.sh` in another (115 passed,
  0 failed). `GET /jobs` returns FEATURED jobs first, then STANDARD, newest first within each.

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
- Beyond the task: `config.toml`'s `[inbucket]` is renamed `[local_smtp]` (settings kept), because Supabase CLI 3.7.0
  refuses to start with the old name.
- `GET /jobs` also rejects an unknown `topic` ID and a non-boolean `featuredOnly` as `VALIDATION_FAILED` with
  `field`. CLOSED jobs are listed. `toJob` leaves out `jobs.detail`, which the contract's `Job` doesn't have.
- `smoke.sh`: guest checks also run under `--public-only`; checks that need the seed run only locally. README gains
  the four function rows, `jobs` in the production deploy command, and `jobs.ts` in the shared-code list.
- Review round 1 found featured jobs sorted last (the placement sort ran descending) and a smoke check that expected
  the wrong order; both fixed in one round.
- NOTE: featured-first relies on "FEATURED" sorting before "STANDARD"; a third placement value would need a computed
  sort key.
- Escalated to Sonnet from the start (heavy task).

## Deviations from spec

- R1: the connect and network rows lose **Pending** but are not yet marked Live; that waits for tasks 4–5 on staging.
