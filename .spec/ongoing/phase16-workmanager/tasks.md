# Phase 16: Tasks

Rules for every task:
- Module-scoped commands take the last path segment: `-m local`, `-m data`, `-m domain`, `-m testing`, `-m shared`, `-m androidApp`.
- Send build and lint output to a scratchpad log and grep it for `error:`, `FAILED`, `e:`.
- Don't run an emulator, `./kotlin run` or `adb`.
- Don't touch `src@ios`, `test@ios` or `iosApp`. iOS builds stay deferred because Xcode is uninstalled.
- Tests assert results (returned values, stored rows, scheduled tasks), not calls. Use hand-written fakes, no mocking library. Analytics events are an external call, so asserting on those is fine.
- Koin uses the `singleOf` form. A lambda needs a one-line comment saying why.
- Names and shapes follow Now in Android's `SyncUtilities.kt` and `SyncWorker.kt` unless a step says otherwise.

```
1. Library, minSdk 26, exact-alarm removal
   └─> 2. Android254Application
3. EventDao additions (local)
4. Sync contract: Syncable, Synchronizer, snapshotSync
   └─ 3 + 4 ─> 5. Event repository: chapter snapshot
                 └─> 6. Sessions and chapter set
7. Resendable and ResendRunner
8. SyncManager, no-op and fake
   6 + 7 + 8 + 1 ─> 9. Workers, lock and factory
                       └─ + 2 ─> 10. Sync.initialize, scheduling, WorkManagerSyncManager, the switch
                                       └─> 11. Docs
12. Test double and KDoc cleanup (revises Task 3)
13. Coverage script
   └─> 14. Coverage workflow and README badges
```

Tasks 1, 3, 4, 7, 8, 12 and 13 have no dependency on each other and can go in any order.

---

### Task 1: Add the library and raise the Android minimum
**Serves:** R2
**Files:** `libs.versions.toml`, `shared/module.yaml`, `androidApp/module.yaml`, `androidApp/src/AndroidManifest.xml`

- [x] In `libs.versions.toml`, add version `kmpworkmanager = "3.5.0"` and libraries `kmpworkmanager` (`dev.brewkits:kmpworkmanager`) and `kmpworker-testing` (`dev.brewkits:kmpworker-testing`).
- [x] In `shared/module.yaml`, add `$libs.kmpworkmanager` under `dependencies@android`, and add `$libs.kmpworker-testing` under `test-dependencies@android`. Don't add either to common `dependencies`.
- [x] In `androidApp/module.yaml`, set `settings.android.minSdk: 26` with a one-line comment that the library needs it. If the build then fails on a min SDK check in `shared` or another module, set it there the same way and log which modules needed it.
- [x] In `androidApp/src/AndroidManifest.xml`, declare `xmlns:tools` and add `<uses-permission android:name="android.permission.SCHEDULE_EXACT_ALARM" tools:node="remove" />`.
- [x] Check: `./kotlin build -m androidApp -p android`, then run `find build -name AndroidManifest.xml -path '*androidApp*'` and confirm the newest merged manifest has `android:minSdkVersion="26"` and no `SCHEDULE_EXACT_ALARM`. Record any dependency conflict in the walkthrough.
- [x] Commit: `build: add kmpworkmanager and raise the Android minimum to API 26`

### Task 2: Move app-wide startup into an Application class
**Serves:** R1
**Files:** `androidApp/src/Android254Application.kt` (new), `androidApp/src/MainActivity.kt`, `androidApp/src/AndroidManifest.xml`

- [x] Add `class Android254Application : Application()`. In `onCreate`, after `super.onCreate()`, do what `MainActivity.onCreate` does today, in this order: compute `isDebug` and `packageInfo`, call `initSentry(isDebug, sentryRelease(...))`, call `initPostHog(applicationContext, isDebug)`, then `initKoinWithPostHog(applicationContext)` if it returned true and `initKoinWithContext(applicationContext)` if not.
- [x] Add `android:name=".Android254Application"` to `<application>` in the manifest.
- [x] Remove those calls and their now-unused imports from `MainActivity.onCreate`. Keep `enableEdgeToEdge()`, `super.onCreate`, the deep link handling, the image loader and `App()`.
- [x] No new test: `androidApp` has no test setup and this is glue, as in intellisoft. Record that in the walkthrough.
- [x] Check: `./kotlin build -m androidApp -p android`, the merged manifest names `Android254Application`, and `grep -n "initSentry\|initPostHog\|initKoin" androidApp/src/MainActivity.kt` prints nothing.
- [x] Commit: `refactor(androidApp): start Sentry, PostHog and Koin in an Application class`

