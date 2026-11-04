# Phase 15: Tasks

Rules for every task:
- The repository KDoc in `core/domain/src/repository/` is the contract. If a step and the KDoc disagree, follow the KDoc and log the mismatch in the walkthrough.
- Module-scoped commands take the last path segment: `-m network`, `-m local`, `-m data`, `-m testing`, `-m domain`, `-m shared`.
- Send build and lint output to a scratchpad log and grep it for `error:`, `FAILED`, `e:`.
- Don't run an emulator, `./kotlin run` or `adb`.
- `src@ios` / `test@ios` code is written but not compiled (Xcode uninstalled). Log it as deferred.
- Tests assert results (returned values, emitted sequences, stored rows), not calls. Use hand-written fakes, no mocking library.

```
1. Refresh keeps tokens on transient failures (network)
2. TokenStore.awaitLoaded hook (network)
   └─> 3. core/data module + error mapping
         ├─> 4. SecureTokenStore
         ├─> 5. Connectivity monitor (domain, data, testing)
         └─> 8. Event mappers ──────────────┐
6. Paged-sync schema (local)                │
   ├─> 7. Stable sessions + deleteTicket    │
   │     └──────────────────────────────────┴─> 9. Event repository: single reads
   └─> 17. Sync-ready event DAO + transaction runner (local)
         └──────────────── 9 + 17 ──────────────> 10. EventRemoteMediator
                                                        └─> 11. observeEvents + refresh
               3 + 7 ─> 12. RSVP and ticket repository
               3 ─────> 13. Check-in repository
          4, 5, 11, 12, 13 ─> 14. dataModule
                                └─> 15. shared wiring
                                └─> 16. Airplane-mode integration test
18. Network permissions in the app manifest
3 ─────> 19. write: Persistent strategy
           ├─> 20. RSVP retries (revises 12)
           ├─> 21. Check-in retries (revises 13)
           └─> 22. write: OfflineFirst strategy
20 + 21 ─> 23. Drop UUID opt-in markers (revises 12, 13)
```

Tasks 1 and 6 have no dependencies on each other and can go in either order.

Tasks 19 to 22 came from Review 1.

Task 23 came from Review 2.

---

### Task 1: Refresh keeps tokens on transient failures
**Serves:** R1
**Files:** `core/network/src/HttpClientFactory.kt`, `core/network/test/TokenRefreshTest.kt`, `core/network/README.md`

- [x] In `refreshAccessTokens`, clear the store and return `null` only when `auth/refresh` answers 400 or 401.
- [x] On a 5xx or an exception from the refresh call (timeout, no connection), keep the tokens and make the original call fail as `Failure(Server)` (5xx) or `Failure(Unreachable)` (exception), not `Unauthorized`. Rethrowing from the refresh so `safeRequest` maps it is one way; keep `CancellationException` rethrown as today. Update the KDoc above the function.
- [x] Tests in `TokenRefreshTest` with `MockEngine`: (a) refresh throws an `IOException`: result is `Failure(Unreachable)`, `tokens.value` unchanged; (b) refresh 503: `Failure(Server)`, tokens unchanged; (c) refresh 401 and (d) refresh 400: `Failure(Unauthorized)`, `tokens.value == null`; (e) after (a), a second call whose refresh succeeds returns `Success` and stores the rotated tokens. Existing tests still pass.
- [x] Update the refresh line in `core/network/README.md` if it describes clearing on any failure.
- [x] Check: `./kotlin test -m network`, then `scripts/lint.sh`
- [x] Commit: `fix(core/network): keep tokens when a refresh fails on the network or a 5xx`

### Task 2: `TokenStore.awaitLoaded` hook
**Serves:** R2
**Files:** `core/network/src/auth/TokenStore.kt`, `core/network/src/HttpClientFactory.kt`, `core/network/test/HttpClientTest.kt`, `core/network/README.md`

- [x] Add `suspend fun awaitLoaded() {}` to `TokenStore` with KDoc: suspends until stored tokens are in `tokens`; the default returns at once. `InMemoryTokenStore` keeps the default.
- [x] Call `tokenStore.awaitLoaded()` before the client first reads `tokens.value` for a request (the `tokenSyncPlugin` `onRequest` hook and the bearer `loadTokens`), so a request can't read tokens before they load.
- [x] Test in `HttpClientTest`: a test `TokenStore` whose `awaitLoaded()` waits on a `CompletableDeferred` and then sets tokens. Start a request, complete the deferred, and assert the request reached `MockEngine` with `Authorization: Bearer <stored access token>`. Also assert a request with a default store still sends no header when empty.
- [x] Add `awaitLoaded` to `core/network/README.md`.
- [x] Check: `./kotlin test -m network`, then `scripts/lint.sh`
- [x] Commit: `feat(core/network): let a token store finish loading before requests read it`

### Task 3: `core/data` module and error mapping
**Serves:** R3, NF1, NF2
**Files:** `core/data/module.yaml`, `project.yaml`, `core/data/src/error/ErrorMapping.kt`, `core/data/test/error/ErrorMappingTest.kt`, `core/data/test/support/`, `core/data/test@android/support/`, `core/data/test@ios/support/`, `core/data/README.md`

