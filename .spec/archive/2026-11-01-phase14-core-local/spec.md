# Phase 14: Specification

## Requirements

### R1. Module
- `core/local` is a KMP library (android, iosArm64, iosSimulatorArm64) in package `ke.kotlinke.android254.core.local`, registered in `project.yaml`.
- It depends on Room runtime and paging, the bundled SQLite driver, DataStore preferences core, kotlinx-coroutines, kotlinx-datetime, okio and `koin-core`, and on no `//core/...` module.
- KSP runs Room's compiler through `settings.kotlin.ksp.processors`.
- **Check:** read `core/local/module.yaml`; `./kotlin build -m core/local -p android` succeeds.

### R2. Database
- `Android254Database` is a `@Database` with every entity of R3–R5, version 1, its constructor an `expect object` with `@ConstructedBy`, and one accessor per DAO.
- `buildAndroid254Database(builder)` sets `BundledSQLiteDriver` and `Dispatchers.IO` as the query context. The platform builder opens `android254.db`: from `Context.getDatabasePath` on Android, and in the app's documents directory on iOS.
- `kotlin.time.Instant` columns are stored as epoch milliseconds and read back equal to the value written (millisecond precision).
- **Check:** `./kotlin test -m core/local -p android` (`InstantConverterTest`, and every DAO test opens an in-memory database).

### R3. Event graph
- Tables: `events` (`venueId` or `joinUrl` for location, `capacity` nullable, `attendeeCount`, `sessionCount`, `status`, `coverImageUrl` nullable), `venues` (wifi network and password nullable), `sponsors`, `event_sponsors` (`role`, `position`), `member_summaries`, `event_attendees` (`position`). Deleting an event deletes its cross-ref rows.
- `EventDao.upsertEvent(graph)` writes an event with its venue, sponsors and attendee previews in one transaction, replacing that event's previous cross-refs.
- `EventDao.observeEvent(id)` emits `EventWithDetails?`: the event, its venue (null for online), sponsors with role, and attendee previews, both in `position` order. It emits `null` for an unknown ID and re-emits after a write.
- `EventDao.pagingSource(chapterId)` pages that chapter's events ordered by `startsAt`, then `id`. `deleteEvent(id)` and `clearEvents()` remove rows.
- **Check:** `EventDaoTest` asserts the emitted `EventWithDetails`, ordering, `null` for unknown and after delete, and the paged items (via `paging-testing`).

### R4. Sessions
- Tables: `sessions` (`eventId` with cascade delete from `events`, `format`, `room` nullable, poll `pollOpen` and `pollSponsorId` nullable), `speakers` (`memberId` nullable), `session_speakers` (`position`).
- `SessionDao.upsertSessions(eventId, sessions)` replaces that event's sessions and their speaker links in one transaction.
- `observeSessions(eventId)` emits `List<SessionWithSpeakers>` ordered by `startsAt`, then `id`, with speakers in `position` order and the poll sponsor when set. `observeSession(id)` emits one, or `null`.
- **Check:** `SessionDaoTest` asserts order, speakers, the replace behaviour, and cascade delete when the event is deleted.

### R5. My RSVPs and tickets
- Tables: `my_rsvps` (key `eventId`, `status`, `waitlistPosition` nullable, `updatedAt`), `my_tickets` (key `id`, unique `eventId`, `attendeeName`, `entryType`, `hall` and `floor` nullable, `qrPayload`, `shortCode`).
- `MyAttendanceDao` upserts and observes the RSVP and ticket for an event (`null` when absent), and `clearMine()` deletes all of both, for sign-out.
- **Check:** `MyAttendanceDaoTest` asserts read-back, `null` when absent, replace on upsert, and that `clearMine()` empties both.

### R6. Preferences
- `AppPreferences` exposes `theme: Flow<ThemePreference>` (`System`, `Light`, `Dark`; default `System`), `homeChapterId: Flow<String?>` (default `null`), `onboardingDone: Flow<Boolean>` (default `false`), a suspend setter for each, and `clear()`.
- It runs on a `DataStore<Preferences>` in `android254.preferences_pb`: under `filesDir` on Android, the documents directory on iOS. An unreadable stored theme reads as `System`.
- **Check:** `AppPreferencesTest`, on a temp-file DataStore, asserts defaults, read-back after each setter, and defaults after `clear()`.

### R7. Secure storage
- `SecureStorage` has `suspend get(key): String?`, `put(key, value)` and `remove(key)`.
- Android `EncryptedSecureStorage` stores each value as AES-256/GCM ciphertext in its own `android254.secure.preferences_pb` DataStore, under a Keystore key (`android254.secure`). The same value encrypts differently each time, and the stored value never contains the plaintext.
- iOS `KeychainSecureStorage` stores each key as a generic-password item (service `ke.kotlinke.android254.secure`, account = key).
- **Check:** `AesGcmCipherTest` and `EncryptedSecureStorageTest` (Android host, in-memory AES key) assert round-trip, `null` when absent, `null` after remove, and that the raw stored value isn't plaintext. iOS is checked by reading the code.

### R8. Dependency injection
- `localModule` binds `Android254Database` (single), each DAO, `AppPreferences` and `SecureStorage` (singles). Platform pieces (Android `Context`, file paths) come from a platform `localPlatformModule`. It uses the constructor-reference DSL, with a commented lambda only where a reference can't resolve.
- **Check:** `LocalModuleTest` (Android, Robolectric `Context`) starts Koin with both modules and gets each binding.

### R9. Docs
- `core/local/README.md` lists every public declaration, one line each, grouped by package, plus the dependency rule and how to add an entity.
- **Check:** compare the README against `core/local/src`.

## Non-Functional Requirements

- **NF1. iOS deferred:** iOS sources are written but not built or tested (Xcode uninstalled). The walkthrough logs them as unverified.
- **NF2. Quality:** `scripts/lint.sh` clean; every public type has KDoc.