### Task 3: Add the EventDao queries that sync needs
**Serves:** R5, R7
**Files:** `core/local/src/events/EventDao.kt`, `core/local/test/events/EventDaoDeleteTest.kt`, `core/local/README.md` (if it lists DAO functions)

- [x] Add `abstract suspend fun cachedChapterIds(): List<String>` selecting every `chapterId` from `event_remote_keys`.
- [x] Add `abstract suspend fun listedEventIds(ids: List<String>): List<String>` returning the distinct IDs from `ids` that any row of `chapter_event_list` holds. Give both functions KDoc in the style of `chapterEventIds`. Neither changes the schema, so the version stays at 1.
- [x] Tests: `cachedChapterIds` is empty on a new database and returns each chapter once after two `replaceChapterList` calls. `listedEventIds` returns an event held by another chapter, leaves out an event in no list, and returns an empty list for empty `ids`.
- [x] Check: `./kotlin test -m local -p android`, then `scripts/lint.sh`
- [x] Commit: `feat(core/local): add event queries for snapshot sync`

### Task 4: Add the sync contract
**Serves:** R3
**Files:** `core/data/src/sync/SyncUtilities.kt` (new), `core/data/test/sync/SnapshotSyncTest.kt` (new), `core/data/test/sync/SuspendRunCatchingTest.kt` (new), `core/data/test/support/TestSynchronizer.kt` (new)

- [x] Add `interface Syncable { suspend fun syncWith(synchronizer: Synchronizer): Boolean }`, with KDoc saying a failed sync returns false and must not throw.
- [x] Add `interface Synchronizer` with `suspend fun <T> inTransaction(block: suspend () -> T): T` and `suspend fun Syncable.sync(): Boolean = this@sync.syncWith(this@Synchronizer)`. Its KDoc says syncs must not run concurrently and that the `Synchronizer` ensures this, as in Now in Android.
- [x] Add `internal suspend fun <T> suspendRunCatching(block: suspend () -> T): Result<T>`, which rethrows `CancellationException` and turns any other `Exception` into a failure. Check first whether `core/data` already has an equivalent, and if so reuse it.
- [x] Add `internal suspend fun <T> Synchronizer.snapshotSync(snapshotFetcher: suspend () -> List<T>, localIdReader: suspend () -> List<String>, idSelector: (T) -> String, modelUpdater: suspend (List<T>) -> Unit, modelDeleter: suspend (List<String>) -> Unit): Boolean`. Inside `suspendRunCatching`: fetch; return success if the list is empty; then in `inTransaction` read the old IDs, run `modelUpdater`, and run `modelDeleter` with old minus new when that isn't empty. Return `isSuccess`.
- [x] Add `TestSynchronizer(transactionRunner)` in test support, delegating `inTransaction`.
- [x] Tests with `runTest` and in-memory lists: new and changed items update; a missing ID is passed to the deleter; a fetcher that throws returns false and writes nothing; an updater that throws returns false; an empty list returns true and calls neither; `suspendRunCatching` rethrows cancellation.
- [x] Check: `./kotlin test -m data -p android`, then `scripts/lint.sh`
- [x] Commit: `feat(core/data): add the sync contract`

### Task 5: Sync a chapter from the event repository
**Serves:** R4, R5
**Files:** `core/data/src/events/OfflineFirstEventRepository.kt`, `core/data/src/di/DataModule.kt`, `core/data/test/events/EventRepositorySyncTest.kt` (new), `core/data/test/support/FakeEventsApi.kt`, and any test that constructs the repository

