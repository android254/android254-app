# Phase 39: Walkthrough

## Summary

- The API contract now describes looking a member up by their QR code (`GET /v1/members/by-code`) before connecting, and says a block hides a member from that lookup too.
- The database can look a member up by their code without connecting: unknown, reset and blocked codes all read as "not found", and your own code is refused.
- The members API answers `GET /members/by-code` with the member and your connection state with them, without connecting.
- The shared camera permission can now tell "ask again" from "open settings", opens the app's settings page on Android, and refreshes when you come back.
- A shared scanner viewfinder (`ScannerViewfinder` in core/ui) frames the camera with white corner brackets and a hint, ready for Quick connect and the check-in scanner.
- Members open Quick connect from a scan button beside the People search field or from Home's Quick connect shortcut (which used to switch to the Community tab); guests tapping the People button get the sign-in prompt.
- Quick connect's Scan view is built: camera viewfinder with hint and note, camera-permission and guest messages, Find by name or handle, the Member found sheet and the first-connection celebration. A member code opens "Member found" with shared topics; other codes, your own code and network errors give a toast; connecting shows the first-connection celebration on your first connection, otherwise a "Connected" toast; analytics events are tracked.
- Quick connect switches between Scan and My code. My code shows your QR card with name, "@handle · location", Share my code and Reset my code (with a confirmation step; a failed reset keeps the old code). "Show my code instead" on the scan view jumps to it.
- The app can look up a scanned code (`ConnectionRepository.lookUpCode`) and gets the member, with their topics and chapters filled from the offline cache, plus the connection state; nothing is stored. The demo fake answers the demo member's code (`kke254:member:kevin-kipkemboi`, see `core/testing/README.md`).

## Needs your decision

1. The contract's `MemberFound` example shortens the member (no `bio`, `links`, …), as the other examples do, so it doesn't decode as a full `Member`; the app's contract test uses a complete fixture instead.
   Suggested: leave it shortened, in line with the other examples.
2. Nobody has looked at the previews yet: `ScannerViewfinder` (sizes checked against Figma `136:1976` numerically), the Scan screen, Member found and first-connection sheets (Figma `136:1950`, `136:1989`, `136:2089`, `151:11471`, `136:2141`, `136:2186`), and My code / Quick connect (`136:2236` checked for the QR card only; `136:2283`, `138:9880` not compared). The My code copy comes from R8/R9 and hasn't been checked against Figma either. Agents can't render previews here.
   Suggested: open them in Android Studio in light, dark and 200% before the PR (steps 4–5 under Test it yourself).
3. If you tap Connect on someone you're already connected to by another route (the server answers "conflict"), the app shows the Connected toast but doesn't send `quick_connect_connected`, since no new connection was made. The spec doesn't say.
   Suggested: keep it; the event then counts only new connections.
4. The share text "Connect with me on Android254: @<handle>" is written in English in the ViewModel, as the other share texts (profile, talk, session) are, so it isn't translatable.
   Suggested: keep it in line with the others; move all share texts to strings together later.

## Deviations from spec

None

## Test it yourself

1. Open `docs/api/contract.md` → Community → Connections. The `GET /v1/members/by-code?qrPayload=` row is there, with a `MemberFound` example under the Connection examples and a 2026-12-25 changelog entry.
2. On a phone where the camera isn't granted, tap Allow camera and deny it twice. Expected: the button becomes Open settings, and it opens the app's settings page.
3. Grant the camera there and return to the app. Expected: the scanner appears without reopening the screen.
4. In Android Studio, open the `ScannerViewfinder` previews (`core/ui/.../components/ScannerViewfinder.kt`) in light, dark and 200% font. Expected: black area, a 248dp centred square marked by thick round-capped white corner brackets, the hint 24dp below it; the second preview shows a grey box behind.
5. Open the previews in `feature/quickconnect/quickconnect-impl/.../scan/` (`ScanContent`, `MemberFoundSheet`, `FirstConnectionSheet`) next to the Figma frames. Expected: they match the Scan, Member found (with topics, no topics, already connected, connecting) and first-connection frames.
6. Signed in, open Community → People and tap the scan icon next to the search field; also tap Home's Quick connect shortcut. Expected: both open Quick connect on Scan (Home no longer switches to the Community tab). As a guest, the People icon shows the sign-in-to-connect prompt and opens nothing.
6a. With the camera granted, look at the Scan view. Expected: the viewfinder, the hint, the note and Find by name or handle.
7. Scan a member's code (staging), or `kke254:member:kevin-kipkemboi` on the demo build. Expected: Member found opens with their topics in common; Connect with <first name> ends in the first-connection celebration (your first connection) or a Connected toast with View.
8. Scan any other QR code, then your own code. Expected: a "not a member code" error toast, then an info toast that it's your own code.
9. Switch to My code. Expected: your QR on a white plate in a card, your name, "@handle · location"; no Copy profile link.
10. Tap Share my code. Expected: the share sheet with "Connect with me on Android254: @<handle>".
11. Tap Reset my code, then Reset code. Expected: the QR changes and a "Your code has been reset" info toast appears. Your old code now scans as "not a member code" on another phone.
12. Open the `MyCodeContent` and `QuickConnectContent` previews. Expected: they match Figma `136:2236`, `136:2283`, `138:9880` (ready, loading, error, reset dialog; each switch view).

