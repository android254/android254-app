# core/local

`core/local` is Android254's on-device storage: a Room database (bundled SQLite driver in production), DataStore
preferences, and secure storage backed by Keystore on Android and Keychain on iOS. It's a Kotlin Multiplatform library
for android, iosArm64 and iosSimulatorArm64.

It depends on Room, SQLite, DataStore, okio, Paging, kotlinx-coroutines, kotlinx-datetime and `koin-core` only. It has
**no dependency on other `core/...` modules** (no `project(":core:...")` in `build.gradle.kts`), so entities mirror the domain and
network models by field, not by import.

## Public API

### database

- `InstantConverter`: Room type converter that stores `kotlin.time.Instant` as epoch milliseconds.
- `InstantConverter.fromInstant(value)`: `Instant?` to `Long?` (epoch millis).
- `InstantConverter.toInstant(value)`: `Long?` to `Instant?`.
- `Android254Database`: the app's Room database (version 8), with one DAO accessor per area: `venueDao()`, `eventDao()`, `sessionDao()`, `myAttendanceDao()`, `remoteKeyDao()`, `chapterTopicDao()`, `memberDao()`, `jobDao()`, `connectionDao()`, `notificationDao()`, `talkSubmissionDao()` and `pendingConnectionRequestDao()`.
- `Android254DatabaseConstructor`: expect object Room's KSP processor implements per platform for `Android254Database`.
- `buildAndroid254Database(builder)`: finishes a platform builder with the bundled SQLite driver and IO dispatching.
- `android254DatabaseBuilder(context)` (Android): builder for `android254.db` at the app's database path.
- `android254DatabaseBuilder()` (iOS): builder for `android254.db` in the documents directory. Unverified: not built on iOS.

### events

