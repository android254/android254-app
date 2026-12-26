# Phase 39: Walkthrough

## Summary

- Members open Quick connect from a scan button beside the People search field or from Home's Quick connect shortcut (which used to switch to the Community tab). Guests who tap the People button get the sign-in prompt.
- **Scan:** a camera viewfinder with a hint, camera-permission messages (Allow camera, then Open settings once Android stops asking), and Find by name or handle. A member's code opens "Member found" with your topics in common; Connect shows a celebration on your first connection, otherwise a "Connected" toast. Other codes, your own code and network errors each give a toast.
- **My code:** your QR card with name and "@handle · location", Share my code, and Reset my code behind a confirmation (a failed reset keeps the old code). "Show my code instead" on Scan switches to it.
- **Backend:** `GET /v1/members/by-code` (contract, database function, members function) looks a code up without connecting. Unknown, reset and blocked codes read as "not found", and your own code is refused.
- **Sheet buttons:** buttons in sheet action rows size to their labels and stack (wrapping to two lines) when they don't fit, so long labels like "Connect with Wanjiru" or "Send request" no longer cut off. This also fixes the People connect-request sheet.
- **Offline connection requests:** tapping Send on a profile or a People suggestion shows "Requested" straight away, even with no signal. The request is stored and sent with retries, and a queued one goes out when you're back online. A queued request the server later refuses is dropped silently, LinkedIn-style. Withdrawing a queued request never reaches the server.
- **Shared pieces:** `ScannerViewfinder` (core/ui) and `CameraPermissionState.openSettings()` / `permanentlyDenied` (core/platform), ready for the check-in scanner (phase 30's walkthrough now says so). README and requirements are updated.

## Needs your decision

1. Previews were rendered and compared with Figma (task 15). Two small differences are left: "You're already connected" is left-aligned in an otherwise centred sheet, and the celebration medallion's gradient (shared `CelebrationSheet`, from before this phase) is purple→pink where Figma is magenta→red.
   Suggested: centre the already-connected line now; take the gradient up separately.
2. NF3: the Maestro feature tests (`.maestro/tests/quickconnect/`) and the screenshot flow (`.maestro/flows/quick-connect.yaml`) are written and syntax-checked but haven't run on a device. They clear the app's data.
   Suggested: when you're done testing by hand, let me run `scripts/feature-tests.sh -d <serial>` and `scripts/screenshots.sh -d <serial> --flow quick-connect --out build/screenshots/pr`.
9. Demo mode can now send and withdraw connection requests (it had no fake for them, so sending failed), but it starts with no received requests, so Accept and Ignore have nothing to act on in the demo build.
   Suggested: seed one or two received requests in the demo fake in a later change.
8. Scanning a real member's code won't work on staging until the new lookup route and migration are deployed (after the PR merges).
   Suggested: test scanning on the demo build (`kke254:member:kevin-kipkemboi`) until then.
3. iOS builds and tests were not run (NF4), since Xcode is uninstalled.
   Suggested: run them when Xcode is back, before or after merging, your call.
4. If you tap Connect on someone you're already connected to by another route (the server answers "conflict"), the app shows the Connected toast but doesn't send `quick_connect_connected`, since no new connection was made. The spec doesn't say.
   Suggested: keep it; the event then counts only new connections.
5. The share text "Connect with me on Android254: @<handle>" is written in English in the ViewModel, as the other share texts (profile, talk, session) are, so it can't be translated.
   Suggested: keep it in line with the others; move all share texts to strings together later.
6. The contract's `MemberFound` example shortens the member (no `bio`, `links`, …), as the other examples do, so the app's contract test uses a complete fixture instead.
   Suggested: leave it shortened.
7. The new Quick connect section in `docs/requirements.md` was written from R3–R9. In `README.md` → Quick connect, a "Not yet built" bullet for Copy profile link and sponsor booths sits above a bullet that describes the sponsor-booth flow in the present tense.
   Suggested: read both and reword the sponsor bullet as planned.

## Deviations from spec

- Task 21 / R12: the Maestro offline test turns on the debug menu's Offline switch instead of airplane mode. Maestro runs the demo build, whose fake repositories read that switch and ignore the real network, so airplane mode would test nothing there. The real offline queue and resend are covered by the core/data tests.

## Test it yourself

Staging debug build on your phone, signed in, unless a step says otherwise.

1. Open Community → People and tap the scan icon next to the search field. Expected: Quick connect opens on Scan. Close it, then tap Home's Quick connect shortcut. Expected: Quick connect opens again (Home no longer switches to the Community tab).
2. Signed out (guest), tap the People scan icon. Expected: the sign-in-to-connect prompt; nothing opens.
3. With the camera not yet granted, open Quick connect, tap Allow camera and deny it twice. Expected: the button becomes Open settings, and it opens the app's settings page.
4. Grant the camera there and return to the app. Expected: the viewfinder appears without reopening the screen, with the hint, the note and Find by name or handle.
5. Scan another member's code (from their My code), or `kke254:member:kevin-kipkemboi` on the demo build. Expected: Member found opens with your topics in common; "Connect with <first name>" ends in the first-connection celebration (if it's your first connection) or a Connected toast with View.
6. Scan any other QR code, then your own code. Expected: a "not a member code" error toast, then an info toast saying it's your own code.
7. Switch to My code. Expected: your QR on a white plate in a card, your name and "@handle · location"; no Copy profile link. Tap Share my code. Expected: the share sheet with "Connect with me on Android254: @<handle>".
8. Tap Reset my code, then Reset code. Expected: the QR changes and a "Your code has been reset" info toast appears; your old code now scans as "not a member code" from another phone.
9. In Android Studio, open the `ScannerViewfinder` previews (`core/ui/.../components/ScannerViewfinder.kt`) in light, dark and 200% font. Expected: a black area, a 248dp centred square marked by thick round-capped white corner brackets, the hint 24dp below; the second preview has a grey box behind.
10. Open the previews in `feature/quickconnect/quickconnect-impl/.../scan/` (`ScanContent`, `MemberFoundSheet`, `FirstConnectionSheet`). Expected: they match the Scan, Member found (with topics, no topics, already connected, connecting) and first-connection Figma frames.
11. Open the `MyCodeContent` and `QuickConnectContent` previews. Expected: they match Figma `136:2236`, `136:2283`, `138:9880` (ready, loading, error, reset dialog; each switch view).
12. Turn on airplane mode, open a member's profile, tap Connect, then Send. Expected: the sheet closes and the button reads Requested. Turn airplane mode off and wait a moment (or reopen the app); reopen the profile. Expected: still Requested, and the request appears for the other member.
13. With airplane mode on, send a request, then withdraw it before going back online. Expected: the button goes back to Connect, and the other member never receives a request.
14. Open `docs/api/contract.md` → Community → Connections. Expected: the `GET /v1/members/by-code?qrPayload=` row, a `MemberFound` example and a 2026-12-25 changelog entry.