## Evidence

Full check: `./gradlew :androidApp:assembleStagingDebug` plus the Android tests of every touched module (run in task 14).

| Area | Where | What it covers |
|---|---|---|
| Contract | `docs/api/contract.md` | `grep -n "by-code"` lists the row, example and changelog lines |
| Network | `core/network/src/commonTest/kotlin/community/ConnectionsApiContractTest.kt` | `MemberFound` decodes; `GET members/by-code?qrPayload=`; 404 → `NotFound`, 422 → `Validation` |
| Data | `core/data/src/commonTest/kotlin/community/OfflineFirstConnectionRepositoryTest.kt` | lookUpCode success, cached topics resolved, 404/422/network mapping, nothing stored |
| Fake | `core/testing/src/commonTest/kotlin/fakes/FakeConnectionRepositoryTest.kt` | guest, malformed, own, known (connected / requested / not), unknown code, conditions |
| Platform | `core/platform/src/androidHostTest/kotlin/permission/CameraPermissionTest.kt` | permanently-denied rule: refused + no rationale → true; never asked → false; rationale → false |
| UI | `core/ui/src/commonMain/kotlin/components/ScannerViewfinder.kt` | compiles in `:core:ui:compileAndroidMain`; two previews (empty and placeholder camera) |
| Scan UI | `feature/quickconnect/quickconnect-impl/src/commonMain/kotlin/scan/` | compiles in `:feature:quickconnect:quickconnect-impl:compileAndroidMain`; previews for each ScanContent state and sheet variant |
| Entry points | `feature/people/people-impl/src/commonTest/kotlin/network/DeveloperNetworkViewModelTest.kt`, `feature/home/home-impl/src/commonTest/kotlin/home/viewmodel/HomeViewModelTest.kt` | member → `OpenQuickConnect`, guest → `SignInToConnect`; Home → `QuickConnectKey(Home)` |
| My code UI | `feature/quickconnect/quickconnect-impl/src/commonMain/kotlin/mycode/`, `QuickConnectContent.kt` | compiles; previews for ready, no location, loading, error, reset dialog, and each switch view |
| My code VM | `feature/quickconnect/quickconnect-impl/src/commonTest/kotlin/mycode/viewmodel/MyCodeViewModelTest.kt` | 7 tests: ready with/without location, error then Retry, share text + event, dialog open/cancel, reset success (new payload, toast, event), failed reset keeps payload |
| Scan VM | `feature/quickconnect/quickconnect-impl/src/commonTest/kotlin/scan/viewmodel/ScanViewModelTest.kt` | 16 tests: member found + shared topics, already connected, non-member / unknown / own / network, ignored second scan, first connection vs toast, count failure, connect failure, dismiss, find by name, guest, view profile, events |
| App wiring | `shared/src/commonTest/kotlin/AppModuleTest.kt` | Koin graph resolves with `quickConnectModule`; 24 entry installers; staging debug APK assembles |
| Function | `backend/scripts/smoke.sh` | with `supabase functions serve`: by-code returns the member with `NOT_CONNECTED`; own, malformed, missing → 422; unknown → 404; no token or guest → 401; `GET /members/<uuid>` unchanged |
| Database | `backend/supabase/tests/connection_code_lookup_test.sql` | `supabase db reset && supabase test db`: valid, malformed, own, unknown, reset and blocked codes; guest can't execute; nothing written |

---

*Below this line is for agents.*

## Current state

