# core/domain

`core/domain` holds the Android254 domain: the models, the typed IDs, the rules and the repository interfaces that the features and the data layer share. It's pure Kotlin, so it compiles for Android, iosArm64 and iosSimulatorArm64.

Packages, all under `ke.kotlinke.android254.core.domain`: `ids`, `time`, `money`, `common`, `result`, `people`, `events`, `attendance`, `community`, `talks`, `notifications`, `connectivity`, `sync`, `analytics` and `rules`. The `repository` package holds the repository interfaces, listed below.

## Dependency rule

`core/domain` depends only on `kotlinx-datetime`, `kotlinx-coroutines-core` and `paging-common` (declared in `build.gradle.kts`). Paging is used only for the `PagingData` type in paged reads. No Compose, Ktor, Room or serialization, and no network or storage code. Features and the data layer depend on it, never the other way round.

## Adding a model

- Use sealed types instead of nullable states, so each state is a case with its own data (e.g. `RsvpStatus.Waitlisted(position)`).
- Every public type and function gets KDoc.
- Add one line for it to this README, under its package.
- Put behaviour in the package's own file and cover it with a test in `test/`.

## IDs (`ids`)

Each ID is a `@JvmInline value class` wrapping a `String`, so an `EventId` can't be passed where a `MemberId` is expected.

- `MemberId`, `ChapterId`, `TopicId`, `EventId`, `SessionId`, `SpeakerId`, `VenueId`, `SponsorId`, `TicketId`, `JobId`, `TagId`, `TalkSubmissionId`, `NotificationId`.

## Time (`time`)

- `Eat`: the `Africa/Nairobi` `TimeZone`.
- `Instant.toEatDate()`: the calendar date in EAT.
- `Instant.toEatDateTime()`: the date and wall-clock time in EAT.

Dates and times are grouped in EAT whatever the device's zone is, so an event at 21:00 UTC belongs to the next day.

## Common (`common`)

- `CappedList<T>`: a related list with only the first few items loaded, with `items` and `totalCount`. `remaining` is `totalCount` less the items loaded. A `totalCount` below `items.size` throws. `core/data` picks the cap for each read, and `totalCount` always comes from Room.
- `SyncStatus`: sealed, `Synced`, `Pending` or `Failed(error)`, whether a change made on this device has reached the server.

## Money (`money`)

- `Money(cents: Long)`: an amount of Kenyan shillings in cents, so sums never drift. Negative amounts are allowed. Comparable.
- `Money.ofShillings(shillings: Long)`: creates an amount from whole shillings.
- `Money.plus(other)`: adds two amounts.
- `Money.toDisplayString()`: `KES 1,500`, `KES 1,500.50`, `KES 0`, or `-KES 1,500` for negatives. It's built by hand, not with a platform formatter, so iOS and Android print the same text.

## Results (`result`)

- `DomainError`: why an operation failed. `Network`, `Unauthorized`, `Forbidden` (signed in but not allowed), `NotFound` (objects), `Conflict(reason: String?)` (the write clashes with server state), `Validation(field: String?, reason: String)` and `Unknown(message: String?)`.
- `DomainException(error)`: a `Throwable` carrying a `DomainError`, for APIs that only accept exceptions, such as Paging's `LoadState.Error`.
- `DomainResult<out T>`: `Success(value)` or `Failure(error)`.
- `map`: transforms a `Success` value; a `Failure` passes through unchanged.
- `onSuccess` and `onFailure`: run their callback only for their case, and return the same result.
- `getOrNull`: the value of a `Success`, or null for a `Failure`.

## People (`people`)

- `Member`: a person in the community, with `id`, `displayName`, `githubHandle`, `avatarUrl?`, `headline?`, `bio?`, `homeChapter` (`Chapter?`, null until a home chapter is set), `followedChapters` (`CappedList<Chapter>`), `topics` (`CappedList<Topic>`), `links`, `tags` (`List<MemberTag>`), `acceptsMentees`, `openToWork`, and `joinedOn` (`LocalDate`, EAT).
- `MemberSummary`: the part of a `Member` that lists need, with `id`, `displayName`, `githubHandle`, `avatarUrl?` and `tags`.
- `ProfileUpdate`: the editable profile fields, with `displayName`, `headline?`, `bio?`, `links` and `openToWork`.
- `ProfileLink`: a link on a profile, with `type` and `url`.
- `MemberTag`: an open, server-defined label on a member, with `id` (`TagId`) and `label`. Not an enum.
- `MemberTalk`: an accepted talk a member gives, with `sessionId`, `eventId`, `title`, `eventTitle`, `startsAt` and `minutes`.
- `sharedTopics(member, myTopics)`: the member's topics whose ID is in `myTopics`, in the member's order.
- `ProfileLinkType`: `GitHub`, `LinkedIn`, `X`, `Website` or `Other`.
- `Chapter`: a city or online community, with `id`, `name`, `city?` (null for online chapters), `kind` and `memberCount`.
- `ChapterKind`: `City` or `Online`.
- `Topic`: an interest, with `id` and `name`.
- `TrendingTopic`: a `Topic` with how often it came up, as `topic` and `count`.

