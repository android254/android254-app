# Phase 16: Walkthrough

## Current state

- Shipped: `Android254Application` startup, API 26 minimum, `kmpworkmanager`, snapshot sync of the home and cached chapters with sessions for upcoming events, `Resendable` and `ResendRunner`, `SyncManager`, workers, scheduling, `scripts/coverage.sh`, and CI and coverage badges.
- Off by default: `BACKGROUND_WORK_ENABLED` is false. Flipping it must happen with `EventRepository`'s move to its real class, and needs a real `BackendConfig.BASE_URL`.
- Android only. iOS builds and tests stayed deferred because Xcode is uninstalled, so no common code added here was compiled for iOS.
- Coverage: 82% of tracked lines, Android tests only, without `core/ui`, `androidApp` and `iosApp`. `core/testing` leaves the figure when the app switches to real data.
- Known coverage holes are noted in `docs/roadmap.md` under Phase 2.
- Open: PR #165 is unmerged. After merge, the coverage workflow must go green on Linux, the `badges` branch must appear and both README badges must render.
- Open: the scheduling work hasn't run on a device, and `Sync.initialize` has no test.
- Open: R4 and R5 disagree on an empty remote list. The code follows R5, which `docs/requirements.md` states.
- Carried over: none. No task was dropped.

## How to verify

- Whole phase: `./kotlin test -p android`, `./kotlin build -m androidApp -p android`, `scripts/lint.sh`, then `scripts/coverage.sh` prints `coverage: 82` or close to it.
- On a device, with the maintainer's permission: the app starts normally with the switch off, and nothing is scheduled.
- After merge: the coverage workflow goes green and both README badges render.

- Task 1: `./kotlin build -m androidApp -p android`, then check the newest merged manifest from `find build -name AndroidManifest.xml -path '*androidApp*'` has `android:minSdkVersion="26"` and no `SCHEDULE_EXACT_ALARM`.
- Task 2: `./kotlin build -m androidApp -p android`, the merged manifest names `Android254Application`, and `grep -n "initSentry\|initPostHog\|initKoin" androidApp/src/MainActivity.kt` prints nothing.
- Task 3: `./kotlin test -m local -p android`, then `scripts/lint.sh`.
- Task 4: `./kotlin test -m data -p android`, then `scripts/lint.sh`.
- Task 5: `./kotlin test -m data -p android`, `./kotlin test -m shared -p android`, then `scripts/lint.sh`.
- Task 6: `./kotlin test -m data -p android`, then `scripts/lint.sh`.
- Task 7: `./kotlin test -m data -p android`, then `scripts/lint.sh`.
- Task 8: `./kotlin test -m testing -p android`, `./kotlin test -m shared -p android`, then `scripts/lint.sh`.
- Task 9: `./kotlin test -m shared -p android`, then `scripts/lint.sh`. Because of the build change, also `-m local`, `-m data` and `-m network`.
- Task 10: `./kotlin test -m shared -p android`, `./kotlin build -m androidApp -p android`, then `scripts/lint.sh`. Because of the build change, also `-m local`, `-m data` and `-m network`.
- Task 11: `./kotlin test -p android`, `scripts/lint.sh`, and `grep -rn "MainActivity" docs/architecture.md docs/requirements.md` shows no claim that it starts Sentry, PostHog or Koin.
- Task 12: `./kotlin test -m local -p android`, `./kotlin test -m data -p android`, then `scripts/lint.sh`.
- Task 13: `scripts/coverage.sh` prints `coverage: <n>` matching the last `LINE` counter in `build/reports/coverage/coverage.xml`, the HTML report has no `core/ui` package, and `git status` shows no module or version catalog changes. Last figure: 82.
- Task 14: `scripts/coverage-badge.sh 62 <scratchpad>/a.svg`, then 49 and 80, each file holds its figure and the right colour; `ruby -ryaml -e 'YAML.load_file(".github/workflows/coverage.yml")'` passes; `scripts/lint.sh`. After merge: the workflow goes green and both badges render on GitHub.

## Changes by task