- [x] Create `core/data/module.yaml` as a `kmp/lib` for `android, iosArm64, iosSimulatorArm64`, modelled on `core/local/module.yaml`: dependencies `//core/domain`, `//core/network`, `//core/local`, `$libs.koin.core`, `$libs.kotlinx.coroutines.core`, `$libs.kotlinx.datetime`, `$libs.kotlinx.serialization.json`, `$libs.androidx.paging.common`, `$libs.room.runtime`; test dependencies `$libs.kotlinx.coroutines.test`, `$libs.androidx.paging.testing`, `$libs.ktor.client.mock`; Android test dependencies as in `core/local` (Robolectric, JUnit, androidx test core, sqlite framework); `settings.junit: junit-4`; serialization enabled as in `core/network/module.yaml`. Add `core/data` to `project.yaml`. Package `ke.kotlinke.android254.core.data`.
- [x] Copy the test support pattern from `core/local`: `expect fun inMemoryDatabase(): Android254Database` and the `RobolectricTests` base, with Android and iOS actuals, under `core/data/test*/support/`.
- [x] Add `internal fun NetworkError.toDomainError(): DomainError` and `internal inline fun <T, R> NetworkResult<T>.toDomainResult(transform: (T) -> R): DomainResult<R>` with the mapping in spec R3.
- [x] `ErrorMappingTest`: one test per `NetworkError` case asserting the exact `DomainError`, including `Server(503, null)` → `Unknown("HTTP 503")`, `Unknown(null, null)` → `Unknown(null)` and `Validation("title", null)` → `Validation("title", "")`; plus `toDomainResult` on a `Success` and a `Failure`.
- [x] Write `core/data/README.md`: purpose, dependency rule (roadmap → Module layout), test commands (`-m data`), and a Public API section (empty for now; internal helpers aren't listed).
- [x] Check: `./kotlin test -m data`, then `scripts/lint.sh`
- [x] Commit: `feat(core/data): add the data module and map network errors to domain errors`

### Task 4: `SecureTokenStore`
**Serves:** R2
**Files:** `core/data/src/auth/SecureTokenStore.kt`, `core/data/test/auth/SecureTokenStoreTest.kt`, `core/data/README.md`

- [x] Add public `SecureTokenStore(secureStorage: SecureStorage) : TokenStore`. `tokens` starts `null`. `awaitLoaded()` reads key `auth.tokens` once (guarded by a `Mutex` and a loaded flag), decodes `AuthTokensDto` with a local `Json { ignoreUnknownKeys = true }`, and sets `tokens`. A value that fails to decode is removed and reads as `null`.
- [x] `save(tokens)` writes the JSON and sets `tokens`; `clear()` removes the key and sets `null`. Both mark the store loaded, so a later `awaitLoaded()` doesn't overwrite them.
- [x] Tests with a hand-written in-memory `SecureStorage` fake: save then a new `SecureTokenStore` on the same storage gives the same tokens after `awaitLoaded()`; clear then a new store gives `null`; a corrupt stored string gives `null` and the key is gone; `save` before `awaitLoaded()` is not overwritten by the load.
- [x] Add `SecureTokenStore` to `core/data/README.md`.
- [x] Check: `./kotlin test -m data`, then `scripts/lint.sh`
- [x] Commit: `feat(core/data): store auth tokens in secure storage`

### Task 5: Connectivity monitor
**Serves:** R4
**Files:** `core/domain/src/connectivity/ConnectivityMonitor.kt`, `core/domain/README.md`, `core/data/src/connectivity/`, `core/data/src@android/connectivity/`, `core/data/src@ios/connectivity/`, `core/data/test@android/connectivity/`, `core/testing/src/connectivity/FakeConnectivityMonitor.kt`, `core/testing/test/`, `core/testing/README.md`, `core/data/README.md`

- [x] Add `interface ConnectivityMonitor { val isOnline: Flow<Boolean> }` to `core/domain` with KDoc: emits the current state on collect, then each change, without repeats. List it in `core/domain/README.md`.
- [x] In `core/data`, add `expect class PlatformConnectivityMonitor : ConnectivityMonitor`. Android actual takes a `Context` and uses a `callbackFlow` over `ConnectivityManager.registerDefaultNetworkCallback`, emitting whether the network has `NET_CAPABILITY_INTERNET`, starting with the current state, `distinctUntilChanged()`. iOS actual uses `NWPathMonitor` (`nw_path_monitor_create`, satisfied path = online), uncompiled.
- [x] Android Robolectric test: with no active network (`ShadowConnectivityManager`), the first emission is `false`; with a connected network that has internet capability, it is `true`.
- [x] Add `FakeConnectivityMonitor(initial: Boolean = true)` to `core/testing` with `set(online: Boolean)`, backed by a `MutableStateFlow`. Test: emits `initial`, then each new value, and setting the same value twice emits once. List it in `core/testing/README.md`.
- [x] List `PlatformConnectivityMonitor` in `core/data/README.md`. Log the iOS actual as deferred.
- [x] Check: `./kotlin test -m domain`, `./kotlin test -m data`, `./kotlin test -m testing`, then `scripts/lint.sh`
- [x] Commit: `feat(core/data): add a connectivity monitor with a fake`

### Task 6: Paged-sync schema in `core/local`
**Serves:** R5
**Files:** `core/local/src/events/` (new `EventRemoteKeyEntity.kt`, `ChapterEventListEntity.kt`; `EventDao.kt`; `Android254Database.kt` entities list), `core/local/test/events/EventDaoTest.kt`, `core/local/test/events/EventDaoPagingTest.kt`, `core/local/README.md`

- [x] Add `EventRemoteKeyEntity(chapterId: String /* PK */, nextCursor: String?, lastSyncedAt: Instant?)` (table `event_remote_keys`) and `ChapterEventListEntity(chapterId, eventId, position: Int)` (table `chapter_event_list`, primary key `(chapterId, eventId)`, foreign key to `events.id` with `onDelete = CASCADE`, index on `eventId`). Register both in `Android254Database`, version still 1.
- [x] In `EventDao`: `upsertEvents(graphs: List<EventGraph>)` in one `@Transaction` (reusing the per-event body); `replaceChapterList(chapterId, eventIds, nextCursor, syncedAt: Instant)` that deletes the chapter's membership and key, then inserts membership at positions `0..n-1` and the key with `lastSyncedAt = syncedAt`; `appendToChapterList(chapterId, eventIds, nextCursor)` that inserts after the current max position and updates the key; `remoteKey(chapterId): EventRemoteKeyEntity?`; `clearChapterList(chapterId)`. Remove `clearEvents()`.
- [x] Change `pagingSource(chapterId)` to join `chapter_event_list` and order by `position`.
- [x] Tests (in-memory DB): `pagingSource` follows `position`, not `startsAt`; an append continues positions; `clearChapterList` empties the chapter's page but `observeEvent` and `SessionDao.observeSessions` for its event still return data; another chapter's list is untouched; deleting an event removes its membership row; `remoteKey` reads back the stored cursor and `lastSyncedAt` (and `null` for an unknown chapter). Update tests that used `clearEvents()`.
- [x] Update `core/local/README.md` (new entities and DAO functions, `clearEvents` removed).
- [x] Check: `./kotlin test -m local`, then `scripts/lint.sh`
- [x] Commit: `feat(core/local): add chapter event lists and remote keys for paged sync`

### Task 18: Declare network permissions in the app manifest
**Serves:** R4
**Files:** `androidApp/src/AndroidManifest.xml`

- [x] Add `<uses-permission android:name="android.permission.INTERNET" />` and `<uses-permission android:name="android.permission.ACCESS_NETWORK_STATE" />` to `androidApp/src/AndroidManifest.xml`, above `<application>`. Today both reach the app only through library manifests, so the app shouldn't depend on those libraries keeping them.
- [x] Check: `./kotlin build -m androidApp -p android`, confirm both permissions are in the merged debug manifest under `build/tasks/_androidApp_buildAndroidDebug/`, then `scripts/lint.sh`
- [x] Commit: `fix(androidApp): declare the network permissions the app needs`

### Task 7: Stable sessions and `deleteTicket`
**Serves:** R5
**Files:** `core/local/src/events/SessionDao.kt`, `core/local/src/attendance/MyAttendanceDao.kt`, `core/local/test/events/SessionDaoTest.kt`, `core/local/test/attendance/MyAttendanceDaoTest.kt`, `core/local/README.md`

- [x] Change `SessionDao.upsertSessions(eventId, sessions)` to delete only that event's sessions whose IDs aren't in the payload (`NOT IN (:ids)`; all of them when the payload is empty), upsert the rest, and replace speaker links for the sessions in the payload. Still one transaction.
- [x] Add `MyAttendanceDao.deleteTicket(eventId)`.
- [x] Tests: a session present in two upserts with a changed title reads back with the new title and same ID; a session dropped from the second payload is gone; an empty payload removes all of the event's sessions; another event's sessions are untouched; `deleteTicket` removes only that event's ticket.
- [x] Update `core/local/README.md`.
- [x] Check: `./kotlin test -m local`, then `scripts/lint.sh`
- [x] Commit: `feat(core/local): keep session rows stable across upserts and delete one ticket`

### Task 8: Event mappers
**Serves:** R6
**Files:** `core/data/src/events/EventMappers.kt`, `core/data/test/events/EventMappersTest.kt`

- [x] Read `core/network/src/events/EventDtos.kt`, `core/local/src/events/*` and `core/domain/src/events/` first. Add internal mappers: `EventDto.toGraph(): EventGraph` (venue with Wi-Fi, sponsors with role, attendee previews), `EventWithDetails.toDomain(): Event` (location `InPerson(venue)` or `Online(joinUrl)`, capped attendees with the DTO's total count, status), `SessionDto.toEntities(): Pair<SessionEntity, List<SpeakerEntity>>` and `SessionWithSpeakers.toDomain(): Session` (kind, speakers in order, optional `LivePoll` with sponsor).
- [x] If an entity is missing a field the domain needs (e.g. attendee total count), stop and report it rather than inventing a column.
- [x] Tests on the in-memory DB: for an in-person event with Wi-Fi, Host and Support sponsors and attendees, `dto.toGraph()` written with `upsertEvent` and read back with `observeEvent(id).first()!!.toDomain()` equals the expected `Event`; same for an online event and a cancelled event; a Panel session with two speakers and a poll, written with `upsertSessions` and read back, equals the expected `Session`.
- [x] Check: `./kotlin test -m data`, then `scripts/lint.sh`
- [x] Commit: `feat(core/data): map events and sessions between DTOs, entities and domain models`

### Task 9: Event repository, single reads
**Serves:** R6
**Files:** `core/data/src/events/OfflineFirstEventRepository.kt`, `core/data/test/support/FakeEventsApi.kt`, `core/data/test/events/OfflineFirstEventRepositoryTest.kt`, `core/data/README.md`

- [x] Add public `OfflineFirstEventRepository(eventsApi: EventsApi, eventDao: EventDao, sessionDao: SessionDao) : EventRepository`. `observeEvents` and `refresh` may `TODO()` until Task 11.
- [x] `observeEvent(id)`: a `channelFlow` that forwards the DAO's mapped non-null rows as `Success`, and on start fetches `getEvent(id)`. Success → `upsertEvent`. `NotFound` → `deleteEvent(id)` and send `Failure(NotFound)`. Other failure → send the mapped failure only if nothing was cached. Use `distinctUntilChanged()`. `observeSession(id)` works the same with `getSession` and `SessionDao`.
- [x] `observeSessions(eventId)`: emits the cached list (only if non-empty or after the fetch), fetches `getSessions(eventId)` and stores it with `upsertSessions`; never emits a failure; after a failed fetch with no cache it emits `emptyList()`.
- [x] Hand-written `FakeEventsApi` in test support: per-function queues of `NetworkResult`s, plus a way to hold a call on a `CompletableDeferred` so tests can see the cached emission before the fresh one.
- [x] Tests asserting emitted sequences: cached then fresh (`[Success(cached), Success(fresh)]`); unreachable with cache → `[Success(cached)]` only; unreachable with no cache → `[Failure(Network)]`; 404 with cache → `[Success(cached), Failure(NotFound)]` and the row is gone; sessions cached then fresh; sessions fetch failure keeps the cached list. Add the class to `core/data/README.md`.
- [x] Check: `./kotlin test -m data`, then `scripts/lint.sh`
- [x] Commit: `feat(core/data): read events and sessions cache-first`

### Task 10: `EventRemoteMediator`
**Serves:** R7
**Files:** `core/data/src/events/EventRemoteMediator.kt`, `core/data/test/events/EventRemoteMediatorTest.kt`

- [x] Add internal `EventRemoteMediator(chapterId, eventsApi, eventDao, transactionRunner: DatabaseTransactionRunner, clock: Clock = Clock.System) : RemoteMediator<Int, EventWithDetails>` (`@OptIn(ExperimentalPagingApi::class)`), `initialize()` returning `LAUNCH_INITIAL_REFRESH`.
- [x] `load`: REFRESH → `getChapterEvents(chapterId, cursor = null, limit = state.config.pageSize)`, then `upsertEvents` and `replaceChapterList` with the page's IDs and `nextCursor`. APPEND → read `remoteKey(chapterId)`; a missing key or `null` cursor returns `Success(endOfPaginationReached = true)`; otherwise fetch with that cursor, `upsertEvents`, drop any IDs already in `chapterEventIds(chapterId)`, then `appendToChapterList` with the rest and the new cursor. PREPEND → `Success(endOfPaginationReached = true)`. `endOfPaginationReached` is `nextCursor == null`. A failure returns `MediatorResult.Error(DomainException(error.toDomainError()))` and writes nothing. Write events and membership inside one `transactionRunner.inTransaction { … }`, so the page invalidates once; REFRESH passes `clock.now()` as `syncedAt`.
- [x] Tests (in-memory DB, `FakeEventsApi`, `PagingState` built with an empty page list): REFRESH stores the page in server order and the cursor; APPEND adds the next page after it; APPEND with a `null` cursor reports end without a call; an APPEND page that repeats an ID already listed keeps that event at its earlier position, updates its row, adds the new IDs after the last position and stores the new cursor; a page of only repeats still stores the new cursor; REFRESH failure with existing rows returns `Error` holding `Network` and leaves the rows and cursor unchanged; a second REFRESH replaces membership but the dropped event's sessions are still readable.
- [x] Check: `./kotlin test -m data`, then `scripts/lint.sh`
- [x] Commit: `feat(core/data): page chapter events through a remote mediator`

### Task 11: `observeEvents` and `refresh`
**Serves:** R6, R7
**Files:** `core/data/src/events/OfflineFirstEventRepository.kt`, `core/data/test/events/OfflineFirstEventRepositoryTest.kt`

- [x] `observeEvents(chapterId)`: `Pager(PagingConfig(pageSize = 20), remoteMediator = EventRemoteMediator(...), pagingSourceFactory = { eventDao.pagingSource(chapterId) }).flow.map { it.map(EventWithDetails::toDomain) }`.
- [x] `refresh(chapterId)`: fetch the first page; on success store it as the mediator's REFRESH does (share the code), then fetch and store sessions for each event in it. Return `Success(Unit)`, or the first failure mapped (a chapter 404 is `NotFound`).
- [x] Tests: `observeEvents(...).asSnapshot()` returns the API's events in server order, mapped to domain; with the API unreachable and rows already cached, `asSnapshot()` still returns the cached events; `refresh` stores the page and each event's sessions (`observeSessions` emits them); `refresh` on an unreachable API returns `Failure(Network)` and leaves the cache.
- [x] Check: `./kotlin test -m data`, then `scripts/lint.sh`
- [x] Commit: `feat(core/data): page and refresh a chapter's events`

### Task 12: RSVP and ticket repository
**Serves:** R8
**Files:** `core/data/src/attendance/AttendanceMappers.kt`, `core/data/src/attendance/OfflineFirstRsvpRepository.kt`, `core/data/test/support/FakeRsvpApi.kt`, `core/data/test/attendance/`, `core/data/README.md`

- [x] Read `core/network/src/attendance/RsvpDtos.kt`, `core/local/src/attendance/*` and the domain `Rsvp`, `RsvpStatus`, `Ticket`. Add internal mappers `RsvpDto.toEntity()`, `MyRsvpEntity.toDomain()`, `TicketDto.toEntity()`, `MyTicketEntity.toDomain()`, covering every `RsvpStatus` including `Waitlisted(position)`.
- [x] Add public `OfflineFirstRsvpRepository(rsvpApi: RsvpApi, attendanceDao: MyAttendanceDao) : RsvpRepository` per spec R8 and the KDoc. `rsvp` and `cancelRsvp` create the idempotency key with `Uuid.random().toString()` once per call. After a Going `rsvp`, fetch and store the ticket (ignore its failure). `cancelRsvp` calls `deleteTicket(eventId)` on success.
- [x] `observeRsvp` and `observeTicket` follow the same channelFlow shape as Task 9: cache first, fetch on start; `observeRsvp` maps a missing row to `Rsvp(eventId, NotResponded)` and never fails; `observeTicket` handles 404 (delete, `Failure(NotFound)`), 401 (`Failure(Unauthorized)`) and unreachable without cache (`Failure(Network)`).
- [x] Tests asserting results: mapper round trips through Room for each RSVP status and a ticket with and without `hall`/`floor`; `observeRsvp` emits `[NotResponded, Going]` for a first fetch, and emits the waitlisted status after `rsvp` returns it; `rsvp` 409 returns `Failure(Conflict)`; `cancelRsvp` returns `Cancelled` and `observeTicket` then emits `Failure(NotFound)` once the server says 404; `observeTicket` cached then fresh; guest (401) gives `Failure(Unauthorized)` for the ticket and `NotResponded` for the RSVP. Add the class to the README.
- [x] Check: `./kotlin test -m data`, then `scripts/lint.sh`
- [x] Commit: `feat(core/data): add the offline-first RSVP and ticket repository`

### Task 13: Check-in repository
**Serves:** R9
**Files:** `core/data/src/attendance/NetworkCheckInRepository.kt`, `core/data/src/attendance/CheckInMappers.kt`, `core/data/test/support/FakeCheckInApi.kt`, `core/data/test/attendance/NetworkCheckInRepositoryTest.kt`, `core/data/README.md`

- [x] Read `core/network/src/attendance/CheckInDtos.kt` and the domain `CheckInResult`, `CheckInSummary`. Add internal mappers to `CheckInResult` (`CheckedIn`, `AlreadyCheckedIn`, `NotOnList`) and `CheckInSummary`.
- [x] Add public `NetworkCheckInRepository(checkInApi: CheckInApi) : CheckInRepository`. `checkIn` and `undoLastCheckIn` use a new `Uuid.random()` key per call; on success they refetch the summary into the in-memory cache and invalidate the current recent-check-ins `PagingSource`.
- [x] `observeSummary(eventId)`: emits the cached summary for the event when there is one (`MutableStateFlow<Map<EventId, CheckInSummary>>`), fetches on start, and emits each later cache update; with no cache a failure is emitted mapped (`NotFound`, `Forbidden`, `Unauthorized`, `Network`).
- [x] `observeRecentCheckIns(eventId)`: `Pager` over an internal `PagingSource<String, CheckInResult>` keyed by cursor that calls `getRecentCheckIns`; a failure returns `LoadResult.Error(DomainException(mapped))`.
- [x] Tests asserting results: each of the three `CheckInResult`s; 403 → `Failure(Forbidden)`; 409 → `Failure(Conflict)`; `undoLastCheckIn` 409 → `Failure(Conflict)`; a collector of `observeSummary` sees the summary before and after a successful `checkIn` (counts change); `asSnapshot()` returns recent check-ins newest first across two pages; a 403 page load surfaces `Forbidden`. Add the class to the README, and log the "pages from the network" KDoc deviation in the walkthrough.
- [x] Check: `./kotlin test -m data`, then `scripts/lint.sh`
- [x] Commit: `feat(core/data): add the check-in repository`

### Task 14: `dataModule`
**Serves:** R10
**Files:** `core/data/src/di/DataModule.kt`, `core/data/src@android/di/`, `core/data/src@ios/di/`, `core/data/test@android/di/DataModuleTest.kt`, `core/data/README.md`

- [x] Add public `val dataModule: Module` with `singleOf(::SecureTokenStore) { bind<TokenStore>() }`, `singleOf(::OfflineFirstEventRepository)`, `singleOf(::OfflineFirstRsvpRepository)`, `singleOf(::NetworkCheckInRepository)` (concrete types only, no domain interface binding), and the connectivity monitor from an `expect val dataPlatformModule` that `dataModule` includes (`singleOf(::PlatformConnectivityMonitor) { bind<ConnectivityMonitor>() }`; the Android one needs a `Context` from the graph). Follow the `[scope]Of` rules in the preferences; any lambda gets a one-line comment.
- [x] Robolectric `DataModuleTest`: start Koin with `localModule`, `networkModule`, `dataModule`, a `Context` and a `NetworkConfig`, and assert `get<TokenStore>()` is a `SecureTokenStore`, `get<ConnectivityMonitor>()` resolves, and each of the three repository classes resolves. Stop Koin after each test.
- [x] Add `dataModule` and what the app must bind (`Context` on Android, `NetworkConfig`) to the README.
- [x] Check: `./kotlin test -m data`, then `scripts/lint.sh`
- [x] Commit: `feat(core/data): add the data Koin module`

### Task 15: Wire the data layer into `shared`
**Serves:** R10
**Files:** `shared/module.yaml`, `shared/src/di/AppModule.kt`, `shared/src/di/RepositoryModule.kt`, `shared/src@android/` (platform module), `androidApp/src/MainActivity.kt` if the `Context` binding is passed from there, `shared/test/`, `docs/architecture.md` → Dependency injection

- [x] Add `//core/data`, `//core/network` and `//core/local` to `shared/module.yaml`. `appModule` includes `networkModule`, `localModule` and `dataModule`, and binds `NetworkConfig(baseUrl = BackendConfig.BASE_URL)` from a new `shared/src/di/BackendConfig.kt` constant (use the host in `docs/api/contract.md` if it names one, otherwise a placeholder; log which in the walkthrough).
- [x] Bind the Android `Context` through the platform modules passed to `initKoin` (application context from `MainActivity`), without adding koin-android to `core/*`.
- [x] `repositoryModule`: keep every repository on its fake, and add `ConnectivityMonitor` bound to the real one from `dataModule` (no extra line if `dataModule` already binds it). Update the file comment to show the switch, e.g. `singleOf(::OfflineFirstEventRepository) { bind<EventRepository>() }`.
- [x] Test in `shared/test` (Android, Robolectric if a `Context` is needed): start Koin with `appModule` plus an override module that replaces one line with the real `EventRepository`, and assert `get<EventRepository>()` is an `OfflineFirstEventRepository`; repeat for `RsvpRepository` and `CheckInRepository`. A second test asserts the default `appModule` still gives the fakes.
- [x] Update `docs/architecture.md` → Dependency injection with the new modules and the switch line.
- [x] Check: `./kotlin test -m shared`, `./kotlin build -m androidApp -p android`, then `scripts/lint.sh`
- [x] Commit: `feat(shared): load the data layer and keep repositories on fakes`

### Task 16: Airplane-mode integration test
**Serves:** R11
**Files:** `core/data/test@android/integration/AirplaneModeIntegrationTest.kt`, `core/data/test/fixtures/` (JSON copied from `docs/api/contract.md`)

- [x] Add JSON fixtures for one in-person event with a venue and Wi-Fi, and a ticket for it, copied from the contract's examples.
- [x] Robolectric test: start Koin with `networkModule`, `dataModule`, an in-memory `Android254Database` (and its DAOs), a `NetworkConfig`, a signed-in `InMemoryTokenStore` override for `TokenStore`, and an `HttpClient` override built with `createHttpClient(config, tokenStore, mockEngine)`. The `MockEngine` serves the fixtures while `online = true` and throws an `IOException` when `online = false`.
- [x] Online: collect `observeTicket(eventId)` and `observeEvent(eventId)` until each emits `Success`. Then set `online = false`, build new `OfflineFirstRsvpRepository` and `OfflineFirstEventRepository` instances on the same database (simulating a restart), and assert their first emissions are `Success` with the same ticket and the same `Venue` (including Wi-Fi), and that no `Failure` follows within the test's run of the fetch.
- [x] Check: `./kotlin test -m data -p android`, then `./kotlin test -p android` as CI runs it, then `scripts/lint.sh`
- [x] Commit: `test(core/data): ticket and venue survive airplane mode`

### Task 17: Sync-ready event DAO and transaction runner
**Serves:** R5
**Files:** `core/local/src/events/EventDao.kt`, `core/local/src/database/DatabaseTransactionRunner.kt`, `core/local/src/di/LocalModule.kt`, `core/local/test/events/EventDaoTest.kt`, `core/local/test/database/DatabaseTransactionRunnerTest.kt`, `core/local/test@android/di/LocalModuleTest.kt`, `core/local/README.md`

- [x] Add `EventDao.deleteEventsByIds(ids: List<String>)` (`DELETE FROM events WHERE id IN (:ids)`) and `EventDao.chapterEventIds(chapterId): List<String>` (the chapter's membership event IDs ordered by `position`).
- [x] Add public `interface DatabaseTransactionRunner { suspend fun <R> inTransaction(block: suspend () -> R): R }` and internal `RoomTransactionRunner(database: Android254Database)` that runs the block with `database.useWriterConnection { it.immediateTransaction { block() } }`. Bind it in `localModule` with `singleOf(::RoomTransactionRunner) { bind<DatabaseTransactionRunner>() }`.
- [x] Tests (in-memory DB): `deleteEventsByIds` removes the named events, their membership rows and their sessions, leaves other events, and ignores unknown IDs; `chapterEventIds` returns IDs in `position` order and an empty list for an unknown chapter; an `inTransaction` block that upserts an event then throws leaves no event row, and one that returns keeps its writes and returns the block's value. Extend `LocalModuleTest` to resolve `DatabaseTransactionRunner`.
- [x] Add the new functions and `DatabaseTransactionRunner` to `core/local/README.md`.
- [x] Check: `./kotlin test -m local`, then `scripts/lint.sh`
- [x] Commit: `feat(core/local): add sync-ready event deletes, ID reads and a transaction runner`

### Task 19: `write` with the Persistent strategy
**Serves:** R12
**Files:** `core/data/src/write/WriteStrategy.kt`, `core/data/src/write/PersistentWrite.kt`, `core/data/test/write/PersistentWriteTest.kt`, `core/data/README.md`

- [x] In `WriteStrategy.kt` add `internal sealed interface WriteStrategy` with `data object Persistent` and `data object OfflineFirst`; `internal data class RetryPolicy(maxAttempts: Int = 3, initialDelay: Duration = 1.seconds, factor: Double = 2.0, maxDelay: Duration = 10.seconds)`; `internal sealed interface WriteResult<out T>` with `Synced(value: T)`, `Pending` and `NeedsAttention(error: DomainError)`; `internal val NetworkError.isRetriable: Boolean`, true only for `Unreachable` and `Server`; and `internal fun <T> WriteResult<T>.toDomainResult(): DomainResult<T>` (`Synced` → `Success`, `NeedsAttention` → `Failure`, `Pending` → `Failure(Network)`).
- [x] In `PersistentWrite.kt` add `internal suspend fun <T> pushWithRetry(policy: RetryPolicy, push: suspend () -> NetworkResult<T>): NetworkResult<T>`, which calls `push`, and on a retriable failure with attempts left waits with `delay` and calls again, without catching `CancellationException`. Add `internal suspend fun <T> write(strategy: WriteStrategy.Persistent, remotePush: suspend () -> NetworkResult<T>, onSynced: suspend (T) -> Unit, onNeedsAttention: suspend (DomainError) -> Unit, policy: RetryPolicy = RetryPolicy()): WriteResult<T>`. `Success` runs `onSynced` and returns `Synced`; any failure runs `onNeedsAttention` with the mapped error and returns `NeedsAttention`.
- [x] Tests with `runTest` (virtual time, never a real wait): success first time makes one attempt and returns `Synced`; `Unreachable` then success returns `Synced` after 1 s of virtual time; `Server(503)` twice then success returns `Synced`; three `Unreachable` return `NeedsAttention(Network)` after 3 attempts and 3 s; `Conflict`, `Validation`, `Forbidden`, `NotFound`, `Unauthorized` and `Unknown(429, null)` each make one attempt and return `NeedsAttention` with the mapped error; with `maxAttempts = 6` the wait never passes `maxDelay`; cancelling during the wait stops further attempts; `toDomainResult` maps each `WriteResult` case.
- [x] Add a "Write strategies" section to `core/data/README.md` saying when to use Persistent.
- [x] Check: `./kotlin test -m data -p android`, then `scripts/lint.sh`
- [x] Commit: `feat(core/data): add a persistent write strategy with exponential backoff`

### Task 20: Retry RSVP writes (revises Task 12)
**Serves:** R12
**Files:** `core/data/src/attendance/OfflineFirstRsvpRepository.kt`, `core/data/test/attendance/OfflineFirstRsvpRepositoryTest.kt`, `core/data/test/support/FakeRsvpApi.kt`

- [x] In `rsvp` and `cancelRsvp`, create the key once at the start of the call and send with `write(WriteStrategy.Persistent, ...)`, passing that key on every attempt. Move the store and ticket steps into `onSynced` and return with `toDomainResult`, mapping the value as today. Behaviour after the result stays as it is.
- [x] Have `FakeRsvpApi` record the idempotency keys it receives, if it doesn't already. The key the backend receives is the result here, so asserting on it is allowed.
- [x] Tests with `runTest`: `rsvp` with `Unreachable` then `Success` returns the RSVP, stores it, and the API received the same key twice; three `Unreachable` return `Failure(Network)` and store nothing; 409 returns `Failure(Conflict)` after one attempt; `cancelRsvp` with `Server(503)` then `Success` returns `Cancelled` and deletes the ticket; two separate `rsvp` calls use different keys. Update existing tests only where the extra attempts need more queued replies.
- [x] Check: `./kotlin test -m data -p android`, then `scripts/lint.sh`
- [x] Commit: `fix(core/data): retry RSVP writes with one idempotency key`

### Task 21: Retry check-in writes (revises Task 13)
**Serves:** R12
**Files:** `core/data/src/attendance/NetworkCheckInRepository.kt`, `core/data/test/attendance/NetworkCheckInRepositoryTest.kt`, `core/data/test/support/FakeCheckInApi.kt`

- [x] In `checkIn` and `undoLastCheckIn`, create the key once at the start of the call and send with `write(WriteStrategy.Persistent, ...)`, passing that key on every attempt. Move the summary refetch and paging invalidation into `onSynced` and return with `toDomainResult`, mapping the value as today.
- [x] Have `FakeCheckInApi` record the idempotency keys it receives, if it doesn't already.
- [x] Tests with `runTest`: `checkIn` with `Unreachable` then `CheckedIn` returns `CheckedIn` and the API received the same key twice; three `Unreachable` return `Failure(Network)`; 403 returns `Failure(Forbidden)` after one attempt; `undoLastCheckIn` with `Server(503)` then success returns success; `undoLastCheckIn` 409 returns `Failure(Conflict)` after one attempt. Update existing tests only where the extra attempts need more queued replies.
- [x] Check: `./kotlin test -m data -p android`, then `scripts/lint.sh`
- [x] Commit: `fix(core/data): retry check-in writes with one idempotency key`

### Task 22: `write` with the OfflineFirst strategy
**Serves:** R13
**Files:** `core/data/src/write/OfflineFirstWrite.kt`, `core/data/test/write/OfflineFirstWriteTest.kt`, `core/data/README.md`, `docs/roadmap.md`

- [x] Add `internal suspend fun <T> resendWrite(remotePush: suspend () -> NetworkResult<T>, onSynced: suspend (T) -> Unit, onNeedsAttention: suspend (DomainError) -> Unit, policy: RetryPolicy = RetryPolicy()): WriteResult<T>`. It sends through `pushWithRetry`. `Success` runs `onSynced` and returns `Synced`; a retriable failure returns `Pending` and runs neither callback; any other failure runs `onNeedsAttention` with the mapped error and returns `NeedsAttention`.
- [x] Add the overload `internal suspend fun <T> write(strategy: WriteStrategy.OfflineFirst, localWrite: suspend () -> Unit, remotePush: ..., onSynced: ..., onNeedsAttention: ..., policy: RetryPolicy = RetryPolicy()): WriteResult<T>`. It runs `localWrite`, then `resendWrite`. If `localWrite` throws, nothing is pushed and the exception propagates. KDoc: callers keep a `synced` flag and their `Idempotency-Key` on their own row.
- [x] Tests with `runTest`, using a small in-memory row with a `synced` flag and a stored key: online gives `Synced` and `synced = true`; unreachable on every attempt gives `Pending`, and the row is stored with `synced = false`; a later `resendWrite` on that row gives `Synced`, sends the same key and doesn't write the row again; `Validation` gives `NeedsAttention` with the mapped error and the row is kept; a throwing `localWrite` makes no push.
- [x] Add OfflineFirst to the README's "Write strategies" section. In `docs/roadmap.md` → Sync and outbox, replace the queued-write bullets to say pending state is a `synced` flag on each feature's entity, the worker re-sends through `resendWrite`, and a write is shown as pending until confirmed. Keep the Covered and Not covered lists and the Open items, and add that writes which depend on order, such as save then submit, need handling per feature.
- [x] Check: `./kotlin test -m data -p android`, `./kotlin test -p android`, then `scripts/lint.sh`
- [x] Commit: `feat(core/data): add an offline-first write strategy`

### Task 23: Drop the UUID opt-in markers (revises Tasks 12 and 13)
**Serves:** R12
**Files:** `core/data/src/attendance/OfflineFirstRsvpRepository.kt`, `core/data/src/attendance/NetworkCheckInRepository.kt`

- [x] In `OfflineFirstRsvpRepository.kt`, remove the two `@OptIn(ExperimentalUuidApi::class)` annotations and the `kotlin.uuid.ExperimentalUuidApi` import. Keep `import kotlin.uuid.Uuid` and the `Uuid.random()` calls.
- [x] Do the same in `NetworkCheckInRepository.kt`, which also has two annotations and one import.
- [x] Confirm `ExperimentalUuidApi` no longer appears under `core/data`. Behaviour doesn't change, so add no tests; the existing tests must still pass.
- [x] If the compile fails because `Uuid` still requires opt-in, the project is on Kotlin older than 2.4. Stop and report it. Don't restore the markers, add a compiler-wide opt-in or change the Kotlin version.
- [x] Check: `./kotlin test -m data -p android`, then `scripts/lint.sh`
- [x] Commit: `refactor(core/data): remove the UUID opt-in markers`
