# Phase 12: Tasks

Shared rules for every task:
- Module `core/testing`, package `ke.kotlinke.android254.core.testing`, with source in `core/testing/src/` and tests in `core/testing/test/`.
- Each fake follows its interface's KDoc in `core/domain/src/repository/`. Read the KDoc for the functions you implement and nothing else in `core/domain`.
- Tests use `kotlin.test` + `kotlinx.coroutines.test.runTest`. Assert emitted values and returned results; don't use mocks or `verify`. Read flows with `first()`, and paged flows with `asSnapshot()` from `androidx.paging.testing`.
- Each fake takes its initial data as constructor parameters, defaulting to `Fixtures`, so tests and previews can seed it.
- Add each new public declaration to `core/testing/README.md`, one line each, in the same commit.
- iOS is deferred: run `-p android` only.
- Quiet builds: send `./kotlin` and `scripts/lint.sh` output to a scratchpad log and grep it for `e:`, `error:` and `FAILED`.

```
1. Module, session, people fixtures
   ├─> 2. Event fixtures
   │     └─> 3. Community, talk, notification fixtures
   │           ├─> 4. Auth + Member fakes
   │           ├─> 5. Chapter + Topic fakes
   │           ├─> 6. Event + RSVP fakes
   │           ├─> 7. Check-in fake
   │           ├─> 8. Job + Connection fakes
   │           └─> 9. Talk submission + Notification fakes
   │                 └─> 10. repositoryModule in shared (needs 4–9)
   │                       └─> 11. Docs
```

---

### Task 1: core/testing module, FakeSession and people fixtures
**Serves:** R1, R2, R3
**Files:** `core/testing/module.yaml`, `project.yaml`, `libs.versions.toml`, `core/testing/src/`, `core/testing/test/`, `core/testing/README.md`

- [x] Create `core/testing/module.yaml`: `kmp/lib` on `[ android, iosArm64, iosSimulatorArm64 ]`. `dependencies:` are `//core/domain`, `$libs.kotlinx.coroutines.core`, `$libs.kotlinx.datetime` and `$libs.androidx.paging.common`. `test-dependencies:` are `$libs.kotlinx.coroutines.test` and a new `$libs.androidx.paging.testing`. Use `core/domain/module.yaml` as the model.
- [x] In `libs.versions.toml`, add `androidx-paging-testing = { module = "androidx.paging:paging-testing", version.ref = "androidx-paging" }`. Add `core/testing` to `project.yaml` → `modules`, in alphabetical order.
- [x] Add `src/session/FakeSession.kt`: `class FakeSession(initial: AuthState = AuthState.SignedIn(Fixtures.me.id))` with `val state: StateFlow<AuthState>`, `fun set(state: AuthState)` and `val signedInMemberId: MemberId?` (null unless `SignedIn`).
- [x] Add `src/fixtures/Fixtures.kt` with `object Fixtures` and people data. Chapters: Nairobi, Mombasa, Kisumu and one online chapter with no city. At least 8 topics (e.g. Compose, KMP, Kotlin, Testing, Architecture, Android TV, Gradle, AI on device). At least 5 members, including `val me: Member` (home chapter Nairobi, follows 2 chapters, 3 topics, one link, `openToWork = false`). Trending topics for Nairobi. Expose lists `chapters`, `topics`, `members` and `trendingTopics`. Instants come from fixed `Instant.parse(...)` strings. Content follows the README's voice.
- [x] Add `test/fixtures/PeopleFixturesTest.kt`. Assert chapter, topic and member IDs are unique; that the online chapter has no city; that `me.homeChapter` is Nairobi; and that every topic or chapter a member refers to is in `Fixtures.topics` or `Fixtures.chapters`. Add `test/session/FakeSessionTest.kt` asserting that `set(Guest)` makes `state.value == Guest` and `signedInMemberId == null`.
- [x] Create `core/testing/README.md` with a one-paragraph purpose, the dependency rule ("tests and previews; `shared` binds the fakes at runtime"), and sections `fixtures`, `session` and `fakes` (empty for now), listing every public declaration.
- [x] Check: `./kotlin test -m testing -p android` passes.
- [x] Commit: `feat(core/testing): add the module, FakeSession and people fixtures`

