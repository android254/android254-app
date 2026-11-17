# Phase 19: Specification

## Requirements

### R1. A rejected invite fails only that invite
- `PanelInvite` has `sync: SyncStatus`, defaulting to `Synced`. It is `Pending` while the invite is queued and `Failed(error)` when the server rejected it.
- A rejected invite, whether rejected at once or on a re-send, stays in the submission's `panelists` with `sync = Failed(error)`. `invitePanelist` still returns `Failure(error)`.
- `TalkSubmission.sync` is `Pending` while the talk's own save or submit, or any invite, is queued. It is `Failed` only when the talk's own save or submit was rejected. A failed invite on its own leaves it `Synced`.
- Inviting a member whose invite failed replaces it with a new `Pending` invite and a new idempotency key.
- The `TalkSubmissionRepository` and `PanelInvite` KDoc say all of this.
- **Check:** `./kotlin test -p android --include-module=data`, `OfflineFirstTalkSubmissionWritesTest`: a rejected invite emits a submission with `sync = Synced` and that invite `Failed(Validation)`. A re-invite emits it `Pending`.

### R2. Re-sends carry on past a rejected invite
- `resendUnsynced()` sends a talk's pending save or submit unless the talk's own change was rejected. It then sends the talk's queued invites when the server has a confirmed version of the talk and no save or submit is still queued.
- A failed invite is never re-sent. The other invites on the same talk are still sent.
- The #169 scenario: offline, edit a draft and invite two panelists. Online, the server rejects one invite. After `resendAll()`, the edit and the other invite are synced, the talk is `Synced`, and only the rejected invite is `Failed`.
- **Check:** `./kotlin test -p android --include-module=data`, the #169 scenario test in `OfflineFirstTalkSubmissionWritesTest`.

### R3. The #169 decision is recorded
- `docs/architecture.md` → Decisions has the per-invite failure decision, dated. The talk-writes line in `docs/requirements.md` (`core/data`) no longer says that one rejected invite marks the whole submission `Failed`.
- **Check:** read both docs.

### R4. `core/platform` module
- `core/platform` is a `kmp/lib` for Android, `iosArm64` and `iosSimulatorArm64`, listed in `project.yaml`, and depends on `core/domain` and `core/ui`.
- It provides `platformModule` (Koin, constructor-reference style). `appModule` includes it.
- `core/platform/README.md` documents every public API in the module. `CLAUDE.md`'s UI rule names that README too.
- **Check:** `AppModuleTest` passes with `platformModule` included. `./kotlin test -p android --include-module=shared`.

### R5. App-wide image loading
- `newImageLoader(context)` returns a loader with a memory cache, a 50 MB disk cache named `image_cache` in the platform cache directory, and the Ktor 3 network fetcher.
- `App()` installs it as Coil's singleton, so Avatar and sponsor logos use it.
- **Check:** a `platform` test asserts the returned loader's disk cache `maxSize` is 50 MB and its memory cache isn't null. On device, Avatar shows a photo (manual).

### R6. `RemoteImage`
- `RemoteImage(url: String?, contentDescription: String?, modifier, contentScale = ContentScale.Crop)` shows:
  - a `Skeleton`-style placeholder while loading;
  - the image once loaded, with a crossfade that's skipped under reduce motion;
  - a neutral `surfaceVariant` plate with an image glyph when the URL is null or the load fails. The plate looks like Avatar's placeholder.
- It has previews for the loading, loaded and error states through a `@PreviewParameter` provider, wrapped in the `core/ui` component wrapper and annotated with `@Android254ComponentPreviews`.
- **Check:** the `RemoteImage` previews render in light, dark and at large font scale.

### R7. `QrCode`
- `QrCode(payload: String, contentDescription: String, modifier)` draws a scannable QR code for `payload` that fills its size, styled as Figma's QRCode component (node `134-671`). It has no plate of its own; `TicketCard` supplies the white plate.
- It has previews using the project wrappers and annotations, including one inside `TicketCard`'s QR slot.
- **Check:** `./kotlin test -p android --include-module=platform`: an Android test renders `QrCode("A254-7XK2QP")` to a bitmap and decodes it with ZXing back to `"A254-7XK2QP"`. On device, the phone's camera app reads a shown code (manual).

### R8. `QrScanner`
- `QrScanner(onScanned: (String) -> Unit, modifier)` shows the camera and calls `onScanned` with each QR payload it reads, at most once per payload every 2 s.
- The rule lives in `ScanDeduplicator`, in common code. It takes a clock, accepts a payload it hasn't seen in the last 2 s, and rejects a repeat within 2 s.
- Android uses CameraX with ML Kit's bundled barcode model, restricted to QR. iOS shows a "Scanning isn't available on iOS yet" `StateMessage` and never calls `onScanned`.
- It assumes the camera permission is granted; callers check `rememberCameraPermission()` first.
- **Check:** `ScanDeduplicatorTest` (common): first payload accepted, repeat at 1.9 s rejected, repeat at 2 s accepted, and a different payload accepted at once. On device, a printed QR is reported (manual).

### R9. Camera permission hook
- `rememberCameraPermission()` returns a state with `status` (`Granted`, `NotGranted(shouldShowRationale)` or `Unavailable`) and `request()`.
- On Android, `request()` asks for `CAMERA` and the status updates with the answer. `androidApp`'s manifest declares the camera permission and `android.hardware.camera` as not required. On iOS, `status` is `Unavailable` and `request()` does nothing.
- **Check:** a Robolectric test in `platform`: with `CAMERA` granted the status is `Granted`, and without it the status is `NotGranted`.

### R10. Push token plumbing
- `PushTokenRegistrar` (`core/domain`): `suspend fun register(token: String): DomainResult<Unit>`. `FakePushTokenRegistrar` (`core/testing`) records the tokens it's given, and can be set to fail.
- `PushTokenSource` (`core/platform`): `val tokens: Flow<String?>` emits the current token and each refresh. `NoPushTokenSource` emits only `null`.
- `PushTokenRegistration(source, registrar).run()` registers each distinct non-null token once. It skips `null`, and a failure doesn't stop it collecting later tokens.
- **Check:** `PushTokenRegistrationTest` (common) with fakes: `null` isn't registered, the same token twice registers once, a new token registers, and a later token still registers after a failure.

### R11. FCM source, switched off
- `FcmPushTokenSource` (Android) initialises Firebase from a `FirebaseConfig(applicationId, apiKey, projectId, senderId)` in code. It emits the FCM token and the tokens from `onNewToken`.
- `platformModule` binds `PushTokenSource` to `FcmPushTokenSource` only when a `FirebaseConfig` is supplied, and to `NoPushTokenSource` otherwise. None is supplied now.
- `shared` binds `PushTokenRegistrar` to `FakePushTokenRegistrar` and starts `PushTokenRegistration` once at app start.
- **Check:** `AppModuleTest` resolves `PushTokenSource` as `NoPushTokenSource` and `PushTokenRegistrar` as the fake. `./kotlin build` passes. On device, the app starts with no Firebase config (manual).

## Non-Functional Requirements

- **NF1. iOS deferred:** iOS `actual`s exist for every `expect` so the iOS targets are complete. They aren't built or tested; each is logged as deferred in the walkthrough.
- **NF2. Coverage:** `scripts/coverage.sh` stays at or above 82%.
- **NF3. No device use by agents:** agents never run `./kotlin run`, `adb` or an emulator. Every on-device check is a manual step for the maintainer, listed in the walkthrough's "How to verify".
- **NF4. Lint:** `scripts/lint.sh` is clean at the end of each task.
