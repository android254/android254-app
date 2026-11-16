# Phase 19: Tasks

Agents never run `./kotlin run`, `adb` or an emulator (NF3). On-device checks are the maintainer's; list them in the walkthrough's "How to verify". iOS `actual`s are written but not built (NF1). Tests run with `./kotlin test -p android --include-module=<name>`; `-m` doesn't exist.

```
1. PanelInvite.sync + panelist failure columns
   └─> 2. Rejected invite fails only itself
         └─> 3. Resend carries on past a failed invite
               └─> 4. Record the #169 decision
5. core/platform module scaffold
   ├─> 6. App-wide ImageLoader
   │     └─> 7. RemoteImage
   ├─> 8. QrCode
   ├─> 9. ScanDeduplicator + QrScanner API (iOS stub)
   │     └─> 10. Android QrScanner (CameraX + ML Kit)
   ├─> 11. Camera permission hook
   └─> 12. Push token interfaces, fake and registration
         └─> 13. FCM source (switched off)
               └─> 14. Wire push into shared
```

---

### Task 1: `PanelInvite.sync` and per-invite failure columns
**Serves:** R1
**Files:** `core/domain/src/talks/TalkSubmission.kt` (edit), `core/local/src/talks/PanelistEntity.kt` (edit), `core/data/src/talks/TalkMappers.kt` (edit), `core/data/src/talks/OfflineFirstTalkSubmissionRepository.kt` (edit, constructor calls only), `core/data/test/talks/OfflineFirstTalkSubmissionRepositoryTest.kt` (edit)
**Pattern:** `core/local/src/talks/TalkSubmissionEntity.kt` (its `failedError*` columns and KDoc)

- [x] Add `val sync: SyncStatus = SyncStatus.Synced` to `PanelInvite`, with KDoc: `Pending` while the invite is queued, `Failed(error)` when the server rejected it.
- [x] Add nullable `failedErrorType`, `failedErrorField` and `failedErrorMessage` to `PanelistEntity`, documented like `TalkSubmissionEntity`'s. Pass `null` for them wherever a `PanelistEntity` is built today. Keep the database at version 1.
- [x] In `PanelistWithMember.toDomain()`, set `sync`: `Failed(<error>)` when `failedErrorType` is set (reuse `FailedErrorColumns.toDomainError()`; widen that helper if it only takes the submission entity), else `Pending` when `pendingInviteKey != null`, else `Synced`.
- [x] Test in `OfflineFirstTalkSubmissionRepositoryTest`: store a panel with three panelists through the DAO, one with a key, one with `failedErrorType = "Validation"` and field `"memberId"`, one plain. Assert `observeSubmission` emits them as `Pending`, `Failed(Validation(field = "memberId", …))` and `Synced`.
- [x] Check: `./kotlin test -p android --include-module=domain`, `--include-module=local`, `--include-module=data`, `--include-module=testing`, then `scripts/lint.sh`
- [x] Commit: `feat(core/data): give each panel invite its own sync status`

### Task 2: A rejected invite fails only that invite
**Serves:** R1
**Files:** `core/data/src/talks/OfflineFirstTalkSubmissionRepository.kt` (edit), `core/domain/src/repository/TalkSubmissionRepository.kt` (edit, KDoc), `core/data/test/talks/OfflineFirstTalkSubmissionWritesTest.kt` (edit)
**Pattern:** `core/data/src/talks/OfflineFirstTalkSubmissionRepository.kt` (`storeInviteReply`, `storeFailure`)

- [ ] Add `storeInviteFailure(submissionId, memberId, error)`: it keeps the panelist row, clears its `pendingInviteKey`, and writes the error into the row's failure columns. It leaves the submission's failure columns alone. Use it as `onNeedsAttention` in `invitePanelist` and `resendInvite`, in place of `storeFailure(…, dropMemberId = …)`. Remove `dropMemberId` if nothing else uses it.
- [ ] Change `isSettled(pendingOp, panelists)` so the talk counts as synced when no save or submit is queued and no panelist has a key; failed panelists don't count as queued.
- [ ] In `invitePanelist`, re-inviting a member whose row has a failure replaces that row with a fresh `Pending` invite: new key, failure columns cleared. `invitePanelist` still returns `Failure(error)` on a rejection.
- [ ] Update the KDoc of `invitePanelist` and `resendUnsynced` on `TalkSubmissionRepository` and on the class to match R1. When the task text and the existing KDoc disagree, R1 wins here, because this task changes the contract.
- [ ] Tests in `OfflineFirstTalkSubmissionWritesTest`, asserting emitted results:
  - online, the fake API rejects an invite with `Validation`: `invitePanelist` returns `Failure(Validation)`, and `observeSubmission` emits `sync = Synced` with that invite `Failed(Validation)`;
  - re-inviting the same member while the API is offline returns `Success` with the invite `Pending`, and the talk is `Pending`;
  - a rejected save still sets the talk `Failed`, unchanged.
