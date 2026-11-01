# Phase 14: Tasks

Shared rules for every task:
- Module `core/local`, package `ke.kotlinke.android254.core.local`. Source goes in `core/local/src/` (platform code in `src@android/` and `src@ios/`), and tests in `core/local/test/` (platform test code in `test@android/` and `test@ios/`).
- No `//core/...` dependency (R1). Don't import from `core/domain` or `core/network`. When a task says "mirror model X", read that file for the field list only.
- Entities: `@Entity(tableName = "...")` data classes with the `Entity` suffix; IDs are `String`; enums are `String` names; optional fields are nullable columns; instants are `kotlin.time.Instant` (stored through `InstantConverter`). Every public type has KDoc.
- DAO tests extend `RobolectricTests`, open `inMemoryDatabase()` (Task 2), close it in `@AfterTest`, use `kotlin.test` + `runTest`, and read flows with `first()`. Assert what queries return, not which calls were made. No mocking library.
- Each new public declaration goes into `core/local/README.md`, one line each, in the same commit.
- iOS is deferred: run `-p android` only, and note iOS code as unverified in your report.
- Quiet builds: send `./kotlin` and `scripts/lint.sh` output to a scratchpad log and grep it for `e:`, `error:` and `FAILED`. Never read the full log.
- Don't boot an emulator, run `./kotlin run`, or use `adb`.

```
1. Module + InstantConverter
   └─> 2. Database, builders, test harness, venues
         ├─> 3. Event graph entities + upsert/observe
         │     └─> 4. Event paging + delete
         │           └─> 5. Sessions + speakers
         ├─> 6. My RSVPs + tickets
         └─> 7. AppPreferences (DataStore)
               └─> 8. SecureStorage on Android
                     └─> 9. SecureStorage on iOS (Keychain)
                           └─> 10. Koin localModule (needs 2–9)
                                 └─> 11. README pass + docs
```

---

### Task 1: Module and Instant converter
**Serves:** R1, R2
**Files:** `libs.versions.toml` (edit), `project.yaml` (edit), `core/local/module.yaml` (new), `core/local/src/database/InstantConverter.kt` (new), `core/local/test/database/InstantConverterTest.kt` (new), `core/local/README.md` (new)
**Pattern:** `core/network/module.yaml`, `core/network/README.md`; Room setup in `docs/architecture.md` (build-spike notes)

- [x] Add to `libs.versions.toml`: `room = "2.8.5"`, `androidx-sqlite = "2.6.2"`, and the latest stable `androidx.datastore` version from Google Maven; libraries `room-runtime`, `room-paging`, `room-compiler`, `sqlite-bundled`, `sqlite-framework`, `datastore-preferences-core`, and `okio` (match the version DataStore pulls in, if not already in the catalog).
- [x] Create `core/local/module.yaml`: `kmp/lib` for `android, iosArm64, iosSimulatorArm64`; dependencies `$libs.room.runtime`, `$libs.room.paging`, `$libs.sqlite.bundled`, `$libs.datastore.preferences.core`, `$libs.okio`, `$libs.kotlinx.coroutines.core`, `$libs.kotlinx.datetime`, `$libs.androidx.paging.common`, `$libs.koin.core`; `settings.kotlin.ksp.processors: [$libs.room.compiler]`; test-dependencies `$libs.kotlinx.coroutines.test`, `$libs.androidx.paging.testing`; `test-dependencies@android`: `$libs.robolectric`, `$libs.junit`, `$libs.androidx.test.core`, `$libs.sqlite.framework`. Add `core/local` to `project.yaml`.
- [x] Add `InstantConverter` with `@TypeConverter fun fromInstant(value: Instant?): Long?` (epoch millis) and `toInstant(value: Long?): Instant?`, using `kotlin.time.Instant`.
- [x] Test `InstantConverterTest`: an instant round-trips equal at millisecond precision; `null` round-trips to `null`.
- [x] Create `core/local/README.md` with the dependency rule (no `//core/...`), a "How to add an entity" stub, and a declarations list containing `InstantConverter`.
- [x] Check: `./kotlin test -m core/local -p android` passes.
- [x] Commit: `feat(core/local): add module and Instant converter`

