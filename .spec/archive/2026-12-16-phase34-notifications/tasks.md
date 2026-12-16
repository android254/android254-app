# Phase 34: Tasks

Read `core/ui/README.md` and `core/platform/README.md` before UI work, and `backend/README.md` before `backend/`. Commit and push only with the maintainer's OK.

## PR 1: Inbox

### Task 1: Backend (#87)
**Serves:** R1, R2, NF1, NF2

- [x] The contract: `EVENT_CANCELLED`, which types are sent today, the endpoints marked Live, and a changelog entry.
- [x] A migration with the `notifications` table, its policies and explicit grants, the two triggers, `create_meetup_reminders` and its daily job.
- [x] The three routes in the `me` function.
- [x] Database tests: each sender's rules, no duplicates, a moved event, promotion through account deletion, a failing sender that doesn't block an RSVP, and another member's rows staying private.
- [x] Smoke checks on the local stack, and `backend/README.md`.

**Check:** `supabase test db`, `scripts/smoke.sh`

### Task 2: App data
**Serves:** R4, R5, R6, R8, R9

- [x] Unknown types and targets decode as general and none. `EventCancelled` in the domain, network and local layers.
- [x] Filtering in the DAO and the repository, and `DomainResult<Boolean>` results.
- [x] `shared` binds the real repository. The fakes and fixtures match.
- [x] Tests: an unknown type keeps the rest of the page, filters work from the cache, and signing out clears everything.

**Check:** `./kotlin test -m network`, `./kotlin test -m local`, `./kotlin test -m data`

### Task 3: Inbox screen (#88)
**Serves:** R3, R4, R5, R6, R8, NF3

- [x] `NotificationItem` in `core/ui`, with its README entry.
- [x] `feature/notifications`, with Route, Content and ViewModel, replacing the placeholder.
- [x] Opening an item, through the target mapping in `shared`.
- [x] Previews for every state, and ViewModel tests, including grouping around midnight in Nairobi.

**Check:** `./kotlin test -m notifications-impl`, `./kotlin test -m shared`

### Task 4: Unread dot, docs and device test
**Serves:** R7, and R1 to R9

- [x] The bell with its dot on Home, Events and Profile, refreshed when the app comes to the foreground.
- [x] A `notifications` Maestro flow: filter, open an item, go back, mark all read.
- [x] `docs/` updated. Lint, all Android tests, the Android build and the iOS compile of `shared`.
- [ ] After the merge, staging's deploy passes. With two test accounts, a waitlist move shows up in the inbox, and a reminder run by hand does too.
- [ ] Production, with the team's OK.

## PR 2: Push and settings

**Needs:** #5

### Task 5: Backend for devices, settings and sending
**Serves:** R11, R12, R13, NF1, NF2

- [ ] Payloads for devices and notification settings in the contract, moved out of Planned areas.
- [ ] A migration for devices, settings and each notification's push status, with the job that sends them.
- [ ] The endpoints and the sending function.
- [ ] Tests: settings are respected, a dead token is deleted, old pushes are skipped, and only the job can call the sender.
- [ ] A maintainer adds the Firebase credentials to staging's secrets.

**Check:** `supabase test db`, `scripts/smoke.sh`

### Task 6: Push in the app (#89)
**Serves:** R10, R11, R12

- [ ] The iPhone app builds with the Firebase SDK and receives a test push. Do this first.
- [ ] Device registration and removal, replacing the fake registrar.
- [ ] The permission request after the first RSVP, on Android 13 and later and on iPhone.
- [ ] Showing a push, and opening its target when tapped.

**Check:** `./kotlin test -m platform`, `./kotlin test -m shared`

### Task 7: Notification settings (#83)
**Serves:** R13, NF3
**Needs:** PNG exports of `192:17255` and `192:17374`

- [ ] The screen and its system-off state, and the row in Settings.
- [ ] Previews and ViewModel tests.

**Check:** `./kotlin test -m profile-impl`

### Task 8: Verify and roll out
**Serves:** R10 to R13

- [ ] Lint, all Android tests, the Android build and the iOS compile of `shared`.
- [ ] On a real Android phone and a real iPhone, a push from staging opens the right event. Record both for the PR.
- [ ] After signing out, the device gets no more pushes.
- [ ] Production, with the team's OK.