- `VenueEntity`: cached venue (table `venues`); Wi-Fi details are flattened into `wifiNetwork` and `wifiPassword`.
- `VenueDao.upsert(venue)`: inserts or replaces a venue by ID.
- `VenueDao.observe(id)`: emits the cached venue for an ID, or `null` when there is none.
- `EventEntity`: cached event (table `events`), with its venue referenced by `venueId` and indexed by `chapterId`.
- `SponsorEntity`: cached sponsor (table `sponsors`).
- `MemberSummaryEntity`: cached attendee preview with its tags in display order (table `member_summaries`). Tags are stored on the row as `MemberSummaryTag`s through `MemberSummaryTagsConverter` (a JSON array; an unreadable value reads as no tags), separate from `member_tags`: a summary write never changes a full profile's tags, and a profile write never changes a summary's.
- `EventSponsorCrossRef`: link between an event and a sponsor, with the sponsor's `role` and `position` (table `event_sponsors`).
- `EventAttendeeCrossRef`: link between an event and an attendee preview, with `position` (table `event_attendees`).
- `EventGraph`: everything one event write needs: the event, its optional venue, sponsors with roles, and attendee previews.
- `EventWithDetails`: an event read with its venue, `sponsors` and `attendees`, each in display order.
- `SponsoredBy`: a sponsor with the role it plays at an event.
- `EventSponsorWithSponsor`: a sponsor link read with its sponsor.
- `EventAttendeeWithMember`: an attendee link read with its member preview.
- `EventDao.upsertEvent(graph)`: writes an event's venue, sponsors and attendees together, replacing its links.
- `EventDao.upsertEvents(graphs)`: writes many events in one transaction.
- `EventDao.observeEvent(id)`: emits the cached event with its details for an ID, or `null` when there is none.
- `EventDao.deleteEvent(id)`: deletes an event; its sponsor, attendee and chapter list links are removed with it.
- `EventDao.deleteEventsByIds(ids)`: deletes the named events in one statement; their sponsor, attendee, chapter list and session rows go with them. Unknown IDs are ignored.
- `EventDao.chapterEventIds(chapterId)`: returns a chapter's event IDs in list `position` order, or an empty list when the chapter has none.
- `EventDao.cachedChapterIds()`: returns the IDs of every chapter with a remote key, each once, or an empty list when none.
- `EventDao.listedEventIds(ids)`: returns the distinct IDs from `ids` that any chapter's event list holds, or an empty list for empty `ids`.
- `ChapterEventListEntity`: an event's place in a chapter's event list (table `chapter_event_list`), keyed by `(chapterId, eventId)` with a `position`; cascades from `events`.
- `EventRemoteKeyEntity`: a chapter's paging state (table `event_remote_keys`): a nullable `nextCursor` and a nullable `lastSyncedAt`.
- `EventDao.replaceChapterList(chapterId, eventIds, nextCursor, syncedAt)`: in one transaction, replaces the chapter's list with `eventIds` at positions `0..n-1` and stores the remote key with `lastSyncedAt = syncedAt`.
- `EventDao.remoteKey(chapterId)`: returns the chapter's remote key, or `null` when it has none.
- `EventDao.clearChapterList(chapterId)`: removes only that chapter's list memberships and remote key. Events and sessions stay cached.
- `SessionEntity`: cached session (table `sessions`), cascading from `events` and indexed by `eventId`; poll flattened into `pollOpen` and `pollSponsorId`; `topics`, `takeaways` and `resources` are stored as JSON lists through `SessionContentConverter`, each defaulting to empty.
- `SpeakerEntity`: cached speaker (table `speakers`), with a nullable `tag` badge.
- `SessionTopicEntry`: a session topic stored in `SessionEntity.topics` (`topicId`, `name`, nullable `category` and `description`).
- `SessionTakeawayEntry`: a takeaway stored in `SessionEntity.takeaways` (`title`, nullable `description`).
- `SessionResourceEntry`: a resource stored in `SessionEntity.resources` (`kind` name, nullable `url` and `detail`).
- `SessionContentConverter`: Room type converter that stores each of those lists as a JSON array, keeping order; an unreadable value reads as an empty list.
- `SessionSpeakerCrossRef`: link between a session and a speaker, with `position` (table `session_speakers`).
- `SessionWithSpeakers`: a session read with its `speakers` in display order and its `pollSponsor`, or null.
- `SessionSpeakerWithSpeaker`: a speaker link read with its speaker.
- `SessionDao.upsertSessions(eventId, sessions)`: in one transaction, updates the sessions in the payload in place (same IDs), deletes only the event's sessions missing from it, and replaces the speaker links of the sessions in the payload. An empty payload deletes all of the event's sessions.
- `SessionDao.upsertSession(session, speakers)`: in one transaction, writes one session in place and replaces its speaker links, leaving the event's other sessions alone. The event must be cached.
- `SessionDao.deleteSession(id)`: deletes that one session and its speaker links.
- `SessionDao.observeSessions(eventId)`: emits an event's sessions with speakers, ordered by `startsAt` then `id`.
- `SessionDao.observeSession(id)`: emits the cached session with its speakers, or `null` when there is none.

### database (transactions)

- `DatabaseTransactionRunner`: public interface with `suspend fun <R> inTransaction(block: suspend () -> R): R`. Runs `block` in one immediate write transaction: it commits when the block returns and rolls back every write when it throws, rethrowing the exception.
- `RoomTransactionRunner(database)` (internal): the implementation, running on Room's writer connection. Bound in `localModule` as `DatabaseTransactionRunner`.

### attendance

- `MyRsvpEntity`: the signed-in member's RSVP to an event (table `my_rsvps`), keyed by `eventId`; no foreign key to `events`.
- `MyTicketEntity`: the signed-in member's entry ticket (table `my_tickets`), with a unique index on `eventId`; no foreign key to `events`.
- `MyAttendanceDao.upsertRsvp(rsvp)`: inserts or replaces the RSVP for an event.
- `MyAttendanceDao.observeRsvp(eventId)`: emits the RSVP for an event, or `null` when there is none.
- `MyAttendanceDao.upsertTicket(ticket)`: stores the ticket, replacing one with the same ID or for the same event.
- `MyAttendanceDao.observeTicket(eventId)`: emits the ticket for an event, or `null` when there is none.
- `MyAttendanceDao.deleteTicket(eventId)`: deletes the ticket for one event; other tickets and RSVPs stay.
- `MyAttendanceDao.clearMine()`: deletes every RSVP and ticket, for sign-out.