### Task 2: Database, builders, test harness and venues
**Serves:** R2, R3
**Files:** `core/local/src/database/Android254Database.kt` (new), `core/local/src/database/DatabaseFactory.kt` (new), `core/local/src@android/database/DatabaseBuilder.android.kt` (new), `core/local/src@ios/database/DatabaseBuilder.ios.kt` (new), `core/local/src/events/VenueEntity.kt` (new), `core/local/src/events/VenueDao.kt` (new), `core/local/test/support/RobolectricTests.kt` (new), `core/local/test@android/support/RobolectricTests.android.kt` (new), `core/local/test@ios/support/RobolectricTests.ios.kt` (new), `core/local/test/support/InMemoryDatabase.kt` (new), `core/local/test@android/support/InMemoryDatabase.android.kt` (new), `core/local/test@ios/support/InMemoryDatabase.ios.kt` (new), `core/local/test/events/VenueDaoTest.kt` (new)

- [x] `VenueEntity` (table `venues`): mirror `core/domain/src/events/Venue.kt`, with `WifiInfo` flattened to nullable `wifiNetwork` and `wifiPassword`. `VenueDao`: `@Upsert suspend fun upsert(venue)`, `fun observe(id: String): Flow<VenueEntity?>`.
- [x] `Android254Database`: `@Database(entities = [VenueEntity::class], version = 1, exportSchema = false)`, `@TypeConverters(InstantConverter::class)`, `@ConstructedBy(Android254DatabaseConstructor::class)`, `abstract fun venueDao(): VenueDao`, and `expect object Android254DatabaseConstructor : RoomDatabaseConstructor<Android254Database>`.
- [x] `DatabaseFactory.kt`: `fun buildAndroid254Database(builder: RoomDatabase.Builder<Android254Database>): Android254Database` sets `BundledSQLiteDriver()` and `Dispatchers.IO` as the query coroutine context. Android: `fun android254DatabaseBuilder(context: Context)` at `context.getDatabasePath("android254.db")`. iOS: `fun android254DatabaseBuilder()` at `<NSDocumentDirectory>/android254.db`.
- [x] Test harness: `expect abstract class RobolectricTests()` (Android `actual` is annotated `@RunWith(RobolectricTestRunner::class)`; iOS is empty), and `expect fun inMemoryDatabase(): Android254Database`. Android uses `Room.inMemoryDatabaseBuilder<Android254Database>(ApplicationProvider.getApplicationContext())` with `AndroidSQLiteDriver()`; iOS uses `Room.inMemoryDatabaseBuilder<Android254Database>()` with `BundledSQLiteDriver()`. Both use `Dispatchers.IO`.
- [x] Test `VenueDaoTest`: an upserted venue reads back equal; an unknown ID emits `null`; a second upsert with the same ID replaces the fields.
- [x] Check: `./kotlin test -m core/local -p android` passes.
- [x] Commit: `feat(core/local): add Room database with bundled driver and venue DAO`

### Task 3: Event graph entities with upsert and observe
**Serves:** R3
**Files:** `core/local/src/events/EventEntity.kt`, `SponsorEntity.kt`, `EventSponsorCrossRef.kt`, `MemberSummaryEntity.kt`, `EventAttendeeCrossRef.kt`, `EventWithDetails.kt`, `EventGraph.kt`, `EventDao.kt` (all new, in `core/local/src/events/`), `core/local/src/database/Android254Database.kt` (edit), `core/local/test/events/EventDaoTest.kt` (new)

- [ ] Entities: `EventEntity` (table `events`) mirrors `core/domain/src/events/Event.kt` with `venueId: String?` and `joinUrl: String?` instead of `location`, `attendeeCount: Int` instead of `attendees`, `status: String`, no `sponsors`; index on `chapterId`. `SponsorEntity` (`sponsors`) mirrors `Sponsor.kt`. `MemberSummaryEntity` (`member_summaries`) mirrors `core/domain/src/people/MemberSummary.kt`. `EventSponsorCrossRef` (`event_sponsors`: `eventId`, `sponsorId`, `role: String`, `position: Int`; primary key `eventId, sponsorId`) and `EventAttendeeCrossRef` (`event_attendees`: `eventId`, `memberId`, `position`; primary key `eventId, memberId`), each with a foreign key to `events` on `eventId`, `onDelete = CASCADE`.
- [ ] `EventWithDetails`: `@Embedded event`, `@Relation venue: VenueEntity?`, and relation lists for sponsor links (each a cross-ref plus its `SponsorEntity`) and attendee links (cross-ref plus `MemberSummaryEntity`). Expose `sponsors: List<SponsoredBy>` (sponsor + role) and `attendees: List<MemberSummaryEntity>`, both sorted by `position`.
- [ ] `EventGraph(event, venue: VenueEntity?, sponsors: List<Pair<SponsorEntity, String>>, attendees: List<MemberSummaryEntity>)`. `EventDao.upsertEvent(graph)` is `@Transaction`: upsert the venue (if any), event, sponsors and members; delete that event's existing cross-refs; insert new cross-refs with `position` = list index. `@Transaction fun observeEvent(id: String): Flow<EventWithDetails?>`. Add the new entities and `eventDao()` to `Android254Database`.
- [ ] Test `EventDaoTest`: an upserted graph reads back with venue, sponsors (with roles) and attendees in the order given; an online event (no venue, `joinUrl` set) reads back with `venue == null`; re-upserting with fewer sponsors leaves only the new ones; an unknown ID emits `null`.
- [ ] Check: `./kotlin test -m core/local -p android` passes.
- [ ] Commit: `feat(core/local): add event graph entities and event DAO`