- [ ] Check: `./kotlin test -p android --include-module=data`, then `scripts/lint.sh`
- [ ] Commit: `fix(core/data): keep a rejected panel invite from failing its talk`

### Task 3: Re-sends carry on past a failed invite
**Serves:** R2
**Files:** `core/data/src/talks/OfflineFirstTalkSubmissionRepository.kt` (edit), `core/data/test/talks/OfflineFirstTalkSubmissionWritesTest.kt` (edit)
**Pattern:** `core/data/test/talks/OfflineFirstTalkSubmissionWritesTest.kt` (its existing `ResendRunner.resendAll()` tests)

- [ ] Rewrite `resendUnsynced()` and `resendRow()`. For each unsynced row, send the pending save or submit unless the talk's own change failed (`failedErrorType != null`). Then, if the talk has a server-confirmed version (`lastSyncedStatusType != null`) and no save or submit is still queued, send every panelist that has a `pendingInviteKey` and no failure. Never re-send a failed panelist.
- [ ] Update the `resendUnsynced` KDoc to say this.
- [ ] Test the #169 scenario: a synced draft is cached. With the API offline, `saveDraft` an edit and invite members A and B. Bring the API back, set the fake to reject B's invite with `Validation`, and call `ResendRunner.resendAll()`. Assert `observeSubmission` emits the edited title, `sync = Synced`, A `Synced` (status from the fake's reply) and B `Failed(Validation)`.
- [ ] Test: a talk whose own submit was rejected but which has a confirmed version still sends a new invite queued offline on `resendAll()`. The invite comes back `Synced` and the talk stays `Failed`.
- [ ] Test: a talk that was never confirmed, whose first save was rejected, keeps its queued invite `Pending` after `resendAll()`.
- [ ] Check: `./kotlin test -p android --include-module=data`, then `scripts/lint.sh`
- [ ] Commit: `fix(core/data): re-send other talk changes after a rejected invite`

### Task 4: Record the #169 decision
**Serves:** R3
**Files:** `docs/architecture.md` (edit), `docs/requirements.md` (edit)
**Pattern:** `docs/architecture.md` (the "Server writes never overwrite an unsynced row (2026-11-12)" decision)

- [ ] Add a decision to `docs/architecture.md` → Decisions, dated with the commit day: "One rejected panel invite fails only that invite". Give the Why and the Tradeoff from this phase's `design.md` (both #169 entries), in the same one-paragraph style.
- [ ] In `docs/requirements.md` (`core/data`, the talk writes line), replace "One rejected invite marks the whole submission `Failed`" with the R1 and R2 behaviour, and add `PanelInvite.sync` to the Domain section where `TalkSubmission.sync` is described (grep for `sync`).
- [ ] Check: read both edits. `scripts/lint.sh` if it covers Markdown.
- [ ] Commit: `docs: record per-invite failure for panel invites (#169)`

### Task 5: `core/platform` module scaffold
**Serves:** R4
**Files:** `core/platform/module.yaml` (new), `core/platform/src/di/PlatformModule.kt` (new), `core/platform/README.md` (new), `project.yaml` (edit), `shared/module.yaml` (edit), `shared/src/di/AppModule.kt` (edit), `shared/test/AppModuleTest.kt` (edit), `CLAUDE.md` (edit)
**Pattern:** `core/data/module.yaml` (Koin compiler plugin settings) and `core/data/src/di/DataModule.kt`

