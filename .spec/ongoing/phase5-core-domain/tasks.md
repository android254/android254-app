# Phase 5: Tasks

Common to every task: package root `ke.kotlinke.android254.core.domain`, KDoc on every public declaration, tests in `core/domain/test/` with `kotlin.test` and no commas in test names. Each task adds its types to `core/domain/README.md` in the same commit. Don't run the app or an emulator. If a model or repository turns out different from `docs/api/contract.md`, update the contract in the same commit and add a changelog line.

```
1. Draft API contract (from spec.md, due 23 Oct)
   └─> 2. Module, IDs and EAT time
         ├─> 3. Money
         ├─> 4. DomainError and DomainResult
         ├─> 5. People and topics
         │     └─> 8. Community and other (needs 3, 5)
         └─> 6. Meetups
               ├─> 7. Attendance
               └─> 9. Domain rules (needs 6)
4, 5, 6, 7, 8 ─> 10. Repositories: people, events, attendance
                 └─> 11. Repositories: community, talks, notifications
10 ─> 12. Page people, events and attendance reads (revises 2, 10)
11, 12 ─> 13. Page community, talks and notifications reads (revises 11)
5, 10 ─> 14. CappedList, MemberSummary, ProfileUpdate and related objects on Member (revises 5, 10)
6, 8, 9, 14 ─> 15. Related objects on Event, Job, Connection and TalkSubmission (revises 6, 8, 9)
15 ─> 16. Full Member in connection and panel invite replies (revises 15)
16 ─> 17. Conflict and Forbidden errors, write KDoc and idempotent writes (revises 1, 4)
17 ─> 19. Online events, multi-day event day, job closing and doors-open check (revises 6, 9, 15)
19 ─> 20. List order and guest access in KDoc and contract
18. Remove commas from core/ui test names (independent)
```

---

### Task 1: Draft API contract
**Serves:** R13
**Files:** `docs/api/contract.md`, `docs/roadmap.md`, `README.md`

