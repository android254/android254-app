# Phase 14: Walkthrough

## Current state

- Phase closed (approved in review round 2). Shipped: `core/local` with Room (bundled driver, version 1, no schema export), venue/event/session/attendance DAOs with an events `PagingSource`, DataStore `AppPreferences`, `SecureStorage` (Keystore AES/GCM on Android, Keychain on iOS), Koin `localModule` on `singleOf` references, README and architecture decisions.
- Review fixes (`85818ca`): regression tests for ticket replace-on-upsert and unknown theme → `System`; typed DataStore wrappers (`AppPreferencesDataStore`, `SecureDataStore`) replace Koin qualifiers.
- Deferred: iOS builds and tests (Xcode uninstalled), so all `src@ios`/`test@ios` code is uncompiled; the bundled driver on an Android device; notification settings (with the Notifications feature); mapping, `RemoteMediator` and the `SecureStorage` → `TokenStore` adapter (`core/data`); adding `localModule` to `initKoin`; schema export and migrations (before the first release).
- Open: the app must bind `Context` before loading `localModule` (koin-android isn't a `core/local` dependency).
- Known environment: module-scoped commands use `-m local`, not `-m core/local`. `core/local/module.yaml` sets `settings.junit: junit-4`; without it `kotlin.test` maps to JUnit 5 and the Robolectric runner finds no tests.
- Carried over: none.

## How to verify

- `./kotlin test -m local -p android` passes: InstantConverterTest (Task 1), VenueDaoTest (Task 2), EventDaoTest (Task 3), EventDaoPagingTest (Task 4), SessionDaoTest (Task 5), MyAttendanceDaoTest (Task 6, plus the reissued-ticket regression test), AppPreferencesTest (Task 7, plus the unknown-theme regression test), AesGcmCipherTest and EncryptedSecureStorageTest (Task 8), LocalModuleTest (Task 10).
- `./kotlin build -m local -p android` passes (Task 9).
- `scripts/lint.sh` passes (Task 11). README lists every public declaration by package; `docs/architecture.md` has the three `core/local` decisions. iOS sources (builders, preferences path, `KeychainSecureStorage`) need an iOS compile once Xcode is back.

## Changes by task

### Task 1: Module and Instant converter
- `libs.versions.toml`: Room, sqlite (bundled, framework), DataStore preferences core 1.3.0 (latest stable), okio 3.17.0 (matches what DataStore pulls in).
- `project.yaml` lists `core/local`; `core/local/module.yaml` with the KSP processor list `[ $libs.room.compiler ]`.
- `InstantConverter` (epoch millis) and `InstantConverterTest`; `core/local/README.md` with the dependency rule, an entity stub and the declarations list.
- Task text says `-m core/local`; the tool needs `-m local`. Test and build both pass with it.
- iOS not built (deferred).
- Tokens: ~93k (implementer 74.9k, review 18.1k)

### Task 2: Database, builders, test harness and venues
- `Android254Database`, `DatabaseFactory` (`BundledSQLiteDriver`, `Dispatchers.IO`), Android and iOS `android254DatabaseBuilder`; `VenueEntity` (wifi flattened) and `VenueDao`.
- Test harness: `RobolectricTests` and `inMemoryDatabase()` expect/actuals; `VenueDaoTest` covers read-back, unknown ID and replace. README lists the new declarations.
- Added `settings.junit: junit-4` to `core/local/module.yaml` (not in the task text): `kotlin.test` resolved to JUnit 5, so `RobolectricTestRunner` found "No runnable methods". This keeps the spec's design (common `kotlin.test` DAO tests).
- Room `Android254DatabaseConstructor` actuals come from KSP; confirmed by the DAO tests running.
- Escalated to Sonnet (Haiku implementer blocked on the JUnit 5 mapping).
- NOTE (review): iOS files `DatabaseBuilder.ios.kt`, `InMemoryDatabase.ios.kt`, `RobolectricTests.ios.kt` are unverified.
- Tokens: ~161k (implementer 91.9k, Sonnet escalation 46.6k, review 22.2k)

### Task 3: Event graph entities with upsert and observe
- `EventEntity`, `SponsorEntity`, `MemberSummaryEntity`, `EventSponsorCrossRef`, `EventAttendeeCrossRef` (FK to `events`, cascade), registered in `Android254Database` (still version 1) with `eventDao()`.
- `EventWithDetails` exposes `sponsors: List<SponsoredBy>` and `attendees` sorted by `position` over the relation lists `sponsorLinks`/`attendeeLinks` (helper relation types `EventSponsorWithSponsor`, `EventAttendeeWithMember`). `EventGraph` is the write input.
- `EventDao` is an abstract class, so `@Transaction upsertEvent(graph)` is a concrete method over protected abstract row helpers; `observeEvent(id)`.
- `EventDaoTest` (4 cases) passes; 10 tests in the module.
- Fix round: README was missing the new declarations (shared rule); added.
- NOTE (review): task Check says `-m core/local`, which doesn't resolve; the working form is `-m local`.
- Tokens: ~164k (implementer 72.9k, review 23.4k, fix round 53.8k, re-review 13.8k)

### Task 4: Event paging and delete
- `EventDao`: `pagingSource(chapterId)` (`@Transaction @Query`, `startsAt ASC, id ASC`), `deleteEvent(id)`, `clearEvents()`; README updated.
- `EventDaoPagingTest` (`Pager(...).flow.asSnapshot()`): chapter filter, order with a same-`startsAt` tie, delete, sponsor relink after delete, clear empties the list. 14 tests in the module.
- Cross-ref removal after delete is checked through results (other event keeps its sponsor; sponsor relinkable), since the DAO has no query over `event_sponsors`.
- NOTE (review): acceptable; both cross-ref tables declare a CASCADE foreign key to `events`.
- Tokens: ~87k (implementer 70.1k, review 16.8k)

### Task 5: Sessions and speakers
- `SessionEntity` (poll flattened, FK to `events` cascade, index on `eventId`), `SpeakerEntity`, `SessionSpeakerCrossRef` (FK to `sessions` cascade); registered with `sessionDao()` (database still version 1). README updated.
- `SessionWithSpeakers`: speakers sorted by `position` via a `speakerLinks` relation (Room's junction relation doesn't expose `position`); `pollSponsor` is a plain `@Relation` on `pollSponsorId`, no FK to sponsors.
- `SessionDao` is an abstract class (`upsertSessions` has a body) with protected helpers; `observeSessions`, `observeSession`.
- `SessionDaoTest` covers order, speaker order, poll sponsor, replace, cascade on `deleteEvent`, unknown ID. 19 tests in the module.
- NOTE (review): the speaker-order assertion (adjusted during the run) checks the given, non-alphabetical order, so a wrong sort would fail it.
- Tokens: ~95k (implementer 73.9k, review 21.4k)

### Task 6: My RSVPs and tickets
- `MyRsvpEntity`, `MyTicketEntity` (unique index on `eventId`, nullable `hall`/`floor` per the task though domain `Ticket` has them non-null), no FK to `events`; `MyAttendanceDao` registered in `Android254Database`. README updated.
- `upsertTicket` uses `@Insert(onConflict = REPLACE)` instead of `@Upsert`, so a new ticket ID for an event that already has one replaces it instead of violating the unique `eventId` index.
- `clearMine()` is a `@Transaction` method over two protected deletes. `MyAttendanceDaoTest` passes; 24 tests in the module.
- NOTE (review): ticket replace-on-upsert (new ID, same event) has no test; the Check only asks for RSVP replace. Optional follow-up.
- Tokens: ~92k (implementer 73.5k, review 18.9k)

### Task 7: AppPreferences on DataStore
- `ThemePreference`, `createPreferencesDataStore(path)`, `AppPreferences` (theme by name with unknown → `System`, home chapter, onboarding, `clear()`); `preferencesPath` on Android (`filesDir`) and iOS (`NSDocumentDirectory`, unverified). README has a new "preferences" section.
- `AppPreferencesTest`: a random temp file per test under `FileSystem.SYSTEM_TEMPORARY_DIRECTORY`, deleted in `@AfterTest`; defaults, setters, `null` home chapter, `clear()`. 30 tests in the module.
- The "unknown stored theme reads as System" rule has no test (not asked for).
- Escalated to Sonnet: the Haiku implementer wrote 4 files in ~51 min, then stopped without tests, README or Check; Sonnet kept those files and finished.
- Tokens: ~137k (implementer 64.5k, Sonnet escalation 54.8k, review 17.4k)

### Task 8: SecureStorage on Android
- `SecureStorage` interface (common); `AesGcmCipher` (Keystore AES-256 GCM key resolved lazily, random 12-byte IV + ciphertext, Base64) and `EncryptedSecureStorage` on DataStore in `src@android`. Production file name and key alias are in KDoc; wiring is Task 10. README has a new "secure" section.
- `AesGcmCipherTest` (4) and `EncryptedSecureStorageTest` (5, temp-file DataStore) as plain JVM host tests with an in-memory key. 39 tests in the module.
- Fix round: the review noted `java.util.Base64` needs API 26+ and the project sets no minSdk, so the cipher now uses stdlib `kotlin.io.encoding.Base64` (with `@OptIn(ExperimentalEncodingApi::class)`); output format unchanged.
- Tokens: ~161k (implementer 77.1k, review 18.8k, fix round 50.5k, re-review 14.2k)

### Task 9: SecureStorage on iOS
- `KeychainSecureStorage` (`src@ios`): one `kSecClassGenericPassword` item per key (account = key), `kSecAttrAccessibleAfterFirstUnlockThisDeviceOnly`; `put` deletes then adds and checks `errSecSuccess`; `get` returns `null` on non-success; `remove` via `SecItemDelete`. Follows the intellisoft `KeychainTokenStorage` pattern. README line added.
- KDoc states the code is unverified on iOS. No test (Keychain can't run on the host JVM; none asked for).
- Android build passes; iOS compile deferred (NF1, Xcode uninstalled).
- NOTE (review): read against the pattern file; differences are account = key, the accessibility attribute and `remove`.
- Tokens: ~81k (implementer 64.5k, review 16.8k)

### Task 10: Koin localModule
- `localModule` (DAO accessor singles, `AppPreferences` with the preferences qualifier) includes `expect val localPlatformModule` (common expect file added, not in the task's file list). Android binds the database, both qualified DataStores, `AesGcmCipher("android254.secure")` and `EncryptedSecureStorage`; iOS binds the database, preferences DataStore and `KeychainSecureStorage` (unverified). README has a `di` section; qualifiers are internal.
- `AppPreferences` is a lambda, not `singleOf`, because its DataStore needs a qualifier.
- koin-android isn't a dependency, so the platform module resolves `Context` from Koin; `LocalModuleTest` uses `startKoin` with a `Context` module rather than `androidContext()`. 41 tests in the module.
- `scripts/lint.sh` fails only on files from Tasks 1–8 (ktlint; detekt `BracesOnIfStatements` in `KeychainSecureStorage`, `StringLiteralDuplication` in the secure tests). Formatter changes to those files were reverted; Task 11 covers them.
- NOTE (review): the app must bind `Context` (`androidContext()` or `single<Context>`) before loading `localModule`; README and KDoc say so.
- Tokens: ~111k (implementer 93.1k, review 18.1k)

### Task 11: README pass and docs
- `docs/architecture.md`: three decisions (bundled driver in production with the framework driver in Android tests; `RobolectricTests` harness; `SecureStorage` as what `core/data` adapts to `TokenStore`).
- `core/local/README.md` was already complete: declarations grouped by package and a five-step "How to add an entity" (covers the task's four, plus conventions and the version bump).
- `scripts/lint.sh --format` touched only `core/local` files (formatting); manual fixes: string constants in the secure tests, braces in `KeychainSecureStorage` (uncompiled). Lint and tests pass.
- NOTE (review): README declarations not checked line by line against `core/local/src*`.
- Tokens: ~94k (implementer 77.0k, review 16.9k)

## Deviations from spec

- R5: `upsertTicket` uses `@Insert(onConflict = REPLACE)`, not `@Upsert`, so a reissued ticket (new ID, same event) replaces the old one (Task 6, guarded by a regression test since review round 1).
- R8: the two DataStores are typed wrappers (`AppPreferencesDataStore`, `SecureDataStore`) instead of qualified `DataStore<Preferences>` bindings, so `AppPreferences` and `EncryptedSecureStorage` bind with `singleOf`. The only lambda left is `AesGcmCipher("android254.secure")`, which takes a string alias (review round 1 fix).
- Build: `core/local/module.yaml` adds `settings.junit: junit-4` (Task 2).