### Task 2: Event fixtures
**Serves:** R2
**Files:** `core/testing/src/fixtures/Fixtures.kt` (or `EventFixtures.kt` in the same package, exposed through `Fixtures`), `core/testing/test/fixtures/`

- [x] Add venues (one with `WifiInfo`, e.g. a Nairobi tech hub), at least 3 speakers (at least one linked to a fixture member through `memberId`), and sponsors with Host and Support roles.
- [x] Add events, each a named `val` and all in `Fixtures.events`: `meetup` (Nairobi, in person, starting `2027-01-23T06:00:00Z`, with capacity and going count set so `seatStatus(meetup) == SeatStatus.FewLeft`), `fullEvent` (`Full`), `openEvent` (no capacity, `Unlimited`), `onlineEvent` (`EventLocation.Online`), `pastEvent` (ended before 2027-01-01) and `cancelledEvent` (status Cancelled).
- [x] Add `meetupSessions`: at least 4 sessions for `meetup` in start order, including Talk, Panel and Break. Add `meTicket: Ticket` for `meetup` with a valid 6-character `shortCode`, and `tickets` with at least one other member's ticket for the meetup.
- [x] Add `test/fixtures/EventFixturesTest.kt`. Assert each event's `seatStatus` as above, that `onlineEvent.location` is `Online`, that `eventPhase(cancelledEvent, any) == Cancelled`, that `eventPhase(pastEvent, Instant.parse("2027-01-01T00:00:00Z")) == Ended`, that session and event IDs are unique, that every session's `eventId` is `meetup.id`, and that every event's `chapterId` is in `Fixtures.chapters`.
- [x] Check: `./kotlin test -m testing -p android` passes.
- [x] Commit: `feat(core/testing): add event, session, venue and ticket fixtures`

### Task 3: Community, talk and notification fixtures
**Serves:** R2
**Files:** `core/testing/src/fixtures/`, `core/testing/test/fixtures/`