- [ ] Create `core/platform/module.yaml`: `kmp/lib` on `[android, iosArm64, iosSimulatorArm64]`, depending on `//core/domain`, `//core/ui`, Compose runtime, foundation, material3 and ui, Koin core and Koin Compose, coroutines, and the Koin compiler plugin with `moduleId: ":core:platform"`. Add `kotlinx-coroutines-test` as a test dependency, and Robolectric, JUnit and `androidx-test-core` as Android test dependencies, like `core/data`. Enable Compose.
- [ ] Add `core/platform` to `project.yaml` and as a dependency of `shared`.
- [ ] Create `PlatformModule.kt` with an empty `val platformModule = module { }` and KDoc saying what it will bind. Include it in `appModule`.
- [ ] Create `core/platform/README.md` with an intro (what lives here and why, per design.md) and empty sections: Images, QR, Camera permission, Push tokens.
- [ ] In `CLAUDE.md` → UI components, make the first rule read `core/ui/README.md` and `core/platform/README.md`, and the "update" rule cover `core/platform/README.md` for a change to that module's public API. Add no AI attribution anywhere.
- [ ] Test: `AppModuleTest` still verifies `appModule` with `platformModule` included.
- [ ] Check: `./kotlin test -p android --include-module=platform` (an empty run passes), `./kotlin test -p android --include-module=shared`, then `scripts/lint.sh`
- [ ] Commit: `chore(core/platform): add the platform services module`

### Task 6: App-wide Coil `ImageLoader`
**Serves:** R5
**Files:** `core/platform/src/image/ImageLoaderFactory.kt` (new), `core/platform/module.yaml` (edit), `shared/src/App.kt` (edit), `core/platform/test@android/image/ImageLoaderFactoryTest.kt` (new), `core/platform/README.md` (edit)
**Pattern:** `shared/src/App.kt`

- [ ] Add `$libs.coil.compose` and `$libs.coil.network.ktor3` to `core/platform/module.yaml`, plus the Ktor engines it needs (`$libs.ktor.client.okhttp` on Android; on iOS the Darwin engine, adding it to `libs.versions.toml` if missing).
- [ ] Add `fun newImageLoader(context: PlatformContext): ImageLoader` returning a loader with `MemoryCache` (default size), a `DiskCache` at `<platform cache dir>/image_cache` with `maxSizeBytes(50L * 1024 * 1024)`, and `KtorNetworkFetcherFactory()`. Use a public `IMAGE_DISK_CACHE_BYTES` constant. Get the cache directory with an `expect`/`actual` or Coil's helpers, whichever is shorter.
- [ ] In `App()`, call `setSingletonImageLoaderFactory { context -> newImageLoader(context) }` before `Android254Theme`.
- [ ] Robolectric test: `newImageLoader(ApplicationProvider.getApplicationContext())` has a non-null `memoryCache`, and `diskCache?.maxSize == 50L * 1024 * 1024`.
- [ ] Fill in README → Images for `newImageLoader`: what it caches, and that `App()` installs it.
- [ ] Check: `./kotlin test -p android --include-module=platform`, `./kotlin test -p android --include-module=shared`, then `scripts/lint.sh`
- [ ] Commit: `feat(core/platform): app-wide Coil image loader with disk cache (#62)`

### Task 7: `RemoteImage`
**Serves:** R6
**Files:** `core/platform/src/image/RemoteImage.kt` (new), `core/platform/README.md` (edit)
**Pattern:** `core/ui/src/components/Avatar.kt` (Coil states, placeholder and previews)

- [ ] Read `core/ui/README.md` (Avatar, Skeleton) first.
- [ ] Add `RemoteImage(url: String?, contentDescription: String?, modifier: Modifier = Modifier, contentScale: ContentScale = ContentScale.Crop)` on Coil's `SubcomposeAsyncImage` or `AsyncImage` with state:
  - loading shows the `core/ui` skeleton surface;
  - success shows the image, crossfading over `DURATION_SHORT_MILLIS`, or with no crossfade when `Android254Theme.reduceMotion` is on;
  - a null URL or an error shows a `surfaceVariant` plate with a centred image glyph in `onSurfaceVariant`, matching Avatar's placeholder.
- [ ] Previews at the bottom of the file, through the `core/ui` component wrapper with `@Android254ComponentPreviews`: one preview over a `@PreviewParameter` provider of Loading, Loaded and Error. Use Coil's `LocalAsyncImagePreviewHandler` to fake each state.
- [ ] Fill in README → Images for `RemoteImage`: use when, don't use when (Avatar and sponsor logos use `core/ui`), its parameters and its states.
- [ ] Check: render the `RemoteImage` previews (light, dark, large font), then `scripts/lint.sh`
- [ ] Commit: `feat(core/platform): RemoteImage with loading and error states (#62)`

