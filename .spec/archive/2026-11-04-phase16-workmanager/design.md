# Phase 16: Design

### Use kmpworkmanager and raise the Android minimum to API 26 (2026-11-04)
**Decision:** Use `dev.brewkits:kmpworkmanager` 3.5.0, as the roadmap says, and raise the app's minimum from API 24 to 26. Maintainer's choice over plain `androidx.work`.
**Why:** It reuses the intellisoft abstraction, tests and worker shape, and leaves a route to iOS `BGTask` later.
**Tradeoff:** Android 7 phones (API 24 and 25) can no longer install the app. The library also has to stay a `dependencies@android` entry until iOS is attempted.

### Remove the library's exact-alarm permission (2026-11-04)
**Decision:** The app manifest removes `SCHEDULE_EXACT_ALARM` with `tools:node="remove"`. `RECEIVE_BOOT_COMPLETED` stays, because WorkManager needs it too.
**Why:** Nothing here needs an exact alarm, and Play restricts that permission to apps that do.
**Tradeoff:** The library's exact-alarm triggers can't be used. No task needs them.

### An Application class owns app-wide startup (2026-11-04)
**Decision:** `Android254Application.onCreate` starts Sentry, PostHog and Koin, then background work. Maintainer's choice over moving Koin alone.
**Why:** A worker can start the process with no activity, so it needs the graph, and a crash in it must reach Sentry.
**Tradeoff:** Startup work now runs on every process start, including background ones. Koin resolves lazily, and workers are built on first run (see below), so the extra cost is small.

### Workers are built on first run (2026-11-04)
**Decision:** `AppWorkerFactory` holds name-to-builder lambdas. A worker's dependencies resolve when it runs, not when the factory is made.
**Why:** `KmpWorkManager.initialize` needs the factory in `Application.onCreate`. Building it eagerly would create the HTTP client and repositories on the main thread on every cold start, and resolve the real graph in fake mode.
**Tradeoff:** A broken binding shows up at run time, so a Robolectric test builds each worker from the app graph.

### Follow Now in Android by default (2026-11-04)
**Decision:** The sync uses Now in Android's shape: `Syncable.syncWith(synchronizer)`, a `Synchronizer` with `Syncable.sync()`, repositories as the `Syncable`s, `suspendRunCatching`, a `SyncWorker` that runs them in parallel with `awaitAll`, retry on failure, `Sync.initialize` from `Application.onCreate`, a `SyncManager`, and sync analytics. Maintainer's rule, set while reviewing this plan.
**Why:** It's a well-known pattern that reviewers can compare against, and one source of truth stops the sync drifting into a mix of two designs.
**Tradeoff:** The departures below each need a reason: snapshots instead of change lists, periodic sync, the outbox, kmpworkmanager with our worker factory instead of `CoroutineWorker`, `DelegatingWorker` and Hilt, and no `SyncSubscriber` until push exists.

### `snapshotSync` replaces `changeListSync` (2026-11-04)
**Decision:** `Synchronizer` holds `inTransaction` in place of change-list versions, as droidcon's does. A `Synchronizer.snapshotSync` helper has `changeListSync`'s shape: a fetcher, a local ID reader, a deleter and an updater.
**Why:** The contract pages by cursor and has no change-list endpoints, so there are no versions to store.
**Tradeoff:** Each sync re-reads the whole list. If the contract gains change lists, `ChangeListVersions` and `changeListSync` come back beside it.

### Only one sync runs at a time (2026-11-04)
**Decision:** `SyncWorker` takes a process-wide `SyncLock` with `tryLock`. A worker that finds a sync already running returns `Success` without syncing.
**Why:** Now in Android requires that syncs never overlap, and gets that from one unique work name. We have two task IDs, because the periodic and start-up tasks are separate kinds of task. Skipping is better than waiting, since the running sync is already doing the same work.
**Tradeoff:** A sync that starts just as another ends is skipped, and the next run catches up.

### A snapshot walks every page and writes all or nothing per chapter (2026-11-04)
**Decision:** A chapter's pages are all fetched before anything is written. If a page fails, that chapter writes nothing and the next chapter still runs. Events, list and deletions then go in one `inTransaction`, with a `null` cursor because the list is complete.
**Why:** A partial list would look like deleted events and remove rows that are still valid.
**Tradeoff:** One failed page wastes the pages already fetched, and a large chapter pays for every page on each sync.