### paging

- `RemoteKeyEntity`: the paging cursor of one cursor-paged list (table `remote_keys`), keyed by `listKey`, with a nullable `nextCursor`. The keys in use are `connections`, `notifications` and `talk_submissions`.
- `RemoteKeyDao.remoteKey(listKey)`: returns the list's cursor, or `null` when it has never been paged.
- `RemoteKeyDao.upsert(key)`: inserts the cursor, or replaces the one for the same list.
- `RemoteKeyDao.delete(listKey)`: deletes one list's cursor, leaving the other lists' cursors in place.

### people

- `ChapterEntity`: cached chapter (table `chapters`), with `kind` stored as its name.
- `TopicEntity`: cached topic (table `topics`).
- `MyTopicEntity`: a topic the signed-in member follows (table `my_topics`). There is no foreign key to `topics`, so a followed topic can arrive before its topic is cached.
- `TrendingTopicEntity`: a topic trending in one chapter, with its `count` and `position` (table `trending_topics`), keyed by chapter and topic.
- `TrendingTopicWithTopic`: a trending row read with its topic, or `null` for the topic when it isn't cached.
- `ChapterTopicDao.observeChapters()`: emits every cached chapter ordered by name, and re-emits on change.
- `ChapterTopicDao.chaptersByIds(ids)`: returns the cached chapters with the given IDs; unknown IDs are skipped.
- `ChapterTopicDao.observeChaptersByIds(ids)`: emits the cached chapters with the given IDs, and re-emits on change.
- `ChapterTopicDao.replaceChapters(chapters)`: replaces every cached chapter in one transaction.
- `ChapterTopicDao.observeTopics()`: emits every cached topic ordered by name, and re-emits on change.
- `ChapterTopicDao.topicsByIds(ids)`: returns the cached topics with the given IDs; unknown IDs are skipped.
- `ChapterTopicDao.replaceTopics(topics)`: replaces every cached topic in one transaction.
- `ChapterTopicDao.upsertTopics(topics)`: inserts or replaces topics by ID, leaving other cached topics in place.
- `ChapterTopicDao.observeMyTopics()`: emits the followed topics ordered by name, skipping IDs with no cached topic.
- `ChapterTopicDao.replaceMyTopics(topicIds)`: replaces the followed topics in one transaction.
- `ChapterTopicDao.observeTrending(chapterId)`: emits a chapter's trending topics by position, each with its topic.
- `ChapterTopicDao.replaceTrending(chapterId, rows)`: replaces one chapter's trending list in one transaction; other chapters are left alone.
- `ChapterTopicDao.clearMine()`: deletes the followed topics, keeping cached topics and chapters.
- `MemberEntity`: cached member profile (table `members`), with a nullable `homeChapterId`.
- `MemberLinkEntity`: a profile link with its `position` (table `member_links`); deleting the member deletes its links.
- `MemberTagEntity`: a tag with its `position` (table `member_tags`); deleting the member deletes its tags.
- `MemberTalkEntity`: a cached talk keyed by member and session (table `member_talks`), with no foreign key to `members`.
- `MemberChapterCrossRef`: a followed chapter with its `position` (table `member_chapters`); deleting the member deletes its rows.
- `MemberTopicCrossRef`: a topic on a profile with its `position` (table `member_topics`); deleting the member deletes its rows.
- `MemberDao.observeTalks(memberId)` / `replaceTalks(memberId, talks)`: a member's cached talks, newest `startsAt` first; replacing one member's talks leaves others alone.
- `MemberWithRelations`: a member read with their links, tags, followed chapters and topics. `links`, `tags`, `chapterIds` and `topicIds` sort them by position.
- `ViewerEntity`: the signed-in member, held in one row at `slot` 0 (table `viewer`). There is no foreign key to `members`.
- `MemberDao.observeMember(id)`: emits a cached member with their relations, or `null` when it isn't cached, and re-emits on change.
- `MemberDao.upsertMember(member, links, tags, chapterIds, topicIds)`: replaces one member's profile, links, tags, followed chapters and topics in one transaction.
- `MemberDao.upsertSummaries(list)`: inserts or replaces cached member previews.
- `MemberDao.summary(id)`: returns a cached member preview, or `null` when it isn't cached.
- `MemberDao.setViewer(memberId)`: makes a member the signed-in member, replacing any earlier one.
- `MemberDao.observeViewer()`: emits the signed-in member with their relations, or `null` when no viewer is set or their profile isn't cached.
- `MemberDao.clearViewer()`: clears the signed-in member, so `observeViewer()` emits `null`.
- `MemberDao.deleteMember(id)`: deletes one member's cached profile, preview, talks, links, tags, chapters and topics in one transaction.

