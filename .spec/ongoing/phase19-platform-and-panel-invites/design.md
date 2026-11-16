# Phase 19: Design

### One rejected panel invite fails only that invite (#169)
**Decision:** each panelist row stores its own failure. A rejected invite stays in the panel with `PanelInvite.sync = Failed(error)` and no key. It doesn't touch the submission's failure columns. `TalkSubmission.sync` is `Pending` while the talk's own save or submit, or any invite, is queued. It is `Failed` only when the talk's own save or submit was rejected. A failed invite on its own leaves the talk `Synced`. Inviting the same member again replaces the failed row with a new `Pending` invite and a new key.
**Why:** decided by the maintainer at the end of phase 18. A speaker who invites two panelists offline shouldn't lose the draft edit and the other invite because the server rejected one. The UI can also name the invite that failed.
**Tradeoff:** three nullable failure columns on `talk_panelists`, and a domain change on `PanelInvite`. Removing a failed invite waits for the Call for Speakers phase. The database stays at version 1 (`exportSchema = false`, nothing released), so no migration is needed.

### Queued invites go out when the talk is on the server
**Decision:** `resendUnsynced()` sends a talk's pending save or submit first unless it was rejected. It then sends that talk's queued invites whenever the server has a confirmed version of the talk (`lastSyncedStatusType != null`) and no save or submit is still queued. Failed invites are never re-sent.
**Why:** #169's scenario also says that a new invite made offline on a talk with a rejected change isn't sent. An invite only needs the talk to exist on the server.
**Tradeoff:** a talk that was never confirmed by the server and whose first save was rejected keeps its invites queued until the speaker fixes and saves it.

### `core/platform` holds platform services and URL image loading
**Decision:** a new `kmp/lib` module, `core/platform`, depends on `core/domain` and `core/ui`. It holds the QR code and scanner, the camera permission hook, the push token source and registration, the Coil `ImageLoader` factory and `RemoteImage`. Its components are documented in `core/platform/README.md`. `core/ui` keeps the white QR plate (`TicketCard`) and loads only Avatar and sponsor logos.
**Why:** `docs/architecture.md` already places QR, push and image loading in `core/platform`, and says that QR codes and other images reach `core/ui` as a `Painter` or a slot. Features may depend on `core/platform`.
**Tradeoff:** two READMEs to check before building UI. `CLAUDE.md`'s "read `core/ui/README.md`" rule applies to `core/platform/README.md` too. Task 5 adds a line to `CLAUDE.md` to say so.

### QR codes are generated with qrose
**Decision:** use `io.github.alexzhirkevich:qrose`, a pure Kotlin Compose Multiplatform library that returns a `Painter`.
**Why:** it runs from common code on both platforms, and a `Painter` drops straight into `TicketCard`'s QR slot.
**Tradeoff:** one small third-party dependency. ZXing would be JVM only and would need an iOS counterpart.

### Scanning uses CameraX and bundled ML Kit on Android, with an iOS stub
**Decision:** `QrScanner` is `expect`/`actual`. Android uses CameraX (`camera-compose` or `camera-view`) with the bundled ML Kit barcode model, restricted to QR. iOS shows a "not supported yet" `StateMessage` until Xcode is back. Repeat reports are filtered in common code by `ScanDeduplicator`, which reports the same payload again only after 2 s.
**Why:** the bundled model works offline at the door, which matters on event day. The dedup rule is plain logic, so it's tested in common code.
**Tradeoff:** the bundled model adds about 3 MB to the APK. The iOS scanner is unbuilt.

### Push plumbing ships with a fake registrar and FCM switched off
**Decision:** `PushTokenRegistrar` is a `core/domain` interface, with a fake in `core/testing` bound in `shared`. `PushTokenSource` lives in `core/platform`. `NoPushTokenSource` emits `null` and is bound by default. Android's `FcmPushTokenSource` is bound only when a non-null `FirebaseConfig` is supplied, and none is supplied now. It initialises Firebase from `FirebaseOptions` in code, not through the google-services plugin.
**Why:** there's no Firebase project yet, and Amper doesn't run the google-services Gradle plugin. The registration endpoint is still a Planned area.
**Tradeoff:** #61's "token obtained in a debug build" stays open until the maintainer supplies the Firebase config. The FCM source isn't exercised by tests.

### One app-wide Coil loader, installed from `App()`
**Decision:** `newImageLoader(context)` in `core/platform` builds the loader: memory cache, a 50 MB disk cache in the platform cache directory under `image_cache`, and the Ktor 3 network fetcher. `App()` installs it with `setSingletonImageLoaderFactory`. `RemoteImage` sets crossfade per request and turns it off under reduce motion.
**Why:** Avatar and sponsor logos already use Coil's singleton, so installing the singleton covers them with no change in `core/ui`. Reduce motion is a composition local, so it can't be read when the loader is built.
**Tradeoff:** previews and tests that don't go through `App()` use Coil's default loader.
