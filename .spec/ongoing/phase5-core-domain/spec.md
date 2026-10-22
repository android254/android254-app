# Phase 5: Specification

Package root: `ke.kotlinke.android254.core.domain`. Fields below are the minimum; Figma links in sub-issues #26–#29 are the reference if a screen shows something missing.

## Requirements

### R1. Pure `core/domain` module
- `core/domain` is a `kmp/lib` for android, iosArm64 and iosSimulatorArm64, listed in `project.yaml`.
- Its only dependencies are kotlinx-datetime, kotlinx-coroutines-core and androidx paging-common, declared in `libs.versions.toml`. No Compose, Ktor, Room or serialization.
- Every public type has KDoc.
- **Check:** `core/domain/module.yaml` has exactly those three dependencies; `./kotlin build` passes.

### R2. Typed IDs (#24)
- Value classes wrapping a `String`: `MemberId`, `ChapterId`, `TopicId`, `EventId`, `SessionId`, `SpeakerId`, `VenueId`, `SponsorId`, `TicketId`, `JobId`, `TalkSubmissionId`, `NotificationId`.
- **Check:** they compile as `@JvmInline value class`; `EventId("a")` can't be passed where `MemberId` is expected.

### R3. Money in KES (#24)
- `Money(cents: Long)`, `Money.ofShillings(Long)`, `plus`, `compareTo`, and `toDisplayString()`: `"KES 1,500"` for whole shillings, `"KES 1,500.50"` otherwise, `"KES 0"` for zero, thousands separated by commas, a leading minus for negatives.
- **Check:** `MoneyTest` asserts those strings, including 999, 1,000, 1,000,000 and 50 cents.

### R4. EAT time (#24)
- `Eat` is the `Africa/Nairobi` `TimeZone`. `Instant.toEatDate()` and `Instant.toEatDateTime()` convert to EAT.
- **Check:** a test asserts that 20:59:59 UTC is the same EAT date and 21:00:00 UTC is the next one.