- [x] Make `OfflineFirstEventRepository` implement `Syncable`, and add an `appPreferences: AppPreferences` constructor parameter. In `dataModule`, change its binding to `singleOf(::OfflineFirstEventRepository) { bind<Syncable>() }`, and confirm the concrete class still resolves.
- [x] Add `private suspend fun Synchronizer.syncChapter(chapterId: String): Boolean` using `snapshotSync`. `snapshotFetcher` walks `getChapterEvents` from `cursor = null` until `nextCursor` is `null`, and throws `DomainException(error.toDomainError())` on a failure. `localIdReader` is `eventDao.chapterEventIds(chapterId)`. `modelUpdater` calls `upsertEvents` with `toGraph()`, then `replaceChapterList(chapterId, distinctIds, null, Clock.System.now())`. `modelDeleter` subtracts `eventDao.listedEventIds(ids)` and calls `deleteEventsByIds` if any remain.
- [x] For this task, make `syncWith` sync `homeChapterId` only, returning true when there's none. Task 6 replaces that.
- [x] Extend `FakeEventsApi` if needed, so pages can be scripted per cursor. Tests with `runTest` and the in-memory database: two pages store all events in server order with no stored cursor and a `lastSyncedAt`; a failed second page leaves earlier rows and list unchanged and returns false; an event gone from the list is deleted along with its sessions; a gone event that another chapter lists stays and leaves only this list; an empty remote list keeps everything and returns true.
- [x] Check: `./kotlin test -m data -p android`, then `scripts/lint.sh`
- [x] Commit: `feat(core/data): sync a chapter's events as a snapshot`

### Task 6: Refresh sessions and cover every cached chapter
**Serves:** R6, R7
**Files:** `core/data/src/events/OfflineFirstEventRepository.kt`, `core/data/test/events/EventRepositorySyncTest.kt`

- [x] After a chapter's snapshot, for each event whose `endsAt` is after `Clock.System.now()`, call `getSessions` and on success `sessionDao.upsertSessions(event.id, items.map { it.toEntities() })`. A failed fetch makes `syncChapter` return false but doesn't stop the other events or change the list. Keep the fetched events available for this, for example by capturing them in `snapshotFetcher`.
- [x] Implement `syncWith`: read `appPreferences.homeChapterId.first()`, add `eventDao.cachedChapterIds()`, remove duplicates, run `syncChapter` for each with no early exit, and return true only if all returned true. An empty set returns true.
- [x] Tests: an upcoming event's sessions are stored; an ended event's sessions aren't requested; a failed session fetch returns false, keeps the list and still stores the next event's sessions; home plus a cached chapter both sync; a home chapter that's also cached syncs once; no home and no cached chapter returns true and makes no request; one chapter failing still syncs the other and returns false. Use dates far from today, since the code reads `Clock.System`.
- [x] Check: `./kotlin test -m data -p android`, then `scripts/lint.sh`
- [x] Commit: `feat(core/data): sync sessions and every cached chapter`

### Task 7: Add the Resendable contract
**Serves:** R8
**Files:** `core/data/src/sync/Resendable.kt` (new), `core/data/src/sync/ResendRunner.kt` (new), `core/data/src/di/DataModule.kt`, `core/data/test/sync/ResendRunnerTest.kt` (new), `core/data/test/sync/ResendableContractTest.kt` (new), `core/data/test@android/di/DataModuleTest.kt`

- [x] Add `interface Resendable { suspend fun resendUnsynced() }`. Its KDoc states the contract: load the feature's unsynced rows and send each through `resendWrite` with the row's stored `Idempotency-Key`, keeping `Pending` rows unsynced.
- [x] Add `class ResendRunner(resendables: List<Resendable>)` with `suspend fun resendAll()`, which runs each one inside `suspendRunCatching`, so one failing doesn't stop the rest and cancellation still propagates.
- [x] In `dataModule`, bind `single { ResendRunner(getAll()) }`, with a comment that a reference can't collect multibound types.
- [x] Tests: `resendAll` runs the rest after a throw, cancellation propagates, and an empty list does nothing. `ResendableContractTest` defines a small in-memory feature with rows holding `synced` and a key: a success marks the row synced, an unreachable push leaves it unsynced and a later run with the same key succeeds, and a validation failure reaches `onNeedsAttention`. `DataModuleTest` resolves `ResendRunner`.
- [x] Check: `./kotlin test -m data -p android`, then `scripts/lint.sh`
- [x] Commit: `feat(core/data): add the resend contract`

### Task 8: Add SyncManager for features
**Serves:** R9
**Files:** `core/domain/src/sync/SyncManager.kt` (new), `core/testing/src/fakes/FakeSyncManager.kt` (new), `core/testing/test/fakes/FakeSyncManagerTest.kt` (new), `shared/src/sync/NoOpSyncManager.kt` (new), `shared/src/di/AppModule.kt`, `core/domain/README.md` and `core/testing/README.md` (if they list these)