### Task 1: Add the library and raise the Android minimum
- `libs.versions.toml`: added `kmpworkmanager` 3.5.0 and the `kmpworkmanager` and `kmpworker-testing` libraries.
- `shared/module.yaml`: `kmpworkmanager` under `dependencies@android`, the testing library under `test-dependencies@android`.
- `androidApp/module.yaml`: `settings.android.minSdk: 26`. No other module failed a min SDK check, so only `androidApp` needed it.
- `androidApp/src/AndroidManifest.xml`: declared `xmlns:tools` and removed `SCHEDULE_EXACT_ALARM`.
- No dependency conflicts. The build log shows only Koin compile-time verification warnings.
- NOTE: `shared/module.yaml` uses `$libs.kmpworker.testing`, not the task's `$libs.kmpworker-testing`. The dot form is the repo convention (as with `$libs.sqlite.bundled`) and resolves in the build.
- Tokens: ~89k (implementer ~73k, review ~16k)

### Task 2: Move app-wide startup into an Application class
- `androidApp/src/Android254Application.kt` (new): `onCreate` computes `isDebug` and `packageInfo`, then starts Sentry, PostHog and Koin in that order, falling back to `initKoinWithContext` when PostHog didn't start.
- `androidApp/src/AndroidManifest.xml`: `android:name=".Android254Application"`.
- `androidApp/src/MainActivity.kt`: startup calls and unused imports removed. It keeps `enableEdgeToEdge`, `super.onCreate`, deep links, the image loader and `App()`.
- No new test: `androidApp` has no test setup and this is glue.
- NOTE: R1 also lists background work in the startup order. That arrives with `Sync.initialize` in Task 10.
- Tokens: ~81k (implementer ~63k, review ~18k)

### Task 3: Add the EventDao queries that sync needs
- `core/local/src/events/EventDao.kt`: added `cachedChapterIds()` and `listedEventIds(ids)`, with KDoc. No schema change, so the version stays at 1.
- `core/local/test/events/EventDaoDeleteTest.kt`: 5 new cases. The module passes 71 tests.
- `core/local/README.md`: lists both functions.
- `cachedChapterIds` sorts by `chapterId` to give deterministic output, which the task didn't ask for.
- NOTE: the `cachedChapterIds` KDoc says "in no particular order", but the query orders by `chapterId` and the test relies on that. It's harmless, but the KDoc could say "ordered by chapter ID".
- Tokens: ~88k (implementer ~71k, review ~17k)

