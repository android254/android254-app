# Phase 39: Specification

## Requirements

### R1. Code lookup endpoint
- `GET /v1/members/by-code?qrPayload=<payload>` (token) returns `{ "member": Member, "connection": ConnectionState }` for the owner of a member code, without connecting.
- Errors: `VALIDATION_FAILED` for a malformed payload or the viewer's own code; `NOT_FOUND` for an unknown or reset code, or when either member has blocked the other; `UNAUTHORIZED` for a guest.
- `connection` is the same `ConnectionState` that `GET /v1/me/connections/{memberId}` returns (`NOT_CONNECTED`, `CONNECTED`, `REQUEST_SENT`, `REQUEST_RECEIVED`).
- The contract lists the route under Connections with `ConnectionRepository.lookUpCode(qrPayload)`, with a changelog entry. `POST /v1/me/connections` stays as it is: a scan connects at once and clears any request between the two.
- **Check:** from `backend/`, `supabase db reset && supabase test db` passes, including the lookup tests. With `supabase functions serve` running, `scripts/smoke.sh` passes, including the by-code cases. `docs/api/contract.md` has the row and the example.

### R2. Lookup in the app
- `ConnectionRepository.lookUpCode(qrPayload): DomainResult<MemberFoundDomain>`, where `MemberFoundDomain` holds the `Member` and its `ConnectionState`. It's online-only and caches nothing.
- Failures map as `connectByCode` does: `Validation`, `NotFound`, `Unauthorized`, `Network`.
- `FakeConnectionRepository` answers the demo member's code (a `kke254:member:` payload documented in `core/testing/README.md`) in demo mode, and a test can set any outcome.
- **Check:** `./gradlew :core:network:testAndroidHostTest :core:data:testAndroidHostTest :core:testing:testAndroidHostTest` pass, with tests for success, each error, and the demo code.

### R3. Opening Quick connect
- People shows a scan button next to the search field. A signed-in member opens Quick connect on Scan. A guest gets the existing "sign in to connect" toast instead.
- The Home "Quick connect" shortcut opens Quick connect on Scan.
- The screen has a top bar with a close (×) button and the title "Quick connect", and a Scan / My code segmented switch under it (Figma `136:1950`).
- A guest who reaches the screen (from Home) sees a `StateMessage` "Sign in to use Quick connect" / "Members connect by scanning each other's codes." and no scanner.
- **Check:** `HomeViewModelTest` and `DeveloperNetworkViewModelTest` assert the navigate effects (Quick connect for a member, the sign-in toast for a guest on People). The `QuickConnectContent` previews show both views and the guest state.

### R4. Camera permission
- Without the camera permission, Scan shows Figma `136:2186`: the scan icon, "Allow camera access", "Quick connect uses your camera only to read member codes. Nothing is recorded or saved.", an Allow camera button, "Show my code instead" (switches to My code) and "Find by name or handle".
- Allow camera asks for the permission. Once Android stops showing the dialog (not granted and no rationale after a refusal), the button reads "Open settings" and opens the app's settings. The screen checks the status again when the app resumes.
- `CameraPermissionState` gains `openSettings()`. On Android it opens the app's details settings; on iOS it does nothing.
- **Check:** `CameraPermissionTest` still passes. The `ScanContent` permission preview matches `136:2186`. On a phone: deny twice, and the button opens settings.

### R5. Scanning and Member found
- With the permission granted, Scan shows the camera inside `ScannerViewfinder` with the hint "Point your camera at a member's code", an `InlineNote` "Scanning shows their public profile first. You choose whether to connect." and "Find by name or handle" (Figma `136:1950`).
- A scan that starts with `kke254:member:` is looked up. Anything else shows the "Not a member code" toast without a network call. While a lookup or connect is running, further scans are ignored.
- A found member opens the Member found sheet (Figma `136:1989`): avatar, name, headline, tags line (e.g. "GDE · Mentor") when there are tags, "N topics in common" with the shared topic chips (hidden when none), the line "You'll both see each other in your network. You can remove a connection any time.", Not now and "Connect with <first name>".
- When the member is already connected, the sheet keeps the profile part and shows "You're already connected" with "View <first name>'s profile" in place of Connect.
- Not now or × closes the sheet and scanning resumes.
- "Find by name or handle" closes Quick connect and opens the Community People tab.
- **Check:** `ScanViewModelTest` asserts the state for a member code (sheet with shared topics), a non-member payload (toast effect, no lookup), an already-connected member, and Not now. `MemberFoundSheet` previews: found with topics, no topics, already connected, connecting.

### R6. Connecting
- "Connect with <first name>" calls `connectByCode` with the scanned payload. The button shows progress and the sheet can't be dismissed meanwhile.
- When it's the viewer's first connection (`observeNetwork` reports a `connectionCount` of 1 after connecting), the sheet becomes the First connection celebration (Figma `151:11471`): "Connected", the celebration medallion, "Your first connection!", "You and <first name> are connected. Find more people who share your topics in the developer network.", Scan another and "View <first name>'s profile".
- Otherwise the sheet closes and a celebrate toast shows "Connected with <full name>" with View (Figma `136:2089`). View opens the member's profile.
- If the count can't be read, it falls back to the toast.
- **Check:** `ScanViewModelTest` asserts the first-connection state when the count is 1, the toast effect when it's higher or fails, and that Scan another clears the sheet. `FirstConnectionSheet` previews.