- Done: tasks 1–13 (backend lookup; `lookUpCode` through network, data, fake; camera `openSettings()` + `permanentlyDenied`; `ScannerViewfinder`; feature/quickconnect; Scan and My code; entry points from People and Home).
- Next: task 14 (phase checks: lint, full build and tests, README and requirements, phase 30 note).
- Known issues: this worktree needs a git-ignored `local.properties` with `sdk.dir=~/Library/Android/sdk` (added; `ANDROID_HOME` is unset); iOS builds and tests deferred (Xcode uninstalled); `supabase test db` prints a WARNING from notifications_test.sql (intentional `always_fails` constraint), not a failure; agents can't render core/ui previews (no screenshot-test setup), so check Figma numerically via the REST API; `deno` isn't installed, so the smoke run is the only type check for functions.

## Changes by task

### Task 1: Contract: code lookup
- `docs/api/contract.md`: by-code row under Connections, shortened `MemberFound` example, two-ways and Blocking notes extended, changelog entry dated 2026-12-25.
- Reviewer NOTE: the changelog's "a blocked pair gets `NOT_FOUND`" sentence repeats the one before it; could be trimmed.

### Task 2: Database: code lookup
- New migration `20261225120000_connection_code_lookup.sql` (`look_up_member_code`, security definer, execute for `authenticated` only) and a 13-case pgTAP file; `backend/README.md` entry.
- Follows the current `connect_by_code` (after the member_blocks and connection_requests migrations), including the block check; a block in either direction raises `P0002`.
- Reviewer NOTE: the block check runs before the own-code check; harmless, since a member can't block themselves.

### Task 3: Function: by-code route
- `members/index.ts`: `GET /members/by-code` before `/members/:memberId`; missing `qrPayload` → `VALIDATION_FAILED`, other errors via `failOnConnection`.
- `loadConnectionState` (and `loadConnectionRequest`) moved from `me/index.ts` to `_shared/connections.ts`, used by both routes. `smoke.sh`: 8 new by-code cases.
- Reviewer NOTE: `connections.ts` ↔ `people.ts` now import each other; safe (both used only inside function bodies). To remove the cycle later, move `isMemberId` to a leaf module such as `http.ts`.

### Task 4: Domain and network: lookUpCode
- `MemberFoundDomain`, `ConnectionRepository.lookUpCode` (with KDoc), `MemberFoundDto` and `ConnectionsApi.lookUpCode` (`GET members/by-code`), contract tests, `core/network/README.md`.
- Contract test decodes a full `MEMBER_FOUND_JSON` fixture (`CommunityFixtures.kt`), since the contract's shortened example doesn't decode into `MemberDto`.
- Stubs returning `Failure(DomainError.Unknown(null))` in `OfflineFirstConnectionRepository` and `FakeConnectionRepository` (the only two implementations).
- First run blocked: no SDK location in this worktree; added `local.properties` and re-ran with a fresh implementer, which also repaired two misplaced KDoc blocks.

### Task 5: Data and fakes: lookUpCode
- `OfflineFirstConnectionRepository.lookUpCode` + `MemberFoundDto.toDomain(chapters, topics)`; the repository now takes `ChapterTopicDao` to fill the member's topics and chapters from the cache (no Koin change needed). Writes nothing.
- `FakeConnectionsApi` settable result; 6 data tests; `FakeConnectionRepository.lookUpCode` with 8 tests (Validation errors pulled into `malformedCode()`/`ownCode()` for detekt). READMEs for data and testing (demo code `kke254:member:kevin-kipkemboi`).
- Review round 1 found the looked-up member had no topic items (shared topics would always be empty) and new KDoc in existing files; fixed in one round (Sonnet, as planned for this heavy task).
- A member whose topics aren't cached still gets the right count but no items.

### Task 6: core/platform: camera openSettings
- `CameraPermissionState.openSettings()` (Android: app details settings, `FLAG_ACTIVITY_NEW_TASK` outside an Activity; iOS no-op), status re-read on `ON_RESUME`.
- `NotGranted(permanentlyDenied)` from the pure `cameraPermanentlyDenied(refusedBefore, shouldShowRationale)`, 3 new tests; README Camera permission section updated.
- The refusal flag is `rememberSaveable`: survives rotation, not process death (after which the first tap asks, Android answers at once, and the button turns to Open settings).
- Reviewer NOTE: after rotation the status is recomputed on `ON_RESUME`, which fires on recreation; fine in practice.

