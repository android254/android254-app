# core/data

`core/data` is Android254's data layer: it implements the repository interfaces from `core/domain` on top of
`core/network` (remote) and `core/local` (on-device storage), maps DTOs, entities and domain models, and turns network
errors into `DomainError`. It's a Kotlin Multiplatform library for android, iosArm64 and iosSimulatorArm64.

It depends on `core/domain`, `core/network`, `core/local`, Koin core, kotlinx-coroutines, kotlinx-datetime,
kotlinx-serialization and Paging only. It has no feature or `core/ui` dependency. Only this module sees DTOs, entities and
domain models together.

## Public API

- `SecureTokenStore(secureStorage: SecureStorage) : TokenStore`: keeps the signed-in tokens as JSON under the `auth.tokens` key in `SecureStorage`. `awaitLoaded()` reads the key once; a value that doesn't decode reads as signed out and is removed. `save` and `clear` write through and mark the store loaded.

- `OfflineFirstEventRepository(eventsApi, eventDao, sessionDao, transactionRunner, appPreferences) : EventRepository`: `syncWith` snapshots the home chapter's event list (every page is fetched before anything is written, and events no list holds are deleted; no home chapter returns true); `observeEvents` pages the chapter's events through `EventRemoteMediator`, from the cache first. `refresh` stores the first page as the mediator's REFRESH does, then each event's sessions, and returns the first failure mapped. `observeEvent` emits the cached event, then the fresh one; a 404 deletes the cached event and emits `Failure(NotFound)`. `observeSessions` emits the cached sessions once there are some, then the fetched ones; it fetches the event first when it isn't cached, and a failed fetch emits `emptyList()`. `observeSession` emits the cached session, then the fresh one; a 404 deletes that session and emits `Failure(NotFound)`.

- Sync helpers (`internal`, `sync/SyncUtilities.kt`): `snapshotSync` fetches a full snapshot before a transaction, then stores it and deletes the local IDs it no longer holds, returning false on any exception. `suspendRunCatching` is `runCatching` that rethrows cancellation. The `Syncable` and `Synchronizer` contracts live in `core/domain`.

- `Resendable` (`sync/Resendable.kt`, public): `resendUnsynced()` re-sends one feature's unsynced rows through `resendWrite`, with each row's stored `Idempotency-Key`. A feature joins the outbox by binding one in Koin.

- `ResendRunner(resendables)` (`sync/ResendRunner.kt`, public): `resendAll()` runs every `Resendable` in order. A feature that throws doesn't stop the rest, and cancellation propagates. `dataModule` builds it from every bound `Resendable`.

- `OfflineFirstRsvpRepository(rsvpApi, attendanceDao) : RsvpRepository`: `observeRsvp` emits the cached RSVP, or `NotResponded` while none is cached, then the fetched one, and never fails. `rsvp` and `cancelRsvp` send a fresh `Idempotency-Key` per call and store the returned RSVP. A Going `rsvp` also fetches and stores the ticket, and `cancelRsvp` deletes the cached ticket. `observeTicket` emits the cached ticket, then the fresh one; a 404 deletes the cache and emits `Failure(NotFound)`, and a 401 emits `Failure(Unauthorized)`.

- `NetworkCheckInRepository(checkInApi) : CheckInRepository`: network-only, with summaries kept in memory. `checkIn` and `undoLastCheckIn` send a fresh `Idempotency-Key` per call; a `checkIn` sends a six-character uppercase code as a `SHORT_CODE` and anything else as a `QR_PAYLOAD`. On success they refetch the event's summary and invalidate the open recent check-ins list. `observeSummary` emits the cached summary, then each later update, and emits a mapped failure only when nothing is cached. `observeRecentCheckIns` pages through `getRecentCheckIns` by cursor, newest first, and a failed page load becomes `LoadResult.Error(DomainException)`.

- `dataModule: Module`: binds `SecureTokenStore` as `TokenStore`, `OfflineFirstEventRepository`, `OfflineFirstRsvpRepository` and `NetworkCheckInRepository` by their concrete classes, and includes `dataPlatformModule`. It needs `networkModule` and `localModule` in the graph. The app must bind a `NetworkConfig` (the backend origin) and, on Android, a `Context`. `shared` keeps each repository on its fake and switches one line at a time to these bindings.
- `dataPlatformModule` (expect/actual): binds `PlatformConnectivityMonitor` as `ConnectivityMonitor`. Android takes the `Context`; iOS is unverified (see below).

- `PlatformConnectivityMonitor : ConnectivityMonitor`: the device's online state. Android (`PlatformConnectivityMonitor(context: Context)`) reads `ConnectivityManager` and reports online when the default network has internet capability. iOS (no-arg) watches `NWPathMonitor` (`nw_path_monitor_*`) and reports online when the path is satisfied. The iOS actual is unverified, since Xcode is uninstalled.

Internal helpers aren't listed.

## Write strategies

`core/data/src/write/` holds the ways a repository sends a write. Each call picks one.

- **Persistent** (`WriteStrategy.Persistent`): pushes first and stores nothing before the server confirms. Use it for writes the user must not see as done until the server accepts them, such as RSVPs and check-ins. A retriable failure (`Unreachable` or `Server`) is retried up to `RetryPolicy`'s three attempts, waiting 1 s then 2 s. Any other failure, including a 429, stops at once and returns `NeedsAttention`. The result is `Synced` or `NeedsAttention`, never `Pending`. If the app stops mid-retry the write is lost, so these writes stay online-only.
- **OfflineFirst** (`WriteStrategy.OfflineFirst`): stores the row with `localWrite` first, then pushes it through `resendWrite` with the same retry rules. A retriable failure still failing when the retries run out returns `Pending` and leaves the row unsynced, so the caller's `synced` flag stays `false` for a later re-send. A permanent failure returns `NeedsAttention` and keeps the row. A throwing `localWrite` pushes nothing and propagates. `resendWrite` re-sends a row that's already stored, without `localWrite`. Callers keep their `Idempotency-Key` on their own row and send that same key on each re-send. No repository calls it yet. Background re-sends go through `ResendRunner`, described under Sync and outbox.

## Sync and outbox

- **Sync.** A repository joins sync by being added to `SyncWorker`'s explicit list in `workModule` (`shared/src@android/di/WorkModule.kt`) when it goes real. The list is explicit, not `getAll()`, because repositories switch one at a time, and a repository still on its fake must not sync.
- **Outbox.** A feature joins the outbox by binding a `Resendable` in `dataModule`. `ResendWorker` calls `ResendRunner.resendAll()` on a periodic schedule.
- Both workers run from `shared`, on Android only, and only while `BackendConfig.BACKGROUND_WORK_ENABLED` is true. See `docs/architecture.md`, Background work.

## Tests

- `./kotlin test -m data`: unit and Robolectric tests for the module.
- `./kotlin test -m data -p android` covers `PlatformConnectivityMonitorTest` and `DataModuleTest` (Robolectric).
- Test support: `inMemoryDatabase()` and `RobolectricTests` under `test/support/`, with Android and iOS actuals.
