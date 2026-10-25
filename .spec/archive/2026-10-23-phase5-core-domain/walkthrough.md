# Phase 5: Walkthrough

## Current state

- Phase closed (20/20 tasks, review approved in round 3). Shipped: `core/domain` (typed IDs, `Money`, EAT helpers, `DomainError`/`DomainResult`, `CappedList`, every model, the rules, 11 repository interfaces with paged lists, catalogue README) and `docs/api/contract.md` v0.1 draft (auth, every modelled area, planned areas, `Forbidden`/`Conflict`, `Idempotency-Key`).
- The contract stays `v0.1, draft` until the phase PR merges; then it goes to the backend team.
- Carried over: none. Dropped: none.
- Deferred: the attendee list read, upcoming/past event filters and a saved jobs list (core remote work); offline check-in (core remote work; Planned areas); input limits (feature phases); fakes and fixtures (`core/testing`).
- Open: attendee preview vs privacy settings; idempotency key retention; `saveDraft` assumes app-generated IDs; own QR payload proposed; `TalkSubmission` has no changed-at field for "most recently changed first"; guest `JobRepository.refresh()` refreshes public postings only (to confirm).
- Environment: set `DEVELOPER_DIR=/Applications/Xcode.app/Contents/Developer` for all-target builds and tests. Builds modify `iosApp/.../iosApp.xcscheme` (Xcode noise); keep it out of commits. A full `./kotlin build` takes about 35 minutes.

## How to verify

- Whole phase: `DEVELOPER_DIR=/Applications/Xcode.app/Contents/Developer ./kotlin build` and `./kotlin test -m domain` pass; `scripts/lint.sh` is clean; `core/domain/module.yaml` lists only kotlinx-datetime, kotlinx-coroutines-core and paging-common; every public declaration in `core/domain/src` is in `core/domain/README.md`; `docs/api/contract.md` has a section for each of the 11 repositories and a line for each planned area. The per-task checks follow.
- Task 1: open `docs/api/contract.md`; check that it covers auth, conventions and error mapping, a section for each of the 11 repositories in R11, the R6–R9 models, and a line for each planned area in R13. `README.md` and `docs/roadmap.md` (Track B) link to it.
- Task 2: `DEVELOPER_DIR=/Applications/Xcode.app/Contents/Developer ./kotlin test -m domain` passes (3 `EatTest` cases on all targets); `./kotlin build -m domain -p android` and `scripts/lint.sh` are clean.
- Task 3: the same `./kotlin test -m domain` run includes `MoneyTest` (0, 999, 1,000, 1,500, 1,000,000, 1,500.50, 0.05, a negative, `plus`, ordering).
- Task 4: the same run includes `DomainResultTest` (`map` on Success and Failure, `getOrNull`, and each callback running only for its case).
- Task 5: `./kotlin test -m domain` compiles the new `people/` types on all targets; `core/domain/README.md` has a People section listing them.
- Task 6: the same run includes `EventModelTest` (reversed times throw for `Event` and `Session`, negative counts throw, equal start and end is valid).
- Task 7: the same run includes `AttendanceTest` (`"AB12CD"` accepted; `"ab12cd"`, `"AB12C"`, `"AB12CDE"` throw; `stillToArrive` is 38 for 62 of 100 and 0 for 105 of 100).
- Task 8: the same run includes `JobTest` (Featured without salary throws; Featured with salary and Standard without construct; min > max throws) and `TalkSubmissionTest` (empty draft missing title, abstract, outline, level and topics; complete Talk missing nothing; Panel without panelists missing exactly `Panelists`); `scripts/lint.sh` is clean.
- Task 9: the same run includes `DomainRulesTest` (seat status at 85, 86, 99, 100 and 120 of 100 going; event and session phases at start − 1s, start, end − 1s, end, and Cancelled; event day at the EAT midnight boundaries).
- Task 10: `DEVELOPER_DIR=/Applications/Xcode.app/Contents/Developer ./kotlin build -m domain` passes; every function in `core/domain/src/repository/` has KDoc with an "Emits:" or "Returns:" line; README has a Repositories section.
- Task 11: `DEVELOPER_DIR=/Applications/Xcode.app/Contents/Developer ./kotlin build -m domain` passes and `scripts/lint.sh` is clean; every function in `core/domain/src/repository/` has KDoc with an "Emits:" or "Returns:" line; the README Repositories section lists all 11 repositories plus `JobFilters`, and every top-level declaration in `core/domain/src` appears in the README.
- Task 12: `DEVELOPER_DIR=/Applications/Xcode.app/Contents/Developer ./kotlin build -m domain` passes and `scripts/lint.sh` is clean; `observeEvents`, `observeRecentCheckIns` and `searchMembers` return `Flow<PagingData<T>>`, and their contract endpoints use cursor pagination.
- Task 13: the same build and lint pass; `observeJobs`, `observeConnections`, `observeMySubmissions` and `observeNotifications` return `Flow<PagingData<T>>` and their contract endpoints use cursor pagination; every public declaration in `core/domain/src` is in the README.
- Task 14: `DEVELOPER_DIR=/Applications/Xcode.app/Contents/Developer ./kotlin test -m domain` passes, including `CappedListTest` (`totalCount` below `items.size` throws; equal and greater construct; `remaining` is 7 for 5 of 12); `scripts/lint.sh` is clean.
- Task 15: `DEVELOPER_DIR=/Applications/Xcode.app/Contents/Developer ./kotlin test -m domain` passes (128 tests, `DomainRulesTest` and `EventModelTest` with unchanged expected results, plus the `totalCount` seat test); `scripts/lint.sh` is clean; every public declaration in `src/` is in the README.
- Task 16: every `Connection` and `PanelInvite` example in `docs/api/contract.md` nests a full `Member`, no request body nests one, and the changelog has the line (docs only, no build).
- Task 17: `DEVELOPER_DIR=/Applications/Xcode.app/Contents/Developer ./kotlin test -m domain` passes; `scripts/lint.sh` is clean; every public declaration in `src/` (including `Forbidden` and `Conflict`) is in the README.
- Task 18: `DEVELOPER_DIR=/Applications/Xcode.app/Contents/Developer ./kotlin build` passes; no backtick test name in `core/ui` contains a comma.
- Task 19: `DEVELOPER_DIR=/Applications/Xcode.app/Contents/Developer ./kotlin test -m domain` passes (new `EventModelTest` doors-open cases; `DomainRulesTest` adds `Unlimited`, day two and the day after a two-day event, and `jobStatus` before, at and after `closesAt`, with null `closesAt` and already Closed); `scripts/lint.sh` is clean; every public declaration in `src/` is in the README.
- Task 20: `DEVELOPER_DIR=/Applications/Xcode.app/Contents/Developer ./kotlin build -m domain` passes and `scripts/lint.sh` is clean; every list read's KDoc names an order; every repository function has a `Guest:` line; every contract endpoint is marked Public or Token.