### Task 4: Event paging and delete
**Serves:** R3
**Files:** `core/local/src/events/EventDao.kt` (edit), `core/local/test/events/EventDaoPagingTest.kt` (new)

- [ ] Add `@Transaction @Query fun pagingSource(chapterId: String): PagingSource<Int, EventWithDetails>`, filtered by `chapterId` and ordered `startsAt ASC, id ASC`.
- [ ] Add `@Query suspend fun deleteEvent(id: String)` and `@Query suspend fun clearEvents()`.
- [ ] Test `EventDaoPagingTest` (use `androidx.paging.testing`'s `TestPager` or `asSnapshot`): only the requested chapter's events come back, in `startsAt` then `id` order (include two events with the same `startsAt`); after `deleteEvent`, `observeEvent` emits `null` and the cross-ref rows are gone (re-upserting the same sponsor into another event still works); after `clearEvents`, the paged list is empty.
- [ ] Check: `./kotlin test -m core/local -p android` passes.
- [ ] Commit: `feat(core/local): page events by chapter and support delete`

### Task 5: Sessions and speakers
**Serves:** R4
**Files:** `core/local/src/events/SessionEntity.kt`, `SpeakerEntity.kt`, `SessionSpeakerCrossRef.kt`, `SessionWithSpeakers.kt`, `SessionDao.kt` (all new, in `core/local/src/events/`), `core/local/src/database/Android254Database.kt` (edit), `core/local/test/events/SessionDaoTest.kt` (new)

- [ ] `SessionEntity` (`sessions`) mirrors `core/domain/src/events/Session.kt` with `format: String`, `poll` flattened to `pollOpen: Boolean?` and `pollSponsorId: String?`, and no `speakers`; a foreign key to `events` on `eventId`, `onDelete = CASCADE`, and an index on `eventId`. `SpeakerEntity` (`speakers`) mirrors `Speaker.kt`. `SessionSpeakerCrossRef` (`session_speakers`: `sessionId`, `speakerId`, `position`; foreign key to `sessions`, cascade).
- [ ] `SessionWithSpeakers`: `@Embedded session`, speakers sorted by `position`, and `pollSponsor: SponsorEntity?` related on `pollSponsorId`.
- [ ] `SessionDao`: `@Transaction suspend fun upsertSessions(eventId: String, sessions: List<Pair<SessionEntity, List<SpeakerEntity>>>)` deletes the event's existing sessions, then inserts the given sessions, speakers and links (`position` = index); `@Transaction fun observeSessions(eventId): Flow<List<SessionWithSpeakers>>` ordered `startsAt ASC, id ASC`; `@Transaction fun observeSession(id): Flow<SessionWithSpeakers?>`. Register the entities and `sessionDao()` in `Android254Database`.
- [ ] Test `SessionDaoTest` (upsert the parent event first through `EventDao`): sessions come back in `startsAt`/`id` order with speakers in the given order; a poll sponsor resolves; a second `upsertSessions` with one session leaves only that one; `deleteEvent` empties `observeSessions`; an unknown session emits `null`.
- [ ] Check: `./kotlin test -m core/local -p android` passes.
- [ ] Commit: `feat(core/local): add sessions, speakers and session DAO`

### Task 6: My RSVPs and tickets
**Serves:** R5
**Files:** `core/local/src/attendance/MyRsvpEntity.kt`, `MyTicketEntity.kt`, `MyAttendanceDao.kt` (all new, in `core/local/src/attendance/`), `core/local/src/database/Android254Database.kt` (edit), `core/local/test/attendance/MyAttendanceDaoTest.kt` (new)

- [ ] `MyRsvpEntity` (`my_rsvps`: primary key `eventId`, `status: String`, `waitlistPosition: Int?`, `updatedAt: Instant`). `MyTicketEntity` (`my_tickets`) mirrors `core/domain/src/attendance/Ticket.kt` with `entryType: String` and nullable `hall`/`floor`, and a unique index on `eventId`. No foreign key to `events`: my RSVP and ticket can arrive before the event is cached.
- [ ] `MyAttendanceDao`: `upsertRsvp`, `observeRsvp(eventId): Flow<MyRsvpEntity?>`, `upsertTicket`, `observeTicket(eventId): Flow<MyTicketEntity?>`, and `@Transaction suspend fun clearMine()` deleting all rows of both tables. Register in `Android254Database`.
- [ ] Test `MyAttendanceDaoTest`: an RSVP and a ticket read back equal; an absent event emits `null` for both; a second `upsertRsvp` replaces the status and waitlist position; `clearMine()` leaves both `null`.
- [ ] Check: `./kotlin test -m core/local -p android` passes.
- [ ] Commit: `feat(core/local): store my RSVPs and tickets`

### Task 7: AppPreferences on DataStore
**Serves:** R6
**Files:** `core/local/src/preferences/ThemePreference.kt`, `AppPreferences.kt`, `PreferencesDataStore.kt` (all new, in `core/local/src/preferences/`), `core/local/src@android/preferences/PreferencesPath.android.kt` (new), `core/local/src@ios/preferences/PreferencesPath.ios.kt` (new), `core/local/test/preferences/AppPreferencesTest.kt` (new)

- [ ] `enum class ThemePreference { System, Light, Dark }`.
- [ ] `fun createPreferencesDataStore(path: okio.Path): DataStore<Preferences>` using `PreferenceDataStoreFactory.createWithPath`. Platform helpers return the file path for a name: Android `preferencesPath(context, name)` under `context.filesDir`; iOS `preferencesPath(name)` under `NSDocumentDirectory`. The app file is `android254.preferences_pb`.
- [ ] `class AppPreferences(dataStore: DataStore<Preferences>)` with `theme: Flow<ThemePreference>` (stored by name, default `System`, an unknown name reads as `System`), `homeChapterId: Flow<String?>`, `onboardingDone: Flow<Boolean>` (default `false`), `suspend fun setTheme`, `setHomeChapterId(id: String?)` (`null` removes it), `setOnboardingDone`, and `clear()`.
- [ ] Test `AppPreferencesTest` on a DataStore at a fresh `FileSystem.SYSTEM_TEMPORARY_DIRECTORY` path per test (delete it in `@AfterTest`): defaults; each setter reads back; `setHomeChapterId(null)` reads `null`; after `clear()` all three are defaults. (No Robolectric needed.)
- [ ] Check: `./kotlin test -m core/local -p android` passes.
- [ ] Commit: `feat(core/local): add DataStore app preferences`

### Task 8: SecureStorage on Android
**Serves:** R7
**Files:** `core/local/src/secure/SecureStorage.kt` (new), `core/local/src@android/secure/AesGcmCipher.kt` (new), `core/local/src@android/secure/EncryptedSecureStorage.kt` (new), `core/local/test@android/secure/AesGcmCipherTest.kt` (new), `core/local/test@android/secure/EncryptedSecureStorageTest.kt` (new)
**Pattern:** `../intellisoft_patient_registration/shared/src@android/datasource/local/AesGcmEncryptor.kt` and `EncryptedTokenStorage.kt`, and their tests in `test@android/datasource/local/`

- [ ] `interface SecureStorage { suspend fun get(key: String): String?; suspend fun put(key: String, value: String); suspend fun remove(key: String) }`, with KDoc saying values are encrypted at rest per platform.
- [ ] `AesGcmCipher internal constructor(secretKeyProvider: () -> SecretKey)`, with a public `constructor(keyAlias: String)` that gets or creates an AES-256 GCM key in `AndroidKeyStore`. The key is resolved once (`by lazy`). `encrypt(plain): String` returns Base64 of a random 12-byte IV followed by the ciphertext (128-bit tag); `decrypt` reverses it. Both run on `Dispatchers.Default`.
- [ ] `EncryptedSecureStorage(dataStore: DataStore<Preferences>, cipher: AesGcmCipher) : SecureStorage` stores `cipher.encrypt(value)` under `stringPreferencesKey(key)`. Production uses the file `android254.secure.preferences_pb` and the key alias `android254.secure`.
- [ ] Tests (plain JVM host tests, in-memory key from `KeyGenerator.getInstance("AES").init(256)`): `AesGcmCipherTest`: round-trip; the same input encrypts differently twice; the ciphertext doesn't contain the plaintext; the key provider is called once across several calls. `EncryptedSecureStorageTest` (temp-file DataStore): put then get returns the value; get on an absent key returns `null`; remove then get returns `null`; the raw DataStore string isn't empty and doesn't contain the plaintext; two keys are independent.
- [ ] Check: `./kotlin test -m core/local -p android` passes.
- [ ] Commit: `feat(core/local): add Keystore-backed secure storage on Android`

### Task 9: SecureStorage on iOS
**Serves:** R7, NF1
**Files:** `core/local/src@ios/secure/KeychainSecureStorage.kt` (new), `core/local/README.md` (edit)
**Pattern:** `../intellisoft_patient_registration/shared/src@ios/datasource/local/KeychainTokenStorage.kt`

- [ ] `KeychainSecureStorage(service: String = "ke.kotlinke.android254.secure") : SecureStorage`. Each key is one `kSecClassGenericPassword` item (account = key). `put` deletes then adds (`SecItemDelete`, then `SecItemAdd`, and `check` the status is `errSecSuccess`); `get` uses `SecItemCopyMatching` with `kSecReturnData` and `kSecMatchLimitOne`, returning `null` when the status isn't success; `remove` uses `SecItemDelete`. Set `kSecAttrAccessible` to `kSecAttrAccessibleAfterFirstUnlockThisDeviceOnly`.
- [ ] KDoc states the code hasn't been built or run on iOS (Xcode uninstalled).
- [ ] Check: `./kotlin build -m core/local -p android` still passes; iOS compile is deferred (report it as unverified).
- [ ] Commit: `feat(core/local): add Keychain secure storage on iOS`

### Task 10: Koin localModule
**Serves:** R8
**Files:** `core/local/src/di/LocalModule.kt` (new), `core/local/src@android/di/LocalPlatformModule.android.kt` (new), `core/local/src@ios/di/LocalPlatformModule.ios.kt` (new), `core/local/test@android/di/LocalModuleTest.kt` (new)

- [ ] `expect val localPlatformModule: Module`. Android binds the database (`buildAndroid254Database(android254DatabaseBuilder(androidContext()))`), the app preferences DataStore, the secure DataStore (named qualifiers), `AesGcmCipher("android254.secure")` and `EncryptedSecureStorage` as `SecureStorage`. iOS binds the same from the iOS builders and `KeychainSecureStorage` as `SecureStorage`. Use lambdas only where a reference can't resolve (builder calls, qualifiers, the `keyAlias` string), each with a one-line comment saying why.
- [ ] `val localModule: Module` includes `localPlatformModule` and binds each DAO from the database (`single { get<Android254Database>().eventDao() }` etc., commented as accessor calls) and `singleOf(::AppPreferences)` with the preferences qualifier.
- [ ] Test `LocalModuleTest` (Robolectric, `androidContext(ApplicationProvider.getApplicationContext())`): start Koin with `localModule`, resolve each DAO, `AppPreferences` and `SecureStorage`, and assert `AppPreferences.theme.first()` is `System`. Stop Koin in `@AfterTest`.
- [ ] Check: `./kotlin test -m core/local -p android` passes.
- [ ] Commit: `feat(core/local): add Koin localModule`

### Task 11: README pass and docs
**Serves:** R9, NF2
**Files:** `core/local/README.md` (edit), `docs/architecture.md` (edit)

- [ ] Make sure `core/local/README.md` lists every public declaration in `core/local/src*`, one line each, grouped by package (`database`, `events`, `attendance`, `preferences`, `secure`, `di`). Fill in "How to add an entity": add the entity, add it to `@Database`, add the DAO accessor and its Koin binding, and add a DAO test on `inMemoryDatabase()`.
- [ ] In `docs/architecture.md`, add `core/local`'s key decisions to the decisions list: bundled driver in production with the framework driver in Android tests; the `RobolectricTests` harness; `SecureStorage` (Keystore AES/GCM on DataStore, Keychain on iOS) as what `core/data` adapts to `TokenStore`.
- [ ] Run `scripts/lint.sh --format`, then `scripts/lint.sh`. Fix any findings.
- [ ] Check: `./kotlin test -m core/local -p android` and `scripts/lint.sh` pass.
- [ ] Commit: `docs(core/local): document module and decisions`