### A snapshot deletes carefully (2026-11-04)
**Decision:** An event gone from a chapter's list is deleted only if no other chapter's list holds it. An empty remote list changes nothing, following intellisoft's `keepLocalWhenRemoteIsEmpty`.
**Why:** `deleteEventsByIds` cascades to sessions, so a bad delete wipes the offline schedule. The schema also lets one event sit in several chapter lists.
**Tradeoff:** A chapter whose events were all really removed keeps them until a later sync returns at least one event. A deleted event's cached ticket row stays, because tickets have no foreign key to events.

### Refresh sessions only for events that haven't ended (2026-11-04)
**Decision:** Sync fetches sessions for snapshot events whose `endsAt` is in the future. A session failure makes `sync()` return false but keeps the chapter's list.
**Why:** The contract has one sessions call per event, and past events no longer change. This keeps background data use down.
**Tradeoff:** A past event opened for the first time on a new install still loads its sessions on demand, through the existing `observeSessions` path.

### Sync on start and every 6 hours, re-send every 15 minutes (2026-11-04)
**Decision:** The app-start sync is Now in Android's. Periodic sync every 6 hours is a departure, because the roadmap wants data refreshed while the app is closed. Re-send runs at the library's 15-minute minimum. All of them need a network and use `ExistingPolicy.KEEP`, so a relaunch never resets a timer.
**Why:** Event lists change rarely and sync costs mobile data, while a stuck write is something the user is waiting on.
**Tradeoff:** A change made between syncs shows up late unless the member opens the list, which refreshes the first page anyway.

### A failed sync retries, a re-send waits for its next run (2026-11-04)
**Decision:** `SyncWorker` returns `WorkerResult.Retry` when a sync fails, using the library's default exponential backoff from 30 seconds, as Now in Android does with `Result.retry()`. `ResendWorker` always returns `Success`.
**Why:** Sync failures are usually a bad connection, and backoff recovers sooner than a 6-hour wait. For a re-send, the write path has its own backoff and the 15-minute interval is already the retry cadence, as in intellisoft.
**Tradeoff:** Each retry walks the chapter's pages again, which costs mobile data on a connection that keeps failing.

### `SyncManager` lives in `core/domain` (2026-11-04)
**Decision:** The `SyncManager` interface sits in `core/domain`, beside `ConnectivityMonitor`, not in `core/data` as in Now in Android. `appModule` binds `NoOpSyncManager`, and Android overrides it with `WorkManagerSyncManager`, which watches `observeTaskState` for both sync task IDs. `FakeSyncManager` is in `core/testing`.
**Why:** Features may not depend on `core/data`. The no-op follows how `NoOpAnalytics` works, and it keeps previews and iOS working. `observeTaskState` is the library's match for Now in Android's `WorkInfo` flow.
**Tradeoff:** On iOS, `isSyncing` is always false and `requestSync` does nothing until iOS background work is built.

### One switch keeps background work off in fake mode (2026-11-04)
**Decision:** `BackendConfig.BACKGROUND_WORK_ENABLED` starts `false`. While it's false, the library is initialized but nothing is scheduled, and `requestSync` does nothing. The change that moves `EventRepository` to its real class also flips it.
**Why:** The app runs on fakes against `https://api.example.com`. Sync would call a placeholder host and fill a database nothing reads.
**Tradeoff:** The workers don't run in production until that switch flips, so the real end-to-end run happens later.

### `Syncable` lives in `core/domain`, and `SyncWorker` gets an explicit list (2026-11-04)
**Decision:** `Syncable` and `Synchronizer` sit in `core/domain`, and `EventRepository` extends `Syncable`. `workModule` passes `SyncWorker` `listOf<Syncable>(get<EventRepository>())` instead of `getAll()`. This changes R10 and departs from Now in Android's bound set. `ResendRunner` stays on `getAll()`. Maintainer's choice during Task 5.
**Why:** `BACKGROUND_WORK_ENABLED` is one global switch, but repositories go real one at a time. A bind would sync repositories whose screens still read a fake.
**Tradeoff:** Each new repository must be added to the list by hand. The fake-to-real swap in `repositoryModule` must happen with the switch, or sync does nothing and reports success.

### Coverage comes from JaCoCo with a self-hosted badge (2026-11-04)
**Decision:** `scripts/coverage.sh` attaches a pinned JaCoCo agent through `./kotlin test --jvm-args`. A workflow on pushes to `main` writes the badge SVG to a `badges` branch, replacing that branch's single commit each time. Maintainer's choice over Codecov. Serves R14.
**Why:** The toolchain has no coverage option and Kover needs Gradle. The repo is private, so a self-hosted badge keeps coverage data in-house and needs no account or secret.
**Tradeoff:** We own the two scripts, and there's no per-PR coverage report. The figure covers Android tests only, and each push to `main` runs the tests a second time.
