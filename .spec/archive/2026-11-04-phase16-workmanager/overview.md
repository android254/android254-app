# Phase 16: WorkManager, background sync and outbox

## Goal

Keep event data fresh while the app is closed, and give offline-first writes a background re-send, so a member arrives at a poorly connected venue with the schedule already on their phone. The sync follows Now in Android wherever it can; each departure is recorded in `design.md`. This is the "Sync and outbox" item of epic #55 (Sprint 2, Track C). It has to land before Call for Speakers switches to its real repository.

## What This Phase Delivers

- **App startup:** an `Application` class starts Sentry, PostHog and Koin once per process, so a worker can run with no activity and its crashes are reported. `MainActivity` keeps only UI and deep links.
- **Library:** `dev.brewkits:kmpworkmanager` on Android, with the Android minimum raised to API 26 and the exact-alarm permission removed.
- **Sync contract:** Now in Android's `Syncable`, `Synchronizer` and `suspendRunCatching`, with a `snapshotSync` helper in the place of `changeListSync`, because the contract has no change lists.
- **Pull sync:** `OfflineFirstEventRepository` becomes a `Syncable`. Each chapter's full event list syncs as a snapshot, with events the server dropped removed and sessions refreshed for events that haven't ended. It covers the home chapter and every chapter already cached.
- **Sync status:** a `SyncManager` with `isSyncing` and `requestSync()`, so features can show progress or ask for a sync.
- **Outbox:** a `Resendable` contract and a worker that runs every registered feature. No feature registers yet, so Call for Speakers only adds one binding.
- **Workers and scheduling:** `Sync.initialize` from the Application class, a sync on app start, a periodic sync and a periodic re-send, each needing a network. Only one sync runs at a time, a failed sync retries with backoff, and sync start and finish go to analytics.
- **A single switch:** background work stays off until `EventRepository` moves to its real class, because the app still runs on fakes against a placeholder host.
- **README badges:** build status and test coverage, with coverage measured by JaCoCo on each push to `main` and no outside service.

## Out of Scope

- **iOS background work:** `BGTaskScheduler`, `Info.plist` entries and iOS workers. Android only, as in `../intellisoft_patient_registration`. A later phase can add it.
- **iOS builds and tests:** Xcode is uninstalled. The library is an Android-only dependency, so iOS sources don't change.
- **Switching on background work or any real repository:** `BackendConfig.BASE_URL` is still a placeholder.
- **Feature outbox writes:** Call for Speakers and connect by code register their own `Resendable`. So do their open questions: how a pending write looks, and how long the backend keeps an idempotency key.
- **Pending and failed write UI:** decided per feature.
- **Other resources in the sync:** chapters, topics, jobs and the rest arrive with #57 as more `Syncable`s.
- **Prefetching my RSVP and ticket:** the contract has one endpoint per event, so it adds a signed-in call per event. Not in the roadmap's sync item.
- **`ChangeListVersions`:** only if the contract gains change-list endpoints.
- **Push-triggered sync:** Now in Android's `SyncSubscriber`. It needs push, which comes with `core/platform`.
- **Showing sync status:** no screen reads `SyncManager` yet.
- **The optional sweep** of orphaned events beyond those a snapshot removes.
- **Rambles:** both closed rambles closed before phase 15 was archived and have no bearing on this phase.

## Success Criteria

- `./kotlin test -m local -p android`, `./kotlin test -m data -p android` and `./kotlin test -m shared -p android` pass.
- `./kotlin test -p android`, `./kotlin build -m androidApp -p android` and `scripts/lint.sh` pass.
- The merged Android manifest shows `minSdkVersion` 26, names `Android254Application`, and has no `SCHEDULE_EXACT_ALARM`.
- `MainActivity` calls none of `initSentry`, `initPostHog` or `initKoin*`.
- With the switch off, nothing is scheduled. A test shows what is scheduled when it's on.
- `core/data/README.md` and `core/domain/README.md` list every new public declaration.
- `scripts/coverage.sh` prints a line coverage percentage, and the README shows both badges.

## Related Docs

- Sync and outbox plan: `docs/roadmap.md` → Sprint 2 Track C.
- Schema shaped for this phase: `docs/architecture.md` → the 2026-11-04 decisions on the event schema and the `synced` flag.
- Write rules: `docs/requirements.md` → the `write(WriteStrategy...)` entries, and `core/data/README.md` → Write strategies.
- Sync pattern: Now in Android (`core/data/.../SyncUtilities.kt`, `sync/work/`).
- Library and outbox reference: `../intellisoft_patient_registration` (`shared/src/data/sync/`, `shared/src@android/work/`, `androidApp/src/PatientRegistrationApp.kt`).
- DI and testing rules: `docs/preferences.md`.