- [x] Add `interface SyncManager { val isSyncing: Flow<Boolean>; fun requestSync() }`, with KDoc in the style of `ConnectivityMonitor`.
- [x] Add `FakeSyncManager`, where a test can set `isSyncing` and read `syncRequests: Int`.
- [x] Add `NoOpSyncManager`, emitting `false` and ignoring `requestSync`, and bind it in `appModule` the way `NoOpAnalytics` is bound, with a comment that a platform module overrides it.
- [x] Tests: `FakeSyncManager` emits what the test sets and counts requests. Extend a `shared` DI test so `SyncManager` resolves from `appModule` and emits false.
- [x] Check: `./kotlin test -m testing -p android`, `./kotlin test -m shared -p android`, then `scripts/lint.sh`
- [x] Commit: `feat(core/domain): add SyncManager`

### Task 9: Add the workers and their factory
**Serves:** R10
**Files:** `shared/src@android/work/SyncWorker.kt` (new), `shared/src@android/work/ResendWorker.kt` (new), `shared/src@android/work/AppWorkerFactory.kt` (new), `shared/src@android/di/WorkModule.kt` (new), `shared/src@android/di/AndroidContextModule.kt`, `shared/src@android/analytics/PostHogAnalytics.kt`, `shared/test@android/work/BackgroundWorkersTest.kt` (new), `shared/test@android/work/AppWorkerFactoryWiringTest.kt` (new)

- [x] Add `class SyncLock`, wrapping a `Mutex`, with `suspend fun <T> withLockOrNull(block: suspend () -> T): T?`. It uses `tryLock`, and returns `null` without running `block` when held.
- [x] Add `SyncWorker(syncables: List<Syncable>, transactionRunner: DatabaseTransactionRunner, syncLock: SyncLock, analytics: Analytics) : AndroidWorker, Synchronizer`. `inTransaction` delegates to `transactionRunner`. `doWork` runs under `syncLock`. It tracks `sync_started`, runs `coroutineScope { syncables.map { async { it.sync() } }.awaitAll().all { it } }`, tracks `sync_finished` with `success`, and returns `WorkerResult.Success()` or `WorkerResult.Retry`. Read `WorkerResult` in the library sources for `Retry`'s exact shape. When the lock is held, it returns `WorkerResult.Success()`.
- [x] Add `ResendWorker(resendRunner: ResendRunner) : AndroidWorker`, which calls `resendAll()` and returns `WorkerResult.Success()`.
- [x] Add `class AppWorkerFactory(private val workers: Map<String, () -> AndroidWorker>) : AndroidWorkerFactory`. `createWorker` invokes the builder, or calls `error("Unknown worker: $name")`. Add constants for the two worker names.
- [x] Add `val workModule` with `singleOf(::SyncLock)` and `single { AppWorkerFactory(mapOf(SYNC_WORKER to { SyncWorker(listOf<Syncable>(get<EventRepository>()), get(), get(), get()) }, RESEND_WORKER to { ResendWorker(get()) })) }`, with a comment that the lambdas defer resolving until a worker runs, and a second comment that the list is explicit because repositories go real one at a time. Don't use `getAll()` or `bind<Syncable>()` for syncables. Add `workModule` to the module lists in `initKoinWithContext` and `initKoinWithPostHog`.
- [x] Tests in `BackgroundWorkersTest`, with small fake `Syncable`s and `Resendable`s: all syncables run and success returns `Success`; one failure returns `Retry`; with `SyncLock` already held, no syncable runs and it returns `Success`, and the lock is free again after a normal run; `sync_started` and `sync_finished` are tracked with the right `success`; `ResendWorker` returns `Success` even when a resendable throws; the factory throws for an unknown name.
- [x] Test in `AppWorkerFactoryWiringTest`, Robolectric, following `DataWiringTest`: start Koin with `appModule`, `androidContextModule` and `workModule`, resolve `AppWorkerFactory`, and assert each worker name builds a worker of the expected type.
- [x] Check: `./kotlin test -m shared -p android`, then `scripts/lint.sh`
- [x] Commit: `feat(shared): add background sync and resend workers`

