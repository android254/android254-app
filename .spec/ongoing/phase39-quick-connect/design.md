# Phase 39: Design

### Look up a code before connecting
**Decision:** Add `GET /v1/members/by-code?qrPayload=` (database function, Edge Function route, `ConnectionsApi.lookUpCode`, `ConnectionRepository.lookUpCode`). A scan looks the code up and shows Member found, and "Connect with <name>" then calls the existing `POST /v1/me/connections` with the same payload. (User, 2026-12-25.)
**Why:** Figma shows the profile before connecting ("Scanning shows their public profile first. You choose whether to connect."), but the API connected as soon as a code was sent. The roadmap left the Member found screen open.
**Tradeoff:** Two calls per connect and a new endpoint to keep in step. The route sits under `members`, so it must be registered before `/members/:memberId`, which would otherwise answer `NOT_FOUND`.

### The lookup returns the member and their connection state
**Decision:** The reply is `{ "member": Member, "connection": ConnectionState }`. The app works out shared topics with `sharedTopics(member, myTopics)`, as the profile does.
**Why:** The sheet needs the full profile (headline, tags, topics) and needs to know whether the two are already connected, and both come back in one call.
**Tradeoff:** The reply's shape differs from `GET /v1/members/{id}`. The member part reuses the same `Member` serialisation.

### First connection from the network count
**Decision:** After a successful connect, the Scan ViewModel reads `observeNetwork()` once. A `connectionCount` of 1 shows the First connection celebration. Anything else, or a failure, shows the Connected toast.
**Why:** It needs no API change, and the count already exists for the network card.
**Tradeoff:** One extra call after each scan connect, and a failure quietly downgrades the celebration to a toast.

### Copy profile link left out
**Decision:** My code shows Share my code and Reset my code only. #274 tracks profile links. (User, 2026-12-25.)
**Why:** Members have no public profile URL or deep link to copy.
**Tradeoff:** My code differs from Figma until profile links exist.

### Share text instead of the raw payload
**Decision:** Share my code shares "Connect with me on Android254: @<handle>".
**Why:** The `kke254:member:` payload means nothing outside the app, and there's no link to share. The handle works with Find by name or handle.
**Tradeoff:** Sharing doesn't connect anyone by itself. It changes to a link once profile links exist.

### Scanner pieces built here, reused by phase 30
**Decision:** This phase adds `ScannerViewfinder` to `core/ui` and `openSettings()` to `CameraPermissionState` in `core/platform`. Phase 30's check-in scanner uses them when it resumes. (User, 2026-12-25.)
**Why:** Both scanners have the same camera area and permission flow, and phase 30 is paused before its scanner screen.
**Tradeoff:** Phase 30's plan names its own viewfinder, so its tasks need updating before it resumes. That's noted in its walkthrough.

### Scan and My code are two ViewModels under one route
**Decision:** `QuickConnectRoute` holds the top bar and the segmented switch, and shows `ScanRoute` or `MyCodeRoute`, each with its own ViewModel (`scan/viewmodel/`, `mycode/viewmodel/`).
**Why:** The two views share no state, and smaller ViewModels keep each implementer task small.
**Tradeoff:** The selected view lives in the route (`rememberSaveable`), not in a ViewModel.

### Member found copy changed
**Decision:** The sheet's note reads "You'll both see each other in your network. You can remove a connection any time." in place of Figma's "They'll get a notification and can connect back."
**Why:** A scan connects both members at once and sends no notification, so Figma's line would be wrong.
**Tradeoff:** Copy differs from Figma. To raise with the designer.

### Guests
**Decision:** On People, a guest's scan button shows the existing "sign in to connect" toast. A guest who opens Quick connect from Home sees a "Sign in to use Quick connect" message and no scanner.
**Why:** Codes and connections belong to a signed-in member (every connection call returns `Unauthorized` for guests). Figma has no guest state.
**Tradeoff:** The guest message has no Sign in button, since no feature exposes a sign-in key. It can gain one later.