### Task 8: `QrCode`
**Serves:** R7
**Files:** `libs.versions.toml` (edit), `core/platform/module.yaml` (edit), `core/platform/src/qr/QrCode.kt` (new), `core/platform/test@android/qr/QrCodeTest.kt` (new), `core/platform/README.md` (edit)
**Pattern:** `core/ui/src/components/TicketCard.kt` (QR slot and its previews)
**Skill:** figma:figma-design-to-code

- [ ] Look at Figma's QRCode component (file `DsYW3jrxkn1IyYGIQKwstT`, node `134-671`) with `get_screenshot`, and note the module shape and colours.
- [ ] Add `io.github.alexzhirkevich:qrose`, at its latest stable version that's at least two weeks old, to `libs.versions.toml` and `core/platform/module.yaml`. Add ZXing core (`com.google.zxing:core`) as an Android test dependency only.
- [ ] Add `QrCode(payload: String, contentDescription: String, modifier: Modifier = Modifier)`. It draws `rememberQrCodePainter(payload)` styled to match Figma, fills its size, has no background plate, and sets `contentDescription` for TalkBack. Use error-correction level M unless Figma says otherwise.
- [ ] Previews at the bottom: the code alone, and inside `TicketCard`'s and `TicketCardCompact`'s `qr` slot, with `@Android254ComponentPreviews` and the component wrapper.
- [ ] Robolectric test with `@GraphicsMode(NATIVE)`: render `QrCode("A254-7XK2QP", …)` at 216dp on a white background with the Compose test rule, `captureToImage()`, convert it to a ZXing `BinaryBitmap`, and assert `QRCodeReader().decode(…).text == "A254-7XK2QP"`.
- [ ] Fill in README → QR for `QrCode`: it goes in `TicketCard`'s slot, the plate is the card's, and give the content description advice.
- [ ] Check: `./kotlin test -p android --include-module=platform`, the `QrCode` previews, then `scripts/lint.sh`
- [ ] Commit: `feat(core/platform): QR code generation (#60)`

### Task 9: `ScanDeduplicator` and the `QrScanner` API
**Serves:** R8
**Files:** `core/platform/src/qr/ScanDeduplicator.kt` (new), `core/platform/src/qr/QrScanner.kt` (new), `core/platform/src@ios/qr/QrScanner.ios.kt` (new), `core/platform/test/qr/ScanDeduplicatorTest.kt` (new), `core/platform/README.md` (edit)

- [ ] Add `class ScanDeduplicator(private val clock: Clock = Clock.System, private val window: Duration = 2.seconds)` with `fun accept(payload: String): Boolean`. It returns true when `payload` wasn't accepted in the last `window`, and records the time when it returns true. It keeps only the last accepted time per payload.
- [ ] Add `@Composable expect fun QrScanner(onScanned: (String) -> Unit, modifier: Modifier = Modifier)`, with KDoc: it assumes the camera permission is granted, calls `onScanned` once per payload per 2 s, and is QR only.
- [ ] iOS `actual`: a `core/ui` `StateMessage` saying "Scanning isn't available on iOS yet", and `onScanned` is never called. Put the string in Compose resources if the module has them, or in a constant otherwise.
- [ ] Test `ScanDeduplicatorTest` with a fake `Clock`: first `"A"` is accepted; `"A"` again at +1.9 s is rejected; `"A"` at +2 s is accepted; `"B"` at +0.1 s after the first `"A"` is accepted.
- [ ] Fill in README → QR for `QrScanner` and the dedup rule.
- [ ] Check: `./kotlin test -p android --include-module=platform` (it fails to compile until Task 10 adds the Android `actual`; if so, add a temporary Android `actual` that shows the same `StateMessage`, and say so in NOTES), then `scripts/lint.sh`
- [ ] Commit: `feat(core/platform): QR scanner API and scan deduplication (#60)`

### Task 10: Android `QrScanner` with CameraX and ML Kit
**Serves:** R8
**Files:** `libs.versions.toml` (edit), `core/platform/module.yaml` (edit), `core/platform/src@android/qr/QrScanner.android.kt` (new or edit), `core/platform/README.md` (edit)

