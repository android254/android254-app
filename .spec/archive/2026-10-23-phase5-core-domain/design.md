# Phase 5: Design

### Domain stays pure, with two dependencies
**Decision:** `core/domain` depends only on kotlinx-datetime and kotlinx-coroutines-core (for `Flow`). It has no kotlinx.serialization annotations.
**Why:** The roadmap says pure Kotlin. Serialization shapes belong to DTOs in `core/network`, and only `core/data` maps between them.
**Tradeoff:** Every model needs a DTO and a mapper later. That cost buys a contract that can change without touching the domain.

### Typed IDs are value classes
**Decision:** Each entity gets its own `@JvmInline value class XId(val value: String)`.
**Why:** It stops passing an `EventId` where a `MemberId` is expected, at no runtime cost.
**Tradeoff:** Callers wrap and unwrap strings at the edges (mappers, navigation keys).

### Money is minor units in KES
**Decision:** `Money(val cents: Long)` is always KES. `Money.ofShillings(Long)` builds it, and `toDisplayString()` gives `"KES 1,500"` (whole shillings) or `"KES 1,500.50"`.
**Why:** The app only deals in KES, and integer cents avoid floating-point errors. One display string keeps every screen consistent.
**Tradeoff:** A second currency would need a breaking change. The display string isn't localised; `sw` formatting can wrap it later in the UI layer.

### Time is `Instant` plus one EAT zone
**Decision:** Models store `kotlin.time.Instant`. `Eat` is `TimeZone.of("Africa/Nairobi")`, and helpers convert to EAT dates. Rules take `now: Instant` as a parameter instead of reading a clock.
**Why:** Instants are unambiguous for the backend. Passing `now` keeps rules pure and makes boundary tests (midnight EAT) trivial.
**Tradeoff:** Callers supply `now`, typically from an injected `Clock` in the ViewModel.

### Writes return `DomainResult`, reads return `Flow`
**Decision:** `DomainResult<out T>` is a sealed type, `Success(value)` or `Failure(error: DomainError)`, with `map`, `onSuccess`, `onFailure` and `getOrNull`. Repository reads return `Flow<T>`; writes and refreshes are `suspend` and return `DomainResult`.
**Why:** `kotlin.Result` carries a `Throwable`, not a `DomainError`, so callers would cast. The roadmap's data flow is offline-first, which suits observed reads plus an explicit `refresh()`.
**Tradeoff:** One more type to learn; the helpers keep it short to use.

### States are sealed types, never nulls with meaning
**Decision:** Every state with more than "present or absent" is a sealed type or enum: `RsvpStatus` (NotResponded, Going, Waitlisted, Cancelled), `CheckInResult`, `NotificationTarget` (including `None`), `TalkSubmissionStatus`, `JobStatus`. A nullable field only ever means "not provided" (e.g. an avatar URL).
**Why:** Issue #28 asks for it, and UI code can `when` over every state.
**Tradeoff:** `RsvpStatus.NotResponded` is a fourth state beyond the issue's three, added so "no RSVP" isn't a null.

### Time-based state is a rule, not a stored field
**Decision:** `Event.status` stores only what the backend decides (Scheduled, Cancelled). Upcoming / live / ended for events and sessions, seat status and event day are pure functions of the model and `now`.
**Why:** A stored phase goes stale offline; computed phases stay right on event day without a refresh.
**Tradeoff:** The backend and app must agree on start and end instants, which the contract pins down.

### A catalogue README in the module
**Decision:** `core/domain/README.md` lists every public type, rule and repository with one line each, and is updated in the same commit as any change, like `core/ui/README.md`.
**Why:** The user asked for everything to be easy to reuse; the catalogue is where contributors look before adding a model.
**Tradeoff:** It has to be kept in step by hand; reviewers check it.