### community

- `JobEntity`: cached job posting (table `jobs`). The placement is flattened into `placement` and `sponsorId`, and the salary into three nullable columns.
- `JobTopicCrossRef`: a job's topic with its `position` (table `job_topics`); deleting the job deletes its rows.
- `JobWithTopics`: a job read with its topic links. `topicIds` sorts them by position.
- `SavedJobEntity`: a job the signed-in member has saved (table `saved_jobs`). There is no foreign key to `jobs`.
- `JobDao.observeJob(id)`: emits a cached job with its topics, or `null` when it isn't cached, and re-emits on change.
- `JobDao.upsertJobs(jobs, topicRefs)`: writes jobs and replaces each job's topic links in one transaction.
- `JobDao.observeSavedJobIds()`: emits the saved job IDs sorted by ID, and re-emits on change.
- `JobDao.replaceSavedJobIds(ids)`: replaces the saved job IDs in one transaction.
- `JobDao.addSavedJob(id)` and `JobDao.removeSavedJob(id)`: save or unsave one job; saving twice or removing an unsaved job changes nothing.
- `JobDao.clearMine()`: deletes every saved job, keeping cached jobs.
- `ConnectionEntity`: a member the signed-in member is connected with, with `connectedAt` and `position` (table `connections`). Connections are written through `ConnectionDao`, which sets `position` from list order.
- `ConnectionWithMember`: a connection read with the member's cached summary. A connection whose summary isn't cached is left out of the list.
- `ConnectionCodeEntity`: the signed-in member's connection code, held in one row at `slot` 0 (table `connection_code`).
- `ConnectionDao.pagingSource()`: pages the connections with their summaries, by `position`.
- `ConnectionDao.replaceFirstPage(rows)`: replaces every connection with `rows` in list order, in one transaction. Member summaries are kept.
- `ConnectionDao.appendPage(rows)`: appends `rows` after the last connection, in one transaction.
- `ConnectionDao.insertAtTop(row)`: puts a connection at the top of the list.
- `ConnectionDao.observeConnection(memberId)`: emits the connection with that member, or `null` when they aren't connected.
- `ConnectionDao.delete(memberId)`: deletes one connection.
- `ConnectionDao.observeCode()`: emits the connection code, or `null` when none is set.
- `ConnectionDao.setCode(qrPayload)`: sets the connection code, replacing any earlier one.
- `ConnectionDao.clearMine()`: deletes every connection and the connection code, keeping member summaries.
- `PendingConnectionRequestEntity`: a connection request queued while offline (table `pending_connection_requests`), keyed by `memberId`, with an optional `note`, the `idempotencyKey` it is sent with, and `queuedAt`.
- `PendingConnectionRequestDao.insert(request)`: stores a request, replacing any queued one for the same member.
- `PendingConnectionRequestDao.deleteByMember(memberId)` and `deleteAll()`: delete one member's queued request, or every queued request.
- `PendingConnectionRequestDao.getAll()`: returns every queued request, oldest first.
- `PendingConnectionRequestDao.observeAll()`: emits every queued request, oldest first, and re-emits on change.
- `PendingConnectionRequestDao.observeByMember(memberId)`: emits the member's queued request, or `null` when none is queued.

