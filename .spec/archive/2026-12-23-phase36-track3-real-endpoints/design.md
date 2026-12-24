# Phase 36: Design

### Two phases: real endpoints first, then Quick connect
**Decision:** This phase builds the jobs, connections and talks backend and switches the app over. Quick connect
screens are phase 37.
**Why:** The switch is what keeps Track 3 screens from being hidden at hardening (#130). Quick connect is the lowest
Track 3 priority (set 2026-12-14).
**Tradeoff:** The connection-code endpoints ship before any screen uses them. Their pgTAP and smoke tests cover them
until phase 37.

### Jobs come from SQL
**Decision:** Organisers add jobs with a reviewed data migration or the SQL editor, the way events and organisers are
added. `seed.sql` holds sample jobs for the local stack and staging.
**Why:** No admin UI is planned before the MVP, and the job board is small.
**Tradeoff:** Each new job needs someone with database access. README documents the insert.

### Saving a draft never changes panelists (#171)
**Decision:** `PUT /v1/me/talk-submissions/{id}` ignores `panelists`. Panelists change only through
`POST …/panelists` and `DELETE …/panelists/me`.
**Why:** The app can send a stale draft from the outbox after an invite went out. Replacing panelists from it would
silently cancel that invite.
**Tradeoff:** The app can't withdraw an invite by editing the draft. No screen does that today.

### The backend enforces the call-for-speakers rules
**Decision:** The close date (10 Feb 2027, 23:59 EAT) is kept in one place in the database. After it, editing a
`SUBMITTED` talk returns `CONFLICT`. A panel has one moderator and 2 to 4 panelists, checked on submit and on invite.
The server sets `expiresAt` to 7 days after an invite is sent. These are the contract's rules, unchanged.
**Why:** The app checks the same rules, but the backend is the source of truth.
**Tradeoff:** The close date exists twice, in the app's `CallForSpeakers.closesAt` and in the backend. Moving it means
changing both until the backend sends it.

### The app generates talk submission IDs
**Decision:** The backend stores the ID the app sends on the first `PUT`. It returns `NOT_FOUND` when the ID belongs
to another member.
**Why:** Drafts are created offline and queued, so the app needs the ID before the server sees the draft. This is the
contract's assumption.
**Tradeoff:** The ID column is free text, so IDs aren't guaranteed to look the same.

### Background work turns on in this phase
**Decision:** `BackendConfig.BACKGROUND_WORK_ENABLED` becomes `true`.
**Why:** Queued talk writes are sent only by `ResendWorker`. Its KDoc said to flip the switch when `EventRepository`
went real, which has already happened.
**Tradeoff:** Event sync starts running in the background for Track 2 too. Their screens already read the real
repository, so the only change is when the sync runs.