### Contract first, one PR
**Decision:** The draft API contract (#32) is written first, from the models and repository functions in `spec.md`, so it can go to the backend team on 23 Oct. Later tasks that change a model update the contract in the same commit with a changelog line. The whole phase ships as one PR that closes #23 and #24–#32.
**Why:** The contract has a fixed date, while the code doesn't, and the spec already pins the shapes down.
**Tradeoff:** The code may drift from v0.1 while it's built; the same-commit rule keeps the doc honest, and the backend sees the changes in its review.

### Contract covers modelled areas in full, the rest as planned areas (2026-10-22)
**Decision:** R13's contract gives full endpoints, payloads, responses and errors only for areas with domain models (R6–R11). Other backend needs are listed under "Planned areas" with rough endpoints and **Open:**, and each feature phase's first sub-issue defines their payloads.
**Why:** #32 derives the contract from the domain models and asks features to confirm or extend their sections. The backend team still sees the whole surface for planning, without us inventing shapes for unmodelled features before the 23 Oct deadline.
**Tradeoff:** The backend can't build the planned areas from this doc yet; each one waits for its feature phase.

### Unbounded list reads are paged with Paging 3 (2026-10-22)
**Decision:** `core/domain` adds `androidx.paging:paging-common` (KMP, pure Kotlin) as a third dependency. Unbounded list reads return `Flow<PagingData<T>>` (R11); `core/data` will back them with Room's `PagingSource` and a `RemoteMediator`. Bounded lists stay `Flow<List<T>>`. Paged failures arrive as `LoadState.Error(DomainException(error))` (R5). This replaces the two-dependency rule in "Domain stays pure" (R1).
**Why:** Maintainer review 1: lists come from Room and should be paged, preferably with Paging 3. Putting `PagingData` in the interfaces means `core/data` and the features don't need an adapter layer, and Paging 3 supports every target this module builds.
**Tradeoff:** The domain is no longer just kotlinx. Fakes in `core/testing` build `PagingData.from(list)`. Callers that need a whole bounded list read it directly. Ticked Tasks 2, 4, 10 and 11 keep their text; Tasks 12 and 13 do the rework.

### Models hold related objects for display; the contract keeps IDs (2026-10-22)
**Decision:** Domain models hold the related objects a screen shows (R14): `Member.homeChapter`, `followedChapters` and `topics`; `Event.attendees`; `Job.topics` and its Featured `Sponsor`; `TalkSubmission.topics`. Capped relations use `CappedList<T>`, which holds the first items and the total count. Lists and rows use `MemberSummary`, not `Member`. `Event.goingCount` becomes `attendees.totalCount`. Contract payloads keep IDs, and `core/data` joins them from Room. Links from a child back to its parent, `Event.chapterId`, `Speaker.memberId` and `NotificationTarget` stay IDs.
**Why:** Maintainer review 2. Reads are offline-first from a relational database, so the relations can be joined locally; nesting serves display, not accuracy. Nesting in the API would assume the UI reads from the network. `CappedList` avoids repeating a list-plus-count pair on every model. It isn't called `Preview` because that would clash with Compose's `@Preview` in UI files.
**Tradeoff:** `core/data` writes a join and a count query per relation, and fakes build nested objects. Settles the `topicIds` vs `topics` deviation (R6/R13): the contract stays with IDs. Ticked Tasks 5, 6, 8 and 9 keep their text, and Tasks 14 and 15 do the rework. Ticked Task 11 needs no change; Task 14 revises Task 10 (see the next entry).

### Capped counts are read from Room; edits use complete reads and input types (2026-10-22)
**Decision:** `totalCount` is the relation's full size and is always read from Room: a count of the stored link rows when the payload carries every related ID, or a count column saved from the parent payload when the app stores only a preview (for `Event.attendees`, the event's `goingCount`). The backend needs no new count fields today, because attendees are the only relation stored as a preview and the event already carries `goingCount`. A future preview-only relation needs a count field in its parent payload. Edit flows don't use capped display models (R11, R14): `updateProfile` takes `ProfileUpdate`, and `TopicRepository.observeMyTopics()` returns the complete list. Notes for `core/data`: Room's `@Relation` can't apply a limit, so previews need queries with a limit or a preview table filled during sync. Chapters and topics sync before the members that point to them, so non-null joins never come back empty.
**Why:** Maintainer agreed after review 2. Counting local attendee rows would undercount and break `seatStatus` (R10). Saving a capped `Member` would drop topics. Reading every count from Room keeps the UI offline-first.
**Tradeoff:** One more input type and one more read. `core/data` owns sync order and the queries with a limit. Open: whether the attendee preview has to respect privacy settings; if it does, the visible avatars and `totalCount` can differ.

