# Phase 19: Platform services and per-invite failures

## Goal

Finish what's left of the `core/data` epic (#55) before feature work starts on 23 Nov. That means the three `core/platform` sub-issues (QR scanning and generation #60, push token plumbing #61, Coil 3 image loading #62) and the decision phase 18 handed on: one rejected panel invite fails only that invite, not the whole talk (#169). Check-in, Quick connect, the ticket screen and every list with images can then build on real platform services. The Call for Speakers UI can then show which change failed.

## What This Phase Delivers

- **Per-invite failure (#169).** A rejected panel invite stays in the panel as that invite's `Failed(error)`. The talk's own sync state and its other queued changes go on as before. `PanelInvite` gains a `sync` status, and the decision is recorded in `docs/architecture.md`.
- **A `core/platform` module** (Android and iOS) with its Koin `platformModule`, included in `appModule`, and a README.
- **Image loading (#62):**
  - One app-wide Coil `ImageLoader` with memory and disk caches, used by Avatar and sponsor logos too.
  - A `RemoteImage` composable whose loading, error and no-URL states match Avatar and the cards.
- **QR (#60):**
  - A `QrCode` composable that draws a scannable code for a payload.
  - A `QrScanner` composable (CameraX and ML Kit on Android) that reports each payload once per 2 s.
  - `rememberCameraPermission()` for permission handling.
- **Push token plumbing (#61):**
  - `PushTokenSource` (platform) and `PushTokenRegistrar` (domain), a fake registrar bound in `shared`, and `PushTokenRegistration`, which registers each new token.
  - An Android FCM source, written but switched off until a Firebase project exists.

## Out of Scope

- **A real Firebase project, `google-services.json`, and a token in a debug build.** #61's acceptance criterion stays open until the maintainer creates the project. The FCM source is bound only when a Firebase config is supplied.
- **A real push registration call.** `POST /v1/devices` is a Planned area in the contract, owned by the Notifications feature. Only the fake registrar is bound.
- **iOS implementations.** AVFoundation scanning, APNs tokens and the iOS camera permission get stubs. iOS builds and tests stay deferred (Xcode uninstalled).
- **Check-in, Quick connect and ticket screens.** Those feature phases use `QrScanner`, `QrCode` and the permission hook.
- **How a failed invite looks on screen, and dismissing or retrying it.** That's the Call for Speakers phase. Inviting the same member again replaces the failed invite.
- **The talk save `panelists = []` question** (#171, backend).

## Success Criteria

- `./kotlin test -p android --include-module=domain`, `local`, `data`, `testing`, `platform` and `shared` pass, and `scripts/lint.sh` is clean.
- The #169 scenario passes as a test: offline, a speaker edits a draft and invites two panelists. Back online, the server rejects one invite. After `resendAll()`, the draft edit and the other invite are synced, the talk is `Synced`, and only the rejected invite is `Failed`.
- A `QrCode` rendered in an Android test decodes back to its payload.
- On a real Android device, the maintainer scans a printed QR with `QrScanner`, and a `QrCode` shown on screen is read by the phone's own camera app (manual check).
- `AppModuleTest` resolves `platformModule`'s bindings, the app starts with no Firebase config, and Avatar loads a photo through the configured loader.
- `scripts/coverage.sh` stays at or above 82%.

## Related Docs

- Requirements: `docs/requirements.md`, `core/data` (talk writes) and UI (images and QR) sections.
- Architecture: `docs/architecture.md`, Modules (`core/platform`) and Decisions (images and QR, write strategies).
- Contract: `docs/api/contract.md`, Talks and notifications, Planned areas (push tokens).
- Preferences: `docs/preferences.md`, Testing and Dependency injection. UI rules in `.claude/rules/android-ui.md`.
- Previous phase: `.spec/archive/2026-11-13-phase18-remaining-repositories/`.
- Issues: #55, #60, #61, #62, #169.