### Task 7: core/ui: ScannerViewfinder
- New `ScannerViewfinder(hint, modifier, camera)` with `drawBehind` brackets (248dp square, 36dp arms, 4dp round stroke centred on the edges so it bleeds 2dp out), hint 24dp below; extended colours `cameraSurface`/`onCameraSurface`; two previews; README entry and token row.
- Haiku ran out of turns after the Figma fetch; escalated to Sonnet, which finished it. Review found the stroke at 2dp and inset inside the box (Figma: 4dp, centred on the edge); fixed in one round.
- Previews not rendered by agents.

### Task 8: feature/quickconnect module
- New `quickconnect-api` (`QuickConnectKey(source)`, `QuickConnectSource { People, Home }`, registration) and `quickconnect-impl` (`quickConnectModule`, placeholder `QuickConnectRoute` with ×/title top bar); wired into settings, shared, `AppModule`, `AppKeys` ("QuickConnect"), `AppModuleTest` (23 → 24).
- × calls `navigator.goBack()` (there's no `pop()`); title reuses `Android254Strings.HomeQuickConnect`.
- Sonnet from the start (heavy task).

### Task 9: Scan ViewModel
- `ScanUiState`/`ScanEvent`/`ScanEffect`/`ScanToast`, `ScanViewModel` (registered with a `viewModel { params -> … }` lambda for `source`), 16 tests.
- `quick_connect_connected` only on Success (`first` = network count 1), not on Conflict; `quick_connect_scanned` results member / not_member / own_code / error. `DismissSheet` ignored while connecting; `ConnectTapped` ignored when already connected; a failed connect also sends `NetworkError`.
- Reviewer NOTE: Conflict, the own_code/error analytics results and the two ignore guards have no tests (not in the task's list).
- Sonnet from the start (heavy task).

### Task 10: Scan UI
- New `ScanRoute`, `ScanContent` (`ScanPermission` Granted/Ask/OpenSettings/Unavailable), `MemberFoundSheet`, `FirstConnectionSheet`; R4–R7 strings (topics-in-common reuses `PeopleTopicsInCommonOne/Many`); `QuickConnectRoute` shows the scan view.
- Permission mapping: `permanentlyDenied` → OpenSettings, other not-granted → Ask. Toasts: Error (not a member, network), Info (own code), Celebrate + View (Connected). `OpenPeople` → `goBack()` then `selectTab(Community)`.
- First Sonnet run hit its turn limit just before lint; a second Sonnet run checked it, found no gaps, and format, Check and lint passed.
- Reviewer NOTE: preview-only `*SheetContent` composables duplicate the sheets' title and action wiring; could drift.

### Task 11: My code ViewModel
- `MyCodeUiState`/`MyCode`/`MyCodeEvent`/`MyCodeEffect`/`MyCodeToast`, `MyCodeViewModel` (`viewModelOf`), 7 tests.
- Share text is a ViewModel constant, like the other share texts. `Error` when the code or `observeMe` fails; `Retry` → Loading and resubscribe. Reset copies the new payload on success (and `observeMyCode` re-emits); a second confirm while resetting is ignored; a failed reset tracks nothing.
- Sonnet from the start (heavy task).

### Task 12: My code UI and QuickConnectRoute
- New `MyCodeContent`, `MyCodeRoute`, `QuickConnectContent`, plus `QuickConnectView.kt` (enum split out for detekt `MatchingDeclarationName`); `QuickConnectRoute` keeps `selected` in `rememberSaveable` and wires `onShowMyCode`. 15 R8/R9 strings (per-feature `quick_connect_try_again`, as every feature has its own).
- `Android254Card` with a 196dp QR on a 12dp plate (Figma `136:2236`: 220dp); `ConfirmDialog(destructive = true)`; `SegmentedButton`. Share/Reset disabled until ready, Reset also while resetting.
- Reviewer NOTE: previews use `Android254ScreenPreviews`; assumed to cover light, dark and 200%, not confirmed by rendering.
- Sonnet from the start (heavy task).

### Task 13: Entry points
- People: search field + scan `IconButton` in a `Row`; `QuickConnectTapped` → `SignInToConnect` (guest) or `OpenQuickConnect` → route pushes `QuickConnectKey(People)`. Home: `QuickConnectClicked` → `HomeEffect.Navigate(QuickConnectKey(Home))` (existing effect; `HomeUiState` unchanged). `quickconnect-api` added to both.
- 3 new tests. Existing People previews show the button, so they weren't edited. Content description reuses `HomeQuickConnect`; `quick_connect_opened` stays in `ScanViewModel`.
- Reviewer NOTE: the People button uses a Home-named string resource.