## Events (`events`)

- `Event`: a meetup, with `id`, `chapterId`, `title`, `description`, `startsAt`, `endsAt`, `doorsOpenAt`, `location` (`EventLocation`), `capacity?` (null means no limit), `attendees` (`CappedList<MemberSummary>`, whose `totalCount` is the going count), `sessionCount`, `status`, `sponsors` (`EventSponsor` list) and `coverImageUrl?`. `endsAt` before `startsAt`, `doorsOpenAt` after `startsAt`, or a negative `capacity`, throws.
- `EventLocation`: sealed, `InPerson(venue)` or `Online(joinUrl)`. An `Online` event has no ticket and no door check-in.
- `EventStatus`: `Scheduled` or `Cancelled`.
- `Session`: a schedule item, with `id`, `eventId`, `title`, `description`, `format`, `startsAt`, `endsAt`, `speakers`, `room?`, `poll?` (`LivePoll`), `topics` (`Topic` list), `takeaways` (`SessionTakeawayDomain` list) and `resources` (`SessionResourceDomain` list). The last three default to empty. `endsAt` before `startsAt` throws.
- `SessionFormat`: `Talk`, `Panel`, `Workshop`, `Lightning` or `Break`.
- `SessionTakeawayDomain`: something a session teaches, with `title` and `description?`.
- `SessionResourceDomain`: a session's resource, with `kind` (`SessionResourceKindDomain`: `Slides`, `DemoRepo` or `Recording`), `url?` (null means not ready) and `detail?`.
- `LivePoll`: a poll during a session, with `sponsor?` (`Sponsor`) and `isOpen`.
- `Speaker`: a presenter, with `id`, `name`, `headline?`, `company?`, `avatarUrl?`, `bio?`, `memberId?` and `tag?`.
- `Venue`: where an event is held, with `id`, `name`, `address`, `directions?`, `wifi?` and `mapUrl?`.
- `WifiInfo`: a venue's guest Wi-Fi, with `network` and `password`.
- `Sponsor`: a supporting company, with `id`, `name`, `logoUrl`, `websiteUrl?` and `description?`.
- `EventSponsor`: a `Sponsor` with its `role` at an event.
- `SponsorRole`: `Host` or `Support`.

## Attendance (`attendance`)

- `Rsvp`: a member's RSVP, with `eventId`, `status` and `updatedAt`.
- `RsvpStatus`: sealed, `NotResponded`, `Going`, `Waitlisted(position)` or `Cancelled`.
- `Ticket`: an entry ticket, with `id`, `eventId`, `attendeeName`, `entryType`, `hall`, `floor`, `qrPayload` and `shortCode`. A `shortCode` that isn't exactly six uppercase letters or digits throws.
- `EntryType`: `General`, `Speaker`, `Organiser`, `Sponsor` or `Volunteer`.
- `CheckInResult`: sealed, `CheckedIn(attendeeName, entryType, at)`, `AlreadyCheckedIn(attendeeName, firstCheckedInAt)` or `NotOnList(scannedCode)`.
- `CheckInSummary`: `eventId`, `checkedIn` and `capacity` (nullable: `null` means no limit), with `stillToArrive` (capacity minus checked in, never below 0; `null` when `capacity` is `null`).

## Community (`community`)

- `Job`: a job posting, with `id`, `title`, `company`, `companyLogoUrl?`, `location`, `workMode`, `placement`, `salaryRange?`, `status`, `postedAt`, `closesAt?`, `applyUrl`, `description` and `topics` (`CappedList<Topic>`). A `Featured` placement without a `salaryRange` throws.
- `WorkMode`: `Onsite`, `Remote` or `Hybrid`.
- `JobStatus`: `Open` or `Closed`.
- `JobPlacement`: sealed, `Standard` or `Featured(sponsor)`, with the `Sponsor` who paid.
- `SalaryRange`: `min` and `max` as `Money`. A `min` above `max` throws.
- `Connection`: a connected member, with `member` (`MemberSummary`) and `connectedAt`.
- `ConnectionState`: sealed, `NotConnected` or `Connected(since)`.
- `Network`: the viewer's developer network, with `connectionCount`, `sharedTopicCount`, `members` (`NetworkMember`, most shared first) and `links` (`NetworkLink`).
- `NetworkMember`: a connection in the network, with `member` (`MemberSummary`) and `sharedTopics`.
- `NetworkLink`: two connections who know each other, with `a` and `b` (`MemberId`).