### Task 10: Schedule the work behind one switch
**Serves:** R9, R11, R12
**Files:** `shared/src@android/work/Sync.kt` (new), `shared/src@android/work/WorkManagerSyncManager.kt` (new), `shared/src@android/di/WorkModule.kt`, `shared/src/di/BackendConfig.kt`, `androidApp/src/Android254Application.kt`, `shared/test@android/work/BackgroundSchedulingTest.kt` (new), `shared/test@android/work/WorkManagerSyncManagerTest.kt` (new)

- [x] In `BackendConfig`, add `const val BACKGROUND_WORK_ENABLED = false`, with KDoc saying the change that moves `EventRepository` to its real class flips it.
- [x] Add `suspend fun BackgroundTaskScheduler.scheduleBackgroundWork(enabled: Boolean)`. When `enabled` is false it does nothing. Otherwise it enqueues, each with `Constraints(requiresNetwork = true)` and `ExistingPolicy.KEEP`: one-time `sync-on-start` running `SyncWorker`, periodic `sync-events` every 6 hours running `SyncWorker`, and periodic `resend-unsynced` every `TaskTrigger.Periodic.MIN_INTERVAL_MS` running `ResendWorker`.
- [x] Add `object Sync { fun initialize(context: Context) }`, as in Now in Android. It gets `AppWorkerFactory` from Koin, calls `KmpWorkManager.initialize(context, workerFactory, KmpWorkManagerConfig())`, and launches `scheduleBackgroundWork(BackendConfig.BACKGROUND_WORK_ENABLED)` on a `Dispatchers.Default` scope. Call it last in `Android254Application.onCreate`.
- [x] Add `class WorkManagerSyncManager(scheduler: BackgroundTaskScheduler, enabled: Boolean, scope: CoroutineScope) : SyncManager`. `isSyncing` combines `observeTaskState` for `sync-on-start` and `sync-events`, is true when either is `TaskState.Running`, and uses `conflate()`. `requestSync` enqueues the one-time `sync-on-start` with KEEP on `scope`, and does nothing when `enabled` is false.
- [x] In `workModule`, bind `single<SyncManager> { WorkManagerSyncManager(KmpWorkManager.getInstance().backgroundTaskScheduler, BackendConfig.BACKGROUND_WORK_ENABLED, CoroutineScope(SupervisorJob() + Dispatchers.Default)) }`, with a comment that these values don't come from the graph.
- [x] Tests with `FakeBackgroundTaskScheduler`, reading the API from the `kmpworker-testing` sources: `enabled = false` leaves it empty; `enabled = true` holds the three tasks with the IDs, worker names, intervals, network constraint and KEEP policy above; scheduling twice still holds three tasks. For `WorkManagerSyncManager`: `isSyncing` is true while either task runs and false otherwise; `requestSync` enqueues `sync-on-start`; with `enabled = false` it enqueues nothing. If the fake doesn't support `observeTaskState`, wrap it in a small test scheduler.
- [x] Check: `./kotlin test -m shared -p android`, `./kotlin build -m androidApp -p android`, then `scripts/lint.sh`
- [x] Commit: `feat(shared): schedule background sync and resend`

### Task 11: Update the docs
**Serves:** R13
**Files:** `core/data/README.md`, `core/domain/README.md`, `docs/architecture.md`, `docs/requirements.md`, `docs/roadmap.md`, `README.md` or `CONTRIBUTING.md` (only if they state a minimum Android version)

- [x] `core/data/README.md`: list `Resendable` and `ResendRunner`, and add a "Sync and outbox" section saying a repository joins sync by being added to `SyncWorker`'s explicit list in `workModule` when it goes real, and a feature joins the outbox by binding a `Resendable` in `dataModule`. Confirm the `OfflineFirstEventRepository` constructor entry is current.
- [x] `core/data/README.md`, line 15: keep one copy each of the repeated `observeEvent`, `observeSessions` and `observeSession` sentences, and delete "`observeEvents` and `refresh` are not implemented yet."
- [x] `core/domain/README.md`: confirm it lists `Syncable`, `Synchronizer` and `SyncManager`.
- [x] `docs/architecture.md`: change the Android lines in the Koin, Sentry and PostHog sections from `MainActivity` to `Android254Application`, and add a short background work section covering workers, schedule, the switch, Android only, and where the design departs from Now in Android.
- [x] `docs/requirements.md`: replace "nothing re-sends in the background until the sync and outbox phase" with what now exists, and add the sync rules from R4 to R7, the schedule and the API 26 minimum.
- [x] `docs/roadmap.md` → Sync and outbox: describe `Synchronizer` as holding `inTransaction` with `snapshotSync`, note Android only and that background work is off until `EventRepository` is real, and note that flipping the switch needs a real `BackendConfig.BASE_URL`.
- [x] Check: `./kotlin test -p android`, `scripts/lint.sh`, and `grep -rn "MainActivity" docs/architecture.md docs/requirements.md` shows no claim that it starts Sentry, PostHog or Koin.
- [x] Commit: `docs: describe background sync and the outbox`