### notifications

- `NotificationEntity`: cached notification (table `notifications`). The target is flattened into `targetType`, `targetId` and `targetEventId`.
- `NotificationDao.pagingSource()`: pages the notifications newest first.
- `NotificationDao.replaceFirstPage(rows)`: replaces every notification with `rows` in one transaction.
- `NotificationDao.appendPage(rows)`: inserts or replaces `rows`, keeping the notifications already stored.
- `NotificationDao.observeUnreadCount()`: emits the number of unread notifications, and re-emits on change.
- `NotificationDao.markRead(id)` and `NotificationDao.markAllRead()`: mark one notification, or every notification, as read.
- `NotificationDao.clearMine()`: deletes every notification.

### talks

- `TalkSubmissionEntity`: cached talk or panel submission (table `talk_submissions`), with its status flattened into `statusType` and `statusAt`, plus `editedAt` and the `slot*` columns for an edited or scheduled talk. Its pending write is held in `synced`, `pendingOp`, `idempotencyKey` and the `failed*` columns, and the last server status in `lastSyncedStatusType` and `lastSyncedStatusAt`.
- `TalkTopicCrossRef`: a submission's topic with its `position` (table `talk_topics`); deleting the submission deletes its rows.
- `PanelistEntity`: a member invited to a panel submission, with the invite's `status`, `position` and `pendingInviteKey` (table `talk_panelists`).
- `PanelistWithMember`: a panelist row read with the invited member's cached summary.
- `TalkSubmissionWithRelations`: a submission read with its topic links and panelists. `topicIds` and `panelists` sort them by position.
- `TalkSubmissionGraph`: one submission with its topic IDs and panelists, written in one call.
- `TalkSubmissionDao.pagingSource(decidedFirst)`: pages the submissions with their topics and panelists, grouped by status (Drafts, Submitted, Accepted, Declined, or Accepted, Declined, Submitted, Drafts with `decidedFirst`), each group in `position` order; an unsynced row keeps its place in its group.
- `TalkSubmissionDao.observeSubmission(id)`: emits a submission with its topics and panelists, or `null` while none is cached, and re-emits on change.
- `TalkSubmissionDao.submission(id)`: returns a submission with its topics and panelists, or `null` while none is cached.
- `TalkSubmissionDao.unsynced()`: returns every unsynced submission, ordered by `position`.
- `TalkSubmissionDao.upsertLocal(entity, topicIds, panelists)`: writes an app change to one submission in one transaction, even when the row is unsynced.
- `TalkSubmissionDao.upsertFromServer(rows)`: writes server submissions in one transaction. A submission whose row is unsynced is skipped.
- `TalkSubmissionDao.replaceFirstPageFromServer(rows)`: deletes the synced rows, then writes `rows` in one transaction. Unsynced rows and their local values stay.
- `TalkSubmissionDao.appendPageFromServer(rows)`: writes a later page of server submissions in one transaction. Unsynced rows are skipped.
- `TalkSubmissionDao.minPosition()` and `TalkSubmissionDao.maxPosition()`: return the lowest or highest `position` in the list, or `null` when it is empty.
- `TalkSubmissionDao.delete(id)`: deletes one submission with its topic links and panelists.
- `TalkSubmissionDao.clearMine()`: deletes every submission, synced or not, so a queued change isn't sent for another member.

### preferences