- [x] Add jobs in `Fixtures.jobs`: at least 2 Standard, exactly 2 Featured (each with a `Sponsor` from the fixtures and a `SalaryRange`), and one `closedJob` whose `closesAt` is before `2027-01-01`. Use a mix of work modes and topics.
- [x] Add `connections` for `me` (at least 2, each nesting another fixture member), and `memberCodes: Map<MemberId, String>` giving each member a QR payload, with `meCode`.
- [x] Add talk submissions in `Fixtures.talkSubmissions`: `draftTalk` by `me` with `level = null` (so `missingFields()` isn't empty), `submittedPanel` (Panel with one panelist) and `acceptedTalk`.
- [x] Add `notifications`: at least 4 items, at least 2 unread, with one targeting `meetup` (`NotificationTarget.Event`) and one targeting a talk submission. Order them newest first.
- [x] Add `test/fixtures/CommunityFixturesTest.kt`. Assert `jobStatus(closedJob, Instant.parse("2027-01-01T00:00:00Z")) == Closed`, that `jobs.count { it is featured } == 2`, that `draftTalk.missingFields()` isn't empty, that `submittedPanel.missingFields()` is empty, that every notification target ID refers to a fixture, and that the job, talk and notification IDs are unique.
- [x] Check: `./kotlin test -m testing -p android` passes.
- [x] Commit: `feat(core/testing): add job, connection, talk and notification fixtures`

### Task 4: FakeAuthRepository and FakeMemberRepository
**Serves:** R3, R4
**Files:** `core/testing/src/fakes/`, `core/testing/test/fakes/`

- [x] Add `FakeAuthRepository(session: FakeSession)`. `authState` is `session.state`, and `gitHubSignInUrl()` returns a fixed `https://` URL. `completeGitHubSignIn(code)` sets `SignedIn(Fixtures.me.id)` and returns `Success(Unit)` for a non-blank code, and returns `Failure(Validation)` for a blank one. `continueAsGuest()` sets `Guest` and `signOut()` sets `SignedOut`, both returning `Success(Unit)`.
- [x] Add `FakeMemberRepository(session, members = Fixtures.members)`. Hold members in a `MutableStateFlow<List<Member>>`. `observeMe()` emits the signed-in member, or `Failure(Unauthorized)` for a guest or signed-out viewer. `observeMember(id)` emits `Failure(NotFound)` for an unknown ID. `searchMembers(query)` emits members whose name contains `query` ignoring case (all members for a blank query), as `PagingData`. `updateProfile(update)` applies the `ProfileUpdate` to the signed-in member and returns it. `refresh()` returns `Success(Unit)`. Follow the KDoc for guest results.
- [x] Add `FakeAuthRepositoryTest`: sign-in with `"abc"` makes `authState.first()` equal `SignedIn(me.id)`, a blank code returns a `Validation` failure, and `signOut()` gives `SignedOut`.
- [x] Add `FakeMemberRepositoryTest`: `observeMe().first()` is `Success(me)`; as a guest it's `Failure(Unauthorized)`; an unknown ID gives `Failure(NotFound)`; after `updateProfile`, `observeMe().first()` holds the new values; `searchMembers` with a lowercase part of a name gives `asSnapshot()` containing that member only.
- [x] Check: `./kotlin test -m testing -p android` passes.
- [x] Commit: `feat(core/testing): add auth and member fakes`

### Task 5: FakeChapterRepository and FakeTopicRepository
**Serves:** R3, R4
**Files:** `core/testing/src/fakes/`, `core/testing/test/fakes/`

- [x] Add `FakeChapterRepository(session, chapters = Fixtures.chapters, homeChapterId = Fixtures.me.homeChapter.id)`. `observeChapters()` emits chapters in the KDoc's order. `observeHomeChapter()` emits the home chapter, or the KDoc's guest result. `setHomeChapter`, `followChapter` and `unfollowChapter` update state, and return `Failure(NotFound)` for unknown IDs and `Unauthorized` for a guest where the KDoc says so. `refresh()` returns `Success(Unit)`.
- [x] Add `FakeTopicRepository(session, topics = Fixtures.topics, myTopicIds = Fixtures.me's topic IDs, trending = Fixtures.trendingTopics)`. `observeTopics()` and `observeTrending(chapterId)` are public (no trending entries for a chapter emits an empty list). `observeMyTopics()` emits the complete selected list, or an empty list for a guest. `setMyTopics(ids)` replaces the selection and returns `NotFound` if any ID is unknown.
- [x] Add `FakeChapterRepositoryTest`: `setHomeChapter(mombasa)` makes `observeHomeChapter().first()` Mombasa; an unknown ID gives `Failure(NotFound)`; a guest gets the KDoc's guest result.
- [x] Add `FakeTopicRepositoryTest`: after `setMyTopics(listOf(a, b))`, `observeMyTopics().first()` is exactly those topics; for a guest it's an empty list; an unknown ID gives `Failure(NotFound)`.
- [x] Check: `./kotlin test -m testing -p android` passes.
- [x] Commit: `feat(core/testing): add chapter and topic fakes`

### Task 6: FakeEventRepository and FakeRsvpRepository
**Serves:** R3, R5
**Files:** `core/testing/src/fakes/`, `core/testing/test/fakes/`

- [x] Add `FakeEventRepository(events = Fixtures.events, sessions = Fixtures.meetupSessions)`. `observeEvents(chapterId)` emits that chapter's events as `PagingData`, in the KDoc's order. `observeEvent(id)` and `observeSession(id)` emit `Failure(NotFound)` for unknown IDs. `observeSessions(eventId)` emits the event's sessions in start order (empty for none). `refresh(chapterId)` returns `Success(Unit)`. All of it is public.
- [x] Add `FakeRsvpRepository(session, events = Fixtures.events, rsvps: Map<EventId, Rsvp> = me going to the meetup, tickets = mapOf(meetup.id to meTicket))`. `observeRsvp(eventId)` emits the viewer's `Rsvp`, or a `NotResponded` one for a guest or an event with none. `rsvp` sets `Going` and `cancelRsvp` sets `Cancelled`, both returning the new `Rsvp`, `Unauthorized` for a guest and `NotFound` for an unknown event. `observeTicket(eventId)` emits the ticket while the viewer is going to an in-person event, and `Failure(NotFound)` for an online event or no RSVP.
- [x] Add `FakeEventRepositoryTest`: `observeEvents(nairobi).asSnapshot()` contains `meetup` and no event from another chapter; an unknown event ID gives `NotFound`; `observeSessions(meetup.id).first()` equals `meetupSessions`.
- [x] Add `FakeRsvpRepositoryTest`: `rsvp(openEvent.id)` makes `observeRsvp(openEvent.id).first().status` `Going`; `cancelRsvp` makes it `Cancelled`; a guest's `rsvp` returns `Failure(Unauthorized)`; `observeTicket(meetup.id).first()` is `Success(meTicket)`; and `observeTicket(onlineEvent.id).first()` is `Failure(NotFound)` after an RSVP.
- [x] Check: `./kotlin test -m testing -p android` passes.
- [x] Commit: `feat(core/testing): add event and RSVP fakes`

### Task 7: FakeCheckInRepository
**Serves:** R3, R5
**Files:** `core/testing/src/fakes/`, `core/testing/test/fakes/`

- [x] Add `FakeCheckInRepository(session, events = Fixtures.events, tickets = Fixtures.tickets, organiserIds: Set<MemberId> = setOf(Fixtures.me.id))`, holding a per-event list of check-ins.
- [x] `checkIn(eventId, qrPayloadOrCode)` matches a ticket by short code or QR payload. It returns `CheckedIn` the first time, `AlreadyCheckedIn` after that, and `NotOnList` for an unknown code. It fails with `Unauthorized` for a guest, `Forbidden` for a viewer not in `organiserIds`, `NotFound` for an unknown event and `Conflict` for an online event. `undoLastCheckIn(eventId)` removes and returns the last check-in, or `Conflict` when there is none. `observeSummary` and `observeRecentCheckIns` (newest first, as `PagingData`) reflect the current check-ins.
- [x] Add `FakeCheckInRepositoryTest`: the first check-in of `meTicket.shortCode` is `CheckedIn` and the second is `AlreadyCheckedIn`; `"ZZZZZZ"` is `NotOnList`; `observeSummary(meetup.id).first()` counts one checked in; `undoLastCheckIn` returns that check-in and then `Conflict`; a non-organiser gets `Forbidden`; and `onlineEvent` gets `Conflict`.
- [x] Check: `./kotlin test -m testing -p android` passes.
- [x] Commit: `feat(core/testing): add check-in fake`

### Task 8: FakeJobRepository and FakeConnectionRepository
**Serves:** R3, R6
**Files:** `core/testing/src/fakes/`, `core/testing/test/fakes/`

- [x] Add `FakeJobRepository(session, jobs = Fixtures.jobs, savedIds: Set<JobId> = emptySet())`. `observeJobs(query, filters)` matches `query` against title and company ignoring case (blank means everything), keeps jobs matching any selected work mode or topic and the featured flag, and emits them as `PagingData` in the KDoc's order. `observeJob(id)` emits `NotFound` for an unknown ID. `observeSavedJobIds()` emits saved IDs, or empty for a guest. `setSaved(id, saved)` updates them, returning `Unauthorized` for a guest and `NotFound` for an unknown job.
- [x] Add `FakeConnectionRepository(session, members = Fixtures.members, connections = Fixtures.connections, memberCodes = Fixtures.memberCodes)`. `connectByCode(payload)` adds and returns a `Connection` to the member with that code, `NotFound` for an unknown code and the KDoc's result for your own code or an existing connection. `removeConnection` removes it. `observeConnectionState(memberId)` reflects both. `observeMyCode()` emits the viewer's code, and `resetMyCode()` returns a new, different code that `observeMyCode()` then emits. A guest gets `Unauthorized`, or an empty value where the KDoc says so.
- [x] Add `FakeJobRepositoryTest`: a query matching one job's company gives exactly that job; the featured filter gives the 2 featured jobs; `setSaved(id, true)` makes `observeSavedJobIds().first()` contain the ID; a guest's `setSaved` returns `Unauthorized`.
- [x] Add `FakeConnectionRepositoryTest`: `connectByCode` with an unconnected member's code returns a connection that `observeConnections().asSnapshot()` includes; `removeConnection` drops it; an unknown code gives `NotFound`; `resetMyCode()` returns a code different from before that equals `observeMyCode().first()`.
- [x] Check: `./kotlin test -m testing -p android` passes.
- [x] Commit: `feat(core/testing): add job and connection fakes`

### Task 9: FakeTalkSubmissionRepository and FakeNotificationRepository
**Serves:** R3, R6
**Files:** `core/testing/src/fakes/`, `core/testing/test/fakes/`

- [x] Add `FakeTalkSubmissionRepository(session, submissions = Fixtures.talkSubmissions, members = Fixtures.members)`. `observeMySubmissions()` emits the viewer's submissions as `PagingData` in the KDoc's order. `observeSubmission(id)` emits `NotFound` for an unknown ID. `saveDraft(submission)` stores it as a Draft, assigning a new unique `TalkSubmissionId` when the ID isn't known, and returns it. `submit(id)` returns `Failure(Validation)` while `missingFields()` isn't empty, and otherwise sets `Submitted` and returns it. `invitePanelist` and `leavePanel` change the panelists. A guest gets `Unauthorized`.
- [x] Add `FakeNotificationRepository(session, notifications = Fixtures.notifications)`. `observeNotifications()` emits newest first as `PagingData`. `observeUnreadCount()` counts unread items (0 for a guest). `markRead(id)` returns `NotFound` for an unknown ID, and `markAllRead()` marks everything read. `refresh()` returns `Success(Unit)`, or `Unauthorized` for a guest.
- [x] Add `FakeTalkSubmissionRepositoryTest`: `submit(draftTalk.id)` returns `Validation`; after `saveDraft` fills the missing fields, `submit` returns a `Submitted` talk; a new draft gets an ID not already used; a guest gets `Unauthorized`.
- [x] Add `FakeNotificationRepositoryTest`: `observeUnreadCount().first()` equals the fixture's unread count; `markRead` on one unread item lowers it by 1; `markAllRead()` makes it 0; for a guest it's 0.
- [x] Check: `./kotlin test -m testing -p android` passes.
- [x] Commit: `feat(core/testing): add talk submission and notification fakes`

### Task 10: repositoryModule in shared
**Serves:** R7
**Files:** `shared/module.yaml`, `shared/src/di/RepositoryModule.kt`, `shared/src/di/AppModule.kt`, `shared/test/di/`

- [x] Add `//core/testing` to `shared/module.yaml` → `dependencies:` (main, not test-only; see design.md).
- [x] Add `shared/src/di/RepositoryModule.kt` with `val repositoryModule = module { … }`: `single { FakeSession() }`, then one line per repository, e.g. `single<EventRepository> { FakeEventRepository() }` and `single<MemberRepository> { FakeMemberRepository(get()) }`, for all 11. Put a one-line comment above the block: "Fakes until each real repository lands; switching one is a one-line change here."
- [x] Add `includes(repositoryModule)` to `appModule` in `AppModule.kt`.
- [x] Add `shared/test/di/RepositoryModuleTest.kt`: start Koin with `appModule` (stop it in `@AfterTest`, following the existing `AppModuleTest`), resolve each of the 11 interfaces, and assert each one `is` its `Fake…` class. Also assert that `get<MemberRepository>().observeMe().first()` is `Success(Fixtures.me)`.
- [x] Check: `./kotlin test -m shared -p android` passes, and `./kotlin build -m androidApp -p android` passes. Don't run the app on a device or emulator.
- [x] Commit: `feat(shared): bind fake repositories by default`

### Task 11: Docs and lint
**Serves:** R1, R8, NF2
**Files:** `docs/architecture.md`, `core/testing/README.md`

- [ ] In `docs/architecture.md` → Dependency injection, add a bullet: `shared/src/di/RepositoryModule.kt` holds `repositoryModule`, with one binding per repository, all fakes from `core/testing` for now. To switch one to real, change its line. `FakeSession` is bound once and shared.
- [ ] In Key patterns → Testing, add: fakes and `Fixtures` come from `core/testing`; seed a fake through its constructor; pass `FakeSession(AuthState.Guest)` to test guest behaviour.
- [ ] Check that `core/testing/README.md` lists every public declaration in `core/testing/src/` (compare against `grep -rhE "^(class|object|val|fun) " core/testing/src`), and add a short "Switching to real" section pointing at `RepositoryModule.kt`.
- [ ] Run `scripts/lint.sh --format`, then `scripts/lint.sh`. Both pass.
- [ ] Check: `./kotlin test -m testing -p android` and `./kotlin test -m shared -p android` pass; read both doc sections.
- [ ] Commit: `docs: describe core/testing and the fake repository bindings`
