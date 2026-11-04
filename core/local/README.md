# core/local

`core/local` is Android254's on-device storage: a Room database (bundled SQLite driver in production), DataStore
preferences, and secure storage backed by Keystore on Android and Keychain on iOS. It's a Kotlin Multiplatform library
for android, iosArm64 and iosSimulatorArm64.

It depends on Room, SQLite, DataStore, okio, Paging, kotlinx-coroutines, kotlinx-datetime and `koin-core` only. It has
**no dependency on other `core/...` modules** (no `//core/...` in `module.yaml`), so entities mirror the domain and
network models by field, not by import.

## Public API

### database

- `InstantConverter`: Room type converter that stores `kotlin.time.Instant` as epoch milliseconds.
- `InstantConverter.fromInstant(value)`: `Instant?` to `Long?` (epoch millis).
- `InstantConverter.toInstant(value)`: `Long?` to `Instant?`.
- `Android254Database`: the app's Room database (version 1), with `venueDao()`, `eventDao()`, `sessionDao()` and `myAttendanceDao()`.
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
- `MemberSummaryEntity`: cached attendee preview (table `member_summaries`).
- `EventSponsorCrossRef`: link between an event and a sponsor, with the sponsor's `role` and `position` (table `event_sponsors`).
- `EventAttendeeCrossRef`: link between an event and an attendee preview, with `position` (table `event_attendees`).
- `EventGraph`: everything one event write needs: the event, its optional venue, sponsors with roles, and attendee previews.
- `EventWithDetails`: an event read with its venue, `sponsors` and `attendees`, each in display order.
- `SponsoredBy`: a sponsor with the role it plays at an event.
- `EventSponsorWithSponsor`: a sponsor link read with its sponsor.
- `EventAttendeeWithMember`: an attendee link read with its member preview.
- `EventDao.upsertEvent(graph)`: writes an event's venue, sponsors and attendees together, replacing its links.
- `EventDao.upsertEvents(graphs)`: writes many events in one transaction, so a paging source is invalidated once.
- `EventDao.observeEvent(id)`: emits the cached event with its details for an ID, or `null` when there is none.
- `EventDao.pagingSource(chapterId)`: pages a chapter's events with their details, in the chapter list's `position` order (not by start time).
- `EventDao.deleteEvent(id)`: deletes an event; its sponsor, attendee and chapter list links are removed with it.
- `EventDao.deleteEventsByIds(ids)`: deletes the named events in one statement; their sponsor, attendee, chapter list and session rows go with them. Unknown IDs are ignored.
- `EventDao.chapterEventIds(chapterId)`: returns a chapter's event IDs in list `position` order, or an empty list when the chapter has none.
- `EventDao.cachedChapterIds()`: returns the IDs of every chapter with a remote key, each once, or an empty list when none.
- `EventDao.listedEventIds(ids)`: returns the distinct IDs from `ids` that any chapter's event list holds, or an empty list for empty `ids`.
- `ChapterEventListEntity`: an event's place in a chapter's event list (table `chapter_event_list`), keyed by `(chapterId, eventId)` with a `position`; cascades from `events`.
- `EventRemoteKeyEntity`: a chapter's paging state (table `event_remote_keys`): a nullable `nextCursor` and a nullable `lastSyncedAt`.
- `EventDao.replaceChapterList(chapterId, eventIds, nextCursor, syncedAt)`: in one transaction, replaces the chapter's list with `eventIds` at positions `0..n-1` and stores the remote key with `lastSyncedAt = syncedAt`.
- `EventDao.appendToChapterList(chapterId, eventIds, nextCursor)`: in one transaction, appends `eventIds` after the chapter's last position and updates the cursor, keeping `lastSyncedAt`.
- `EventDao.remoteKey(chapterId)`: returns the chapter's remote key, or `null` when it has none.
- `EventDao.clearChapterList(chapterId)`: removes only that chapter's list memberships and remote key. Events and sessions stay cached.
- `SessionEntity`: cached session (table `sessions`), cascading from `events` and indexed by `eventId`; poll flattened into `pollOpen` and `pollSponsorId`.
- `SpeakerEntity`: cached speaker (table `speakers`).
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

### preferences

- `ThemePreference`: the colour theme choice (`System`, `Light`, `Dark`); `System` follows the device.
- `createPreferencesDataStore(path)`: creates the `DataStore<Preferences>` that backs `AppPreferences`, stored at an okio path.
- `preferencesPath(context, name)` (Android) and `preferencesPath(name)` (iOS): resolve a preferences file under `filesDir` or the documents directory. The app file is `android254.preferences_pb`.
- `AppPreferencesDataStore`: wrapper around the preferences DataStore, bound in Koin by type so `AppPreferences` gets this one and not the secure DataStore. Built by the platform module; the app does not construct it.
- `createAppPreferences(path)`: creates a real `AppPreferences` stored at an okio path, for tests in other modules. App code still resolves `AppPreferences` through Koin.
- `AppPreferences(store)`: small on-device settings over an `AppPreferencesDataStore`. `theme` (default `System`, an unknown stored name reads as `System`), `homeChapterId` (default `null`), `onboardingDone` (default `false`).
- `AppPreferences.setTheme(theme)`, `setHomeChapterId(id)` (`null` removes it), `setOnboardingDone(done)`: store a setting.
- `AppPreferences.clear()`: removes every setting, so each reads as its default.

### secure

- `SecureStorage`: suspend `get(key)`, `put(key, value)` and `remove(key)` for small secrets; values are encrypted at rest per platform.
- `AesGcmCipher(keyAlias)` (Android): AES-256/GCM over an AndroidKeyStore key; `encrypt(plain)` returns Base64 of a random IV plus the ciphertext, and `decrypt(value)` reverses it.
- `SecureDataStore` (Android): wrapper around the secure DataStore, bound in Koin by type. Built by the platform module; the app does not construct it.
- `EncryptedSecureStorage(store, cipher)` (Android): a `SecureStorage` that keeps each value as ciphertext in a `SecureDataStore` under its key.
- `KeychainSecureStorage()` (iOS): a `SecureStorage` with one Keychain generic-password item per key, accessible after first unlock on this device only. The service name is fixed. Unverified: not built on iOS.

### di

- `localModule`: Koin bindings for the storage layer: `Android254Database` (via the platform module), each DAO (`VenueDao`, `EventDao`, `SessionDao`, `MyAttendanceDao`) and `AppPreferences`. DAOs bind from function references on `Android254Database`; `AppPreferences` binds by constructor reference. Load it with `localPlatformModule`.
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
