# core/testing

`core/testing` holds the test doubles for the domain: `Fixtures`, the sample data, and the in-memory fake repositories that
seed from it. Tests and previews use it directly, and `shared` binds the fakes at runtime until each real repository
lands. Nothing here talks to the network or to storage.

## Dependency rule

`core/testing` depends only on `core/domain`, kotlinx-coroutines-core, kotlinx-datetime and paging-common (declared in
`build.gradle.kts`). Its test libraries (`kotlinx-coroutines-test` and `paging-testing`) sit under `commonTest.dependencies`. No Koin,
Compose or other test library goes in `dependencies`, so tests, previews and app code can all use it.

## Seeding a fake

Every fake takes its starting data as constructor parameters, defaulting to `Fixtures`. Pass your own lists to test an
edge case, or pass `FakeSession(AuthDomain.Guest)` to test guest behaviour.

## Simulating conditions

`FakeConditions` is the switchboard every fake reads. Its `FakeConditionsState` sets:

- `latency`: how long each read, write and page load waits before answering.
- `readFailure` / `writeFailure`: a `DomainError` every read or write reports, or null for none.
- `offline`: writes fail with `DomainError.Network`, and reads keep serving what they hold.
- `pageSize`: how many items each page load serves (default 50).

Pass one instance to the fakes and call `set` on it at any time. Open reads pick up the change at once, and paged lists
on their next load. Use `FakeConditions(FakeConditionsState(...))` to start in a condition. `FakeConditions.state` is the
current `FakeConditionsState`, as a `StateFlow`.

- Slow: `FakeConditionsState(latency = 500.milliseconds)`.
- Failing: `FakeConditionsState(readFailure = DomainError.Network)`, or `writeFailure` for writes only.
- Offline: `FakeConditionsState(offline = true)`, which keeps cached reads working.
- Offline with no cache: `FakeConditionsState(offline = true, readFailure = DomainError.Network)`, which fails reads too.

## Switching to real

`shared/src/di/RepositoryModule.kt` holds `repositoryModule`, with one line per repository. To switch one to the real
implementation, change its line there. The other bindings stay as they are.

## fixtures