- [ ] Add CameraX (`camera-core`, `camera-camera2`, `camera-lifecycle`, and `camera-compose` or `camera-view`) and ML Kit's bundled `com.google.mlkit:barcode-scanning`, at stable versions at least two weeks old, as Android dependencies of `core/platform`.
- [ ] Android `actual`: bind a `Preview` and an `ImageAnalysis` (`STRATEGY_KEEP_ONLY_LATEST`) to the `LocalLifecycleOwner`. Analyse frames with a `BarcodeScanner` set to `Barcode.FORMAT_QR_CODE`. For each `rawValue`, call `onScanned` only when a `remember`ed `ScanDeduplicator` accepts it. Close each `ImageProxy`, and unbind and close the scanner when the composable leaves.
- [ ] The preview fills `modifier`. No preview annotation is needed for the camera itself; add a KDoc line saying why (the camera can't render in previews).
- [ ] Note in README → QR that scanning works offline (bundled model) and adds about 3 MB.
- [ ] Check: `./kotlin build` (Android) passes, then `scripts/lint.sh`. The device scan of a printed QR is the maintainer's (NF3); add it to the walkthrough's "How to verify".
- [ ] Commit: `feat(core/platform): scan QR codes with CameraX and ML Kit on Android (#60)`

### Task 11: Camera permission hook
**Serves:** R9
**Files:** `core/platform/src/permission/CameraPermission.kt` (new), `core/platform/src@android/permission/CameraPermission.android.kt` (new), `core/platform/src@ios/permission/CameraPermission.ios.kt` (new), `androidApp/src/AndroidManifest.xml` (edit), `core/platform/test@android/permission/CameraPermissionTest.kt` (new), `core/platform/README.md` (edit)
**Pattern:** `shared/test@android/PlatformAndroidTest.kt` (Robolectric setup)

- [ ] Common: `sealed interface CameraPermissionStatus { Granted; NotGranted(val shouldShowRationale: Boolean); Unavailable }`, `interface CameraPermissionState { val status: CameraPermissionStatus; fun request() }`, and `@Composable expect fun rememberCameraPermission(): CameraPermissionState`.
- [ ] Android `actual`: read `ContextCompat.checkSelfPermission(CAMERA)`. `request()` launches `rememberLauncherForActivityResult(RequestPermission())`, and the result updates `status`. `shouldShowRationale` comes from the activity's `shouldShowRequestPermissionRationale`.
- [ ] iOS `actual`: `status = Unavailable`, and `request()` does nothing.
- [ ] Manifest: `<uses-permission android:name="android.permission.CAMERA" />` and `<uses-feature android:name="android.hardware.camera" android:required="false" />`.
- [ ] Robolectric test with the Compose test rule: with `CAMERA` granted through `ShadowApplication.grantPermissions`, `status` is `Granted`; without it, `status` is a `NotGranted`.
- [ ] Fill in README → Camera permission with an example of checking it before `QrScanner`.
- [ ] Check: `./kotlin test -p android --include-module=platform`, then `scripts/lint.sh`
- [ ] Commit: `feat(core/platform): camera permission hook (#60)`

### Task 12: Push token interfaces, fake and registration
**Serves:** R10
**Files:** `core/domain/src/notifications/PushTokenRegistrar.kt` (new), `core/testing/src/fakes/FakePushTokenRegistrar.kt` (new), `core/platform/src/push/PushTokenSource.kt` (new), `core/platform/src/push/PushTokenRegistration.kt` (new), `core/platform/test/push/PushTokenRegistrationTest.kt` (new), `core/platform/module.yaml` (edit), `core/platform/README.md` (edit)
**Pattern:** `core/testing/src/fakes/FakeSyncManager.kt`

- [ ] `core/domain`: `interface PushTokenRegistrar { suspend fun register(token: String): DomainResult<Unit> }`, with KDoc: it registers this device's push token with the backend (`POST /v1/devices`, a Planned area).
- [ ] `core/testing`: `FakePushTokenRegistrar` with `val registered: List<String>` (tokens accepted, in order) and `var failWith: DomainError?`. When `failWith` is set, `register` returns `Failure(failWith)` and records nothing.
- [ ] `core/platform`: `interface PushTokenSource { val tokens: Flow<String?> }`, and `object NoPushTokenSource : PushTokenSource` whose `tokens` is `flowOf(null)`.
- [ ] `class PushTokenRegistration(private val source: PushTokenSource, private val registrar: PushTokenRegistrar)` with `suspend fun run()`. It collects `source.tokens.filterNotNull().distinctUntilChanged()` and calls `register` for each. A `Failure` doesn't stop collection.
- [ ] Add `//core/testing` as a test dependency of `core/platform`. Test `PushTokenRegistrationTest` with a `MutableSharedFlow` source and the fake, asserting `registered`:
  - `null` then `"t1"` registers `["t1"]`;
  - `"t1"` twice registers `["t1"]`;
  - `"t1"` then `"t2"` registers `["t1", "t2"]`;
  - `"t1"` failing, then `"t2"` with `failWith = null`, registers `["t2"]`.
- [ ] Fill in README → Push tokens.
- [ ] Check: `./kotlin test -p android --include-module=domain`, `--include-module=testing`, `--include-module=platform`, then `scripts/lint.sh`
- [ ] Commit: `feat(core/platform): push token source and registration (#61)`

### Task 13: FCM token source, switched off
**Serves:** R11
**Files:** `libs.versions.toml` (edit), `core/platform/module.yaml` (edit), `core/platform/src/push/FirebaseConfig.kt` (new), `core/platform/src@android/push/FcmPushTokenSource.kt` (new), `core/platform/src@android/push/Android254MessagingService.kt` (new), `core/platform/src/di/PlatformModule.kt` (edit), `androidApp/src/AndroidManifest.xml` (edit), `core/platform/README.md` (edit)

- [ ] Add `com.google.firebase:firebase-messaging` (stable, at least two weeks old) as an Android dependency of `core/platform`. Don't add the google-services plugin.
- [ ] Common: `data class FirebaseConfig(val applicationId: String, val apiKey: String, val projectId: String, val senderId: String)`.
- [ ] Android: `FcmPushTokenSource(context, config)`. On first collection it initialises Firebase with `FirebaseOptions.Builder()` from `config` unless already initialised. `tokens` emits `FirebaseMessaging.getInstance().token` (awaited), then each token `Android254MessagingService.onNewToken` pushes into a process-wide `MutableSharedFlow`. A failed token fetch emits `null`.
- [ ] Manifest: register `Android254MessagingService` with the `com.google.firebase.MESSAGING_EVENT` intent filter, `exported="false"`. Add `firebase_messaging_auto_init_enabled` = false metadata so nothing starts without a config.
- [ ] `platformModule` takes an optional `FirebaseConfig` (a named `single<FirebaseConfig?>` defaulting to `null`, or a `platformModule(firebaseConfig: FirebaseConfig? = null)` function). It binds `PushTokenSource` to `FcmPushTokenSource` on Android when the config is non-null, and to `NoPushTokenSource` otherwise. iOS always gets `NoPushTokenSource`. Use the constructor-reference style where it resolves; leave a one-line comment where a lambda is needed.
- [ ] Document in README → Push tokens how to switch FCM on: supply a `FirebaseConfig` from the Firebase console values.
- [ ] Check: `./kotlin build` (Android) passes, `./kotlin test -p android --include-module=platform`, then `scripts/lint.sh`
- [ ] Commit: `feat(core/platform): FCM token source behind a Firebase config (#61)`

### Task 14: Wire push registration into `shared`
**Serves:** R11
**Files:** `shared/src/di/RepositoryModule.kt` (edit), `shared/src/di/AppModule.kt` (edit), `shared/test/AppModuleTest.kt` (edit), `shared/module.yaml` (edit if `core/testing` isn't already a dependency)
**Pattern:** `shared/src/di/RepositoryModule.kt`

- [ ] In `repositoryModule`, bind `PushTokenRegistrar` to `FakePushTokenRegistrar` (one line, like the repositories) and `factoryOf(::PushTokenRegistration)`.
- [ ] In `initKoin`, only on the call that actually starts Koin, launch `get<PushTokenRegistration>().run()` once on a process-wide `CoroutineScope(SupervisorJob() + Dispatchers.Default)`. Add a KDoc line saying so.
- [ ] Test in `AppModuleTest`: Koin resolves `PushTokenSource` as `NoPushTokenSource`, `PushTokenRegistrar` as `FakePushTokenRegistrar`, and `PushTokenRegistration`.
- [ ] Check: `./kotlin test -p android --include-module=shared`, `./kotlin build`, then `scripts/lint.sh`, then `scripts/coverage.sh` (at least 82%). The app starting on a device with no Firebase config is the maintainer's check (NF3).
- [ ] Commit: `feat(shared): register push tokens at app start through the fake registrar (#61)`
