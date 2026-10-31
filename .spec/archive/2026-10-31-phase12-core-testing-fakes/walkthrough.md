# Phase 12: Walkthrough

## Current state

- Shipped: the `core/testing` module with `FakeSession`, the fixtures (`Fixtures` facade over People/Event/Community objects) and in-memory fakes for all 11 repositories, each tested. `shared`'s `repositoryModule` binds the fakes by default, one line per repository. Docs are updated.
- Rulings: the interface KDoc is the contract for the fakes. Ifs always get braces. Lint failures are fixed in the code, never suppressed (`Fixtures` was split to pass `LargeClass`).
- Kept by decision: `checkIn` returns `Validation` for a lowercase or malformed code (KDoc). `setMyTopics` returns `Validation` for an unknown topic.
- Deferred: iOS builds and tests (Xcode uninstalled). Run `-p ios` before release.
- Open: `FakeChapterRepository.followedIds` is never read. The fakes have no latency, failure injection or multi-page loading; those come with the Phase 2 data-layer work.
- Carried over: none.

## How to verify

- `./kotlin test -m testing -p android`: fixtures and all 11 fakes, including the guest paths.
- `./kotlin test -m shared -p android`: `RepositoryModuleTest` resolves all 11 repositories from `appModule` as fakes.
- `./kotlin build -m androidApp -p android` and `scripts/lint.sh` pass.
- `core/testing/module.yaml` has no Koin, Compose or test library in `dependencies:`.
- Read `docs/architecture.md` → Dependency injection and Key patterns → Testing, and `core/testing/README.md`.

## Changes by task

### Task 1: core/testing module, FakeSession and people fixtures
- Added `core/testing/module.yaml`, `README.md`, `src/session/FakeSession.kt`, `src/fixtures/Fixtures.kt`, and tests `test/session/FakeSessionTest.kt` and `test/fixtures/PeopleFixturesTest.kt`. Added `androidx-paging-testing` to `libs.versions.toml` and `core/testing` to `project.yaml`.
- Fixtures: 4 chapters (nairobi, mombasa, kisumu, online), 8 topics, Nairobi trending topics, and 5 members with `me` first. Named vals are public (for example `Fixtures.mombasa`).
- Every member's `avatarUrl` is null, so no fixture points at a real GitHub account. Names and handles are fictional.
- The README already has the "Switching to real" section that Task 11 plans to add (reviewer note).
- Tokens: implementer 86,660 · reviewer 23,023.

### Task 2: Event fixtures
- Event data added to `Fixtures.kt` (one object, no separate file), with `test/fixtures/EventFixturesTest.kt` and README lines.
- Venues `techHub` (with WifiInfo), `mombasaHall` and `lakesideRoom`. Speakers `amina`, `faithSpeaker` (linked to member faith) and `joseph`. Sponsors `savannaCloud` (Host) and `pwaniLabs` (Support). Six events, 4 `meetupSessions` (Talk, Break, Panel, Talk), `meTicket` (`M4XK7Q`) and `brianTicket` (`B7R2KD`).
- `meetup` has 90 of 100 seats taken, so `seatStatus` is `FewLeft(10)`.
- Reviewer note: in `EventFixturesTest.kt` the `kotlin.time.Instant` import comes before `kotlin.test.*`. That only matters if lint enforces import order (Task 11 runs lint).
- Tokens: implementer 86,341 · reviewer 22,385.

### Task 3: Community, talk and notification fixtures
- Added to `Fixtures.kt`, with `test/fixtures/CommunityFixturesTest.kt` and README lines.
- Jobs: `savannaJob` and `pwaniJob` (featured), `kilimaniJob`, `dhowJob` and `mwanzoJob` (standard), and `closedJob`. Connections: me with brian and faith. `meCode`, and `memberCodes` with a code for every member. Talks: `draftTalk`, `submittedPanel` and `acceptedTalk`. 4 notifications, newest first, 2 of them unread.
- Task text vs. domain: `TalkSubmission` has no author field, so "draftTalk by me" lives only in the KDoc. The reviewer confirmed this doesn't block Task 9 (see Current state). Panelists are invitees, not authors.
- Lint wasn't run. The implementer fixed two lines over 120 characters by hand.
- Tokens: implementer 98,711 · reviewer 19,273.

### Task 4: FakeAuthRepository and FakeMemberRepository
- Added `src/fakes/FakeAuthRepository.kt`, `src/fakes/FakeMemberRepository.kt`, their tests under `test/fakes/`, and README lines in the `fakes` section.
- `searchMembers` matches `displayName` or `githubHandle` ignoring case, following the KDoc's "name or GitHub handle" (the task text says name only). Results are sorted A to Z by `displayName`. A guest's first load gives `LoadState.Error` with `Unauthorized`.
- The KDoc's "too short query fails with Validation" isn't implemented, because the domain sets no minimum length. The reviewer accepted this.
- Reviewer note: no tests yet for the guest paths of `updateProfile`, `refresh` or the `searchMembers` load error. R3 is still met through `observeMe`.
- Tokens: implementer 85,295 · reviewer 20,079.

