# Phase 36: Specification

## Requirements

### R1. Contract settled for Track 3
- The open questions in Community (Jobs, Connections) and in Talks (#108, #115, #120, #171, and "Open questions (Call
  for Speakers)") are answered with the decisions in `design.md`.
- Each endpoint this phase serves is marked Live on staging instead of Pending or Open. This includes
  `POST /v1/me/connections/{memberId}` and `GET /v1/me/network`.
- The connection code format is written down. It's the `qrPayload` that `GET /v1/me/connection-code` returns.
- A changelog entry records the changes.
- **Check:** read the Changelog, Community and Talks sections of `docs/api/contract.md`. No "Open" or "Pending" is left
  on a jobs, connections or talk endpoint, apart from sponsor booth sharing.

### R2. Jobs are served
- `GET /v1/jobs` is Public. It supports `q`, a repeated `workMode`, `employmentType` and `topic`, `featuredOnly`,
  `cursor` and `limit`. It returns `totalCount`, featured jobs first, then the newest `postedAt` first.
- `GET /v1/jobs/{id}` is Public and returns `NOT_FOUND` for an unknown ID.
- `GET`, `PUT` and `DELETE /v1/me/saved-jobs[/{id}]` need a GitHub member's token. A member reads and changes only
  their own saved jobs.
- A featured job always has a salary range and a sponsor. The database rejects one without them.
- Every `Job` has the contract's fields, including `employmentType`, `seniority`, `responsibilities` and
  `companyAbout`.
- **Check:** `supabase test db` (`jobs_test.sql`) and `scripts/smoke.sh` pass.

### R3. Connections and member codes are served
- These need a member's token: `GET /v1/me/connections` (newest first, paged) and `GET /v1/me/connections/{memberId}`
  (`ConnectionState`), plus:
  - `POST /v1/me/connections` (by code) and `POST /v1/me/connections/{memberId}` (honours `Idempotency-Key`)
  - `DELETE /v1/me/connections/{memberId}`
  - `GET /v1/me/network`
  - `GET /v1/me/connection-code` and `POST /v1/me/connection-code/reset`
- A connection is mutual: both members see it, and either one can remove it.
- Connecting returns `VALIDATION_FAILED` for a malformed code or your own code, and `NOT_FOUND` for an unknown code or
  member. It returns `CONFLICT` when the two are already connected.
- After a reset, the old code returns `NOT_FOUND`.
- **Check:** `supabase test db` (`connections_test.sql`) and `scripts/smoke.sh` pass.

### R4. Talk submissions and panel invites are served
- All eight Talk submissions endpoints in the contract are served, with the contract's shapes and errors.
- `PUT` creates a draft under the ID the app sends, updates a draft, or edits a `SUBMITTED` talk while the call is
  open. It sets `editedAt` when a submitted talk is edited. It never changes panelists.
- After the close date, editing a `SUBMITTED` talk returns `CONFLICT`.
- `submit` checks the submit fields and the panel rule. It returns `VALIDATION_FAILED` with the first missing field.
- An invite expires 7 days after it is sent. Answering an expired or already-answered invite returns `CONFLICT`.
- A member reads only their own submissions and the panels they're invited to.
- Organisers set `ACCEPTED` (with a slot) or `DECLINED` with SQL that README documents, and the talk's `GET` shows
  the new status.
- **Check:** `supabase test db` (`talks_test.sql`) and `scripts/smoke.sh` pass.

### R5. New member data follows the backend rules
- Every new table has RLS policies and explicit grants for `anon` and `authenticated`.
- Each table that holds member data references `members` with `on delete cascade`, so `delete_my_account` removes it.
- Every new Edge Function is listed in `config.toml` with `verify_jwt = false`.
- `backend/README.md` lists each new endpoint and table.
- **Check:** each new pgTAP test asserts the grants and that a deleted member's rows are gone. The README function
  table has a row for each new endpoint.

### R6. The app reads Track 3 from the real API
- Outside demo mode, `JobRepository`, `ConnectionRepository` and `TalkSubmissionRepository` resolve to their
  `OfflineFirst…` classes. Demo mode keeps the fakes.
- **Check:** `RepositoryModuleTest` asserts both modes for all three, and `./gradlew :shared:testAndroidHostTest`
  passes.

### R7. Background sync and resend run
- `BackendConfig.BACKGROUND_WORK_ENABLED` is `true`, so `ResendWorker` sends queued talk writes and `SyncWorker` runs.
- **Check:** `BackgroundSchedulingTest` asserts `true`, and `./gradlew :shared:testAndroidHostTest` passes.

## Non-Functional Requirements

- **NF1. Local first:** every backend change is a migration, tested with `supabase db reset`, `supabase test db` and
  `scripts/smoke.sh` on the local stack. Nothing is applied to staging or production by hand.
- **NF2. Grants match production:** no endpoint depends on the local stack's automatic grants. The staging deploy after
  merge is the check.