### Task 4: Add the sync contract
- `core/data/src/sync/SyncUtilities.kt` (new): `Syncable`, `Synchronizer`, `suspendRunCatching` and `snapshotSync`. `core/data` had no equivalent of `suspendRunCatching` (`core/network`'s `safeRequest` is network-specific), so it was added here.
- `core/data/test/support/TestSynchronizer.kt` (new): `TestSynchronizer` and a public `DirectTransactionRunner`.
- `core/data/test/sync/SnapshotSyncTest.kt` and `SuspendRunCatchingTest.kt` (new). The module passes 116 tests.
- `Synchronizer` has no production implementation yet. `SyncWorker` adds it in Task 9.
- The "updater throws" test doesn't check rollback, because `DirectTransactionRunner` doesn't roll back. Rollback is a `DatabaseTransactionRunner` property and isn't covered here.
- NOTE: `EventRemoteMediatorTest` and `OfflineFirstEventRepositoryTest` still define private `DirectTransactionRunner`s. A later task could reuse the shared one.
- Tokens: ~93k (implementer ~74k, review ~19k)

### Task 5: Sync a chapter from the event repository
- `core/data/src/events/OfflineFirstEventRepository.kt`: takes `appPreferences`, and adds `syncWith`, `syncChapter` and `fetchAllChapterEvents`. `syncWith` covers `homeChapterId` only until Task 6.
- `core/data/test/events/EventRepositorySyncTest.kt` (new): 5 tests. `OfflineFirstEventRepositoryTest` and `AirplaneModeIntegrationTest` now pass a real `AppPreferences`.
- `core/local/src/preferences/PreferencesDataStore.kt`: public `createAppPreferences(path: Path)`, so other modules' tests can build `AppPreferences`. The `AppPreferencesDataStore` constructor stays `internal`, and its KDoc says app code still resolves it through Koin. User decision, after the first implementer run was blocked on this.
- `core/data/module.yaml`: `$libs.okio` as a test-only dependency, for the factory's `Path` type.
- `core/domain/src/sync/Syncable.kt` and `Synchronizer.kt`: moved from `core/data`. `EventRepository` extends `Syncable`, `FakeEventRepository.syncWith` returns true, and `DataModule.kt` is unchanged. `snapshotSync` and `suspendRunCatching` stay in `core/data`.
- READMEs updated in `core/domain`, `core/data`, `core/local` and `core/testing`.
- Modules pass: `domain` 77, `data` 121, `local` 71, `testing` 102, `shared` 57.
- NOTE: `core/data/README.md` repeats the `observeEvent`, `observeSessions` and `observeSession` sentences in the `OfflineFirstEventRepository` entry, and still says `observeEvents` and `refresh` aren't implemented. Both predate this task.
- Tokens: ~302k (implementer ~273k across a blocked run, the main run and the list change; review ~29k)

### Task 6: Refresh sessions and cover every cached chapter
- `core/data/src/events/OfflineFirstEventRepository.kt`: `syncWith` runs `syncChapter` for the home chapter plus `cachedChapterIds()` as a set, with no early exit, and returns true only if all succeed. `syncChapter` keeps the fetched events in a captured `var`, then fetches sessions for events with `endsAt` after now.
- The sessions step runs inside `suspendRunCatching`, so a thrown error returns false, after the list is stored.
- `core/data/test/events/EventRepositorySyncTest.kt`: 7 new tests. Existing sync tests now queue session replies, and the helper's event dates moved to 2099 so they stay upcoming. Cached chapters in the tests use an empty event list, because the chapter list has a foreign key to events.
- The module passes 128 tests.
- NOTE: the reviewer ran the tests but not `scripts/lint.sh`. The implementer's lint run passed on this code.
- Tokens: ~115k (implementer ~94k, review ~21k)

### Task 7: Add the Resendable contract
- `core/data/src/sync/Resendable.kt` and `ResendRunner.kt` (new): both public, because `dataModule` binds the runner and `shared` uses it later. One failing resendable doesn't stop the rest, and cancellation propagates.
- `core/data/src/di/DataModule.kt`: `single { ResendRunner(getAll()) }`, with a comment on why it's a lambda.
- `core/data/test/sync/ResendRunnerTest.kt` and `ResendableContractTest.kt` (new). `core/data/test@android/di/DataModuleTest.kt` resolves `ResendRunner`.
- NOTE: the validation test asserts the `onNeedsAttention` result and that the row stays unsynced, but not that retrying stops. The reviewer accepted this.
- Tokens: ~100k (implementer ~79k, review ~20k)

### Task 8: Add SyncManager for features
- `core/domain/src/sync/SyncManager.kt` (new): `isSyncing` and `requestSync`.
- `core/testing/src/fakes/FakeSyncManager.kt` and `core/testing/test/fakes/FakeSyncManagerTest.kt` (new). `set(syncing)` mirrors `FakeConnectivityMonitor`.
- `shared/src/sync/NoOpSyncManager.kt` (new), bound in `shared/src/di/AppModule.kt`. It's a class rather than an object like `NoOpAnalytics`, so it can use `singleOf(::NoOpSyncManager) { bind<SyncManager>() }`. Its KDoc says why.
- `shared/test/AppModuleTest.kt`: `SyncManager` resolves from `initKoin()` and `isSyncing` emits false. READMEs updated in `core/domain` and `core/testing`.
- NOTE: R9's Android half (`WorkManagerSyncManagerTest`, `AppWorkerFactoryWiringTest`) belongs to later tasks.
- Tokens: ~97k (implementer ~77k, review ~19k)

### Task 9: Add the workers and their factory
- `shared/src@android/work/SyncWorker.kt`, `ResendWorker.kt` and `AppWorkerFactory.kt` (new), and `shared/src@android/di/WorkModule.kt` (new), with `includes(localModule, dataModule, repositoryModule)`. The syncable list is the explicit `listOf<Syncable>(get<EventRepository>())`, which is still the fake.
- `shared/src@android/di/AndroidContextModule.kt` and `shared/src@android/analytics/PostHogAnalytics.kt` changed.
- `shared/test@android/work/BackgroundWorkersTest.kt` and `AppWorkerFactoryWiringTest.kt` (new).
- Blocked on Koin KOIN-D003 "Missing definition". The Koin compiler plugin ran only in `shared`, so `core/network`, `core/local` and `core/data` left no definition metadata. The user chose to keep compile-time verification. The fix adds the plugin to those three `module.yaml` files, and `dataModule` now does `includes(dataPlatformModule, networkModule)`, because the plugin then checks it alone. Task 7's `ResendRunner` binding is unchanged and `RoomTransactionRunner` stays internal.
- Reviewer: no include cycle. `appModule` stays first and the platform modules after it, so the `Analytics` and `SyncManager` no-ops stay overridable. Read from the code and green tests; Koin's flattening wasn't inspected.
- Escalated to Sonnet
- Tokens: ~265k (implementer: Haiku ~160k, Sonnet ~78k; review ~27k)

### Task 10: Schedule the work behind one switch
- `shared/src/di/BackendConfig.kt`: `BACKGROUND_WORK_ENABLED = false`, pinned by a test.
- `shared/src@android/work/Sync.kt` (new): `Sync.initialize` is the last call in `Android254Application.onCreate` and reads `AppWorkerFactory` from `GlobalContext`, because it runs outside the graph.
- `shared/src@android/work/WorkManagerSyncManager.kt` (new), bound in `workModule`, which overrides `NoOpSyncManager` because it loads after `appModule`. `isSyncing` applies `distinctUntilChanged()` before `conflate()`, since the `SyncManager` KDoc says repeated states aren't emitted.
- `shared/test@android/work/BackgroundSchedulingTest.kt` and `WorkManagerSyncManagerTest.kt` (new). `FakeBackgroundTaskScheduler` doesn't report task states or dedupe by ID, so the sync-manager test wraps it and the "scheduling twice" test asserts on distinct IDs and KEEP.
- Regression fixed here: Task 9's plugin change broke `./kotlin build -m androidApp -p android` with a duplicate `org.koin.plugin.hints.Koin_dsl_hints_relay_*` class. Task 9's review didn't build the app. The class name hashes the plugin's `moduleId`, which Amper doesn't set, so all four modules emitted the same class. `core/network`, `core/local`, `core/data` and `shared` `module.yaml` now each set a unique `moduleId`. Cause read from the plugin 1.2.1 jar. A new module using the plugin needs its own `moduleId`.
- The app build reports KOIN-W003, "Graph not verifiable at compile time: appModule loaded with a dynamically-computed module set". Not checked whether it predates this change.
- NOTE: `Sync.initialize` has no test, because it has no seam and the task didn't ask for one.
- NOTE: with the switch off, `Sync.initialize` still starts WorkManager and launches an empty scheduling coroutine. This matches the task text.
- Escalated to Sonnet for the build regression
- Tokens: ~206k (implementer: Haiku ~108k, Sonnet ~65k; review ~33k)

### Task 11: Update the docs
- `core/data/README.md`: `Resendable`, `ResendRunner` and a "Sync and outbox" section. The repeated `observe*` sentences and the stale "not implemented yet" line are gone. `core/domain/README.md` already listed the sync types.
- `docs/architecture.md`: `Android254Application` replaces `MainActivity` in the Koin, Sentry and PostHog sections, plus a background work section. The Koin section also says each plugin module needs its own `moduleId`, added beyond the task text.
- `docs/requirements.md`: a "Sync and background work" section covering R4 to R7, the schedule and API 26. `docs/roadmap.md` updated.
- Fix round: the review found stale pre-existing claims that `App()` builds its own `KoinApplication` and a "before `setContent`" phrase, and gaps against R5 to R7. All fixed.
- NOTE: R4 says the chapter list "holds exactly those events", but R5 says a successful empty remote list changes nothing. The docs and code follow R5; `snapshotSync` returns early with no writes. `spec.md` isn't reconciled.
- NOTE: `docs/requirements.md` says chapters come from "every chapter with a stored remote key". Confirmed in Task 12's review: `cachedChapterIds` reads `event_remote_keys`.
- Tokens: ~226k (implementer ~106k, fix round ~64k, review ~33k, re-review ~23k)

### Task 12: Fix the chapter ID KDoc and share the test transaction runner (revises Task 3)
- `core/local/src/events/EventDao.kt`: the `cachedChapterIds` KDoc says "ordered by chapter ID". The query and its `ORDER BY` are unchanged.
- `core/data/test/events/EventRemoteMediatorTest.kt` and `OfflineFirstEventRepositoryTest.kt`: the private `DirectTransactionRunner` is gone and the shared one is imported. No assertions changed.
- Fix round: the first edit landed on `listedEventIds`, whose query has no `ORDER BY`. It's reverted there and moved to `cachedChapterIds`.
- Tokens: ~144k (implementer ~63k, fix round ~51k, review ~17k, re-review ~13k)

### Task 13: Measure test coverage with JaCoCo
- `scripts/coverage.sh` (new): JaCoCo 0.8.15, because 0.8.12 can't read this toolchain's Java 25 class files. The agent attaches through `--jvm-args`, proven on `-m domain`. It prints `coverage: 82` (3582 of 4329 lines).
- Stages only modules listed in `project.yaml`, so stale artifacts like phase 6's `spike` can't enter the report, and fails if a listed module has no classes. `androidApp` and `iosApp` are skipped. Room `_Impl`, `ComposableSingletons`, `Res`, `BuildConfig` and Koin hints are excluded.
- User decision: `core/ui` is left out of the figure. It was 5,802 of 10,140 lines at about 21% covered, and the figure was 47% with it in.
- User decision: `core/testing` stays in while the app runs on its fakes, and gets excluded once the app switches to real data. Expect about 3 points off then.
- Defects the first two reviews passed, found while reading the report: the figure read the `CLASS` counter, because the XML is one line and the `sed` was greedy, so 65 was class coverage. And the agent skipped Robolectric-loaded classes, which showed `core/data/events` at 0%. Fixed with `inclnolocationclasses=true,excludes=jdk.internal.*`; whether the `excludes` part is needed wasn't tested.
- Reviewer: the extraction and failure paths were checked by reading and a sample XML. No live failing-test run, and the script hasn't run on Linux yet.
- The last change, skipping `core/ui`, had no reviewer pass. The coordinator recomputed the figure from the report and confirmed no `core/ui` package remains.
- Uncovered in what's tracked: `navigation` (`PlaceholderScreens`, `AppShell`, `AppNavigation`), `core/navigation`'s `BottomSheetSceneStrategy`, and `PostHogAnalytics`, all at 0%.
- Tokens: ~368k (implementer ~78k, fix rounds ~53k, ~58k and ~63k, `core/ui` change ~57k, reviews ~23k, ~16k and ~20k)

### Task 14: Publish the badges
- `scripts/coverage-badge.sh` (new): shell only, red below 50, yellow below 80, green otherwise. Rejects input that isn't 0 to 100.
- `.github/workflows/coverage.yml` (new): runs on `push` to `main` with `contents: write` and no secret. A failed run stops before the badge is drawn. The figure comes only from `scripts/coverage.sh`'s last line, and the force-push targets only `refs/heads/badges`, from an orphan repo in `$RUNNER_TEMP`.
- The job adds `setup-java` zulu 21, because `scripts/coverage.sh` calls `java` directly, and `persist-credentials: false`, because the push sets its own auth header. `ci.yml`'s `tests` job has neither.
- `README.md`: CI and coverage badges between the title and the cover image. The coverage badge links to the workflow page, which the task didn't specify.
- `CONTRIBUTING.md`: a "Test coverage" section with the Android-only scope, the `androidApp`, `iosApp` and `core/ui` exclusions, and that `core/testing` counts until real data replaces the fakes.
- NOTE: not verified. `scripts/coverage.sh` hasn't run on Linux, and the workflow hasn't run on GitHub.
- Tokens: ~100k (implementer ~78k, review ~22k)

## Deviations from spec

- Task 5, user decision: `OfflineFirstEventRepository` doesn't use `bind<Syncable>()`. `Syncable` and `Synchronizer` are in `core/domain`, not `core/data`, and `EventRepository` extends `Syncable`. Task 9 passes `listOf<Syncable>(get<EventRepository>())` from `workModule` instead of `getAll()`, so R10's "every bound `Syncable`" means every repository in that list. Reason: `BACKGROUND_WORK_ENABLED` is one global switch and repositories go real one at a time, so a bind would sync repositories whose screens still read a fake. The fake-to-real swap in `repositoryModule` must happen with the switch, or sync no-ops and reports success.
- Task 9: the Koin compiler plugin now runs in `core/network`, `core/local` and `core/data` as well as `shared`, and `dataModule` includes `dataPlatformModule` and `networkModule`. Neither was in the plan; both were needed to keep compile-time verification of `workModule`.
- Task 10: `core/network`, `core/local`, `core/data` and `shared` `module.yaml` set the Koin plugin option `moduleId`. Not in the plan; needed so `androidApp` assembles with the plugin in several modules.
- Task 13, user decision: the coverage figure leaves out `core/ui`, so it covers first-party modules except the UI library, and `androidApp` too. `core/testing` stays in until the app uses real data.
