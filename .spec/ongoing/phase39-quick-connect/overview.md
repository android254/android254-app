# Phase 39: Quick connect

## Goal

Two members who meet in person can connect in seconds. One scans the other's QR code, sees their public profile, and taps Connect. The other can show their own code or reset it. This is the Quick connect epic (#123), with #125 (scan and connect) and #126 (my code and reset), and it's the last Track 3 phase before the MVP. A scan still connects at once, with no request step, as decided in phase 38. Branches from `main` and targets it. Phase 30 (check-in scanner) is paused in `.spec/ongoing/` and runs in parallel: this phase builds the scanner pieces both phases need, and phase 30 reuses them when it resumes.

## What This Phase Delivers

- A way to look up a member code without connecting: a contract row, a database function, an Edge Function route, and `ConnectionRepository.lookUpCode` with its fakes. The Member found sheet needs it, because today's API connects as soon as a code is sent.
- A new `feature/quickconnect` (`quickconnect-api`, `quickconnect-impl`) with one screen and two views, Scan and My code:
  - Scan: camera viewfinder with a hint, camera permission states, Member found sheet, a Connected toast or the First connection celebration, a "Not a member code" toast, and Find by name or handle.
  - My code: the member's QR code with name, handle and location, Share my code, and Reset my code with a confirm dialog.
- Entry points: a scan button next to the People search field, and the Home "Quick connect" shortcut opens Quick connect instead of the Community tab.
- Shared pieces for phase 30: a `ScannerViewfinder` in `core/ui`, and `openSettings()` on the camera permission in `core/platform`.
- Analytics events for opening, scanning, connecting, sharing and resetting.

## Out of Scope

- Sponsor booth sharing (#127) and its four Figma frames (Sponsor found, Selected, Shared with sponsor, Sponsor code expired): after the MVP.
- Copy profile link on My code: members have no public profile URL or deep link yet. The button is left out, and #274 tracks profile links.
- Queuing a scan offline: connect-by-code stays online-only (roadmap, persistent writes).
- Real scanning on iOS: `QrScanner` stays a stub there. iOS builds are deferred (Xcode uninstalled).
- The check-in scanner screen itself (phase 30).
- Wide and foldable layouts, which wait for designs.
- Maestro flows. Screenshots are taken by hand on a device.

## Success Criteria

- In demo mode, People → scan button → scanning the demo member code shows Member found with the member's profile and topics in common. Connect with <name> shows the First connection celebration the first time and the "Connected with <name>" toast afterwards.
- Scanning a QR that isn't a member code shows "That isn't an Android254 member code. Try again or find them by name."
- With the camera permission denied, the screen shows "Allow camera access". Allow camera asks again, or opens settings once Android stops asking.
- My code shows a QR that another phone's Quick connect can read. Reset my code → Reset code replaces it, and the old code then reads as not found.
- `supabase test db` and `scripts/smoke.sh` pass on the local stack. `./gradlew` tests for the touched modules, `./gradlew :androidApp:assembleStagingDebug` and `scripts/lint.sh` pass.
- Every state has previews in light, dark and 200% font, and real-device screenshots in light and dark match Figma.

## Related Docs

- `docs/api/contract.md` → Community → Connections, and People → Blocking.
- `docs/requirements.md` → Platform services (`QrScanner`, `QrCode`, camera permission, share), Connections.
- `docs/architecture.md` → feature modules, persistent writes and `Idempotency-Key`.
- `core/ui/README.md` → `BottomSheet`, `CelebrationSheet`, `Toast`, `SegmentedButton`, `StateMessage`, `InlineNote`, `ConfirmDialog`. `core/platform/README.md` → QR, Camera permission, Share.
- `backend/README.md` → "Making a change".
- Figma: Quick connect section `136:1949` (frames `136:1950`, `136:1989`, `136:2089`, `151:11471`, `136:2141`, `136:2186`, `136:2236`, `136:2283`, `138:9880`), QRCode `134:671`, SheetContent / Quick connect member `135:1954`.
