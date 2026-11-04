# Phase 16: Specification

## Requirements

### R1. App-wide startup runs in an Application class
- `Android254Application` starts Sentry, then PostHog, then Koin, then background work, once per process and before any activity.
- `MainActivity` no longer starts any of them. It keeps edge-to-edge, deep links, the image loader and `App()`.
- When PostHog doesn't start, Koin still starts with the Android context, as it does today.
- **Check:** `grep -n "initSentry\|initPostHog\|initKoin" androidApp/src/MainActivity.kt` prints nothing. The merged manifest names the class. `./kotlin build -m androidApp -p android` passes.

### R2. The app can use the background work library
- The app's Android minimum is API 26.
- The library is an Android-only dependency of `shared`. iOS dependencies don't change.
- The merged manifest has no `SCHEDULE_EXACT_ALARM`.
- **Check:** the merged manifest shows `minSdkVersion` 26 and no `SCHEDULE_EXACT_ALARM`.

### R3. The sync contract follows Now in Android
- `Syncable.syncWith(synchronizer): Boolean` reports success and doesn't throw on a failed sync. `Synchronizer` offers `inTransaction` and `Syncable.sync()`.
- `snapshotSync` fetches a full remote list before writing, then in one transaction updates and deletes what's gone from the local IDs. A failed fetch writes nothing and returns false. A successful empty list changes nothing and returns true.
- `suspendRunCatching` never swallows cancellation.
- **Check:** `SnapshotSyncTest` and `SuspendRunCatchingTest` in `./kotlin test -m data -p android`.

### R4. A chapter's events sync as a complete snapshot
- `OfflineFirstEventRepository` is a `Syncable`.
- Every page of a chapter's list is fetched before anything is written.
- On success, all events are stored and the chapter's list holds exactly those events in server order, with a `null` cursor and a new `lastSyncedAt`, in one transaction.
- If any page fails, the chapter's rows don't change.
- **Check:** `EventRepositorySyncTest`.

### R5. A snapshot removes what the server dropped, and only that
- An event no longer in the chapter's remote list is deleted, along with its sessions, unless another chapter's list holds it. Then the event stays and only leaves this chapter's list.
- A successful empty remote list changes nothing.
- **Check:** `EventRepositorySyncTest` and `EventDaoDeleteTest`.

### R6. Sync refreshes the sessions of events that haven't ended
- Sessions are fetched and stored for snapshot events whose `endsAt` is after now, and aren't fetched for ended events.
- A failed session fetch makes the sync report failure, keeps the chapter's list, and doesn't stop the other events.
- **Check:** `EventRepositorySyncTest`.

### R7. Sync covers the home chapter and every cached chapter
- The chapter set is `AppPreferences.homeChapterId` plus every chapter with a stored remote key, without duplicates.
- With neither, sync does nothing and reports success.
- One chapter's failure doesn't stop the others, and the sync reports failure.
- **Check:** `EventRepositorySyncTest`.

### R8. A feature can join the outbox by binding one Resendable
- `Resendable.resendUnsynced()` re-sends a feature's unsynced rows, each with its stored `Idempotency-Key`, through `resendWrite`.
- `ResendRunner.resendAll()` runs every `Resendable`, even after one throws. Cancellation is never swallowed. `dataModule` binds it, and no `Resendable` is bound yet.
- A row that gets `Synced` is marked synced, a `Pending` row stays unsynced for the next run, and a permanent failure stops retrying and reaches the feature's `onNeedsAttention`.
- **Check:** `ResendRunnerTest`, `ResendableContractTest` (an in-memory feature in test code) and `DataModuleTest`.

### R9. Features can read and request sync
- `SyncManager` in `core/domain` has `isSyncing: Flow<Boolean>` and `requestSync()`.
- Every platform has a binding. Without background work, `isSyncing` emits false and `requestSync` does nothing.
- `FakeSyncManager` in `core/testing` lets a test set `isSyncing` and read how many syncs were requested.
- On Android, `isSyncing` is true while either sync task runs. `requestSync` enqueues the start-up sync, and does nothing while the switch is off.
- **Check:** `FakeSyncManagerTest`, `WorkManagerSyncManagerTest` and `AppWorkerFactoryWiringTest`.

### R10. Workers run with no activity, one sync at a time
- `SyncWorker` runs every `Syncable` in `workModule`'s explicit list in parallel. It returns `Success` when all succeed and `Retry` otherwise.
- If a sync is already running, a second `SyncWorker` runs nothing and returns `Success`.
- `SyncWorker` tracks `sync_started` and `sync_finished` with a `success` property, and neither holds personal data.
- `ResendWorker` runs `ResendRunner.resendAll()` and always returns `Success`.
- `AppWorkerFactory` builds each worker by name on first use, resolving its dependencies then, and fails with a named error for an unknown name.
- **Check:** `BackgroundWorkersTest`, and `AppWorkerFactoryWiringTest` building each worker from the app graph.

### R11. Work is scheduled on app start and periodically
- `Sync.initialize(context)` runs from `Application.onCreate`. It schedules a one-time sync, a sync every 6 hours and a re-send every 15 minutes, each requiring a network.
- Scheduling again keeps existing tasks, so a relaunch doesn't reset their timers.
- **Check:** `BackgroundSchedulingTest`, asserting on what a `FakeBackgroundTaskScheduler` holds.

### R12. Background work stays off until the app uses real data
- With `BackendConfig.BACKGROUND_WORK_ENABLED` false, nothing is scheduled. The library is still initialized, so a task scheduled by an earlier build has a factory.
- **Check:** `BackgroundSchedulingTest` covers both values of the switch's parameter, and `BackendConfig` shows `false`.

### R13. Docs match
- `core/data/README.md`, `docs/architecture.md`, `docs/requirements.md` and `docs/roadmap.md` describe the startup move, the minimum API, the sync, the outbox contract, `SyncManager`, the switch and the Android-only limit.
- **Check:** read those sections, and grep them for stale claims that `MainActivity` starts Sentry, PostHog or Koin.

### R14. The README shows build status and test coverage
- The README shows a build status badge from the `CI` workflow on `main`.
- `scripts/coverage.sh` runs the Android tests under JaCoCo and prints the line coverage as a whole percentage. Generated code is excluded. No module gains a dependency.
- On each push to `main`, a workflow publishes a coverage badge to a separate `badges` branch, using no outside service and no added secret. The README shows that badge.
- **Check:** `scripts/coverage.sh` prints a percentage, and `scripts/coverage-badge.sh 62 <path>` writes an SVG showing `62%`. After merge, both badges render on GitHub.

## Non-Functional Requirements

- **NF1. iOS unchanged:** no `src@ios` or `iosApp` file changes. Common code added here isn't compiled for iOS, because Xcode is uninstalled, and that stays deferred.
- **NF2. No emulator:** verification uses tests and the merged manifest. A run on a device needs the maintainer's permission and is listed in the walkthrough's "How to verify".
- **NF3. Startup:** `Application.onCreate` doesn't build the HTTP client or repositories. Checked by reading `AppWorkerFactory` and its Koin binding.
