# Phase 19: Walkthrough

## Current state

- Branch `feat/platform-services`; plan committed as `docs: plan phase 19`.
- Done: Tasks 1–4 — the #169 panel-invite fix and its docs are complete.
- Done: Task 5 (`core/platform` module scaffold), Task 6 (app-wide Coil `ImageLoader`, installed only by `App()`).
- Next: Task 7 (`RemoteImage`), then Tasks 8–14 on `core/platform`.
- Open: `androidApp`/`iosApp` `module.yaml` still list `libs.coil.network.ktor3`, now unused there.
- Open: no test for a rejected *submit* plus a queued invite on resend (Task 3 used a rejected save).
- Known environment: iOS builds deferred (Xcode not installed). Agents never run `./kotlin run`, adb or an emulator.

## How to verify

- Task 1: `./kotlin test -p android --include-module=domain`, `--include-module=local`, `--include-module=data`, `--include-module=testing`, then `scripts/lint.sh`.
- Task 2: `./kotlin test -p android --include-module=data`, then `scripts/lint.sh`.
- Task 3: `./kotlin test -p android --include-module=data`, then `scripts/lint.sh`.
- Task 4: read the new decision in `docs/architecture.md` (Decisions, 2026-11-16) and `docs/requirements.md` (Domain `PanelInvite.sync`; `core/data` talk writes line). Lint doesn't cover Markdown.
- Task 5: `./kotlin test -p android --include-module=platform` (empty run), `./kotlin test -p android --include-module=shared`, then `scripts/lint.sh`.
- Task 6: `./kotlin test -p android --include-module=platform`, `--include-module=shared`, then `scripts/lint.sh`. Maintainer on device: an `Avatar` with a photo URL loads, and loads again offline after a restart (disk cache).

## Changes by task

### Task 1: `PanelInvite.sync` and per-invite failure columns
- `PanelInvite` gains `sync: SyncStatus = Synced`; `PanelistEntity` gains nullable `failedErrorType/Field/Message` (DB stays at version 1).
- `PanelistWithMember.toDomain()` maps Failed → Pending (key set) → Synced, reusing `FailedErrorColumns.toDomainError()` without widening it.
- New test `aPanelsInvitesReadAsPendingFailedOrSynced` in `OfflineFirstTalkSubmissionRepositoryTest`.
- Outside the file list: `core/local/test/talks/TalkSubmissionDaoTest.kt` (constructor args) and two expectations in `OfflineFirstTalkSubmissionWritesTest` now expect the queued invite `Pending`.

### Task 2: A rejected invite fails only that invite
- `OfflineFirstTalkSubmissionRepository`: new `storeInviteFailure` (keeps the row, clears its key, writes its failure columns) is `onNeedsAttention` for `invitePanelist` and `resendInvite`; `dropMemberId` removed from `storeFailure`.
- `isSettled` and the re-invite replacement already behaved as R1 needs (reviewer confirmed), so only KDoc changed there.
- `resendUnsynced` lives on `Resendable`, not `TalkSubmissionRepository`, so its KDoc was updated on the class method only (task text assumed the interface).
- Tests: `aRejectedInviteRemovesTheInviteAndFailsTheSubmission` replaced by `aRejectedInviteFailsOnlyThatInviteAndLeavesTheTalkSynced` and `aReInviteAfterARejectedInviteIsPendingWhileOffline`. The "rejected save still Failed" case is already covered by `aRejectedDraftFailsAndKeepsTheLocalTitle`, so no new test.

### Task 3: Re-sends carry on past a failed invite
- `resendRow` sends the pending save/submit unless the talk's own change failed, re-reads the row, then sends queued invites (no failure) when the talk has `lastSyncedStatusType` and nothing is still queued. `resendPendingWrite` now returns `Unit`; `resendUnsynced` KDoc updated.
- Tests (run via `ResendRunner(listOf(repository)).resendAll()`, since the repository exposes `resendUnsynced()`): `theTalk169ScenarioSendsTheEditAndTheOtherInviteAndFailsOnlyTheRejectedOne`, `aTalkWhoseOwnChangeWasRejectedStillSendsItsQueuedInviteOnResend`, `aTalkNeverConfirmedWhoseFirstSaveWasRejectedKeepsItsQueuedInvitePending`.
- The second test uses a rejected `saveDraft`, not the task's rejected submit (panel submit setup is heavy). Same resend branch; reviewer accepted it.
- NOTE (reviewer): a rejected submit also restores last-synced values through `restoredLastSynced()`, which this test doesn't exercise.

### Task 4: Record the #169 decision
- `docs/architecture.md`: decision "One rejected panel invite fails only that invite (2026-11-16)" with Why and Tradeoff, above "Server writes never overwrite an unsynced row".
- `docs/requirements.md`: Domain describes `PanelInvite.sync`; the talk-writes line now gives the R1 behaviour instead of "One rejected invite marks the whole submission `Failed`".
- Beyond the task text: the stale `resendUnsynced()` sentence on the same line was rewritten to the R2 behaviour; reviewer checked it against the code.

### Task 5: `core/platform` module scaffold
- New `core/platform` (`module.yaml` mirroring `core/data`: kmp/lib on android/iosArm64/iosSimulatorArm64, Compose, Koin compiler plugin `:core:platform`, test deps), empty `platformModule` with KDoc, README (intro + Koin, Images, QR, Camera permission, Push tokens).
- `project.yaml` lists the module; `shared` depends on it; `appModule` includes `platformModule`.
- `CLAUDE.md` UI rules now cover `core/platform/README.md` (read before UI; update with public-API changes). No attribution.
- `shared/test/AppModuleTest.kt` unchanged (task listed it as an edit): the existing `initKoin()` test already loads `appModule` with `platformModule`; reviewer accepted.
- NOTE (reviewer): `module.yaml` also adds `$compose.uiTooling` on Android, not in the task text; plausible for later previews.

### Task 6: App-wide Coil `ImageLoader`
- `core/platform/src/image/ImageLoaderFactory.kt`: `newImageLoader(context)` with memory cache, 50 MB disk cache at `<cache dir>/image_cache` (`IMAGE_DISK_CACHE_BYTES`) and `KtorNetworkFetcherFactory`. Cache dir via `expect`/`actual` `ImageCacheDirectory` (Coil's helper is internal): Android `cacheDir`, iOS `NSHomeDirectory()/Library/Caches` (unverified, iOS deferred).
- Memory cache uses `maxSizePercent(context)` (Coil's default size): `MemoryCache.Builder()` with no size throws in Coil 3.6.3.
- `module.yaml`: Coil compose + ktor3 network, ktor okhttp (Android) and darwin (iOS); versions already in the catalog.
- `App()` calls `setSingletonImageLoaderFactory { newImageLoader(it) }`. Robolectric `ImageLoaderFactoryTest` (2 tests); README → Images filled in.
- Fix round (review): `MainActivity` and `iosApp` `ViewController` each installed their own singleton factory first, which would have kept App()'s from taking effect. Both removed (files outside the task list); `PlatformModule` KDoc corrected.

## Deviations from spec

None.