- `ThemePreference`: the colour theme choice (`System`, `Light`, `Dark`); `System` follows the device.
- `createPreferencesDataStore(path)`: creates the `DataStore<Preferences>` that backs `AppPreferences`, stored at an okio path.
- `preferencesPath(context, name)` (Android) and `preferencesPath(name)` (iOS): resolve a preferences file under `filesDir` or the documents directory. The app file is `android254.preferences_pb`.
- `AppPreferencesDataStore`: wrapper around the preferences DataStore, bound in Koin by type so `AppPreferences` gets this one and not the secure DataStore. Built by the platform module; the app does not construct it.
- `createAppPreferences(path)`: creates a real `AppPreferences` stored at an okio path, for tests in other modules. App code still resolves `AppPreferences` through Koin.
- `AppPreferences(store)`: small on-device settings over an `AppPreferencesDataStore`. `theme` (default `System`, an unknown stored name reads as `System`), `homeChapterId` (default `null`), `onboardedMemberId` (the member who finished onboarding on this device, default `null`).
- `AppPreferences.setTheme(theme)`, `setHomeChapterId(id)` (`null` removes it), `setOnboardedMemberId(id)`: store a setting.
- `AppPreferences.savedSessionIds`: the IDs of the sessions saved on this device (default empty). `setSessionSaved(id, saved)` adds or removes one in a single edit, and `clearSavedSessions()` empties the set without touching other settings.
- `AppPreferences.clearMember(memberId)`: removes what a deleted account leaves behind: the home chapter, the onboarding record, saved sessions and that member's seen badges. The theme stays.
- `AppPreferences.clear()`: removes every setting, so each reads as its default.

### secure

- `SecureStorage`: suspend `get(key)`, `put(key, value)` and `remove(key)` for small secrets; values are encrypted at rest per platform.
- `AesGcmCipher(keyAlias)` (Android): AES-256/GCM over an AndroidKeyStore key; `encrypt(plain)` returns Base64 of a random IV plus the ciphertext, and `decrypt(value)` reverses it.
- `SecureDataStore` (Android): wrapper around the secure DataStore, bound in Koin by type. Built by the platform module; the app does not construct it.
- `EncryptedSecureStorage(store, cipher)` (Android): a `SecureStorage` that keeps each value as ciphertext in a `SecureDataStore` under its key.
- `KeychainSecureStorage()` (iOS): a `SecureStorage` with one Keychain generic-password item per key, accessible after first unlock on this device only. The service name is fixed. Unverified: not built on iOS.

### di

- `localModule`: Koin bindings for the storage layer: `Android254Database` (via the platform module), each DAO (`VenueDao`, `EventDao`, `SessionDao`, `MyAttendanceDao`, `RemoteKeyDao`, `ChapterTopicDao`, `MemberDao`, `JobDao`, `ConnectionDao`, `NotificationDao`, `TalkSubmissionDao`) and `AppPreferences`. DAOs bind from function references on `Android254Database`; `AppPreferences` binds by constructor reference. Load it with `localPlatformModule`.
- `localPlatformModule`: the platform bindings `localModule` includes. Android binds the database, `AppPreferencesDataStore`, `SecureDataStore`, `AesGcmCipher("android254.secure")` and `EncryptedSecureStorage` as `SecureStorage`; it needs a `Context` binding, which the app must bind before loading the module. iOS binds the database, `AppPreferencesDataStore` and `KeychainSecureStorage` as `SecureStorage`. Unverified on iOS.

## How to add an entity

1. Add the entity class under `core/local/src/<package>/` as a `@Entity(tableName = "...")` data class with the `Entity`
   suffix. Use `String` IDs, enums stored as `String` names, nullable columns for optional fields, and `Instant` for
   instants.
2. Add the entity to the `@Database(entities = [...])` list in `Android254Database` and bump the database version.
3. Add a DAO for it, and an accessor for that DAO on `Android254Database`.
4. Add the DAO's Koin binding in `localModule`.
5. Add a DAO test under `core/local/test/<package>/` that opens `inMemoryDatabase()`, closes it in `@AfterTest`, and
   asserts on what the queries return.