### Task 12: Fix the chapter ID KDoc and share the test transaction runner (revises Task 3)
**Serves:** R3, R7
**Files:** `core/local/src/events/EventDao.kt`, `core/data/test/events/EventRemoteMediatorTest.kt`, `core/data/test/events/OfflineFirstEventRepositoryTest.kt`

- [ ] In the `cachedChapterIds` KDoc, replace "in no particular order" with "ordered by chapter ID". Keep the query's `ORDER BY`, because `EventDaoDeleteTest` relies on it.
- [ ] Delete the private `DirectTransactionRunner` from both test files and import the public one from `ke.kotlinke.android254.core.data.support`. Don't change any test's assertions.
- [ ] Check: `./kotlin test -m local -p android`, `./kotlin test -m data -p android`, then `scripts/lint.sh`
- [ ] Commit: `refactor(core/data): share the test transaction runner`

### Task 13: Measure test coverage with JaCoCo
**Serves:** R14
**Files:** `scripts/coverage.sh` (new)

- [ ] Add `scripts/coverage.sh`. It downloads a pinned JaCoCo release from Maven Central into `build/coverage-tools` (skipping the download if present), and runs `./kotlin test -p android` with `--jvm-args` attaching `jacocoagent.jar`, using an absolute `destfile` under `build/coverage` with `append=true`.
- [ ] Have it run `jacococli.jar report` on the compiled main classes of the first-party modules, writing XML and HTML to `build/reports/coverage`. Exclude generated code: Room `_Impl` classes, `ComposableSingletons` and generated resources.
- [ ] Have it read the total `LINE` counter from the XML and print one final line, `coverage: <whole percent>`. It must exit non-zero if the tests fail or no coverage data was written.
- [ ] First prove the agent reaches the test JVM, with `-m domain` and a non-empty exec file. If it doesn't, or the class files can't be found, stop and report BLOCKED. Don't switch tools: that's a design decision.
- [ ] Check: `scripts/coverage.sh` prints `coverage: <n>`, the HTML report opens with the expected modules, and `git status` shows no module or version catalog changes. Record the figure in the walkthrough.
- [ ] Commit: `build: add a JaCoCo coverage script`

### Task 14: Publish the badges
**Serves:** R14
**Files:** `scripts/coverage-badge.sh` (new), `.github/workflows/coverage.yml` (new), `README.md`, `CONTRIBUTING.md`

- [ ] Add `scripts/coverage-badge.sh <percent> <output.svg>`, using shell only. It writes a flat `coverage | <n>%` SVG: red below 50, yellow below 80, green otherwise.
- [ ] Add `.github/workflows/coverage.yml`, on `push` to `main` only, with `permissions: contents: write` and the same setup as `ci.yml`'s `tests` job. It runs `scripts/coverage.sh`, runs `scripts/coverage-badge.sh` on its figure, and force-pushes one orphan commit holding `coverage.svg` to `badges`. Add no secret. If the tests fail, the job fails and the old badge stays.
- [ ] In `README.md`, between the title and the cover image, add a linked `CI` badge from `https://github.com/android254/android254-app/actions/workflows/ci.yml/badge.svg?branch=main`, and a coverage badge with the relative path `../badges/coverage.svg?raw=true`.
- [ ] `CONTRIBUTING.md`: say how to run `scripts/coverage.sh` and that the figure covers Android tests only.
- [ ] Check: `scripts/coverage-badge.sh 62 <scratchpad>/a.svg`, then 49 and 80, each file holds its figure and the right colour; `ruby -ryaml -e 'YAML.load_file(".github/workflows/coverage.yml")'` passes; `scripts/lint.sh`. Add the post-merge check to "How to verify": the workflow goes green and both badges render on GitHub.
- [ ] Commit: `ci: publish build and coverage badges`
