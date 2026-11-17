# Phase 19: Walkthrough

## Current state

- Shipped (PR #172): #169, where a rejected panel invite fails only that invite and re-sends carry on past it; and `core/platform` with the Coil loader, `RemoteImage`, `QrCode`, `QrScanner` (Android), the camera permission hook, and push token registration (fake registrar, FCM off). Review 1 approved.
- Deviations: `RemoteImage`'s error plate has no glyph (no Figma icon); no automated `QrCode` decode test (Robolectric renders painters blank).
- Open: camera rationale flag read only from an `Activity` context, and status not re-checked on return from Settings (fix with the scanner screen). `androidApp`/`iosApp` still list the unused `libs.coil.network.ktor3`.
- Open: `RemoteImage`/`QrCode` previews and the on-device checks below are the maintainer's, not yet confirmed.
- Carried over: none.
- Deferred: a real Firebase project and a debug-build token (#61's last criterion); a real `POST /v1/devices` call (Notifications); iOS scanner, APNs and camera permission (Xcode); Check-in, Quick connect and ticket screens; how a failed invite looks and is retried (Call for Speakers); the talk save `panelists = []` question (#171).

## How to verify

- Whole phase: `./kotlin build && ./kotlin test` (Android), `scripts/lint.sh`, `scripts/coverage.sh` (≥ 82%; 83% at Task 14). Maintainer on device: the app starts with no Firebase config; `Avatar` loads a photo and again offline after a restart; a printed QR is reported once by `QrScanner`; a phone camera reads a `QrCode`; the camera permission prompt grants and denies as expected.
- Task 1: `./kotlin test -p android --include-module=domain`, `--include-module=local`, `--include-module=data`, `--include-module=testing`, then `scripts/lint.sh`.
- Task 2: `./kotlin test -p android --include-module=data`, then `scripts/lint.sh`.
- Task 3: `./kotlin test -p android --include-module=data`, then `scripts/lint.sh`.
- Task 4: read the new decision in `docs/architecture.md` (Decisions, 2026-11-16) and `docs/requirements.md` (Domain `PanelInvite.sync`; `core/data` talk writes line). Lint doesn't cover Markdown.
- Task 5: `./kotlin test -p android --include-module=platform` (empty run), `./kotlin test -p android --include-module=shared`, then `scripts/lint.sh`.
- Task 6: `./kotlin test -p android --include-module=platform`, `--include-module=shared`, then `scripts/lint.sh`. Maintainer on device: an `Avatar` with a photo URL loads, and loads again offline after a restart (disk cache).
- Task 7: `./kotlin build -p android -m platform`, `scripts/lint.sh`. Maintainer: render the `RemoteImage` previews (Loading, Loaded, Error, NoUrl) in light, dark and large font in Android Studio; Loading and Loaded are the ones worth a close look.
- Task 8: `./kotlin test -p android --include-module=platform`, `scripts/lint.sh`. Maintainer: render the three `QrCode` previews, and scan a ticket's QR (`A254-…` payload) with a phone camera; it should read back the exact payload.
- Task 9: `./kotlin test -p android --include-module=platform` (`ScanDeduplicatorTest`, 4 cases), `scripts/lint.sh`.
- Task 10: `./kotlin build -p android`, `scripts/lint.sh`. Maintainer on device (once Task 11 grants the camera): point `QrScanner` at a printed QR; `onScanned` fires once with its text, and not again for the same code within 2 s. Works in airplane mode (bundled model).
- Task 11: `./kotlin test -p android --include-module=platform` (`CameraPermissionTest`, 3 tests), `scripts/lint.sh`. Maintainer on device: first `request()` shows the system dialog and grant flips status to `Granted`; after one denial, status is `NotGranted(shouldShowRationale = true)` (check the rationale flag especially, see Current state).
- Task 12: `./kotlin test -p android --include-module=domain`, `--include-module=testing`, `--include-module=platform` (`PushTokenRegistrationTest`, 4 cases), `scripts/lint.sh`.
- Task 13: `./kotlin build -p android`, `./kotlin test -p android --include-module=platform`, `scripts/lint.sh`. No automated test for `FcmPushTokenSource` (needs real Firebase).
- Task 14: `./kotlin test -p android --include-module=shared`, `./kotlin build`, `scripts/lint.sh`, `scripts/coverage.sh` (83%, threshold 82%). Maintainer on device: the app starts with no Firebase config.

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
- Follow-up (after Task 14): added `aTalkWhoseOwnSubmitWasRejectedStillSendsItsQueuedInviteOnResend` (talk `Failed(Conflict)`, invite `Synced`). A first version seemed to show a bug, but its panel submit failed local validation (no panelists) before reaching the API; fixed setup, no bug. Tightened the save test to assert the talk stays in `unsynced()` (it passed only via the stale `pendingOp`). Defensive guard: `isSettled` now also requires the talk's `failedErrorType == null`; no current path needed it. R1 unchanged.
- NOTE (reviewer): the server-fetch path now passes the fetched submission to `isSettled`; fine while fetched rows never carry a `pendingOp` or failure.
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

### Task 7: `RemoteImage`
- `core/platform/src/image/RemoteImage.kt` on `SubcomposeAsyncImage`: loading `Skeleton(RectangleShape)`, success crossfade `DURATION_SHORT_MILLIS` (none under reduce motion), null URL skips Coil and shows the plate, error shows the plate. README → Images filled in.
- Previews: one `@PreviewParameter` preview (`RemoteImagePreviewProvider`) over Loading, Loaded, Error and an extra NoUrl state, faked through `LocalAsyncImagePreviewHandler`. Compiled, not rendered.
- Blocked twice on the plate's image glyph: `core/ui` has none, and Figma file `DsYW3jrxkn1IyYGIQKwstT` has no image/photo icon (checked the `Icon/` set in 72:234, frame 67:160, Foundations, Patterns, Onboarding). The user chose a plain plate for now.

### Task 8: `QrCode`
- `core/platform/src/qr/QrCode.kt`: `QrCode(payload, contentDescription, modifier)` on qrose 1.3.1 `rememberQrCodePainter`, ECL Medium (qrose default is Auto), black modules, no background or quiet zone (TicketCard's plate supplies the 12dp margin). Three previews: alone, in `TicketCard` and `TicketCardCompact` slots. README → QR filled in.
- Outside the file list: new `qrModule` token in `core/ui/src/theme/ExtendedColors.kt` (Figma neutral-0 `#000000`, both themes; raw colours stay in `theme/`), with `core/ui/README.md` updated.
- Decode test attempts: Compose test rule fails under Robolectric (missing `ComponentActivity`, then `androidx.customview.poolingcontainer.R$id`); drawing the painter via `CanvasDrawScope` under `@GraphicsMode(NATIVE)` came out almost blank, so ZXing found nothing. The user chose to defer the test; it and the ZXing dependency were removed.
- Fix round (review): README "Tests" bullet still described the removed ZXing test; now says the decode test is deferred and why.
- NOTE (reviewer): `QrCode` wasn't compared against Figma node 134-671 in review; colour and plate-as-quiet-zone follow the existing `qrPlate` convention.

### Task 9: `ScanDeduplicator` and the `QrScanner` API
- `ScanDeduplicator(clock, window = 2.seconds)` with `accept(payload)`; `ScanDeduplicatorTest` covers the four fake-`Clock` cases.
- `expect fun QrScanner(onScanned, modifier)` with KDoc. iOS `actual`: `StateMessage` (`StateMessageType.Offline`), title "Scanning isn't available on iOS yet", body "Open Android254 on Android to scan a code." (implementer's wording; task gave only the title). Strings are constants in `QrScanner.kt` (no compose resources in `core/platform`). iOS unbuilt.
- Temporary Android `actual` shows the same message, as the task allows, until Task 10.
- No previews: none listed; the iOS message is `core/ui`'s already-previewed `StateMessage` (reviewer agreed).
- NOTE (reviewer): once Task 10 lands, the `SCAN_UNAVAILABLE_*` constants are iOS-only.

### Task 10: Android `QrScanner` with CameraX and ML Kit
- Deps: CameraX 1.6.2 (`camera-core`, `camera-camera2`, `camera-lifecycle`, `camera-compose`; 1.7.0 still rc) and bundled ML Kit `barcode-scanning` 17.3.0.
- `QrScanner.android.kt` replaces the Task 9 placeholder: `CameraXViewfinder` fills `modifier`; `Preview` + `ImageAnalysis` (`KEEP_ONLY_LATEST`, single-thread executor) bound to `LocalLifecycleOwner` in a `LaunchedEffect`; QR-only `BarcodeScanner`; each `rawValue` goes through a remembered `ScanDeduplicator`; every `ImageProxy` closes on ML Kit completion (success or failure); `finally` unbinds, closes the scanner and shuts the executor down.
- No preview (KDoc says the camera can't render in previews). README → QR: offline, ~3 MB, placeholder bullet removed.
- NOTE (reviewer): ML Kit listeners run on main, so `onScanned` is called on the main thread.

### Task 11: Camera permission hook
- Common `CameraPermissionStatus` (`Granted`, `NotGranted(shouldShowRationale)`, `Unavailable`), `CameraPermissionState`, `expect fun rememberCameraPermission()`. iOS `actual`: `Unavailable`, `request()` no-op (unbuilt).
- Android `actual`: internal non-composable `cameraPermissionStatus(context)` gives the initial status and is re-read after the `RequestPermission` launcher result; rationale from `shouldShowRequestPermissionRationale` when the context is an `Activity`, else false.
- Test (user decision, replaces the task's Compose-test-rule test): `CameraPermissionTest` checks `cameraPermissionStatus` under Robolectric via `shadowOf(app).grantPermissions(CAMERA)` (the static `ShadowApplication.grantPermissions` doesn't exist in Robolectric 4.16). `request()` is left to the device check.
- Manifest: `CAMERA` permission, `android.hardware.camera` `required="false"`. README → Camera permission with a check-before-`QrScanner` example.
- NOTE (reviewer): `LocalContext` is often a `ContextWrapper`, so the rationale flag can be wrongly false on device; unwrapping to the `Activity` would fix it.

### Task 12: Push token interfaces, fake and registration
- `core/domain`: `PushTokenRegistrar` (`register(token): DomainResult<Unit>`, KDoc on `POST /v1/devices`, Planned).
- `core/testing`: `FakePushTokenRegistrar` (`registered` returned as a copy, `failWith`), following `FakeSyncManager`.
- `core/platform`: `PushTokenSource`, `NoPushTokenSource` (`flowOf(null)`), `PushTokenRegistration.run()` collecting non-null distinct tokens; a `Failure` doesn't stop collection. `//core/testing` added as a test dependency; README → Push tokens.
- `PushTokenRegistrationTest`: four cases asserting `registered` only, driven by a private `MutableSharedFlow` source with `backgroundScope` + `runCurrent`. No Koin binding yet (Task 14).

### Task 13: FCM token source, switched off
- `firebase-messaging` 26.0.1 on Android (26.0.2 is under two weeks old); no google-services plugin.
- Common `FirebaseConfig`. Android `FcmPushTokenSource(context, config)`: initialises Firebase from the config (with `setGcmSenderId`) unless already initialised, emits the awaited token (via `suspendCancellableCoroutine`, so no play-services coroutines dependency; failure → `null`), then refreshes from a process-wide `SharedFlow` fed by `Android254MessagingService.onNewToken`. The refresh flow has no replay, so a refresh before the first collector is dropped (documented in KDoc).
- `platformModule(firebaseConfig: FirebaseConfig? = null)` includes an internal `expect` `pushTokenModule`: Android binds FCM when the config is set, else `NoPushTokenSource`; iOS always `NoPushTokenSource` (unbuilt). Lambdas carry one-line comments.
- Manifest: service `exported="false"` with the `MESSAGING_EVENT` filter; `firebase_messaging_auto_init_enabled` = false. README → Push tokens says how to switch FCM on.
- Outside the file list: `shared/src/di/AppModule.kt` now calls `platformModule()`.
- The first implementer run hit its turn limit and its full Android build stalled; the reviewer re-ran the build cleanly. Fix round (review): detekt `BracesOnIfStatements` in `FcmPushTokenSource.kt` (multi-line braces, since one-line braces failed ktlint).

### Task 14: Wire push registration into `shared`
- `RepositoryModule`: `singleOf(::FakePushTokenRegistrar) { bind<PushTokenRegistrar>() }` (constructor-reference style per preferences, not the task's lambda) and `factoryOf(::PushTokenRegistration)`.
- `AppModule.initKoin`: a private process-wide `pushRegistrationScope` (`SupervisorJob() + Dispatchers.Default`); only on the call that starts Koin, it resolves `PushTokenRegistration` synchronously (so DI errors surface at start) and launches `run()`. KDoc updated.
- `AppModuleTest`: resolves `PushTokenSource` as `NoPushTokenSource`, `PushTokenRegistrar` as `FakePushTokenRegistrar`, and `PushTokenRegistration`. `shared/module.yaml` needed no edit.
- NOTE (reviewer): the new tests call `initKoin()` and so start real registration; harmless with `NoPushTokenSource`.

## Deviations from spec

- R6: the null-URL/error plate is a plain `surfaceVariant` plate with no image glyph, because Figma has no image icon (user decision, 2026-11-16). KDoc and README say the glyph is pending a Figma icon.
- R7: no automated test decodes the rendered QR back to its payload. Robolectric can't render it under this toolchain (user decision, 2026-11-16: defer). Manual check: scan a ticket with a phone.