## Talks (`talks`)

- `TalkSubmission`: a talk or panel proposal, with `id`, `title`, `format`, `abstract`, `outline`, `level?`, `topics` (`List<Topic>`), `priorSpeaking`, `isFirstTimeSpeaker`, `materialLinks`, `panelists`, `status`, and `sync` (`SyncStatus`, default `Synced`). `missingFields()` returns the `TalkField`s still needed before submitting; blank strings count as missing.
- `TalkSubmissionStatus`: `Draft(lastSavedAt)`, `Submitted(at, editedAt = null)`, `Accepted(submittedAt, slot = null)` or `Declined(submittedAt)`.
- `TalkSlotDomain` (in `talks/models`): where an accepted talk is scheduled, with `eventId`, `sessionId`, `eventTitle`, `startsAt` and `venueName`.
- `TalkFormat`: `Talk` or `Panel`.
- `TalkLevel`: `Beginner`, `Intermediate` or `Advanced`.
- `TalkField`: `Title`, `Abstract`, `Outline`, `Level`, `Topics` or `Panelists`.
- `PanelInvite`: an invitation, with `member` (`MemberSummary`) and `status`.
- `PanelInviteStatus`: `Pending`, `Accepted`, `Declined` or `Expired`.
- `TalkSubmissionStatus`: sealed, `Draft(lastSavedAt)`, `Submitted(at)`, `Accepted` or `Declined`.

## Notifications (`notifications`)

- `Notification`: a message, with `id`, `type`, `title`, `body`, `createdAt`, `isRead` and `target`.
- `NotificationType`: `TalkAccepted`, `MeetupReminder`, `MentorAssigned`, `RecordingAvailable`, `TrendingTopic`, `WaitlistPromoted` or `General`.
- `NotificationTarget`: sealed, `Event(id)`, `Session(eventId, sessionId)`, `TalkSubmission(id)`, `Job(id)`, `Member(id)`, `Topic(id)` or `None`.

## Connectivity (`connectivity`)

- `ConnectivityMonitor`: whether the device is online. `isOnline: Flow<Boolean>` emits the current state on collect, then each change, without repeats.

## Auth (`auth`)

- `AuthRepository`: sign-in and sign-out. Exposes `auth`, `githubSignInUrl()`, `completeGithubSignIn(code)`, `continueAsGuest()` and `signOut()`. GitHub sign-in uses PKCE; a guest is an anonymous Supabase session.
- `AccountRepository` (package `account`): `deleteAccount()` deletes the signed-in member's account for good, then signs out and clears their data from the device. A failure changes nothing on the device. It fails with `Unauthorized` for a guest.
- `models/AuthDomain`: sealed, `SignedOut`, `Guest` or `SignedIn(memberId)`.

## Legal (`legal`)

- `LegalLinksReader`: `readLegalLinks()` gives the addresses of the terms, code of conduct and privacy policy as `models/LegalLinksDomain`. It fails with `NotFound` when the build has no website address. Implemented in `shared`.

## Repositories (`repository`)