- `ke.kotlinke.android254.core.testing.fixtures.Fixtures`: the sample data object, with the lists and named values below.
- `Fixtures.chapters`: every chapter, in app order: Nairobi and Online.
- `Fixtures.severalChapters`: chapters in several cities, for tests of picking between them.
- `Fixtures.nairobi`: the Nairobi chapter, the default home chapter.
- `Fixtures.mombasa`, `kisumu` and `kampala`: cities that are only in `severalChapters`. Android254 doesn't meet there.
- `Fixtures.online`: the online chapter, with no city.
- `Fixtures.topics`: every topic, in app order.
- `Fixtures.compose`: the Jetpack Compose topic.
- `Fixtures.kotlinMultiplatform`: the Kotlin Multiplatform topic.
- `Fixtures.kotlin`: the Kotlin topic.
- `Fixtures.testing`: the testing topic.
- `Fixtures.architecture`: the architecture topic.
- `Fixtures.androidTv`: the Android TV topic.
- `Fixtures.gradle`: the Gradle topic.
- `Fixtures.aiOnDevice`: the AI on device topic.
- `Fixtures.trendingTopics`: topics trending in the Nairobi chapter.
- `Fixtures.members`: every member, with `me` first.
- `Fixtures.me`: the signed-in member, the default session.
- `Fixtures.brian`: a Nairobi member who is looking for work.
- `Fixtures.faith`: a Nairobi member who works on shared Kotlin code.
- `Fixtures.kevin`: a Nairobi member who is looking for work.
- `Fixtures.zawadi`: an online member with no tags.
- `Fixtures.amani`: a Nairobi GDE and mentor (accepts mentees), sharing Compose and KMP with `me`.
- `Fixtures.wanjiku`: a Nairobi KMP specialist.
- `Fixtures.mercy`: a Nairobi writer.
- `Fixtures.achieng`: a Nairobi mentor (accepts mentees).
- `Fixtures.kevinMutua`: a Nairobi speaker.
- `Fixtures.gdeTag`, `mentorTag`, `speakerTag`, `kmpSpecialistTag`, `writerTag`: the member tags. `brian` and `faith` are speakers, and `faith` is also a mentor.
- `Fixtures.amaniUpcomingTalk` and `Fixtures.amaniPastTalk`: Amani's talks at the January 2027 meetup and in October 2026. `Fixtures.memberTalks` holds them by member ID.
- `Fixtures.networkLinks`: which members know each other. The brian-kevin link only shows once both are connected.
- `Fixtures.techHub`: the Westlands Tech Hub venue, with guest Wi-Fi.
- `Fixtures.communityHall`: the Kilimani Community Hall venue.
- `Fixtures.studyRoom`: the Ngong Road study room venue.
- `Fixtures.venues`: every venue.
- `Fixtures.amina`: a speaker who is not a member.
- `Fixtures.faithSpeaker`: a speaker linked to the member `faith`.
- `Fixtures.joseph`: a speaker who is not a member, with no company.
- `Fixtures.speakers`: every speaker.
- `Fixtures.savannaCloud`: the sponsor that hosts the January meetup.
- `Fixtures.pwaniLabs`: the sponsor that supports events.
- `Fixtures.sponsors`: every sponsor.
- `Fixtures.meetup`: the 23 January 2027 Nairobi meetup, in person, with few seats left.
- `Fixtures.fullEvent`: the March 2027 testing night, which is full.
- `Fixtures.openEvent`: the February 2027 study night, with no capacity limit.
- `Fixtures.onlineEvent`: the online Compose testing clinic.
- `Fixtures.pastEvent`: the November 2026 Nairobi meetup, which has ended.
- `Fixtures.cancelledEvent`: the February 2027 Nairobi meetup, which was cancelled.
- `Fixtures.events`: every event.
- `Fixtures.openingTalk`: the opening talk at the January meetup.
- `Fixtures.teaBreak`: the tea break at the January meetup.
- `Fixtures.testingPanel`: the testing panel at the January meetup.
- `Fixtures.onDeviceTalk`: the closing talk at the January meetup.
- `Fixtures.meetupSessions`: the January meetup's schedule, in start order.
- `Fixtures.meTicket`: the signed-in member's ticket for the January meetup.
- `Fixtures.brianTicket`: Brian's ticket for the January meetup.
- `Fixtures.tickets`: every ticket.
- `Fixtures.savannaJob`: a featured hybrid Android lead role at Twiga Cloud Services, with a salary range.
- `Fixtures.pwaniJob`: a featured remote Kotlin Multiplatform role at Pwani Studio, with a salary range.
- `Fixtures.kilimaniJob`: a standard onsite Android role, with no salary given.
- `Fixtures.dhowJob`: a standard remote backend role written in Kotlin.
- `Fixtures.mwanzoJob`: a standard hybrid build role in Mombasa, with a salary range.
- `Fixtures.closedJob`: a Compose role whose closing time has passed.
- `Fixtures.jobs`: every job, featured listings first.
- `Fixtures.connections`: the signed-in member's connections, each with a fixture member.
- `Fixtures.meCode`: the QR payload that identifies the signed-in member.
- `Fixtures.memberCodes`: the QR payload for each member, keyed by member ID.
- `Fixtures.draftTalk`: a talk draft with no level and no outline, so it can't be submitted yet.
- `Fixtures.submittedPanel`: a submitted testing panel with one accepted panelist.
- `Fixtures.acceptedTalk`: a talk the organisers have accepted, with no slot.
- `Fixtures.submittedTalk`: a full session submitted on 3 December 2026.
- `Fixtures.declinedTalk`: a declined lightning talk.
- `Fixtures.scheduledTalk`: an accepted talk with a slot on the 23 February 2027 meetup at 18:30 EAT, "Main hall, iHub Nairobi".
- `Fixtures.talkSubmissions`: every talk submission.
- `Fixtures.openTalkMonths`: the months a talk can be for, January to October 2027.
- `Fixtures.meetupReminder`: an unread reminder for the January meetup, targeting the event.
- `Fixtures.waitlistPromoted`: a read notice that a seat opened at the testing night, targeting the event.
- `Fixtures.talkAcceptedNotice`: an unread notice that a talk was accepted, targeting the submission.
- `Fixtures.connectionNotice`: a read notice about a new connection, targeting the member.
- `Fixtures.notifications`: every notification, newest first.