## Changes by task

### Task 1: Draft API contract
- Added `docs/api/contract.md`: conventions, error body and HTTP-to-`DomainError` mapping, GitHub OAuth flow, endpoints and JSON for every repository area, a Planned areas table, and a v0.1 changelog dated 2026-10-22.
- Linked it from `docs/roadmap.md` (Track B) and from `README.md` as a new Docs line under Project structure, since the README has no docs list.
- Choices to check: lists use a `{ "items": [...] }` envelope with cursor pagination (`nextCursor`); `Member` sends topics and followed chapters as ID lists.
- NOTE (reviewer): R6 gives `Member.topics`, but the contract sends `topicIds`; the contract flags it as **Open:**.

### Task 2: Create `core/domain` with typed IDs and EAT time
- Added `kotlinx-datetime` 0.8.0 and `kotlinx-coroutines-core` 1.11.0 to `libs.versions.toml`; `core/domain/module.yaml` declares only those two, and `project.yaml` includes the module.
- `ids/Ids.kt`: the 12 `@JvmInline` value classes from R2 (needs `import kotlin.jvm.JvmInline` in common code).
- `time/Eat.kt` and `EatTest`: use `kotlin.time.Instant`, since `kotlinx.datetime.Instant` is a deprecated alias in 0.8.0 (switched at the maintainer's request).
- `core/domain/README.md` added with purpose, dependency rule, how to add a model, and IDs and time sections.
- First review flagged ktlint import ordering in `Eat.kt` and `EatTest.kt`; fixed by the reformat after the `Instant` switch, and the re-review passed.
- NOTE (reviewer): some ID KDocs link to types (`Member`, `Event`, …) that later tasks add.

### Task 3: Money in KES
- Added `money/Money.kt`: `data class Money(cents)` with `ofShillings`, `plus`, `compareTo` and a hand-built `toDisplayString()` (comma grouping, no platform formatter); README gains a Money section.
- Added `MoneyTest` covering every case the task lists.
- Uses `abs()` and `takeIf` rather than if-expressions, because detekt's BracesOnIfStatements also flags if-expressions.
- NOTE (reviewer): `Money(Long.MIN_VALUE)` overflows `abs`; no requirement covers it.

### Task 4: DomainError and DomainResult
- Added `result/DomainError.kt` and `result/DomainResult.kt` (Success and Failure nested in `DomainResult`; `map`, `onSuccess`, `onFailure`, `getOrNull` as top-level extensions).
- Added `DomainResultTest` with the four assertions from the task; README gains a Results section.

### Task 5: Member, Chapter and Topic
- Added `people/Chapter.kt` (`Chapter`, `ChapterKind`), `people/Topic.kt` (`Topic`, `TrendingTopic`) and `people/Member.kt` (`Member`, `ProfileLink`, `ProfileLinkType`); README gains a People section.
- `Member.topics` is `List<TopicId>` and `followedChapterIds` is `List<ChapterId>`, matching the contract; `Chapter.city` is `String?` (null for online chapters). Contract unchanged.
- No tests (no behaviour).
- NOTE (reviewer): R6 gives no element type for `topics`, so IDs fit; showing topic names on a profile will need a lookup.
- NOTE (reviewer): the KDoc on `Chapter.city` links `[ChapterKind.ONLINE]`, but the entry is `Online` (broken link; "an" should be "a"). Fixed in Task 6.

### Task 6: Event, Session, Speaker, Venue and Sponsor
- Added `events/` with `Event`/`EventStatus`, `Session`/`SessionFormat`/`LivePoll`, `Speaker`, `Venue`/`WifiInfo`, and `Sponsor`/`EventSponsor`/`SponsorRole`; README gains an Events section.
- `Event` and `Session` `require(endsAt >= startsAt)`; `Event` also requires non-negative `capacity` and `goingCount`. `EventModelTest` covers these.
- Contract already matched; unchanged. Also fixed the `Chapter.city` KDoc link from the Task 5 note.
- NOTE (reviewer): `WifiInfo.password` is plain text, as the spec says.

### Task 7: Rsvp, Ticket and CheckInResult
- Added `attendance/` with `Rsvp.kt` (`RsvpStatus`, `Rsvp`), `Ticket.kt` (`EntryType`, `Ticket`, shortCode checked with `Regex("[A-Z0-9]{6}")`) and `CheckIn.kt` (`CheckInResult`, `CheckInSummary` with a computed `stillToArrive`); README gains an Attendance section.
- `Ticket.hall` and `floor` are `String` (the contract sends floor as `"2"`).
- `Rsvp.updatedAt` is a non-null `Instant` (R8: no state as null). Fix round: the contract's Open item now records the decision that the backend always sends it (the event's creation time for NOT_RESPONDED), with a changelog line.
- NOTE (reviewer): the task's Files list omitted `docs/api/contract.md`; the common rule to update the contract applied.
- Tokens: ~135k (implementer 62k, review 18k, fix round 44k, re-review 11k).