## Evidence

Full check (task 14, all passing): `scripts/lint.sh`, `./gradlew :androidApp:assembleStagingDebug`, and `testAndroidHostTest` for core network, data, testing, platform and ui, quickconnect-impl, people-impl, home-impl and shared. Backend: from `backend/`, `supabase db reset && supabase test db`, then `supabase functions serve` and `scripts/smoke.sh`. iOS not run.

| Area | Where | What it covers |
|---|---|---|
| Database | `backend/supabase/tests/connection_code_lookup_test.sql` | valid, malformed, own, unknown, reset and blocked codes; guest can't execute; nothing written |
| Function | `backend/scripts/smoke.sh` | by-code returns the member with `NOT_CONNECTED`; own, malformed, missing → 422; unknown → 404; no token or guest → 401; `GET /members/<uuid>` unchanged |
| Contract | `docs/api/contract.md` | `grep -n "by-code"` lists the row, example and changelog lines |
| Network | `core/network/src/commonTest/kotlin/community/ConnectionsApiContractTest.kt` | `MemberFound` decodes; `GET members/by-code?qrPayload=`; 404 → `NotFound`, 422 → `Validation` |
| Data | `core/data/src/commonTest/kotlin/community/OfflineFirstConnectionRepositoryTest.kt` | lookUpCode success, cached topics resolved, 404/422/network mapping, nothing stored |
| Fake | `core/testing/src/commonTest/kotlin/fakes/FakeConnectionRepositoryTest.kt` | guest, malformed, own, known (connected / requested / not), unknown code, conditions |
| Platform | `core/platform/src/androidHostTest/kotlin/permission/CameraPermissionTest.kt` | permanently-denied rule: refused + no rationale → true; never asked → false; rationale → false |
| UI | `core/ui/src/commonMain/kotlin/components/ScannerViewfinder.kt` | compiles; two previews (empty and placeholder camera) |
| Scan VM | `feature/quickconnect/quickconnect-impl/src/commonTest/kotlin/scan/viewmodel/ScanViewModelTest.kt` | 16 tests: member found + shared topics, already connected, non-member / unknown / own / network, ignored second scan, first connection vs toast, count failure, connect failure, dismiss, find by name, guest, view profile, events |
| My code VM | `feature/quickconnect/quickconnect-impl/src/commonTest/kotlin/mycode/viewmodel/MyCodeViewModelTest.kt` | 7 tests: ready with/without location, error then Retry, share text + event, dialog open/cancel, reset success, failed reset keeps payload |
| Quick connect UI | `feature/quickconnect/quickconnect-impl/src/commonMain/kotlin/` (`scan/`, `mycode/`, `QuickConnectContent.kt`) | compiles; previews for every screen state and sheet variant |
| Entry points | `DeveloperNetworkViewModelTest.kt` (people-impl), `HomeViewModelTest.kt` (home-impl) | member → `OpenQuickConnect`, guest → `SignInToConnect`; Home → `QuickConnectKey(Home)` |
| Maestro | `.maestro/tests/quickconnect/` (open/close, my code, reset, find by name), `.maestro/flows/quick-connect.yaml` | `maestro check-syntax` passes; device run pending |
| Maestro (requests) | `.maestro/tests/people/offline-connect.yaml`, `profile-connect-remove.yaml`, `suggestion-connect.yaml` | offline send shows Requested and survives reopening; connect and withdraw; connect from a suggestion (flows updated to the request sheet); syntax-checked, device run pending |
| People VMs | `MemberProfileViewModelTest.kt`, `DeveloperNetworkViewModelTest.kt` (people-impl), `FakeConnectionRequestRepositoryTest.kt` | offline send closes the sheet and shows Requested; queued withdraw → Connect; the fake queues offline like the real repository |
| Data (requests) | `core/data/src/commonTest/kotlin/connectionrequests/ConnectionRequestRepositoryImplTest.kt`, `OfflineFirstConnectionRepositoryTest.kt`, `ViewerDataCleanerImplTest.kt`, `BlockRepositoryImplTest.kt` | offline send queues and returns RequestSent; resend with the stored key; refused resend dropped; queued withdraw makes no call; withdraw during an in-flight resend withdraws on the server; sentCount never double counts; queued state in connection state; sign-out and block clear the queue |
| Local | `core/local/src/commonTest/kotlin/community/PendingConnectionRequestDaoTest.kt` | queued requests: insert/replace, delete one/all, get and observe in queue order |
| Previews vs Figma | `render-previews` skill (renders in the chat scratch folder) | Scan, Member found (light, dark, 200%), first connection, camera permission, My code, reset dialog, People connect sheet |
| Button row | `core/ui/src/commonTest/kotlin/components/ActionButtonRowTest.kt` | fits → one row; too wide → stack; single button |
| App wiring | `shared/.../AppModuleTest.kt`, `shared/src/androidHostTest/kotlin/di/AppModuleVerifyTest.kt` | Koin graph resolves with `quickConnectModule` (24 entry installers); verify knows `QuickConnectSource` |