- [x] Write it before the code exists, from the models in `spec.md` R6–R9 and the repository functions listed in Tasks 10 and 11 of this file, and the decisions in `design.md`.
- [x] Write `docs/api/contract.md`: version line `v0.1, draft`, a changelog, and conventions (base path `/v1`, bearer auth, ISO-8601 UTC instants, money as `{ "amountCents": 150000, "currency": "KES" }`, string IDs, `SCREAMING_SNAKE_CASE` enums, cursor pagination, and an error body `{ "code", "message", "field" }` with a table mapping HTTP status and code to `DomainError`).
- [x] Auth: GitHub OAuth through the backend (app opens the backend's authorize URL, receives a code on a redirect, exchanges it for access and refresh tokens), refresh and sign-out endpoints.
- [x] One section per repository area from Tasks 10 and 11: each endpoint's method and path, request and response JSON derived from the `core/domain` models (sealed types as a `type` discriminator), and which errors it returns. Mark anything the app assumes but the backend must confirm with **Open:**.
- [x] Add a "Planned areas" section: one line per area listed in `spec.md` R13, with rough endpoints (e.g. `POST /v1/devices` for push tokens), the feature it belongs to (from `README.md` → Features), and **Open:** "payloads defined in that feature's first sub-issue". No JSON for these.
- [x] Link the doc from `docs/roadmap.md` (Track B) and the README's docs list.
- [x] Check: every R11 repository and every R6–R9 model appears in the doc, and every planned area in R13 has a line.
- [x] Commit: `docs: add draft API contract v0.1`

### Task 2: Create `core/domain` with typed IDs and EAT time
**Serves:** R1, R2, R4, R12
**Files:** `project.yaml`, `libs.versions.toml`, `core/domain/module.yaml`, `core/domain/src/ids/`, `core/domain/src/time/`, `core/domain/README.md`

- [x] Add `kotlinx-datetime` and `kotlinx-coroutines-core` to `libs.versions.toml` at their latest stable versions (check they resolve with the Toolchain).
- [x] Create `core/domain/module.yaml` (`kmp/lib`, android, iosArm64, iosSimulatorArm64) with only those two dependencies, and add `core/domain` to `project.yaml`.
- [x] Add the 12 ID value classes from R2 in `ids/Ids.kt`, each `@JvmInline value class XId(val value: String)`.
- [x] Add `time/Eat.kt`: `val Eat: TimeZone = TimeZone.of("Africa/Nairobi")`, `Instant.toEatDate(): LocalDate` and `Instant.toEatDateTime(): LocalDateTime`.
- [x] Test `EatTest`: 2027-01-22T20:59:59Z → 2027-01-22, 2027-01-22T21:00:00Z → 2027-01-23, and `toEatDateTime` of 06:00Z is 09:00.
- [x] Create `core/domain/README.md` (modelled on `core/ui/README.md`'s layout): purpose, the dependency rule (pure Kotlin, no Compose, network or storage), how to add a model (sealed types over nullable states, KDoc, README line), and sections for IDs and time.
- [x] Check: `./kotlin build` and `./kotlin test -m domain` pass; `scripts/lint.sh` is clean.
- [x] Commit: `feat(core/domain): add module with typed IDs and EAT time`

### Task 3: Money in KES
**Serves:** R3
**Files:** `core/domain/src/money/Money.kt`, `core/domain/test/money/MoneyTest.kt`, `core/domain/README.md`

- [x] Add `data class Money(val cents: Long) : Comparable<Money>` with `companion fun ofShillings(shillings: Long)`, `operator fun plus`, `compareTo`, and `toDisplayString()`.
- [x] `toDisplayString()` returns `"KES 1,500"` for whole shillings and `"KES 1,500.50"` otherwise, with comma thousands separators, `"KES 0"` for zero and `"-KES 1,500"` for negatives. No platform formatter: build the string by hand so it's identical on iOS.
- [x] Test `MoneyTest`: 0, 999, 1,000, 1,500, 1,000,000, 1,500.50, 0.05 (`"KES 0.05"`), a negative, `plus`, and ordering.
- [x] Check: `./kotlin test -m domain` passes.
- [x] Commit: `feat(core/domain): add Money in KES`

### Task 4: DomainError and DomainResult
**Serves:** R5
**Files:** `core/domain/src/result/DomainError.kt`, `core/domain/src/result/DomainResult.kt`, `core/domain/test/result/DomainResultTest.kt`, `core/domain/README.md`

- [x] Add `sealed interface DomainError` with `data object Network`, `data object Unauthorized`, `data object NotFound`, `data class Validation(val field: String?, val reason: String)`, `data class Unknown(val message: String?)`.
- [x] Add `sealed interface DomainResult<out T>` with `data class Success<T>(val value: T)` and `data class Failure(val error: DomainError) : DomainResult<Nothing>`, plus extension functions `map`, `onSuccess`, `onFailure` (both return the receiver) and `getOrNull`.
- [x] Test `DomainResultTest`: `map` on Success transforms the value; `map` on Failure returns the same error; `getOrNull` gives the value or null; `onSuccess` and `onFailure` each run only for their case (record calls in a local list and assert its contents).
- [x] Check: `./kotlin test -m domain` passes.
- [x] Commit: `feat(core/domain): add DomainError and DomainResult`

### Task 5: Member, Chapter and Topic
**Serves:** R6
**Files:** `core/domain/src/people/`, `core/domain/README.md`

- [x] Add `Chapter` and `ChapterKind` (City, Online), `Topic` and `TrendingTopic`, in `people/`.
- [x] Add `Member`, `ProfileLink` and `ProfileLinkType` with the fields in R6.
- [x] No behaviour, so no tests; make sure every field from R6 is present and documented.
- [x] Check: `./kotlin build` passes; README lists the types.
- [x] Commit: `feat(core/domain): add Member, Chapter and Topic`

### Task 6: Event, Session, Speaker, Venue and Sponsor
**Serves:** R7
**Files:** `core/domain/src/events/`, `core/domain/test/events/EventModelTest.kt`, `core/domain/README.md`

- [x] Add `Venue` and `WifiInfo`, `Sponsor`, `EventSponsor` and `SponsorRole` (Host, Support), and `Speaker`, with the fields in R7.
- [x] Add `Session`, `SessionFormat` and `LivePoll`, and `Event` and `EventStatus` (Scheduled, Cancelled), with the fields in R7. In `init`, `require(endsAt >= startsAt)` on both, and `require(capacity >= 0 && goingCount >= 0)` on `Event`.
- [x] Test `EventModelTest`: an `Event` and a `Session` with `endsAt` before `startsAt` throw `IllegalArgumentException`; valid ones construct.
- [x] Check: `./kotlin test -m domain` passes.
- [x] Commit: `feat(core/domain): add Event, Session, Speaker, Venue and Sponsor`

### Task 7: Rsvp, Ticket and CheckInResult
**Serves:** R8
**Files:** `core/domain/src/attendance/`, `core/domain/test/attendance/AttendanceTest.kt`, `core/domain/README.md`

- [x] Add `RsvpStatus` (sealed: `NotResponded`, `Going`, `Waitlisted(position: Int)`, `Cancelled`) and `Rsvp`.
- [x] Add `EntryType` and `Ticket`; `init` requires `shortCode` to match `[A-Z0-9]{6}`.
- [x] Add `CheckInResult` (sealed: `CheckedIn`, `AlreadyCheckedIn`, `NotOnList`) and `CheckInSummary` with `val stillToArrive: Int` = `(capacity - checkedIn).coerceAtLeast(0)`.
- [x] Test `AttendanceTest`: `"AB12CD"` is accepted; `"ab12cd"`, `"AB12C"` and `"AB12CDE"` throw; `stillToArrive` is 38 for 62 of 100 and 0 for 105 of 100.
- [x] Check: `./kotlin test -m domain` passes.
- [x] Commit: `feat(core/domain): add Rsvp, Ticket and CheckInResult`

### Task 8: Job, Connection, TalkSubmission and Notification
**Serves:** R9
**Files:** `core/domain/src/community/`, `core/domain/src/talks/`, `core/domain/src/notifications/`, `core/domain/test/community/JobTest.kt`, `core/domain/test/talks/TalkSubmissionTest.kt`, `core/domain/README.md`

- [x] Add `SalaryRange` (requires min ≤ max), `WorkMode`, `JobPlacement` (sealed: `Standard`, `Featured(sponsorId)`), `JobStatus` and `Job`; `Job.init` requires a salary range when placement is Featured. Add `Connection` and `ConnectionState` (sealed: `NotConnected`, `Connected(since)`) in `community/`.
- [x] Add `TalkFormat`, `TalkLevel`, `PanelInvite` and `PanelInviteStatus`, `TalkSubmissionStatus` (sealed), `TalkField` and `TalkSubmission` in `talks/`, with `fun missingFields(): Set<TalkField>` as R9 describes. Blank strings count as missing.
- [x] Add `NotificationType`, `NotificationTarget` (sealed, including `None`) and `Notification` in `notifications/`.
- [x] Test `JobTest`: Featured without salary throws; Featured with salary and Standard without salary construct; `SalaryRange` with min > max throws.
- [x] Test `TalkSubmissionTest`: an empty draft is missing title, abstract, outline, level and topics; a complete Talk is missing nothing; a complete Panel with no panelists is missing exactly `Panelists`.
- [x] Check: `./kotlin test -m domain` passes.
- [x] Commit: `feat(core/domain): add Job, Connection, TalkSubmission and Notification`

### Task 9: Domain rules
**Serves:** R10
**Files:** `core/domain/src/rules/`, `core/domain/test/rules/DomainRulesTest.kt`, `core/domain/README.md`

- [x] Add `SeatStatus` (sealed: `Available(seatsLeft)`, `FewLeft(seatsLeft)`, `Full`) and `fun seatStatus(event: Event): SeatStatus`. Seats left = capacity − goingCount, floored at 0. FewLeft when seatsLeft × 100 < capacity × 15 (integer maths, so exactly 15% is Available).
- [x] Add `Phase` (Upcoming, Live, Ended, Cancelled), `fun eventPhase(event: Event, now: Instant): Phase` and `fun sessionPhase(session: Session, now: Instant): Phase` (Live on `[startsAt, endsAt)`; Cancelled only for a Cancelled event).
- [x] Add `fun isEventDay(event: Event, now: Instant): Boolean` comparing `now.toEatDate()` with `event.startsAt.toEatDate()`.
- [x] Test `DomainRulesTest`: capacity 100 with 85 going is Available(15), 86 going is FewLeft(14), 99 is FewLeft(1), 100 and 120 are Full; phases at start − 1s, start, end − 1s and end, and Cancelled; event day at 23:59:59 EAT the day before is false, 00:00:00 and 23:59:59 EAT on the day are true, 00:00:00 EAT the next day is false.
- [x] Check: `./kotlin test -m domain` passes.
- [x] Commit: `feat(core/domain): add seat status, phase and event day rules`

### Task 10: Repository interfaces for people, events and attendance
**Serves:** R11
**Files:** `core/domain/src/repository/`, `core/domain/README.md`

- [x] `AuthState` (sealed: `SignedOut`, `Guest`, `SignedIn(memberId)`) and `AuthRepository`: `authState: Flow<AuthState>`, `gitHubSignInUrl(): String`, `completeGitHubSignIn(code: String): DomainResult<Unit>`, `continueAsGuest()`, `signOut()`.
- [x] `MemberRepository`: `observeMe()`, `observeMember(id)`, `searchMembers(query)`, `updateProfile(member)`, `refresh()`. `ChapterRepository`: `observeChapters()`, `observeHomeChapter()`, `setHomeChapter(id)`, `followChapter(id)`, `unfollowChapter(id)`, `refresh()`. `TopicRepository`: `observeTopics()`, `observeTrending(chapterId)`, `setMyTopics(ids)`.
- [x] `EventRepository`: `observeEvents(chapterId)`, `observeEvent(id)`, `observeSessions(eventId)`, `observeSession(id)`, `refresh(chapterId)`. `RsvpRepository`: `observeRsvp(eventId): Flow<Rsvp>` (NotResponded when none), `rsvp(eventId)`, `cancelRsvp(eventId)`, `observeTicket(eventId)`. `CheckInRepository`: `checkIn(eventId, qrPayloadOrCode): DomainResult<CheckInResult>`, `undoLastCheckIn(eventId)`, `observeSummary(eventId)`, `observeRecentCheckIns(eventId)`.
- [x] KDoc on every function with an "Emits:" or "Returns:" line, naming cached-then-fresh behaviour for reads and the `DomainError` cases for writes. A missing single item emits a `NotFound` failure through `Flow<DomainResult<T>>`, not null.
- [x] Check: `./kotlin build` passes; every function has KDoc.
- [x] Commit: `feat(core/domain): add repository interfaces for people, events and attendance`

### Task 11: Repository interfaces for community, talks and notifications
**Serves:** R11, R12
**Files:** `core/domain/src/repository/`, `core/domain/README.md`

- [x] `JobRepository`: `observeJobs(query, filters)`, `observeJob(id)`, `observeSavedJobIds()`, `setSaved(id, saved)`, `refresh()`. Define `JobFilters` (workMode set, topics, featuredOnly).
- [x] `ConnectionRepository`: `observeConnections()`, `observeConnectionState(memberId)`, `connectByCode(qrPayload): DomainResult<Connection>`, `removeConnection(memberId)`, `observeMyCode()`, `resetMyCode()`.
- [x] `TalkSubmissionRepository`: `observeMySubmissions()`, `observeSubmission(id)`, `saveDraft(submission)`, `submit(id)` (fails with `Validation` naming the first missing field), `invitePanelist(id, memberId)`, `leavePanel(id)`.
- [x] `NotificationRepository`: `observeNotifications()`, `observeUnreadCount()`, `markRead(id)`, `markAllRead()`, `refresh()`.
- [x] KDoc as in Task 10. Finish the README: a Repositories section listing all 11, and a check that every public declaration in `src/` is listed.
- [x] Check: `./kotlin build` and `scripts/lint.sh` pass.
- [x] Commit: `feat(core/domain): add repository interfaces for community, talks and notifications`

### Task 12: Page people, events and attendance list reads (revises Tasks 2 and 10)
**Serves:** R1, R5, R11, R12
**Files:** `libs.versions.toml`, `core/domain/module.yaml`, `core/domain/src/result/DomainException.kt`, `core/domain/src/repository/`, `core/domain/README.md`, `docs/api/contract.md`

- [x] Add `androidx.paging:paging-common` to `libs.versions.toml` at its latest stable version and to `core/domain/module.yaml` as the third dependency; check that it resolves for android, iosArm64 and iosSimulatorArm64.
- [x] Add `class DomainException(val error: DomainError) : Exception()` in `result/`.
- [x] Return `Flow<PagingData<T>>` from `EventRepository.observeEvents(chapterId)`, `CheckInRepository.observeRecentCheckIns(eventId)` and `MemberRepository.searchMembers(query)` (no longer `suspend` or `DomainResult`). Leave `observeChapters`, `observeTopics`, `observeTrending` and `observeSessions` as `Flow<List<T>>`.
- [x] KDoc: each paged read's "Emits:" line says that pages come from the local cache, that more load from the network as the list is read, and that failures arrive as `LoadState.Error` holding a `DomainException`. Each remaining list read's KDoc says why it isn't paged.
- [x] Contract: the endpoints behind these three reads use the cursor pagination convention; fix any that don't and add a changelog line.
- [x] README: the dependency rule names paging-common, and `DomainException` is listed.
- [x] Check: `./kotlin build -m domain` passes; `scripts/lint.sh` is clean.
- [x] Commit: `feat(core/domain): page people, events and attendance list reads`

### Task 13: Page community, talks and notifications list reads (revises Task 11)
**Serves:** R11, R12, R13
**Files:** `core/domain/src/repository/`, `core/domain/README.md`, `docs/api/contract.md`

- [x] Return `Flow<PagingData<T>>` from `JobRepository.observeJobs(query, filters)`, `ConnectionRepository.observeConnections()`, `TalkSubmissionRepository.observeMySubmissions()` and `NotificationRepository.observeNotifications()`. Leave `observeSavedJobIds` as `Flow<List<JobId>>`.
- [x] KDoc as in Task 12.
- [x] Contract: the endpoints behind these four reads use the cursor pagination convention; fix any that don't and add a changelog line.
- [x] Check: `./kotlin build -m domain` passes, `scripts/lint.sh` is clean, and every public declaration in `src/` is in the README.
- [x] Commit: `feat(core/domain): page community, talks and notifications list reads`

### Task 14: CappedList, MemberSummary, ProfileUpdate and related objects on Member (revises Tasks 5 and 10)
**Serves:** R6, R11, R12, R13, R14
**Files:** `core/domain/src/common/CappedList.kt`, `core/domain/src/people/`, `core/domain/src/repository/`, `core/domain/test/common/CappedListTest.kt`, `core/domain/README.md`, `docs/api/contract.md`

- [x] Add `data class CappedList<out T>(val items: List<T>, val totalCount: Int)` in `common/`, with `init { require(totalCount >= items.size) }` and `val remaining: Int`. Its KDoc says `core/data` picks the cap per read, and that `totalCount` is always read from Room: a count of the stored link rows, or a count column saved from the parent payload when only a preview is stored.
- [x] Add `MemberSummary` (id, displayName, githubHandle, avatarUrl?) in `people/`.
- [x] Add `ProfileUpdate` (displayName, headline?, bio?, links, openToWork) in `people/`. `MemberRepository.updateProfile(update: ProfileUpdate)` returns `DomainResult<Member>`.
- [x] Add `TopicRepository.observeMyTopics(): Flow<List<Topic>>`, with KDoc saying it's the complete list for the topic picker and is bounded, so not paged.
- [x] Change `Member`: `homeChapterId` → `homeChapter: Chapter`, `followedChapterIds` → `followedChapters: CappedList<Chapter>`, `topics` → `CappedList<Topic>`. Fix any test that builds a `Member`.
- [x] Contract: payloads keep IDs. Add a conventions line, "Payloads reference related resources by ID; the app joins them from its local database." Remove the **Open:** on `Member`'s `topicIds` vs `topics`. Make sure the profile-update request matches `ProfileUpdate` and an endpoint returns my topics. Add a changelog line.
- [x] Test `CappedListTest`: `totalCount` below `items.size` throws; equal and greater construct; `remaining` is 7 for 5 of 12.
- [x] Check: `./kotlin test -m domain` passes; `scripts/lint.sh` is clean.
- [x] Commit: `feat(core/domain): add CappedList, MemberSummary and ProfileUpdate and nest related objects in Member`

### Task 15: Related objects on Event, Job, Connection and TalkSubmission (revises Tasks 6, 8 and 9)
**Serves:** R7, R9, R10, R12, R13, R14
**Files:** `core/domain/src/events/Event.kt`, `core/domain/src/community/`, `core/domain/src/talks/`, `core/domain/src/rules/SeatStatus.kt`, `core/domain/test/`, `core/domain/README.md`, `docs/api/contract.md`

- [x] `Event`: replace `goingCount` with `attendees: CappedList<MemberSummary>` (KDoc: `totalCount` is the event's `goingCount`, saved in Room when the event syncs), and drop `goingCount >= 0` from `init` (`CappedList` already guarantees it). Keep `capacity >= 0`.
- [x] `seatStatus` reads `event.attendees.totalCount`. `DomainRulesTest` and `EventModelTest` keep their cases and expected results and change only how events are built.
- [x] `Job.topics` → `CappedList<Topic>`; `JobPlacement.Featured(sponsorId)` → `Featured(sponsor: Sponsor)`; `Connection.member` and `PanelInvite.member` → `MemberSummary`; `TalkSubmission.topics` → `List<Topic>`. `missingFields()` results are unchanged.
- [x] Contract: payloads keep IDs and `goingCount`. If no endpoint gives the app an event's attendees to store, add `GET /v1/events/{id}/attendees` (cursor-paginated, `MemberSummary` fields) marked **Open:**, with a changelog line.
- [x] Check: `./kotlin test -m domain` passes, `scripts/lint.sh` is clean, and every public declaration in `src/` is in the README.
- [x] Commit: `feat(core/domain): nest related objects in Event, Job, Connection and TalkSubmission`

### Task 16: Full Member in connection and panel invite replies (revises Task 15)
**Serves:** R13, R14
**Files:** `docs/api/contract.md`

- [ ] In every reply that returns a `Connection` or a `PanelInvite` (connections list, connect by code, invite panelist, and panelists inside talk submission replies), nest the full `Member` payload (with `homeChapterId`, `followedChapterIds` and `topicIds`) instead of the `MemberSummary` shape.
- [ ] Requests stay ID-only: invite panelist sends `memberId`, and connect sends the scanned code.
- [ ] Add a changelog line saying why: `core/data` stores the member so that their profile reads from Room offline. The domain models are unchanged (`Connection.member` and `PanelInvite.member` stay `MemberSummary`).
- [ ] Check: every `Connection` and `PanelInvite` example in the contract nests a full `Member`, no request body nests one, and the changelog has the line.
- [ ] Commit: `docs: send full Member in connection and panel invite replies`

### Task 17: Conflict and Forbidden errors, write KDoc and idempotent writes (revises Tasks 1 and 4)
**Serves:** R5, R9, R11, R12, R13
**Files:** `core/domain/src/result/DomainError.kt`, `core/domain/src/repository/`, `core/domain/src/talks/`, `core/domain/README.md`, `docs/api/contract.md`

- [ ] Add `data object Forbidden` and `data class Conflict(val reason: String?)` to `DomainError`, with KDoc as in R5. Fix any exhaustive `when` over `DomainError`.
- [ ] KDoc: every `CheckInRepository` function names `Forbidden` (organisers only). Name `Conflict` on `submit` and `saveDraft` of a non-draft, `invitePanelist` for someone already on the panel, and `undoLastCheckIn` with nothing to undo.
- [ ] KDoc on `setHomeChapter`, `followChapter`, `unfollowChapter` and `setMyTopics`: they return `Unit`, and the updated `Member` is stored and emitted by `observeMe()`. No signature changes.
- [ ] KDoc on `TalkSubmission.level`: null in a draft until chosen; `missingFields()` reports `Level`.
- [ ] Contract: map 403 → `Forbidden` and 409 → `Conflict` in the error table, and remove the 403 → `Unknown` **Open:**. List 409 on the endpoints above. Add an `Idempotency-Key` convention (an app-generated UUID, reused on retries; the backend returns the first response for a repeated key) on check-in, undo check-in, RSVP, cancel RSVP, connect by code, submit and invite panelist, with **Open:** on how long keys are kept. Add a changelog line; the version stays `v0.1, draft`.
- [ ] README lists the two new errors.
- [ ] Check: `./kotlin test -m domain` passes, `scripts/lint.sh` is clean, and every public declaration in `src/` is in the README.
- [ ] Commit: `feat(core/domain): add Conflict and Forbidden errors and idempotent writes`

### Task 18: Remove commas from core/ui test names
**Serves:** R1
**Files:** `BottomSheetTest.kt` and `ToastTest.kt` in `core/ui`'s tests

- [ ] Rename the tests at `BottomSheetTest.kt:11`, `ToastTest.kt:51` and `ToastTest.kt:59` so their names have no commas (Kotlin/Native). Don't change their bodies.
- [ ] Check: a full `./kotlin build` passes (with `DEVELOPER_DIR` set).
- [ ] Commit: `test(core/ui): remove commas from test names`

### Task 19: Online events, multi-day event day, job closing and doors-open check (revises Tasks 6, 9 and 15)
**Serves:** R7, R8, R10, R12, R13
**Files:** `core/domain/src/events/`, `core/domain/src/rules/`, `core/domain/src/repository/`, `core/domain/test/events/EventModelTest.kt`, `core/domain/test/rules/DomainRulesTest.kt`, `core/domain/README.md`, `docs/api/contract.md`

- [ ] Add sealed `EventLocation` (`InPerson(venue: Venue)`, `Online(joinUrl: String)`) in `events/`. `Event.venue` → `location: EventLocation`; `capacity` → `Int?` (KDoc: null means no limit); `init` requires `capacity` to be null or at least 0, and `doorsOpenAt <= startsAt`.
- [ ] `SeatStatus` gains `data object Unlimited`, which `seatStatus` returns when capacity is null; other results are unchanged.
- [ ] `isEventDay` is true when `now.toEatDate()` is within `startsAt.toEatDate()..endsAt.toEatDate()`.
- [ ] Add `fun jobStatus(job: Job, now: Instant): JobStatus` in `rules/`: Closed if `job.status` is Closed or `closesAt` is not null and `now >= closesAt`, else Open.
- [ ] KDoc on `RsvpRepository.observeTicket` and `CheckInRepository.checkIn`: an `Online` event has no ticket (`NotFound`) and can't be checked into (`Conflict`). The contract says the same on those endpoints.
- [ ] Tests:
  - `EventModelTest`: `doorsOpenAt` after `startsAt` throws; equal constructs.
  - `DomainRulesTest`: existing cases keep their results; add no capacity → `Unlimited`, day two of a two-day event → true, the day after → false, and `jobStatus` before, at and after `closesAt`, with null `closesAt` and when already Closed.
- [ ] Contract: the event payload carries `location` with a `type` discriminator (`IN_PERSON` with `venue`, `ONLINE` with `joinUrl`) and a nullable `capacity`. Add the offline check-in line to "Planned areas" with **Open:**. Add a changelog line; the version stays `v0.1, draft`.
- [ ] README lists `EventLocation`, `SeatStatus.Unlimited` and `jobStatus`.
- [ ] Check: `./kotlin test -m domain` passes, `scripts/lint.sh` is clean, and every public declaration in `src/` is in the README.
- [ ] Commit: `feat(core/domain): add online events, multi-day event day and job closing rule`

### Task 20: List order and guest access in KDoc and contract
**Serves:** R11, R13
**Files:** `core/domain/src/repository/`, `docs/api/contract.md`

- [ ] Add the order to each list read's "Emits:" line:
  - events and sessions: `startsAt` ascending
  - chapters and topics: by name
  - trending topics: count descending
  - member search: `displayName`
  - recent check-ins, connections and notifications: newest first
  - jobs: Featured first, then `postedAt` newest first
  - my submissions: most recently changed first
  - saved job IDs and my topics: unordered
- [ ] KDoc on every repository function says whether a `Guest` can call it. Public reads are events, sessions, chapters, topics, trending and jobs; writes and reads of "my" data fail with `Unauthorized` for a guest.
- [ ] Contract: each list endpoint states the same order, and each endpoint is marked public or token-required. Add a changelog line; the version stays `v0.1, draft`.
- [ ] Check: `./kotlin build -m domain` passes, `scripts/lint.sh` is clean, and every list read's KDoc names an order.
- [ ] Commit: `docs(core/domain): state list order and guest access`