### Task 8: Job, Connection, TalkSubmission and Notification
- Added `community/Job.kt` (`SalaryRange`, `WorkMode`, `JobPlacement`, `JobStatus`, `Job`), `community/Connection.kt`, `talks/TalkSubmission.kt` and `notifications/Notification.kt`; README gains sections for each. Tests: `JobTest`, `TalkSubmissionTest`.
- `missingFields()` returns TalkFields in declaration order; blank strings count as missing; `Panelists` is required only for a Panel.
- `TalkSubmission.level` is `TalkLevel?` so an empty draft reports Level missing; contract notes this, with a changelog line. Discussion deferred (see Current state).
- NOTE (reviewer): null for `level` fits R9 (the no-null rule is explicit only for R8); a sealed NotPicked/Picked is the heavier alternative.
- Tokens: ~113k (implementer 92k, review 21k).

### Task 9: Domain rules
- Added `rules/SeatStatus.kt` (`SeatStatus`, `seatStatus`), `rules/Phase.kt` (`Phase` enum, `eventPhase`, `sessionPhase`) and `rules/EventDay.kt` (`isEventDay`); README gains a Rules section. Test: `DomainRulesTest`.
- The 15% check uses Long maths so large capacities can't overflow; a capacity of 0 is Full.
- Contract unchanged (it already says phase is computed by the app; seat status isn't in it).
- NOTE (reviewer): `sessionPhase` never returns Cancelled (`Session` has no status, and the signature takes no event); callers check `eventPhase` for a cancelled event.
- Tokens: ~93k (implementer 75k, review 18k).

### Task 10: Repository interfaces for people, events and attendance
- Added `repository/`: `AuthState`, `AuthRepository`, `MemberRepository`, `ChapterRepository`, `TopicRepository`, `EventRepository`, `RsvpRepository`, `CheckInRepository`; README gains a Repositories section.
- Single-item reads return `Flow<DomainResult<T>>` (missing item → `NotFound`); list reads return `Flow<List<T>>`, with their errors surfacing through `refresh()`; `observeRsvp` returns `Flow<Rsvp>`.
- Writes are `suspend` and return `DomainResult` (including `continueAsGuest` and `signOut`); return types follow the contract: `rsvp`/`cancelRsvp` → `Rsvp`, `updateProfile` → `Member`, `undoLastCheckIn` → `CheckInResult`, `searchMembers` → one-shot `DomainResult<List<Member>>`.
- NOTE (reviewer): `setHomeChapter`, `followChapter`, `unfollowChapter` and `setMyTopics` return `DomainResult<Unit>` while the contract endpoints return the updated `Member`; fine if the observe flows carry the new state, but worth confirming.
- NOTE (reviewer): README intro says community, talks and notifications interfaces "follow in Task 11"; Task 11 should remove that.
- Tokens: ~112k (implementer 86k, review 26k).

### Task 11: Repository interfaces for community, talks and notifications
- Added `repository/`: `JobRepository` (with `JobFilters`: `workModes`, `topics: Set<TopicId>`, `featuredOnly`, all defaulted), `ConnectionRepository`, `TalkSubmissionRepository`, `NotificationRepository`. The README lists all 11 repositories and no longer says "follow in Task 11".
- `observeMyCode`/`resetMyCode` return the QR payload as `DomainResult<String>` (the contract's payload is only proposed). `observeConnectionState` is `Flow<DomainResult<ConnectionState>>`. Writes return the updated model (`saveDraft`, `submit`; `invitePanelist` → `PanelInvite`).
- `observeSavedJobIds` returns `Flow<List<JobId>>` to match the other list reads. A blank `query` in `observeJobs` means no text search. Contract pagination isn't modelled.
- `DomainError` has no Conflict case, so the contract's conflict cases (already connected, already invited) map to `Unknown`, as in Task 10.
- NOTE (reviewer): `observeJobs` keeps the backend's order. The contract's pagination wording doesn't contradict this.
- NOTE (reviewer): the `submit` KDoc says it fails with `Validation` before any network call, and the contract says the backend returns `VALIDATION_FAILED`. Both map to `Validation`, so they're consistent.
- Tokens: ~97k (implementer 75k, review 22k).

### Task 12: Page people, events and attendance list reads
- Added `androidx.paging:paging-common` 3.5.3 (latest stable; its module metadata includes iosArm64 and iosSimulatorArm64) as `core/domain`'s third dependency, and `result/DomainException.kt`.
- `EventRepository.observeEvents`, `CheckInRepository.observeRecentCheckIns` and `MemberRepository.searchMembers` now return `Flow<PagingData<T>>` (`searchMembers` is no longer `suspend` or `DomainResult`). `ChapterRepository`, `TopicRepository` and `observeSessions` gained KDoc saying why they aren't paged.
- Contract: the events list and recent check-ins endpoints now use cursor pagination, with a changelog line. Member search already did.
- README: the dependency rule names paging-common; it lists `DomainException` and has a paged-reads note.
- NOTE (reviewer): `docs/api/contract.md:128`: the searchMembers **Open:** about "Flow or one-shot suspend" is stale now that it's a paged Flow.
- NOTE (reviewer): the README paged-reads bullet already names the Task 13 lists.
- NOTE: the build touched `iosApp/.../iosApp.xcscheme` (Xcode noise); it was left out of the commit and restored.
- Tokens: ~100k (implementer 77k, review 23k).

### Task 13: Page community, talks and notifications list reads
- `JobRepository.observeJobs`, `ConnectionRepository.observeConnections`, `TalkSubmissionRepository.observeMySubmissions` and `NotificationRepository.observeNotifications` now return `Flow<PagingData<T>>`, with Task 12's KDoc wording; `observeSavedJobIds` stays `Flow<List<JobId>>`.
- Contract: `GET /v1/me/talk-submissions` now uses cursor pagination, with a changelog line; jobs, connections and notifications already did. Also removed the stale searchMembers **Open:** from Task 12.
- README unchanged: no new public declarations, and its paged-reads bullet already covered these lists.
- NOTE (reviewer): `./kotlin test -m domain` wasn't run; the change is only to interface signatures, and the build passes.
- Tokens: ~88k (implementer 68k, review 19k).

### Task 14: CappedList, MemberSummary, ProfileUpdate and related objects on Member
- Added `common/CappedList.kt` (new `common` package), `people/MemberSummary.kt`, `people/ProfileUpdate.kt` and `CappedListTest`.
- `Member` now holds `homeChapter: Chapter`, `followedChapters: CappedList<Chapter>` and `topics: CappedList<Topic>`. No existing code or test built a `Member`, so nothing else changed.
- `MemberRepository.updateProfile` takes `ProfileUpdate`; `TopicRepository.observeMyTopics()` added (bounded, not paged).
- Contract: a "Related objects" conventions row, `GET /v1/me/topics`, a `PUT /v1/me` row naming `ProfileUpdate`, and changelog lines. The **Open:** on `topicIds` vs `topics` (including `followedChapterIds`) is removed.
- NOTE (reviewer): the contract's payloads still use `homeChapterId`, `followedChapterIds` and `topicIds`, as the "payloads keep IDs" rule intends.
- Tokens: ~108k (implementer 83k, review 24k).

### Task 15: Related objects on Event, Job, Connection and TalkSubmission
- `Event.goingCount` is replaced by `attendees: CappedList<MemberSummary>`, and `seatStatus` reads `attendees.totalCount`. `Event.init` keeps only `capacity >= 0`; the negative-count test still passes through `CappedList`'s `init`.
- `Job.topics` → `CappedList<Topic>`, `Featured(sponsor: Sponsor)`, `TalkSubmission.topics` → `List<Topic>`, and `Connection.member` and `PanelInvite.member` → `MemberSummary`. Existing tests keep their cases, with one test added: seats left come from `totalCount`, not the loaded items.
- Contract: added `GET /v1/events/{eventId}/attendees` (cursor-paginated `MemberSummary`), marked **Open:**, with no repository method yet. The event payload keeps `goingCount`. The `Connection` and `PanelInvite` examples now nest the `MemberSummary` shape instead of a full `Member`, with changelog lines.
- NOTE (reviewer): the `MemberSummary` nesting in those two payloads is consistent with R14, since they already nested a member. A stricter "payloads keep IDs" reading would use `memberId`, so the maintainer should confirm the shape.
- Tokens: ~113k (implementer 91k, review 22k).

### Task 16: Full Member in connection and panel invite replies
- Contract only: the `Connection` and `PanelInvite` examples (connections list, connect by code, invite panelist, panelists in talk submission replies) now nest the full `Member` payload (`homeChapterId`, `followedChapterIds`, `topicIds`, `joinedOn` and the rest). Requests stay ID-only (`memberId`, `qrPayload`).
- The Community and Talks sections each gained a sentence stating the full-`Member` rule. The new changelog line gives the Room offline-profile reason, says it supersedes the Task 15 `MemberSummary` payload line (kept as history), and says the domain models are unchanged.
- NOTE (reviewer): PASS. The changelog line first omitted the "domain models are unchanged" sentence and read as contradicting the Task 15 line. A fix round added both sentences.
- Tokens: ~127k (implementer 66k, review 18k, fix round 43k).

### Task 17: Conflict and Forbidden errors, write KDoc and idempotent writes
- `DomainError` gains `Forbidden` and `Conflict(reason: String?)`. No exhaustive `when` over it exists, so nothing else changed.
- KDoc: every `CheckInRepository` function names `Forbidden`. `Conflict` replaces `Unknown` for clashes on RSVP, connect, `submit`, `invitePanelist` and `saveDraft` of a non-draft. `undoLastCheckIn` with nothing to undo is now `Conflict`, not `NotFound`. The chapter and topic writes say the updated `Member` is emitted by `observeMe()`. `TalkSubmission.level` KDoc covers drafts. No signature changes.
- Contract: 403 → `Forbidden` and 409 → `Conflict` in the error table. The 403 → `Unknown` **Open:** is replaced by a **Decided:** line. An Idempotency subsection covers the seven endpoints, with an **Open:** on key retention, plus a changelog line. Version stays `v0.1, draft`. README lists both errors.
- NOTE (reviewer): no 409 on check-in or cancel RSVP is correct, since the task lists none for them.
- Tokens: ~113k (implementer 89k, review 24k).

### Task 18: Remove commas from core/ui test names
- Renamed three tests so their names have no commas (Kotlin/Native): `BottomSheetTest.kt:11` (`no primary shows no actions even with a secondary`), `ToastTest.kt:51` (`… gradient and the brand's on-gradient icon`), `ToastTest.kt:59` (`success and celebrate confirm but error rejects and info and warning are silent`). Bodies unchanged.
- The renames were already in the working tree before the run; the implementer verified them and ran the full build.
- Tokens: ~64k (implementer 50k, review 14k).

### Task 19: Online events, multi-day event day, job closing and doors-open check
- Added `events/EventLocation.kt` (`InPerson(venue)`, `Online(joinUrl)`) and `rules/JobClosing.kt` (`jobStatus`, file named to avoid clashing with the `JobStatus` type). `Event.venue` → `location`, `capacity` → `Int?`, and `init` requires `doorsOpenAt <= startsAt`.
- `seatStatus` returns `SeatStatus.Unlimited` for null capacity; the existing capacity-0 case is still Full. `isEventDay` spans the EAT dates from `startsAt` to `endsAt` inclusive.
- KDoc on `observeTicket` and `checkIn` covers online events (`NotFound`, `Conflict`). Contract: `location` with an `IN_PERSON`/`ONLINE` discriminator, nullable `capacity`, the same online rules on those endpoints, an offline check-in Planned areas row (**Open:**), and a changelog line dated 2026-10-23. README lists the new declarations.
- NOTE (reviewer): lint rests on the implementer's run. The reviewer's search for `Event` uses outside `core/domain` failed; a coordinator `git grep` for `.venue` and `Event` imports outside `core/domain` found none.
- Tokens: ~141k (implementer 112k, review 29k).

### Task 20: List order and guest access in KDoc and contract
- KDoc in all 11 repository files: every function (55) has a `Guest:` line and every list read (14) names its order in its Emits paragraph. Flows that can't carry an error say what a guest gets instead: `observeSavedJobIds` and `observeMyTopics` emit an empty list, `observeUnreadCount` emits 0, `observeRsvp` emits `NotResponded`. Paged and `Flow<DomainResult>` reads fail with `Unauthorized`.
- Contract: each endpoint is marked Public, Token or Public (auth flow); chapters, topics and the chapter events list no longer list `UNAUTHORIZED`; each list endpoint states its order (the open attendees endpoint says it has none yet); the Conventions Auth row and changelog are updated. The version stays `v0.1, draft`.
- Decision to confirm: guest `JobRepository.refresh()` refreshes public postings only.
- NOTE (reviewer): `TalkSubmission` has no changed-at field, so the backend must define "most recently changed first". Consider an **Open:** line in the contract for the backend to confirm.
- NOTE (reviewer): guest `refresh()` matches the spec's "jobs are public" and "saved IDs fail for a guest" rules.
- Tokens: ~136k (implementer 108k, review 27k).

## Deviations from spec

- R13 / R6: the contract's `Member` payload carries `topicIds` instead of full `topics`. Flagged **Open:** in the contract. Task 5 made the domain model match: `Member.topics` is `List<TopicId>` (R6 names the field but not its element type).
- R4 / Task 2: EAT helpers extend `kotlin.time.Instant`, not `kotlinx.datetime.Instant`, which is deprecated in kotlinx-datetime 0.8.0.
