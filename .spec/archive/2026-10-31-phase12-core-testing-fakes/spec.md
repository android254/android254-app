# Phase 12: Specification

## Requirements

### R1. `core/testing` module
- `core/testing` is a KMP library (android, iosArm64, iosSimulatorArm64) in package `ke.kotlinke.android254.core.testing`, listed in `project.yaml`.
- Its `dependencies:` are only `//core/domain`, kotlinx-coroutines-core, kotlinx-datetime and androidx paging-common, so tests, previews and app code can all use it. It has no Koin, Compose or test library outside `test-dependencies:`.
- Every public type has KDoc. `core/testing/README.md` lists every public declaration, one line each, grouped by package (`fixtures`, `fakes`), and explains how to seed a fake and how to switch a repository to real.
- **Check:** `cat core/testing/module.yaml`; `./kotlin build -m testing -p android`; the README lists every public declaration.

### R2. Fixtures
- `Fixtures` (package `...core.testing.fixtures`) exposes valid domain models built from hand-written content in the README's voice. Every instant is fixed; none comes from the system clock.
- **People:** at least 4 chapters (Nairobi, Mombasa, Kisumu, and one online chapter with no city), at least 8 topics, at least 5 members, with `Fixtures.me` as the default signed-in member (home chapter Nairobi, some followed chapters and topics), and trending topics for Nairobi.
- **Events:** venues (one with Wi-Fi info), speakers, sponsors (Host and Support), and events covering: the 23 Jan 2027 Nairobi meetup in person with few seats left (`seatStatus` is `FewLeft`), a full event, an event with no capacity limit, an online event, a past event and a cancelled event. The meetup has sessions of at least three kinds (Talk, Panel, Break), and `Fixtures.me` has a ticket for it.
- **Community and more:** jobs covering Standard, two Featured with salary ranges, and one closed; connections for `Fixtures.me`; talk submissions covering a Draft with missing fields, a Submitted Panel with a panelist, and an Accepted talk; and notifications with both read and unread, at least one targeting an event and one targeting a talk submission.
- IDs are unique within each kind, and every ID a fixture refers to points to another fixture.
- **Check:** `./kotlin test -m testing -p android`. `FixturesTest` asserts the states above using domain rules (e.g. `seatStatus(meetup) == FewLeft`) and asserts that IDs are unique and references resolve.

### R3. Viewer session
- `FakeSession(initial: AuthState = AuthState.SignedIn(Fixtures.me.id))` exposes `state: StateFlow<AuthState>` and `set(state)`.
- Every fake with guest rules reads it. While the state is `Guest` or `SignedOut`, writes and "my" reads fail with `Unauthorized`, and flows that can't carry an error emit an empty list, 0 or `NotResponded`, as each function's KDoc says. Public reads work for everyone.
- **Check:** each fake's tests include a guest case asserting `Failure(Unauthorized)` or the empty value.

### R4. People fakes
- `FakeAuthRepository`, `FakeMemberRepository`, `FakeChapterRepository` and `FakeTopicRepository` implement their interfaces in memory.
- Auth: `authState` mirrors `FakeSession`. `completeGitHubSignIn(code)` signs in as `Fixtures.me` for any non-blank code and fails with `Validation` for a blank one. `continueAsGuest()` and `signOut()` set `Guest` and `SignedOut`.
- Member: `observeMe` follows the session, `observeMember` emits `NotFound` for an unknown ID, `searchMembers` matches names case-insensitively, and `updateProfile` changes what `observeMe` emits next.
- Chapter and topic: setting the home chapter, following or unfollowing a chapter, and `setMyTopics` change what the matching observe flows emit next. Unknown IDs fail with `NotFound`.
- `refresh()` returns `Success(Unit)` (or `Unauthorized` where the KDoc requires a signed-in viewer).
- **Check:** `./kotlin test -m testing -p android`, with one test class per fake asserting emitted values and returned results.

### R5. Events and attendance fakes
- `FakeEventRepository`, `FakeRsvpRepository` and `FakeCheckInRepository` implement their interfaces in memory.
- Events: `observeEvents(chapterId)` emits that chapter's events in the order the KDoc states. `observeEvent` and `observeSession` emit `NotFound` for unknown IDs. `observeSessions` returns the event's sessions in order.
- RSVP: `rsvp` moves the viewer to `Going` and `cancelRsvp` to `Cancelled`, and `observeRsvp` emits the change. `observeTicket` emits the ticket for an in-person event the viewer is going to, and `NotFound` for an online event.
- Check-in: `checkIn` with a known ticket code returns `CheckedIn`, with the same code again `AlreadyCheckedIn`, and with an unknown code `NotOnList`. `undoLastCheckIn` returns the last one or `Conflict` when there's nothing to undo. An online event fails with `Conflict`, and a viewer outside `organiserIds` fails with `Forbidden`. `observeSummary` and `observeRecentCheckIns` reflect each check-in.
- **Check:** `./kotlin test -m testing -p android`, with one test class per fake.

### R6. Community, talks and notification fakes
- `FakeJobRepository`, `FakeConnectionRepository`, `FakeTalkSubmissionRepository` and `FakeNotificationRepository` implement their interfaces in memory.
- Jobs: `observeJobs(query, filters)` filters by text, work mode, topic and featured, in the KDoc's order. `setSaved` changes `observeSavedJobIds`.
- Connections: `connectByCode` with a known member's code adds a connection, with an unknown code fails with `NotFound`. `removeConnection` removes it. `resetMyCode` returns a new code that `observeMyCode` then emits.
- Talks: `saveDraft` stores a draft (assigning an ID when new), and `submit` fails with `Validation` while `missingFields()` isn't empty and moves the talk to `Submitted` once it is. `invitePanelist` and `leavePanel` change the talk's panelists.
- Notifications: `markRead` and `markAllRead` change the items and lower `observeUnreadCount`.
- **Check:** `./kotlin test -m testing -p android`, with one test class per fake.

### R7. Fake/real switch in `shared`
- `shared/src/di/RepositoryModule.kt` declares `repositoryModule` with one `single { FakeSession() }` and one binding per repository interface, each to its fake. `appModule` includes it. Each binding is a single line, so switching one repository to real is a one-line change.
- The app starts on fakes with no other configuration.
- **Check:** `./kotlin test -m shared -p android`. `RepositoryModuleTest` starts Koin with `appModule`, resolves all 11 interfaces, and asserts each one is its `Fake…` type. `./kotlin build -m androidApp -p android` passes.

### R8. Docs
- `docs/architecture.md` → Dependency injection describes `repositoryModule` and how to switch a repository. Key patterns → Testing names `FakeSession` and the fixtures. `core/testing/README.md` is complete (R1).
- **Check:** read both sections.

## Non-Functional Requirements

- **NF1. Results, not interactions:** fake tests assert emitted values and returned results only (`docs/preferences.md` → Testing). They use `kotlin.test` and `kotlinx-coroutines-test`, with no mocking library. Check: grep the tests for `verify(` and `mock`.
- **NF2. Lint:** `scripts/lint.sh` passes with no new suppressions.
- **NF3. iOS deferred:** iOS builds and tests are skipped (Xcode uninstalled) and logged as deferred in the walkthrough.