### Task 5: FakeChapterRepository and FakeTopicRepository
- Added `src/fakes/FakeChapterRepository.kt`, `src/fakes/FakeTopicRepository.kt`, their tests under `test/fakes/`, and README lines.
- `TrendingTopic` has no chapter field, so `FakeTopicRepository` takes an extra `trendingChapterId` (default Nairobi). Other chapters emit an empty list.
- `homeChapterId` is nullable (null gives `NotFound` from `observeHomeChapter`, as the KDoc says). Guest checks run before unknown-ID checks.
- Task text vs. KDoc: the task and R4 said `NotFound` for an unknown topic in `setMyTopics`, but the KDoc says `Validation(field = "topicIds")`. A follow-up fix (after the maintainer's ruling) changed the fake, its test and the README to `Validation`. Tokens for that fix: implementer 51,838 · reviewer 12,895. Reviewer note: the test also pins the reason string, which is stricter than the KDoc.
- Reviewer note: follow and unfollow update a private `followedIds` set that nothing reads. `ChapterRepository` has no followed-chapters flow (that state surfaces through `observeMe()`), so R4 isn't broken. Remove the set, or link it to the member fake later.
- Tokens: implementer 84,805 · reviewer 23,452.

### Task 6: FakeEventRepository and FakeRsvpRepository
- Added `src/fakes/FakeEventRepository.kt`, `src/fakes/FakeRsvpRepository.kt`, their tests under `test/fakes/`, and README lines.
- KDoc behaviour beyond the task text, added in a fix round after the first review: `FakeEventRepository` takes `chapters = Fixtures.chapters`, and `refresh` returns `NotFound` for an unknown chapter. `rsvp` checks in the order Unauthorized, NotFound, Validation (cancelled event), Conflict (already Going or Waitlisted). A going RSVP to an in-person event issues a ticket (`ticket-<member>-<event>`, a deterministic 6-character short code); seeded tickets are kept.
- A guest's `observeTicket` gives `Unauthorized` and a guest's `observeRsvp` emits NotResponded, both per the KDoc. RSVP changes use a fixed `CHANGED_AT` (2027-01-01T00:00:00Z).
- Reviewer notes: `rsvp` never produces Waitlisted (the model has no capacity to drive it). There's no Conflict test for a Waitlisted viewer. Cached-then-fresh emissions and Network failures aren't modelled.
- Tokens: implementer 85,074 · reviewer 21,651 · fix round 85,104 · re-review 16,261.

### Task 7: FakeCheckInRepository
- Added `src/fakes/FakeCheckInRepository.kt`, `test/fakes/FakeCheckInRepositoryTest.kt`, and four README lines in the `fakes` section.
- KDoc behaviour beyond the task text: a malformed scan (blank, or neither a six-character `[A-Z0-9]` code nor a `kke254:ticket:` QR payload) gives `Validation(field = "qrPayloadOrCode")`. Lowercase codes are therefore `Validation`, not `NotOnList`. `"ZZZZZZ"` is well formed, so it still gives `NotOnList`. Worth a maintainer check.
- `checkIn` checks in the order Unauthorized, Forbidden, NotFound, Conflict (online event), Validation, then the ticket match. Check-ins are stamped with a fixed instant (2027-01-23T06:15Z). `observeRecentCheckIns` lists newest first.
- `CheckInSummary.capacity` is `event.capacity ?: 0`, because the summary's field isn't nullable.
- Tests beyond the task: QR-payload check-in, malformed code, guest Unauthorized, non-organiser summary Forbidden, and newest-first recent check-ins.
- Reviewer notes: Conflict for an online event comes before the format check, which the KDoc allows. No tests for an unknown event giving NotFound, or for a guest on the summary and recent-check-ins flows.
- Tokens: implementer 88,529 · reviewer 21,352.

### Task 8: FakeJobRepository and FakeConnectionRepository
- Added `src/fakes/FakeJobRepository.kt`, `src/fakes/FakeConnectionRepository.kt`, their tests under `test/fakes/`, and README lines.
- Jobs: featured first, then newest `postedAt`, per the KDoc. `setSaved` checks Unauthorized, then NotFound. A guest gets an empty saved list.
- Connections, where the KDoc is silent: a payload that isn't `kke254:member:<handle>` gives `Validation(qrPayload)`, and a well-formed unknown code gives NotFound. `connectByCode` checks in the order Unauthorized, Validation (malformed or own code), NotFound, Conflict (already connected). `resetMyCode` returns `kke254:member:<handle>-<n>`, so the old code stops matching. Connections are newest `connectedAt` first.
- Tests beyond the task: guest `connectByCode`, and an empty `observeSavedJobIds` for a guest.
- Implementer note: `FakeCheckInRepository.kt:120` (Task 7) still warns that `flatMapLatest` needs an opt-in. Left alone.
- Reviewer notes: handles must match `[A-Za-z0-9-]+`, so a fixture handle with `_` or `.` would make its own code malformed. `observeConnectionState` for the viewer's own ID gives NotConnected, which the KDoc doesn't cover.
- Tokens: implementer 104,012 · reviewer 22,307.

### Task 9: FakeTalkSubmissionRepository and FakeNotificationRepository
- Added `src/fakes/FakeTalkSubmissionRepository.kt`, `src/fakes/FakeNotificationRepository.kt`, their tests under `test/fakes/`, and README lines.
- Task text vs. domain: the KDoc orders `observeMySubmissions` "most recently changed first", but `TalkSubmission` has no author or change time, so the fake emits every seeded submission in fixture order. A guest's first load fails with Unauthorized.
- `saveDraft` gives an unknown ID a new `talk-draft-<n>` ID and returns Conflict for a submitted talk, per the KDoc. `submit` returns `Validation` with `field` set to the first missing `TalkField`, lower-cased (for example `"title"`). Inviting a panelist to a non-panel talk gives `Validation` with a null field. `invitePanelist` returns Conflict for a member already on the panel or invited.
- Notifications are newest first. A guest's unread count is 0, and a guest's writes and `refresh` return Unauthorized.
- The implementer ran `scripts/lint.sh --format`, which reformatted 23 files from Tasks 1–8. Those were reverted with the maintainer's approval before review, so this commit holds only Task 9's files.
- Reviewer notes: no tests for `observeMySubmissions`, `observeNotifications`, `invitePanelist` or `leavePanel` (not in the task's list). A second pass confirmed the tests cover every case the task lists.
- Tokens: implementer 107,165 · reviewer 23,697 (including the test-file pass).

### Task 10: repositoryModule in shared
- Added `shared/src/di/RepositoryModule.kt` and `shared/test/di/RepositoryModuleTest.kt`. Changed `shared/module.yaml` (`//core/testing` in main `dependencies:`) and `shared/src/di/AppModule.kt` (includes `repositoryModule` after `placeholderNavigationModule`).
- `FakeSession` is bound once. Each of the 11 repositories is bound on one line. `FakeEventRepository()` takes no session; the other 10 take `get()`.
- The test resolves all 11 interfaces with `assertIs` and checks that `observeMe().first()` is `Success(Fixtures.me)`. `shared` tests: 53 run, 0 failed.
- Tokens: implementer 68,723 · reviewer 15,862.

### Task 11: Docs and lint
- `docs/architecture.md`: added a `repositoryModule` bullet under Dependency injection and a bullet on fakes, `Fixtures` and `FakeSession` under Key patterns → Testing. `core/testing/README.md` already listed every public declaration and had "Switching to real", so it is unchanged.
- Lint: ran `--format` once (whitespace and wrapping across `core/testing/src`, its tests and `RepositoryModuleTest.kt`). Added braces to every if, per the maintainer's ruling. Added `@OptIn(ExperimentalCoroutinesApi::class)` to `FakeCheckInRepository.observeRecentCheckIns`. Moved repeated string literals into private constants.
- detekt `LargeClass` on `Fixtures` (659 lines of code, limit 600): the first run was blocked here. Per the maintainer's ruling, the data moved into internal `PeopleFixtures`, `EventFixtures` and `CommunityFixtures`, and `Fixtures` delegates to them. All 66 public names are unchanged. No suppressions were added and the lint config was not changed.
- Reviewer: no behaviour change. The fixture data matches HEAD. The test files were only re-indented.
- Tokens: implementer 98,945 (blocked run) + 99,564 (split) · reviewer 23,625.

### Follow-up: guest-path tests for FakeMemberRepository
- `core/testing/test/fakes/FakeMemberRepositoryTest.kt`: a guest's `updateProfile` and `refresh` return `Failure(Unauthorized)`. A guest's `searchMembers(...).asSnapshot()` throws a `DomainException` carrying `Unauthorized` on the first load. All three follow the KDoc, and the fake is unchanged.
- Tokens: implementer 64,311 · reviewer 14,951.

## Deviations from spec

- R4 / Task 5: `FakeTopicRepository.setMyTopics` returns `Failure(Validation(field = "topicIds"))` for an unknown topic ID, not `NotFound`, following the `TopicRepository` KDoc per the maintainer's ruling that the KDoc is the contract.