### Replies that introduce a member carry the full Member (2026-10-22)
**Decision:** Contract replies for `Connection` and `PanelInvite` nest the full `Member`, and requests stay ID-only (R13, R14). `core/data` stores the member in Room. The domain still exposes `MemberSummary` on these models.
**Why:** Every read comes from Room, including `observeMember(id)`. Connections and co-panelists are often members the app has never stored, so with only a summary their profile would show nothing offline. Connecting happens at the venue, where the network is worst.
**Tradeoff:** Bigger replies on the paged connections list and in submissions with panels. Reverses Task 15's `MemberSummary` contract examples; ticked Task 15 keeps its text, and Task 16 does the rework.

### Conflict and Forbidden errors, idempotent writes (2026-10-22)
**Decision:** `DomainError` gains `Forbidden` and `Conflict(reason)`, mapped from 403 and 409 (R5, R13). Writes that change state on the server send an `Idempotency-Key`, and the backend replays the first response for a repeated key. Chapter and topic writes keep returning `DomainResult<Unit>`, and the `Member` the backend replies with reaches the UI through `observeMe()` (R11). `TalkSubmission.level` is nullable while the talk is a draft, and `missingFields()` reports it (R9).
**Why:** Phase discussion. Without these, a non-organiser scan showed as `Unknown`, clashes (submitting twice, inviting an existing panelist) had no error, and retries at the venue could check someone in twice. Returning `Unit` keeps Room as the only source the UI reads from.
**Tradeoff:** The backend has to store keys (retention is **Open:**). `updateProfile` still returns `Member` (ticked Task 14), so writes aren't uniform. Ticked Tasks 1 and 4 are revised by Task 17. Ticked Tasks 8, 10–15 need no change: their text stays valid and Task 17 only adds KDoc and contract lines.

### Contract stays v0.1 until merged (2026-10-22)
**Decision:** `docs/api/contract.md` stays `v0.1, draft` through this phase, and changes are changelog lines under v0.1.
**Why:** The contract hasn't gone to the backend team yet; it's shared only after the PR merges.
**Tradeoff:** The changelog records in-phase churn that the backend team never saw as a separate version.

### Online events, multi-day event day and time-based job closing (2026-10-22)
**Decision:** `Event.location` is `InPerson(venue)` or `Online(joinUrl)`, `capacity` is nullable (no limit), and `seatStatus` gains `Unlimited` (R7, R10). `Event` requires `doorsOpenAt <= startsAt`. `isEventDay` is true on every EAT date from start to end. `jobStatus(job, now)` closes a job once `closesAt` has passed. Offline check-in is out of scope and listed as a planned area in the contract (R13).
**Why:** Phase discussion. Online chapters had no way to hold an online event, and capacity 0 read as Full. Day two of a conference wasn't "event day". A stored job status goes stale offline, which breaks "time-based state is a rule".
**Tradeoff:** `SeatStatus` has a fourth case and callers `when` over it. Check-in stays in-person only, and `CheckInSummary.capacity` stays `Int`. Ticked Tasks 6, 9 and 15 are revised by Task 19; ticked Task 8 needs no change (`Job` keeps its fields).

### List order, guest access and online attendance (2026-10-22)
**Decision:** Each list read fixes its order in KDoc and the contract (R11, R13), and each function states whether a guest can call it. Online events take RSVPs but have no ticket or check-in (R8). Input limits are left to feature phases.
**Why:** Phase discussion. Cursor pagination and Room's paging need one agreed order, guest mode had no stated rules, and `EventLocation.Online` raised the question of tickets.
**Tradeoff:** Changing an order later is a contract change. Ticked Tasks 7, 10–13 need no change; Tasks 19 and 20 add the KDoc and contract lines.
