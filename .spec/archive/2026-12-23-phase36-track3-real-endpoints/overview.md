# Phase 36: Track 3 on real endpoints

## Goal

Move Track 3 (Community) off fakes. Jobs, connections and talk submissions get real data from Supabase, so these
screens can ship at hardening instead of being hidden (#130). The app's Ktor APIs and offline-first repositories for
all three were already written against `docs/api/contract.md`. The Supabase backend in `backend/` serves none of them
yet, so most of this phase is backend work, written to the contract. It also settles the contract questions in #108,
#115, #120 and #171. Quick connect follows in phase 37, which is the last Track 3 phase.

## What This Phase Delivers

- The contract's open questions for jobs, connections and talks answered, and the endpoints this phase serves marked
  Live on staging.
- Supabase tables, RLS, grants and database functions for:
  - jobs and saved jobs
  - connections, member connection codes and the developer network
  - talk submissions and panel invites, with the close date and panel rules enforced
- Edge Functions that serve those endpoints: a new `jobs` function, and new `me` routes for saved jobs, connections,
  the connection code, talk submissions and panel invites.
- Sample jobs, connections and talks in `seed.sql` for the local stack and staging.
- pgTAP tests for each area, and smoke checks in `backend/scripts/smoke.sh` for each new endpoint.
- Outside demo mode, the app binds `OfflineFirstJobRepository`, `OfflineFirstConnectionRepository` and
  `OfflineFirstTalkSubmissionRepository`. Demo mode keeps the fakes.
- Background sync and resend turned on (`BackendConfig.BACKGROUND_WORK_ENABLED`), so queued talk writes are sent.

## Out of Scope

- **Quick connect screens** (scan, member found, connected, my code and reset, camera permission): phase 37 (#125,
  #126). The connection-code endpoints they call are built here.
- **Sponsor booth sharing** (#127). It's a Planned area with no domain model. Phase 37 decides whether it ships or
  waits until after the MVP.
- Notifications for talk decisions (`TALK_ACCEPTED`) and panel invites. Organisers accept or decline talks with SQL,
  as README documents.
- Sending the call-for-speakers close date to the app. The app keeps `CallForSpeakers.closesAt`.
- An admin UI for jobs. Organisers add jobs with a reviewed data migration or the SQL editor.
- Pushing to production. That happens after the PR merges, the staging deploy passes, and the team agrees
  (`CLAUDE.md` → Supabase).
- iOS builds and tests (deferred while Xcode is uninstalled).

## Success Criteria

- `supabase test db` and `backend/scripts/smoke.sh` pass on the local stack, including the new jobs, connections and
  talks tests.
- A debug build pointed at the local stack or staging, with demo mode off, shows real jobs, saves a job, connects to
  a member, and saves and submits a talk.
- `./gradlew :shared:testAndroidHostTest` and `scripts/lint.sh` pass.
- #108, #115, #120 and #171 can be closed by the phase PR.

## Related Docs

- `docs/api/contract.md`: Community (Jobs, Connections), Talks and notifications (Talk submissions, Open questions).
- `backend/README.md`: "The `/v1` API", "Making a change" (grants), and the account-deletion rule for new tables.
- `docs/requirements.md`: Data (`core/data`), Sync and background work, Call for Speakers, Jobs, People.
- `docs/roadmap.md`: Features → Track 3, and Hardening (#130).