- `MemberRepository`: the signed-in member and other members. `observeMe()`, `observeMember(id)`, `searchMembers(query)` (paged), `observeDirectory(query, tag, openToWork)` (paged), `observeSuggestions()`, `observeTalks(id)`, `requestMentorship(id)`, `updateProfile(update)`, `setPhoto(jpeg)`, `removePhoto()` (back to the GitHub photo) and `refresh()`. `Member.hasOwnPhoto()` tells whether the photo is one the member chose.
- `BlockRepository` (package `safety`): `block(memberId)`, `blockedMembers()`, `unblock(memberId)` (someone who isn't blocked counts as done) and `knownBlockedIds`, who the app knows is blocked since sign-in, so lists can leave them out before they reload.
- `ManagedEventRepository` (package `organiser`): the meetups the signed-in organiser runs. `events()`, `event(id)`, `create(form, requestKey)`, `update(id, form)`, `publish(id)`, `cancel(id)`, `remove(id)` (only when nobody is going), `announce(id)` (once per meetup), `setPoster(id, jpeg)`, `removePoster(id)` and `calendarFeedUrl()`. `ManagedEventDomain.stageAt(now)`, `canEdit(now)`, `canAnnounce(now)`, `canCancel(now)` and `canRemove()` say what a screen may offer.
- `OrganiserChoicesRepository` (package `organiser`): what the meetup form offers. `team()` (every organiser) and `venues()`.
- `ChapterRepository`: chapters and the viewer's home and followed chapters. `observeChapters()`, `observeHomeChapter()`, `setHomeChapter(id)`, `followChapter(id)`, `unfollowChapter(id)` and `refresh()`.
- `TopicRepository`: topics and trending topics. `observeTopics()`, `observeMyTopics()`, `observeTrending(chapterId)` and `setMyTopics(ids)`.
- Paged reads (`observeRecentCheckIns`, `searchMembers`, and the community, talks and notifications lists) return `Flow<PagingData<T>>`. Their failures arrive as `LoadState.Error` holding a `DomainException`. Other list reads return `Flow<List<T>>`, and their KDoc says why they aren't paged.
- `EventRepository : Syncable`: events and sessions. `observeEvents(chapterId, from, to)`, `observeEvent(id)`, `observeSessions(eventId)`, `observeSession(id)`, `refresh(chapterId)` and `syncWith(synchronizer)` (inherited from `Syncable`).
- `RsvpRepository`: the viewer's RSVP and ticket. `observeRsvp(eventId)`, `rsvp(eventId)`, `cancelRsvp(eventId)` and `observeTicket(eventId)`.
- `CheckInRepository`: door check-in for organisers. `checkIn(eventId, qrPayloadOrCode)`, `undoLastCheckIn(eventId)`, `observeSummary(eventId)` and `observeRecentCheckIns(eventId)` (paged).
- `JobRepository`: job postings and saved jobs. `observeJobs(query, filters)`, `observeJob(id)`, `observeSavedJobIds()`, `setSaved(id, saved)` and `refresh()`.
- `SavedSessionRepository`: the sessions saved on this device. `savedSessionIds` emits the saved `SessionId`s and `setSaved(id, saved)` adds or removes one, returning `Success(true)` once stored.
- `ThemeRepository`: the theme chosen on this device. `theme` emits a `ThemeDomain` (`System`, `Light` or `Dark`), and `setTheme(theme)` returns `Success(true)` once stored.
- `JobFilters`: the work modes, topics and featured flag a job search is narrowed by.
- `ConnectionRepository`: the viewer's connections and own connection code. `observeConnections()`, `observeConnectionState(memberId)`, `connectByCode(qrPayload)`, `connect(memberId)`, `observeNetwork()`, `removeConnection(memberId)`, `observeMyCode()` and `resetMyCode()`.
- `TalkSubmissionRepository`: talk and panel proposals. `observeMySubmissions()`, `openMonths()` (the months a talk can be for), `observeSubmission(id)`, `startSubmission(id)`, `reuseAsDraft(id)` (copies a talk into a new draft without panelists), `saveDraft(submission)`, `submit(id)`, `saveChanges(submission)` (edits a submitted talk until it is accepted or declined), `discardChange(id)` (takes the server's version), `delete(id)` (any talk that isn't accepted), `invitePanelist(id, memberId)` and `leavePanel(id)`.
- `NotificationRepository`: the viewer's notifications. `observeNotifications()`, `observeUnreadCount()`, `markRead(id)`, `markAllRead()` and `refresh()`.

## Sync (`sync`)

- `Syncable`: a model that brings its local copy up to date. `syncWith(synchronizer)` returns true on success and must not throw.
- `Synchronizer`: runs syncs. `inTransaction(block)` runs its block as one unit of local writes. `Syncable.sync()` runs a `Syncable` through it. Syncs don't run concurrently.
- `SyncManager`: lets features read whether a sync is running and ask for one. `isSyncing: Flow<Boolean>` emits the current state on collect, then each change, without repeats. `requestSync()` starts a sync without waiting for it, and a platform with no background work ignores it.

## Analytics (`analytics`)

- `Analytics`: records named events with `track(event, properties)` and screen views with `screen(name, properties)`. Properties are a `Map<String, Any>` that defaults to empty. Implementations live in the platform layers; properties must never hold personal data.

## Rules (`rules`)

- `SeatStatus`: sealed, `Available(seatsLeft)`, `FewLeft(seatsLeft)`, `Full` or `Unlimited` (an event with no capacity).
- `seatStatus(event)`: `Unlimited` when there is no capacity. Otherwise seats left are capacity minus going, never below 0. `Full` at 0, `FewLeft` when seats left are below 15% of capacity (integer maths, so exactly 15% is `Available`).
- `Phase`: `Upcoming`, `Live`, `Ended` or `Cancelled`.
- `eventPhase(event, now)`: `Cancelled` for a cancelled event; otherwise `Upcoming` before the start, `Live` from the start up to the end, and `Ended` from the end.
- `sessionPhase(session, now)`: `Upcoming`, `Live` or `Ended` by the same rule as events. A session is never `Cancelled`.
- `isEventDay(event, now)`: true when `now` falls on any EAT date from the event's start date to its end date, inclusive.
- `jobStatus(job, now)`: `Closed` when the job's status is `Closed` or `now` is at or after `closesAt`, otherwise `Open`.