---

*Below this line is for agents.*

## Current state

- Done: all 21 tasks. Tasks 17–21 (added 2026-12-26, R12) make connection requests optimistic and queued offline. Staging debug build (before R12) is on the user's Pixel Fold (34281FDHS0003A).
- Next (stopped 2026-12-26 at the end of the session): Maestro feature tests all pass on emulator `medium_phone` at phone and foldable, font 1.0 and 2.0 (foldable faked with `wm size 1840x2208` / `wm density 420`, because this AVD can't `emu resize-display`, so `feature-tests.sh --size foldable` silently stays phone-sized). Flow fixes are committed (offline-connect, filters, mentorship, open-close). Still failing: `scripts/screenshots.sh -d emulator-5554 --flow quick-connect` fails in all 4 theme/font runs at `Assert "Allow camera access" is visible`. Likely the emulator already has the camera permission granted, or the flow needs `pm revoke`/clearState first; check `.maestro/flows/quick-connect.yaml` and the log in `build/screenshots/pr/logs/`. Run flows with a cap: a full `feature-tests.sh` run once stalled for over an hour. After the screenshots pass: phase review (`/donatello:phase-review`), then PR.
- Note: another session also commits to this branch (d0aca11 submissions list fix, 8c86e68 Sentry navigation breadcrumbs). Commit task files by path.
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

### Task 14: Phase checks
- Lint, staging debug build and all touched modules' Android tests pass. `:shared` failed at first: `AppModuleVerifyTest` didn't know `ScanViewModel`'s `QuickConnectSource` parameter; added it to `extraTypes` as the other ID parameters are.
- `README.md` Quick connect: Copy profile link and sponsor booths not yet built. `docs/requirements.md`: lookup under Connections, new Quick connect section. Phase 30 walkthrough Current state: reuse `ScannerViewfinder` and `openSettings()`, update tasks 3+.
- iOS deferred (NF4); NF3 device screenshots wait for the user.
- Reviewer NOTE: the README's sponsor-booth bullet still reads as present tense below the "Not yet built" note.

### Task 15: Preview check against Figma
- Rendered with the new `render-previews` skill (temporary previews in androidApp). Fixed: new `core/ui` `ActionButtonRow` (label-sized buttons, stack when too wide, labels wrap to 2 lines when stacked via `LocalButtonLabelMaxLines`) used by `BottomSheetContent`, `MemberFoundSheet` and people's `ConnectRequestSheet`; `MemberFoundSheet` centred like Figma (XL avatar, `StatusBadge` tags, tonal chips), note hidden when already connected; camera-permission links grouped under the button.
- Round 2: `ConnectRequestSheet` had its own equal-width row (switched to `ActionButtonRow`); stacked labels ellipsized (now wrap). `ActionButtonRowTest` for the fit decision.
- Reviewer NOTE: only the fit predicate is tested, not the layout itself (covered by renders).

### Task 16: Maestro tests
- Feature tests in `.maestro/tests/quickconnect/` (open-close, my-code, reset-code, find-by-name; demo member Njeri Mwangi, text selectors from strings.xml), added to `tests/config.yaml`; screenshot flow `flows/quick-connect.yaml` (scan permission, my code, reset confirm). All pass `maestro check-syntax`; device run pending.
- Review round 1: Home's merged `ShortcutTile` needs `"Quick connect.*"`; fixed. `docs/screenshots.md`'s flow list is stale (misses many flows); left for a separate change.

### Task 17: core/local: queued connection requests
- `PendingConnectionRequestEntity` (`pending_connection_requests`: memberId PK, note, idempotencyKey, queuedAt) and `PendingConnectionRequestDao` (oldest first); database version 7 → 8 (destructive migration); 8 DAO tests; README.
- Reviewer NOTE: the DAO isn't bound in `LocalModule` yet; task 18 adds `singleOf(Android254Database::pendingConnectionRequestDao)`.

### Task 18: core/data: optimistic send, outbox and reads
- `ConnectionRequestRepositoryImpl.send` is an OfflineFirst write (row with key → push; Pending → `Success(RequestSent)`; first-try failure → row deleted, `Failure`); it implements `Resendable` (bound beside talk submissions); queued rows count in `sentCount` and show as `RequestSent` in `observeConnectionState`; queued withdraw is local; sign-out and block clear the queue. `PendingConnectionRequestDao` bound in `LocalModule`. `send`/`withdraw` KDoc updated. New test helper `support/SignedInTokens.kt`.
- First Sonnet run hit its turn limit; a second finished it. Fix round: a withdraw during an in-flight resend now withdraws on the server; `sentCount` no longer briefly double counts (confirmed sends held with the count in one state).
- Reviewer NOTE: a resend starting between withdraw's check and delete can still slip through (small window).

### Task 19: People: optimistic connect in the UI
- Both ViewModels already close the sheet and show Requested on `Success(RequestSent)`, so no VM change. `FakeConnectionRequestRepository` now queues offline sends (counted, `RequestSent`) and withdraws queued ones without network, like the real repository; tests in core/testing and both VM tests.
- Reviewer NOTE: the fake queues only when `offline`; the real repository also queues on other retryable failures (5xx).

### Task 20: Preview check (requests)
- No preview or UI code changed in tasks 18–19, so nothing to render.

### Task 21: Maestro: offline request
- New `.maestro/tests/people/offline-connect.yaml` (debug Offline switch → Connect → Send request → Requested, still Requested after reopening). Updated `profile-connect-remove.yaml` (now connect and withdraw) and `suggestion-connect.yaml` to the phase 38 request sheet; they still expected an instant connect.
- Fix round: demo mode had no `ConnectionRequestRepository` fake (sending failed with Unauthorized). `RepositoryModule` now switches to `FakeConnectionRequestRepository` behind `DemoModeSwitch`; the real one is reached through a new public `RealConnectionRequestRepository` qualifier in `DataModule` (the Impl is internal). `RepositoryModuleTest` case added. Coordinator moved the qualifier above `dataModule`'s KDoc after review.