### R7. Scan errors
- Not a member code, or `NotFound` from the lookup: an error toast "That isn't an Android254 member code. Try again or find them by name." (Figma `136:2141`).
- The viewer's own code (`Validation` from the lookup): an info toast "That's your code. Ask the other person to show theirs."
- `Network` from the lookup or the connect: an error toast "Couldn't reach Android254. Check your connection and try again." The sheet stays open after a failed connect so Connect can be tried again.
- `Conflict` from connect (connected in the meantime): treat it as connected and show the toast.
- **Check:** `ScanViewModelTest` covers each case and asserts the effect or state.

### R8. My code
- My code (Figma `136:2236`, dark `136:2283`) shows a card with the viewer's QR code (`QrCode` on the white plate), name and "@<github handle> · <location>" (location left out when unset), the hint "Ask the other person to open Quick connect and scan this code.", Share my code and Reset my code.
- Share my code opens the share sheet with "Connect with me on Android254: @<handle>".
- There's no Copy profile link button.
- Loading shows a skeleton card. If the code can't be read and nothing is cached, it shows a `StateMessage` "Couldn't load your code" / "Check your connection and try again." with Try again.
- **Check:** `MyCodeViewModelTest` asserts the ready, loading and error states and the share text. `MyCodeContent` previews: ready (light, dark, 200%), loading, error.

### R9. Reset my code
- Reset my code opens the confirm dialog (Figma `138:9880`): "Reset your code?", "Codes you've already shared will stop working. Your connections stay.", Cancel and Reset code (error colour).
- Reset code calls `resetMyCode`. On success the QR shows the new code and an info toast says "Your code has been reset". On failure an error toast says "Couldn't reset your code. Check your connection and try again." and the old code stays.
- **Check:** `MyCodeViewModelTest` asserts the new payload after a reset, and the unchanged payload and error effect after a failure. Preview with the dialog open.

### R10. Analytics
- `quick_connect_opened {source: people|home}`, `quick_connect_scanned {result: member|not_member|own_code|error}`, `quick_connect_connected {member_id, first}`, `quick_connect_code_shared`, `quick_connect_code_reset`.
- **Check:** the ViewModel tests assert the tracked events with a fake `Analytics`.

### R11. Scanner pieces shared with phase 30
- `ScannerViewfinder(hint, modifier, camera)` in `core/ui`: a black camera area that fills its space, the caller's camera slot behind it, four white corner brackets around a 248dp square, and the hint below the square in white body text (Figma `136:1976`). It takes a slot, so `core/ui` doesn't depend on `core/platform`.
- `core/ui/README.md` and `core/platform/README.md` describe the new pieces in the same commits.
- **Check:** the `ScannerViewfinder` previews (light, dark, 200%) match the Figma camera area. The READMEs have the entries.

### R12. Connection requests are optimistic and queue offline
Added 2026-12-26 at the maintainer's request.
- Sending a connection request (profile Connect, People suggestion Connect) is an `OfflineFirst` write: the request is stored in Room with its `Idempotency-Key` first, and the UI shows "Requested" at once, online or offline. The push retries with the existing backoff; a push that can't finish stays queued and the outbox (`Resendable`, `ResendWorker`) sends it when the network is back, with the same key.
- A queued request looks exactly like a sent one: the profile button reads "Requested" and it counts in Connection requests → Sent. Withdrawing a queued request deletes it locally and sends nothing.
- If the server later refuses a queued request (blocked, member gone, already connected or requested), it's dropped silently and the profile goes back to its real state, as LinkedIn does. No toast or notification. If the server answers `Connected` (they had already asked the viewer), the two are connected.
- A request refused on the first try while the viewer is still on the screen fails as today (the sheet shows the error); only queued requests revert silently.
- Signing out clears queued requests; blocking a member drops a queued request to them. Guests still get `Unauthorized`, and nothing is stored.
- **Check:** data tests: offline send stores the row and returns `RequestSent`; resend sends with the stored key and deletes the row on success; a refused resend deletes the row silently; withdraw of a queued request makes no call; the queued request shows in `observeConnectionState` and `sentCount`; sign-out and block clear it. ViewModel tests: offline send closes the sheet and shows Requested.

## Non-Functional Requirements

- **NF1. States and previews:** every screen and sheet state above has a preview in light, dark and 200% font, built with the `core/ui` wrappers and grouped annotations. Checked by looking at the previews.
- **NF2. Copy and tokens:** copy matches Figma except where this spec changes it (R5 sheet line, R7 own-code and network toasts, R3 guest state). Theme roles and spacing tokens only. Checked in review.
- **NF3. Device check:** real-device screenshots in light and dark of Scan, Member found, First connection, the Connected toast, Not a member code, Camera permission, My code and Reset confirm go in the PR. Ask before using the phone.
- **NF4. iOS:** iOS builds and checks are deferred and logged in the walkthrough.