### R5. DomainError and DomainResult (#25)
- `DomainError` is sealed: `Network`, `Unauthorized`, `Forbidden` (signed in but not allowed, e.g. a non-organiser checking people in), `NotFound`, `Conflict(reason: String?)` (the write clashes with the server's current state), `Validation(field: String?, reason: String)`, `Unknown(message: String?)`.
- `DomainResult<out T>` is `Success(value)` or `Failure(error)`, with `map`, `onSuccess`, `onFailure` and `getOrNull`.
- `DomainException(error: DomainError)` is the `Throwable` that carries a `DomainError` where an API needs one (Paging's `LoadState.Error`).
- **Check:** `DomainResultTest` asserts that `map` transforms only `Success`, `getOrNull` returns null on `Failure`, and each callback runs only for its case.

### R6. People and topics (#26)
- `Chapter`: id, name, city, `kind` (City or Online), memberCount.
- `Topic`: id, name. `TrendingTopic`: topic, count.
- `Member`: id, displayName, githubHandle, avatarUrl?, headline?, bio?, homeChapter (`Chapter`), followedChapters (`CappedList<Chapter>`), topics (`CappedList<Topic>`), links (`ProfileLink`: type GitHub, LinkedIn, X, Website or Other, and url), openToWork, joinedOn (`LocalDate`).
- `MemberSummary`: id, displayName, githubHandle, avatarUrl?. Used wherever a member is shown in a list or row.
- `Member.initials` isn't added; `core/ui`'s `initialsOf` already does it.
- **Check:** the models compile with those fields; README lists them.

### R7. Meetups (#27)
- `Venue`: id, name, address, directions?, `wifi: WifiInfo?` (network, password), mapUrl?.
- `Sponsor`: id, name, logoUrl, websiteUrl?, description?. `EventSponsor`: sponsor and `role` (Host or Support).
- `Speaker`: id, name, headline?, company?, avatarUrl?, bio?, memberId?.
- `Session`: id, eventId, title, description, `format` (Talk, Panel, Workshop, Lightning, Break), startsAt, endsAt, speakers, room?, `poll: LivePoll?` (sponsor: Sponsor?, isOpen).
- `Event`: id, chapterId, title, description, startsAt, endsAt, doorsOpenAt, `location` (`EventLocation` sealed: `InPerson(venue)` or `Online(joinUrl)`), `capacity: Int?` (null means no limit), attendees (`CappedList<MemberSummary>`, whose `totalCount` is the going count), sessionCount, `status` (Scheduled or Cancelled), sponsors (`List<EventSponsor>`), coverImageUrl?.
- **Check:** the models compile; `Event` and `Session` reject `endsAt` before `startsAt`, and `Event` rejects `doorsOpenAt` after `startsAt` (`require`), asserted in a test.

### R8. Attendance (#28)
- `RsvpStatus` is sealed: `NotResponded`, `Going`, `Waitlisted(position: Int)`, `Cancelled`. `Rsvp`: eventId, status, updatedAt.
- `Ticket`: id, eventId, attendeeName, `entryType` (General, Speaker, Organiser, Sponsor, Volunteer), hall, floor, qrPayload, shortCode (exactly 6 uppercase letters or digits, enforced).
- `CheckInResult` is sealed: `CheckedIn(attendeeName, entryType, at)`, `AlreadyCheckedIn(attendeeName, firstCheckedInAt)`, `NotOnList(scannedCode)`.
- `CheckInSummary`: eventId, checkedIn, capacity, and `stillToArrive` (capacity − checkedIn, never below 0).
- An `Online` event takes RSVPs but has no ticket or check-in: `observeTicket` emits `NotFound` and `checkIn` fails with `Conflict`.
- **Check:** tests assert the short-code validation and `stillToArrive`; no state in these types is expressed as null.

### R9. Community and other (#29)
- `SalaryRange(min: Money, max: Money)`, with min ≤ max enforced.
- `Job`: id, title, company, companyLogoUrl?, location, `workMode` (Onsite, Remote, Hybrid), `placement` (Standard, or Featured with a `Sponsor`), salaryRange?, `status` (Open or Closed), postedAt, closesAt?, applyUrl, description, topics (`CappedList<Topic>`). A Featured job without a salary range is rejected.
- `Connection`: member (`MemberSummary`), connectedAt. `ConnectionState`: NotConnected or Connected(since).
- `TalkSubmission`: id, title, `format` (Talk or Panel), abstract, outline, `level?` (Beginner, Intermediate, Advanced; null in a draft until chosen), topics (`List<Topic>`, complete because the form edits them), priorSpeaking, isFirstTimeSpeaker, materialLinks, panelists (`PanelInvite`: member (`MemberSummary`), `status` Pending, Accepted, Declined or Expired), and `status` sealed: `Draft(lastSavedAt)`, `Submitted(at)`, `Accepted`, `Declined`. `missingFields()` returns the `TalkField`s required before submitting (title, abstract, outline, level, at least one topic; at least one panelist for a Panel).
- `Notification`: id, `type` (TalkAccepted, MeetupReminder, MentorAssigned, RecordingAvailable, TrendingTopic, WaitlistPromoted, General), title, body, createdAt, isRead, `target` sealed: `Event(id)`, `Session(eventId, sessionId)`, `TalkSubmission(id)`, `Job(id)`, `Member(id)`, `Topic(id)`, `None`.
- **Check:** tests assert the Featured-job rule, `SalaryRange` ordering and `missingFields()` for an empty draft, a complete talk and a panel with no panelists.

### R10. Domain rules (#31)
- `seatStatus(event)`: `Unlimited` when capacity is null, otherwise `Available(seatsLeft)`, `FewLeft(seatsLeft)` when seats left are below 15% of capacity, `Full` at 0 (the event goes to waitlist). Exactly 15% is Available.
- `eventPhase(event, now)` and `sessionPhase(session, now)`: Upcoming before start, Live from start until end, Ended from end. A Cancelled event is `Cancelled`.
- `isEventDay(event, now)`: true when `now` falls on any EAT date from the event's start date to its end date.
- `jobStatus(job, now)`: `Closed` when `job.status` is Closed or `now` is at or after `closesAt`, otherwise `Open`.
- **Check:** `DomainRulesTest` covers 15% exactly, just under 15%, 1 seat, 0 seats, no capacity, the start and end instants, 23:59:59 / 00:00:00 EAT around a one-day and a two-day event, and `jobStatus` before, at and after `closesAt`, with no `closesAt` and when already Closed.

### R11. Repository interfaces (#30)
- One interface per area: `AuthRepository`, `MemberRepository`, `ChapterRepository`, `TopicRepository`, `EventRepository`, `RsvpRepository` (RSVPs and tickets), `CheckInRepository`, `JobRepository`, `ConnectionRepository`, `TalkSubmissionRepository`, `NotificationRepository`.
- Reads return `Flow`; a read of one item by ID returns `Flow<DomainResult<T>>` so a missing item is `NotFound`, not null. Writes and `refresh` are `suspend` and return `DomainResult`. Each member's KDoc says what it emits or returns, including when it emits cached data and which `DomainError`s it can fail with.
- Unbounded lists are paged with Paging 3 and return `Flow<PagingData<T>>`: events, member search, recent check-ins, jobs, connections, my talk submissions and notifications. A paged read fails through `LoadState.Error` holding a `DomainException`. Bounded lists (chapters, topics, trending topics, an event's sessions, saved job IDs) stay `Flow<List<T>>`, and their KDoc says why.
- Chapter and topic writes (`setHomeChapter`, `followChapter`, `unfollowChapter`, `setMyTopics`) return `DomainResult<Unit>`: the backend replies with the updated `Member`, which `core/data` stores, and `observeMe()` emits it. Organiser-only calls name `Forbidden`; writes that can clash with server state name `Conflict`.
- Every list read's KDoc states its order, and the contract's endpoint uses the same one. Every function's KDoc states guest access: public reads (events, sessions, chapters, topics, trending, jobs) work as `Guest`; writes and reads of "my" data fail with `Unauthorized`.
- **Check:** the interfaces compile, each function has KDoc with an "Emits" or "Returns" line, and exactly the reads listed above return `Flow<PagingData<T>>`.

### R12. Catalogue README
- `core/domain/README.md` lists every public type, rule and repository, one line each, grouped like the packages, plus the dependency rule and how to add a model.
- **Check:** every public top-level declaration in `core/domain/src` appears in the README.

### R13. Draft API contract (#32)
- `docs/api/contract.md`, with a version line (`v0.1, draft`) and a changelog section.
- The auth flow: GitHub OAuth through the backend, token exchange, refresh, and sign-out.
- Per repository area: endpoints (method, path), request and response JSON shapes derived from the models, pagination and sort order, whether the endpoint is public (no token), and error responses mapped to `DomainError`.
- A "Planned areas" section listing each backend need that has no domain model yet (push tokens and notification settings, meetup ratings and speaker feedback, live poll votes, community content, the sponsors directory and booth sharing, sponsored challenges, badges, mentorship, privacy settings, Open to work and the public profile, job role insights, account deletion, sponsor impact reports, offline check-in: a guest-list download and check-in sync). Each gets rough endpoints, the feature phase that will define it, and an **Open:** marker; no payloads.
- Conventions: ISO-8601 UTC instants, money as integer cents with a currency field, IDs as strings, enums as `SCREAMING_SNAKE_CASE`, 403 → `Forbidden` and 409 → `Conflict`, and an `Idempotency-Key` header (a UUID reused on retries) on writes that change state on the server, so a retry over a bad venue network never applies twice.
- The version stays `v0.1, draft` until the phase's PR merges; changes before then are changelog lines under v0.1.
- **Check:** every R11 area and every R6–R9 model has a section; every planned area above has a line; README and roadmap link to the doc.
### R14. Related objects for display (review 2)
- Models hold the related objects a screen displays, not their IDs. `core/data` joins them from Room, which is the single source of truth, so this is for display and not accuracy.
- `CappedList<out T>(items: List<T>, totalCount: Int)` holds the first items of a relation and its full size, plus `remaining` (totalCount − items.size). `init` requires `totalCount >= items.size`. `core/data` chooses the cap per read; for example, the events page needs at least 5 attendees.
- `totalCount` is the relation's full size and is always read from Room: a count of the stored link rows when the payload carries every related ID, or a count column saved from the parent payload when the app stores only a preview (for `Event.attendees`, the event's `goingCount`).
- Edit screens read complete lists, and writes take input types, never a capped display model: `updateProfile` takes `ProfileUpdate`, and the topic picker reads `observeMyTopics()`.
- IDs stay for links from a child back to its parent (`Session.eventId`, `Rsvp.eventId`, `Ticket.eventId`, `CheckInSummary.eventId`), for `Event.chapterId` and `Speaker.memberId`, and in `NotificationTarget`.
- The contract keeps IDs in payloads; nesting is a domain concern. Exception: a reply that introduces a member the app may not have stored (`Connection`, `PanelInvite`) carries the full `Member`, so later reads of that member from Room work offline. Requests stay ID-only.
- **Check:** a test asserts `CappedList` rejects `totalCount` below `items.size` and computes `remaining`; `seatStatus` reads `attendees.totalCount` and `DomainRulesTest` still passes.

## Non-Functional Requirements

- **NF1. Tests:** `kotlin.test` in `core/domain/test/`, asserting results only, with no mocking library. Test names contain no commas (Kotlin/Native). `./kotlin test -m domain` passes.
- **NF2. Lint:** `scripts/lint.sh` reports no violations.