## session

- `ke.kotlinke.android254.core.testing.session.FakeSession`: the viewer's session, shared by the fakes that have guest rules.
- `FakeSession.state`: the current `AuthDomain`, as a `StateFlow`.
- `FakeSession.signedInMemberId`: the signed-in member's ID, or null when signed out or a guest.
- `FakeSession.set(state)`: replaces the viewer's `AuthDomain`.

## analytics

- `ke.kotlinke.android254.core.testing.analytics.RecordingAnalytics`: an `Analytics` that keeps every call in order, so ViewModel tests assert on the events they log.
- `RecordingAnalytics.calls`: every `Call.Track(event, properties)` and `Call.Screen(name, properties)` so far, oldest first.

## connectivity

- `ke.kotlinke.android254.core.testing.connectivity.FakeConnectivityMonitor(initial = true)`: an in-memory `ConnectivityMonitor`. `isOnline` emits the current state on collect, then each change, and `set(online)` changes it. Setting the same value twice emits once.

## fakes

- `ke.kotlinke.android254.core.testing.fakes.FakeSyncManager(initialSyncing = false)`: an in-memory `SyncManager`. `isSyncing` emits the current state on collect, then each change, and `set(syncing)` changes it. `syncRequests` counts the `requestSync()` calls.
- `ke.kotlinke.android254.core.testing.fakes.FakeAuthRepository`: the in-memory auth repository, which moves the shared `FakeSession`.
- `FakeAuthRepository.auth`: the viewer's `AuthDomain`, mirrored from `FakeSession`.
- `FakeAuthRepository.githubSignInUrl()`: a fixed GitHub sign-in URL.
- `FakeAuthRepository.completeGithubSignIn(code)`: signs in as `Fixtures.me` for a non-blank code, and fails with `Validation` for a blank one.
- `FakeAuthRepository.continueAsGuest()`: sets the viewer to `Guest`.
- `FakeSavedSessionRepository(saved, conditions)`: the in-memory `SavedSessionRepository`. `savedSessionIds` mirrors a `MutableStateFlow`, and `setSaved` runs under the `FakeConditions` write rules, so an injected `writeFailure` returns the failure and leaves the set unchanged.
- `FakeThemeRepository(theme, conditions)`: the in-memory `ThemeRepository`. `setTheme` runs under the `FakeConditions` write rules.
- `FakeAuthRepository.signOut()`: sets the viewer to `SignedOut`.
- `FakeAccountRepository(session, conditions)`: `deleteAccount()` sets the viewer to `SignedOut`, and fails with `Unauthorized` for a guest.
- `ke.kotlinke.android254.core.testing.fakes.FakeMemberRepository`: the in-memory member repository, which follows the shared `FakeSession`.
- `FakeMemberRepository.observeMe()`: the signed-in member, or `Unauthorized` for a guest or signed-out viewer.
- `FakeMemberRepository.observeMember(id)`: a member by ID, `NotFound` for an unknown ID and `Unauthorized` for a guest.
- `FakeMemberRepository.searchMembers(query)`: members whose name or handle contains the query, ignoring case, A to Z, as paged data.
- `FakeMemberRepository.updateProfile(update)`: saves the editable profile fields of the signed-in member and returns the result.
- `ke.kotlinke.android254.core.testing.fakes.FakeBlockRepository`: blocks and unblocks fixture members in memory, newest first. `blocked` lists the IDs in the order they were blocked.
- `ke.kotlinke.android254.core.testing.fakes.FakeManagedEventRepository`: an organiser's meetups in memory, starting from `OrganiserFixtures.managedEvents` (one upcoming, one draft, one past, one cancelled). `current` is what's saved now. The same request key creates one meetup, a copy keeps the poster, and `remove` gives `Conflict` once anyone is going.
- `ke.kotlinke.android254.core.testing.fakes.FakeOrganiserChoicesRepository`: the team and venues an organiser picks from, from `OrganiserFixtures`.
- `FakeMemberRepository.setPhoto(jpeg)` / `removePhoto()`: give the signed-in member an own-photo address, or no photo. `Unauthorized` for a guest.
- `FakeMemberRepository.refresh()`: `Success` for the signed-in member, `Unauthorized` for a guest.
- `FakeMemberRepository.observeDirectory(query, tag, openToWork)`: everyone but the viewer as paged data, filtered by name, handle or topic name (case-insensitive), tag ID and open to work, most shared topics first, then name. A guest gets a load error holding `Unauthorized`.
- `FakeMemberRepository.observeSuggestions()`: up to 10 members who aren't connected, read through the injected `connectedIds` (defaults to the fixture connections). Empty for a guest.
- `FakeMemberRepository.observeTalks(id)`: the member's talks from `talks` (defaults to `Fixtures.memberTalks`), newest first. Empty for a guest.
- `FakeMemberRepository.requestMentorship(id)`: `NotFound`, `Validation` (doesn't accept mentees), `Conflict` (already requested) or `Unauthorized` for a guest, otherwise `Success` and the request is remembered.
- `ke.kotlinke.android254.core.testing.fakes.FakeChapterRepository`: the in-memory chapter repository, which follows the shared `FakeSession`.
- `FakeChapterRepository.observeChapters()`: every chapter, sorted by name.
- `FakeChapterRepository.observeHomeChapter()`: the home chapter, `Unauthorized` for a guest and `NotFound` when none is set.
- `FakeChapterRepository.setHomeChapter(id)`, `followChapter(id)` and `unfollowChapter(id)`: save the change, `NotFound` for an unknown chapter and `Unauthorized` for a guest.
- `FakeChapterRepository.refresh()`: `Success`.
- `ke.kotlinke.android254.core.testing.fakes.FakeTopicRepository`: the in-memory topic repository, which follows the shared `FakeSession`.
- `FakeTopicRepository.observeTopics()`: every topic, sorted by name.
- `FakeTopicRepository.observeMyTopics()`: the signed-in member's topics, or an empty list for a guest.
- `FakeTopicRepository.observeTrending(chapterId)`: the trending topics for the Nairobi chapter, highest count first, and an empty list for any other chapter.
- `FakeTopicRepository.setMyTopics(ids)`: replaces the selection, `Validation` (`field` is `topicIds`) for an unknown topic and `Unauthorized` for a guest.

- `ke.kotlinke.android254.core.testing.fakes.FakeEventRepository`: the in-memory event repository. Every read is public.
- `FakeEventRepository.observeEvents(chapterId, from, to)`: the chapter's events that start on an EAT date from `from` to `to` inclusive, ordered by start then ID. Empty for none or on a read failure.
- `FakeEventRepository.observeEvent(id)` and `observeSession(id)`: the event or session, `NotFound` for an unknown ID.
- `FakeEventRepository.observeNextEvent(chapterId)`: the chapter's earliest scheduled event that hadn't ended when the flow was collected (the `clock` parameter, read once per collection, as the real repository does), or null.
- `FakeEventRepository.observeSessions(eventId)`: the event's sessions in start order, empty for none.
- `FakeEventRepository.refresh(chapterId)`: `Success` for a known chapter, `NotFound` for one the repository does not know (the `chapters` parameter, defaulting to `Fixtures.chapters`).
- `FakeEventRepository.refreshEvent(id)`: `Success(true)` for a known event, `NotFound` for an unknown one, and the conditions' failure when offline.
- `FakeEventRepository.removeEvent(id)`: removes the event mid-test, so `observeEvent` and `refreshEvent` report `NotFound` for it from then on, as when organisers delete it.
- `FakeEventRepository.addEvent(event)`: adds an event mid-test, so `observeEvents` emits again and `observeEvent` and `refreshEvent` find it.
- `FakeEventRepository.syncWith(synchronizer)`: always `true`. It doesn't use the synchronizer.
- `ke.kotlinke.android254.core.testing.fakes.FakeRsvpRepository`: the in-memory RSVP repository, which follows the shared `FakeSession`.
- `FakeRsvpRepository.observeRsvp(eventId)`: the viewer's RSVP, `NotResponded` for a guest or when there is none.
- `FakeRsvpRepository.rsvp(eventId)`: sets the RSVP to going and issues a ticket for an in-person event. On a full event it sets `Waitlisted(position = 1)` and issues no ticket. `Conflict` when the viewer is already going or waitlisted, `Validation` for a cancelled event, `NotFound` for an unknown event and `Unauthorized` for a guest.
- `FakeRsvpRepository.refreshRsvp(eventId)`: returns the server's RSVP. Under the `WaitlistPromoted` scenario, a waitlisted RSVP comes back `Going` and gets its ticket on the first refresh, and stays going after that. `Network` while offline, which leaves the RSVP waitlisted.
- `FakeRsvpRepository.cancelRsvp(eventId)`: sets the RSVP to cancelled, `NotFound` for an unknown event and `Unauthorized` for a guest.
- `FakeRsvpRepository.observeTicket(eventId)`: the ticket while the viewer is going to an in-person event, `NotFound` otherwise and `Unauthorized` for a guest. A going RSVP to an in-person event issues the ticket, keeping any ticket already seeded.
- `ke.kotlinke.android254.core.testing.fakes.FakeCheckInRepository`: the in-memory door check-in repository, which follows the shared `FakeSession`. Only `organiserIds` (default `Fixtures.me`) may check people in.
- `FakeCheckInRepository.checkIn(eventId, qrPayloadOrCode)`: `CheckedIn` the first time a ticket is scanned, `AlreadyCheckedIn` after that and `NotOnList` for an unknown code. `Forbidden` for a non-organiser, `Unauthorized` for a guest, `NotFound` for an unknown event, `Conflict` for an online event and `Validation` for a malformed code.
- `FakeCheckInRepository.undoLastCheckIn(eventId)`: returns and removes the last check-in, `Conflict` when there is none.
- `FakeCheckInRepository.observeSummary(eventId)` and `observeRecentCheckIns(eventId)`: reflect the check-ins, newest first, as paged data.
- `ke.kotlinke.android254.core.testing.fakes.FakeJobRepository`: the in-memory job repository. Job postings are public; saved jobs need a signed-in viewer.
- `FakeJobRepository.observeJobs(query, filters)`: postings whose title or company contains the query, ignoring case, narrowed by work mode, topic and featured flag. Featured first, then newest `postedAt`, as paged data.
- `FakeJobRepository.observeJob(id)`: the job, `NotFound` for an unknown ID.
- `FakeJobRepository.observeSavedJobIds()`: the saved IDs, or an empty list for a guest.
- `FakeJobRepository.setSaved(id, saved)`: saves or unsaves a job, `Unauthorized` for a guest and `NotFound` for an unknown job.
- `FakeJobRepository.refresh()`: `Success`.
- `ke.kotlinke.android254.core.testing.fakes.FakeConnectionRepository`: the in-memory connection repository, which follows the shared `FakeSession`. Connections and the connection code belong to the signed-in member.
- `FakeConnectionRepository.observeConnections()`: the connections, newest `connectedAt` first, as paged data. A guest gets a load error holding `Unauthorized`.
- `FakeConnectionRepository.observeConnectionState(memberId)`: `Connected` or `NotConnected`, `NotFound` for an unknown member and `Unauthorized` for a guest.
- `FakeConnectionRepository.connectByCode(qrPayload)`: connects to the member whose current code matches. `NotFound` for an unknown code, `Validation` for a malformed or own code, `Conflict` when already connected and `Unauthorized` for a guest.
- `FakeConnectionRepository.removeConnection(memberId)`: removes the connection, `NotFound` when there is none.
- `FakeConnectionRepository.connect(memberId)`: connects by ID. `NotFound`, `Validation` for the viewer's own ID, `Conflict` when already connected and `Unauthorized` for a guest. `observeConnectionState` then emits `Connected`.
- `FakeConnectionRepository.observeNetwork()`: counts, members (most shared topics first) and links derived from the current connections. Links whose ends aren't both connected are left out. `Unauthorized` for a guest.
- `FakeConnectionRepository.observeMyCode()` and `resetMyCode()`: the viewer's code. A reset replaces it, and the old code stops matching anyone.
- `ke.kotlinke.android254.core.testing.fakes.FakeTalkSubmissionRepository`: the in-memory talk and panel repository, which follows the shared `FakeSession`. Since a submission has no author, the paged list holds every seeded submission, and a guest gets a load error holding `Unauthorized`.
- `FakeTalkSubmissionRepository.observeSubmission(id)`: the submission, `NotFound` for an unknown ID and `Unauthorized` for a guest.
- `FakeTalkSubmissionRepository.saveDraft(submission)`: stores the submission as a draft, giving it a new ID when the given one is unknown. `Conflict` once the submission has been submitted.
- `FakeTalkSubmissionRepository.saveChanges(submission)` / `discardChange(id)`: edit a submitted talk (`editedAt` is the fake's `clock`, `Conflict` when not submitted) and restore its server version. `editError` rejects every `saveChanges`, keeping the edit with `sync = Failed(error)`.
- `FakeTalkSubmissionRepository.openMonths()`: the `openMonths` passed to the constructor (`Fixtures.openTalkMonths` by default), and `Unauthorized` for a guest. Saving a talk with a different `preferredMonth` that isn't open, or submitting one whose month isn't open, is `Validation` on `preferredMonth`.
- `FakeTalkSubmissionRepository.submit(id)`: `Validation` (`field` is the first missing field) while a field is missing, `Conflict` for a submission that is no longer a draft, and otherwise sets it to submitted.
- `FakeTalkSubmissionRepository.delete(id)`: removes the talk, or `Conflict` when it is accepted.
- `FakeTalkSubmissionRepository.invitePanelist(id, memberId)` and `leavePanel(id)`: change the panelists. An invite needs a panel and a known member, and `Conflict` for a member already on the panel. Leaving removes the viewer, and `NotFound` when they are not on the panel.
- `ke.kotlinke.android254.core.testing.fakes.FakeNotificationRepository`: the in-memory notification repository, which follows the shared `FakeSession`. The paged list is newest first, and a guest gets a load error holding `Unauthorized`.
- `FakeNotificationRepository.observeUnreadCount()`: the unread count, `0` for a guest.
- `FakeNotificationRepository.markRead(id)`: `NotFound` for an unknown ID. `markAllRead()` marks every notification read. `refresh()` is `Success`. Writes are `Unauthorized` for a guest.
- `ke.kotlinke.android254.core.testing.fakes.FakeCalendarService`: the in-memory `CalendarService`. `added` lists each event passed to `addEvent`, in order, and `addEvent` returns `Success(true)`. Set `failWith` to a `DomainError` to make `addEvent` return `Failure(failWith)` and record nothing.
- `ke.kotlinke.android254.core.testing.fakes.FakeAppVersionReader`: the in-memory `AppVersionReader`. `readVersionName` returns the version passed to the constructor ("0.1.0" by default). Set `failWith` to a `DomainError` to make it return `Failure(failWith)`.
- `ke.kotlinke.android254.core.testing.fakes.FakeLegalLinksReader`: the in-memory `LegalLinksReader`. `readLegalLinks` returns the links passed to the constructor (example.com pages by default). Set `failWith` to a `DomainError` to make it return `Failure(failWith)`.
- `ke.kotlinke.android254.core.testing.fakes.FakeClipboardService`: the in-memory `ClipboardService`. `copied` lists each text passed to `copyText`, in order, and `copyText` returns `Success(true)`. Set `failWith` to a `DomainError` to make `copyText` return `Failure(failWith)` and record nothing.
- `ke.kotlinke.android254.core.testing.fakes.FakeVibrationService`: the in-memory `VibrationService`. `played` lists each pattern passed to `vibrate`, in order, and `vibrate` returns `Success(true)`. Set `failWith` to a `DomainError` to make `vibrate` return `Failure(failWith)` and record nothing.
