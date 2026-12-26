# Phase 39: Tasks

Branch: `feat/quick-connect` from `main`. One PR, `Closes #125` and `Closes #126`, `Part of #123`. Backend first (tasks 1–3), then the app data layer (4–5), the shared scanner pieces (6–7), the feature module (8–12), entry points (13) and checks (14).

```
1. Contract
└─> 2. DB: code lookup ──> 3. Function: by-code route
└─> 4. Domain and network ──> 5. Data and fakes
6. core/platform: camera openSettings ─┐
7. core/ui: ScannerViewfinder ─────────┤
8. feature/quickconnect module ────────┴─> 9. Scan VM ──> 10. Scan UI
                                         └─> 11. My code VM ──> 12. My code UI and QuickConnectRoute
                                                                  └─> 13. Entry points ──> 14. Phase checks
```

Strings go in `core/ui/src/commonMain/composeResources/values/strings.xml` with accessors in `core/ui/src/commonMain/kotlin/resources/Android254Strings.kt`, prefixed `QuickConnect`, in every UI task.

---

### Task 1: Contract: code lookup
**Serves:** R1
**Files:** docs/api/contract.md (edit)

- [x] Under Community → Connections (around line 598), add the row `GET /v1/members/by-code?qrPayload=` | **Token.** none | `{ "member": Member, "connection": ConnectionState }` | `VALIDATION_FAILED` (malformed payload or own code), `NOT_FOUND` (unknown or reset code, or a block between the two), `UNAUTHORIZED` | `ConnectionRepository.lookUpCode(qrPayload)`.
- [x] Add a short `MemberFound` example next to the `Connection` examples, using the existing `Member` example's fields (shortened) and `{ "type": "NOT_CONNECTED" }`.
- [x] Extend the "two ways to connect" note: a scan looks the code up first, then `POST /v1/me/connections` connects at once. In the Blocking paragraph, add the lookup to the list of places a block hides a member (`NOT_FOUND`).
- [x] Add a changelog entry at the top dated 2026-12-25.
- [x] Check: the row, example and changelog entry are there; `grep -n "by-code" docs/api/contract.md` lists at least three lines.
- [x] Commit: `docs(contract): look up a member code`

### Task 2: Database: code lookup
**Serves:** R1
**Files:** backend/supabase/migrations/20261225120000_connection_code_lookup.sql (new), backend/supabase/tests/connection_code_lookup_test.sql (new), backend/README.md (edit)
**Pattern:** backend/supabase/migrations/20261221130000_connections.sql (`connect_by_code`, lines ~109–135)

Read `backend/README.md` → "Making a change" first.

- [x] Function `public.look_up_member_code(p_payload text) returns uuid`, `security definer`, `set search_path = ''`: same member check, payload regex (`AN422`, detail `qrPayload`), unknown code (`P0002`) and own-code (`AN422`) errors as `connect_by_code`. When `public.is_blocked_between(auth.uid(), owner)` is true, raise `P0002`. Returns the owner's ID and changes nothing.
- [x] Revoke execute from `public, anon`, grant to `authenticated`, in the same migration.
- [x] Tests (pgTAP): owner returned for a valid code; malformed payload, own code, unknown code, reset (old) code and blocked pair each raise the expected error; anon can't execute; no row is added to `connections`.
- [x] Add a `backend/README.md` entry for the migration, in the style of the other entries.
- [x] Check: from `backend/`, `supabase db reset && supabase test db` (all files pass).
- [x] Commit: `feat(backend): look up a member code`

### Task 3: Function: by-code route
**Serves:** R1
**Files:** backend/supabase/functions/members/index.ts (edit), backend/supabase/functions/_shared/connections.ts (edit), backend/scripts/smoke.sh (edit)
**Pattern:** backend/supabase/functions/members/index.ts (the `GET /members/:memberId` handler)

- [x] Add `{ method: "GET", path: "/members/by-code", handler: lookUpMemberCode }` **before** `/members/:memberId`. It reads `qrPayload` from the query (missing → `VALIDATION_FAILED`), calls `look_up_member_code`, maps errors with `failOnConnection`, then loads the member the same way `GET /members/:memberId` does and the state the same way `GET /me/connections/:memberId` does (move that state lookup into `_shared/connections.ts` if it lives in `me/index.ts`, and use it from both).
- [x] Reply `200` with `{ member, connection }`.
- [x] Smoke cases: a seeded member's code returns that member with `NOT_CONNECTED`; own code → 422 `VALIDATION_FAILED`; `kke254:member:000000000000000000000000` → 404; `not-a-code` → 422; no token → 401; `GET /members/<uuid>` still works.
- [x] Check: `supabase functions serve` then `backend/scripts/smoke.sh` (all pass).
- [x] Commit: `feat(backend): by-code member lookup route`

### Task 4: Domain and network: lookUpCode
**Serves:** R2
**Files:** core/domain/src/commonMain/kotlin/community/models/MemberFoundDomain.kt (new), core/domain/src/commonMain/kotlin/repository/ConnectionRepository.kt (edit), core/network/src/commonMain/kotlin/community/ConnectionDtos.kt (edit), core/network/src/commonMain/kotlin/community/ConnectionsApi.kt (edit), core/network/src/commonTest/kotlin/community/ConnectionsApiContractTest.kt (edit), core/network/README.md (edit)
**Pattern:** `getConnection` in core/network/src/commonMain/kotlin/community/ConnectionsApi.kt

- [x] `data class MemberFoundDomain(val member: Member, val connection: ConnectionState)` in package `…core.domain.community.models`.
- [x] `suspend fun lookUpCode(qrPayload: String): DomainResult<MemberFoundDomain>` on `ConnectionRepository`, with a KDoc in the style of `connectByCode` (Returns: `Success`; `Failure` with `NotFound`, `Validation`, `Unauthorized` or `Network`; Guest: `Unauthorized`; online-only).
- [x] `@Serializable data class MemberFoundDto(val member: MemberDto, val connection: ConnectionStateDto)` and `suspend fun lookUpCode(qrPayload: String): NetworkResult<MemberFoundDto>` on `ConnectionsApi`, `GET members/by-code` with the `qrPayload` query parameter.
- [x] Contract test: decode the contract's `MemberFound` example; assert the request path and query, and that a 404 and a 422 map to the same `NetworkResult` failures as `connect`.
- [x] Add a stub `lookUpCode` returning `Failure(DomainError.Unknown)` to every other `ConnectionRepository` implementation so the build stays green (Task 5 replaces them). Add the method to `core/network/README.md`.
- [x] Check: `./gradlew :core:network:testAndroidHostTest :core:domain:testAndroidHostTest :core:data:compileAndroidMain :core:testing:compileAndroidMain` (quiet, grep for `e:` and `FAILED`).
- [x] Commit: `feat(network): look up a member code`

### Task 5: Data and fakes: lookUpCode
**Serves:** R2
**Files:** core/data/src/commonMain/kotlin/community/OfflineFirstConnectionRepository.kt (edit), core/data/src/commonMain/kotlin/community/ConnectionMappers.kt (edit), core/data/src/commonTest/kotlin/support/FakeConnectionsApi.kt (edit), core/data/src/commonTest/kotlin/community/OfflineFirstConnectionRepositoryTest.kt (edit), core/testing/src/commonMain/kotlin/fakes/FakeConnectionRepository.kt (edit), core/testing/src/commonTest/kotlin/fakes/FakeConnectionRepositoryTest.kt (edit), core/data/README.md (edit), core/testing/README.md (edit)
**Pattern:** `connectByCode` in core/data/src/commonMain/kotlin/community/OfflineFirstConnectionRepository.kt

- [x] `OfflineFirstConnectionRepository.lookUpCode`: calls the API, maps with a new `MemberFoundDto.toDomain()` in `ConnectionMappers.kt` (reuse the existing member and state mappers), maps errors as `connectByCode` does, writes nothing to Room.
- [x] `FakeConnectionsApi`: a settable `lookUpCode` result.
- [x] Data tests: success returns the member and state; 404 → `NotFound`; 422 → `Validation`; a network failure → `Network`; nothing is cached afterwards.
- [x] `FakeConnectionRepository.lookUpCode`: guest → `Unauthorized`; malformed → `Validation`; own code → `Validation`; a code in `memberCodes` → that member with `Connected` if connected, else `requestStates[id]` or `NotConnected`; unknown → `NotFound`; honours `conditions`. Tests for each. Document the demo member's code (from `Fixtures.memberCodes`) in `core/testing/README.md` so it can be printed for a device check.
- [x] Add the function to `core/data/README.md`.
- [x] Check: `./gradlew :core:data:testAndroidHostTest :core:testing:testAndroidHostTest`.
- [x] Commit: `feat(data): look up a member code`

### Task 6: core/platform: camera openSettings
**Serves:** R4, R11
**Files:** core/platform/src/commonMain/kotlin/permission/CameraPermission.kt (edit), core/platform/src/androidMain/kotlin/permission/CameraPermission.android.kt (edit), core/platform/src/iosMain/kotlin/permission/CameraPermission.ios.kt (edit), core/platform/src/androidHostTest/kotlin/permission/CameraPermissionTest.kt (edit), core/platform/README.md (edit)
**Pattern:** `openSettings()` in core/platform/src/androidMain/kotlin/permission/NotificationPermission.android.kt

- [x] Add `fun openSettings()` to `CameraPermissionState`. Android: start `Settings.ACTION_APPLICATION_DETAILS_SETTINGS` for the app's package (`FLAG_ACTIVITY_NEW_TASK` when the context isn't an Activity). iOS: does nothing.
- [x] Android: read the status again when the app resumes (as the notification permission does), so returning from settings updates it.
- [x] Add a `permanentlyDenied` flag (or equivalent) so callers can tell "ask again" from "open settings": true once a request has been answered with a refusal and `shouldShowRationale` is false. Test the pure decision function on its own in `CameraPermissionTest` (asked + no rationale → true; never asked → false; rationale → false).
- [x] Update the Camera permission section of `core/platform/README.md` (new function, flag, resume behaviour) in the same commit.
- [x] Check: `./gradlew :core:platform:testAndroidHostTest`.
- [x] Commit: `feat(platform): open camera settings`

### Task 7: core/ui: ScannerViewfinder
**Serves:** R5, R11
**Files:** core/ui/src/commonMain/kotlin/components/ScannerViewfinder.kt (new), core/ui/README.md (edit)
**Pattern:** core/ui/src/commonMain/kotlin/components/InlineNote.kt

Read `core/ui/README.md` first; check Figma `136:1976` (Camera frame inside Quick connect / Scan).

- [x] `@Composable fun ScannerViewfinder(hint: String, modifier: Modifier = Modifier, camera: @Composable () -> Unit)`: a `Box` filling `modifier` with a black background, `camera()` filling it behind, a 248dp square centred horizontally with four white L-shaped corner brackets (stroke and arm length from Figma, drawn with `drawBehind`), and `hint` centred below the square in white `bodyLarge`, 24dp from it.
- [x] Use theme roles and spacing tokens; the black and white are the camera surface, so add them as named extended colours if the theme lacks them (no raw hex in the composable).
- [x] Previews at the bottom with the component wrapper and grouped annotation: an empty camera slot, and a slot with a grey placeholder box. Check them in light, dark and 200%.
- [x] Add a `ScannerViewfinder` entry to `core/ui/README.md` (slot API, used by Quick connect and the check-in scanner) in the same commit.
- [x] Check: `./gradlew :core:ui:testAndroidHostTest :core:ui:compileAndroidMain`; look at the previews.
- [x] Commit: `feat(ui): scanner viewfinder`

### Task 8: feature/quickconnect module
**Serves:** R3
**Files:** feature/quickconnect/quickconnect-api/build.gradle.kts (new), feature/quickconnect/quickconnect-api/src/commonMain/kotlin/QuickConnectKeys.kt (new), feature/quickconnect/quickconnect-impl/build.gradle.kts (new), feature/quickconnect/quickconnect-impl/src/commonMain/kotlin/QuickConnectModule.kt (new), feature/quickconnect/quickconnect-impl/src/commonMain/kotlin/QuickConnectRoute.kt (new), settings.gradle.kts (edit), shared/build.gradle.kts (edit), shared/src/commonMain/kotlin/di/AppModule.kt (edit), shared/src/commonMain/kotlin/navigation/AppKeys.kt (edit), shared/src/commonTest/kotlin/AppModuleTest.kt (edit)
**Pattern:** feature/notifications (both modules) and feature/people/people-api/src/commonMain/kotlin/PeopleKeys.kt

- [x] `@Serializable data class QuickConnectKey(val source: QuickConnectSource) : NavKey` with `enum class QuickConnectSource { People, Home }` (both `@Serializable`), and `quickConnectKeyRegistration` registering it, in package `…feature.quickconnect.api`.
- [x] `quickconnect-impl` depends on `quickconnect-api`, `people-api` and `community-api`. `quickConnectModule` registers `navigation<QuickConnectKey> { key -> QuickConnectRoute(key.source) }` and `navKeys("quickconnect", quickConnectKeyRegistration)`.
- [x] `QuickConnectRoute(source)` for now shows an `Android254Scaffold` with the top bar (× closes via `LocalNavigator.current.pop()` or the project's back call, title "Quick connect"). Tasks 10 and 12 fill it.
- [x] Wire both modules into `settings.gradle.kts` and `shared/build.gradle.kts`, include `quickConnectModule` in `AppModule.kt`, add a title in `AppKeys.kt`, and update the counts in `AppModuleTest`.
- [x] Check: `./gradlew :shared:testAndroidHostTest :androidApp:assembleStagingDebug` (quiet, grep for `e:` and `FAILED`).
- [x] Commit: `feat(quickconnect): add the feature module`

### Task 9: Scan ViewModel
**Serves:** R5, R6, R7, R10
**Files:** feature/quickconnect/quickconnect-impl/src/commonMain/kotlin/scan/viewmodel/ScanUiState.kt (new), feature/quickconnect/quickconnect-impl/src/commonMain/kotlin/scan/viewmodel/ScanViewModel.kt (new), feature/quickconnect/quickconnect-impl/src/commonTest/kotlin/scan/viewmodel/ScanViewModelTest.kt (new), feature/quickconnect/quickconnect-impl/src/commonMain/kotlin/QuickConnectModule.kt (edit)
**Pattern:** feature/people/people-impl/src/commonMain/kotlin/connectionrequests/viewmodel/ConnectionRequestsViewModel.kt and its test

Heavy task (6+ tests): run the implementer on Sonnet.

- [x] `ScanUiState(guest: Boolean, sheet: ScanSheet)`, where `sealed interface ScanSheet { None; MemberFound(member: Member, sharedTopics: List<Topic>, alreadyConnected: Boolean, connecting: Boolean); FirstConnection(member: Member) }`. `sealed interface ScanEvent { Scanned(payload); ConnectTapped; DismissSheet; ScanAnother; ViewProfile; FindByName }`. `sealed interface ScanEffect { ShowToast(kind: ScanToast, name: String? = null, memberId: MemberId? = null); OpenProfile(memberId); OpenPeople }`, with `enum class ScanToast { NotAMemberCode, OwnCode, NetworkError, Connected }`.
- [x] `ScanViewModel(connections: ConnectionRepository, members: MemberRepository, auth: AuthRepository, openCommunityTab: OpenCommunityTab, analytics: Analytics, source: QuickConnectSource)` extends `Android254ViewModel`. Guest comes from `auth` as in `MemberProfileViewModel`. `Scanned` ignores payloads while a sheet is open or a call is running; a payload without the `kke254:member:` prefix sends `NotAMemberCode` with no lookup; otherwise `lookUpCode` → `MemberFound` with `sharedTopics(member, myTopics)` from `members.observeMe()`; `NotFound` → `NotAMemberCode`, `Validation` → `OwnCode`, `Network`/other → `NetworkError`.
- [x] `ConnectTapped` → `connecting = true`, `connectByCode(payload)`. On success or `Conflict`: read `connections.observeNetwork()` once; count 1 → `FirstConnection`, else sheet `None` and `ShowToast(Connected, fullName, memberId)`. On failure: `connecting = false`, `NetworkError`. `DismissSheet`/`ScanAnother` → `None`. `ViewProfile` → `OpenProfile`. `FindByName` → `openCommunityTab(CommunityTabOrder.PEOPLE)` then `OpenPeople`. Track R10's events (`quick_connect_opened` once on init with `source`).
- [x] Register with `viewModel { params -> ScanViewModel(…, params.get()) }` in `QuickConnectModule`, with the one-line comment why a lambda is needed.
- [x] Tests on `FakeConnectionRepository`, `FakeMemberRepository`, `FakeAuthRepository` and `RecordingAnalytics`, asserting emitted state and effects: member code → `MemberFound` with shared topics; already connected → `alreadyConnected = true`; non-member payload → `NotAMemberCode` and no sheet; unknown code → `NotAMemberCode`; own code → `OwnCode`; network failure → `NetworkError`; second scan while the sheet is open is ignored; connect with count 1 → `FirstConnection`; connect with count > 1 → `Connected` toast and no sheet; network count failing → `Connected` toast; connect failing → sheet stays with `connecting = false`; `DismissSheet` → `None`; `FindByName` → `OpenPeople`; tracked events.
- [x] Check: `./gradlew :feature:quickconnect:quickconnect-impl:testAndroidHostTest`.
- [x] Commit: `feat(quickconnect): scan view model`

### Task 10: Scan UI
**Serves:** R4, R5, R6, R7, NF1
**Files:** feature/quickconnect/quickconnect-impl/src/commonMain/kotlin/scan/ScanRoute.kt (new), feature/quickconnect/quickconnect-impl/src/commonMain/kotlin/scan/ScanContent.kt (new), feature/quickconnect/quickconnect-impl/src/commonMain/kotlin/scan/MemberFoundSheet.kt (new), feature/quickconnect/quickconnect-impl/src/commonMain/kotlin/scan/FirstConnectionSheet.kt (new), core/ui/src/commonMain/composeResources/values/strings.xml (edit), core/ui/src/commonMain/kotlin/resources/Android254Strings.kt (edit)
**Pattern:** feature/people/people-impl/src/commonMain/kotlin/connect/ConnectRequestSheet.kt (sheet) and feature/people/people-impl/src/commonMain/kotlin/connectionrequests/ConnectionRequestsRoute.kt (effects and toasts)

Heavy task (4 new files): run the implementer on Sonnet. Read `core/ui/README.md` and `core/platform/README.md` first. Figma: `136:1950`, `136:1989`, `136:2089`, `151:11471`, `136:2141`, `136:2186`.

- [x] `ScanContent(guest, permission: ScanPermission, onAllowCamera, onOpenSettings, onShowMyCode, onFindByName, camera: @Composable () -> Unit)` where `enum class ScanPermission { Granted, Ask, OpenSettings, Unavailable }`: Granted → `ScannerViewfinder` with the hint, then the `InlineNote` and the "Find by name or handle" text button with a search icon; Ask/OpenSettings → `StateMessage` (scan icon, R4 copy) with Allow camera / Open settings, Show my code instead, and Find by name or handle; guest → the R3 `StateMessage`. Unavailable (iOS) shows the viewfinder; `QrScanner` shows its own message there.
- [x] `MemberFoundSheet(sheet: ScanSheet.MemberFound, onConnect, onDismiss, onViewProfile)` on `Android254BottomSheet`/`BottomSheetContent`: title "Member found" with ×, avatar, name, headline, tags line, "N topics in common" with chips, the R5 note, and Not now + "Connect with <first name>" (progress while `connecting`, not dismissable), or the already-connected variant. `FirstConnectionSheet(member, onScanAnother, onViewProfile, onDismiss)` on `CelebrationSheet` with R6's copy.
- [x] `ScanRoute(onShowMyCode)`: `koinViewModel { parametersOf(source) }` as a local; `rememberCameraPermission()` mapped to `ScanPermission`; `QrScanner(onScanned = { viewModel.onEvent(ScanEvent.Scanned(it)) })` as the camera slot; effects → toasts (`Error` tone for NotAMemberCode and NetworkError, `Info` for OwnCode, `Celebrate` with a View action for Connected), `navigator.push(MemberProfileKey(id))`, and for `OpenPeople` pop Quick connect and select the Community tab as `HomeRoute` does for `OpenTab`.
- [x] Add every string from R4–R7 to `strings.xml` and `Android254Strings.kt`.
- [x] Previews at the bottom with the screen and component wrappers and grouped annotations, using `@PreviewParameter` providers: `ScanContent` granted (grey placeholder camera), ask, open settings, guest; `MemberFoundSheet` with topics, no topics, already connected, connecting; `FirstConnectionSheet`.
- [x] Check: `./gradlew :feature:quickconnect:quickconnect-impl:testAndroidHostTest :feature:quickconnect:quickconnect-impl:compileAndroidMain`; look at the previews against the Figma frames.
- [x] Commit: `feat(quickconnect): scan screen and member found sheet`

### Task 11: My code ViewModel
**Serves:** R8, R9, R10
**Files:** feature/quickconnect/quickconnect-impl/src/commonMain/kotlin/mycode/viewmodel/MyCodeUiState.kt (new), feature/quickconnect/quickconnect-impl/src/commonMain/kotlin/mycode/viewmodel/MyCodeViewModel.kt (new), feature/quickconnect/quickconnect-impl/src/commonTest/kotlin/mycode/viewmodel/MyCodeViewModelTest.kt (new), feature/quickconnect/quickconnect-impl/src/commonMain/kotlin/QuickConnectModule.kt (edit)
**Pattern:** feature/people/people-impl/src/commonMain/kotlin/connectionrequests/viewmodel/ConnectionRequestsViewModel.kt and its test

- [x] `MyCodeUiState(code: MyCode, confirmingReset: Boolean, resetting: Boolean)` with `sealed interface MyCode { Loading; Error; Ready(payload: String, name: String, handle: String, location: String?) }`. `sealed interface MyCodeEvent { Retry; ShareTapped; ResetTapped; ConfirmReset; CancelReset }`. `sealed interface MyCodeEffect { ShowToast(kind: MyCodeToast) }`, `enum class MyCodeToast { Reset, ResetFailed }`.
- [x] `MyCodeViewModel(connections, members, shareService: ShareService, analytics)`: combines `observeMyCode()` and `observeMe()` into `Ready` (`Error` when the code fails with nothing cached); `Retry` resubscribes. `ShareTapped` → `shareService.shareText("Connect with me on Android254: @<handle>")` (template from strings via a labels event if the project resolves strings that way, as `PeopleLabels` does) and `quick_connect_code_shared`. `ResetTapped` → `confirmingReset = true`; `CancelReset` → false; `ConfirmReset` → `resetMyCode()`: success → new payload in `Ready`, `Reset` toast, `quick_connect_code_reset`; failure → old payload kept, `ResetFailed`.
- [x] Register with `viewModelOf(::MyCodeViewModel)`.
- [x] Tests on `FakeConnectionRepository`, `FakeMemberRepository`, `FakeShareService` and `RecordingAnalytics`: ready state with name, handle and location; location null when unset; error then Retry → ready; share text recorded by `FakeShareService`; reset shows the dialog, confirm replaces the payload and emits `Reset`; failed reset keeps the payload and emits `ResetFailed`; cancel closes the dialog; tracked events.
- [x] Check: `./gradlew :feature:quickconnect:quickconnect-impl:testAndroidHostTest`.
- [x] Commit: `feat(quickconnect): my code view model`

### Task 12: My code UI and QuickConnectRoute
**Serves:** R3, R8, R9, NF1
**Files:** feature/quickconnect/quickconnect-impl/src/commonMain/kotlin/mycode/MyCodeRoute.kt (new), feature/quickconnect/quickconnect-impl/src/commonMain/kotlin/mycode/MyCodeContent.kt (new), feature/quickconnect/quickconnect-impl/src/commonMain/kotlin/QuickConnectRoute.kt (edit), feature/quickconnect/quickconnect-impl/src/commonMain/kotlin/QuickConnectContent.kt (new), core/ui/src/commonMain/composeResources/values/strings.xml (edit), core/ui/src/commonMain/kotlin/resources/Android254Strings.kt (edit)
**Pattern:** feature/people/people-impl/src/commonMain/kotlin/connectionrequests/ConnectionRequestsContent.kt

Read `core/ui/README.md` and `core/platform/README.md` first. Figma: `136:2236`, `136:2283`, `138:9880`, and the top bar and switch in `136:1950`.

- [x] `MyCodeContent(state, onEvent)`: the card (`Card` with `QrCode(payload, …)` on the `qrPlate` padding as `TicketCard` does, name in `titleLarge`, "@handle · location"), the hint, Share my code (tonal button with share icon), Reset my code (text button). No Copy profile link. Loading → skeleton card; Error → `StateMessage` with Try again. `confirmingReset` → `ConfirmDialog` with R9's copy and the destructive confirm.
- [x] `MyCodeRoute()`: local `koinViewModel()`, effects → toasts (`Info` for Reset, `Error` for ResetFailed).
- [x] `QuickConnectContent(selected: QuickConnectView, onSelect, onClose, scan: @Composable () -> Unit, myCode: @Composable () -> Unit)`: `Android254Scaffold` with the top bar (×, "Quick connect") and the `SegmentedButton` Scan / My code under it, then the selected slot. `QuickConnectRoute(source)` keeps `selected` in `rememberSaveable` (starts on Scan) and passes `ScanRoute(onShowMyCode = { selected = MyCode })` and `MyCodeRoute()`.
- [x] Add R8 and R9 strings to `strings.xml` and `Android254Strings.kt`.
- [x] Previews at the bottom with the screen wrapper and grouped annotations: `MyCodeContent` ready, loading, error, reset dialog (provider); `QuickConnectContent` on each view with placeholder slots.
- [x] Check: `./gradlew :feature:quickconnect:quickconnect-impl:testAndroidHostTest :feature:quickconnect:quickconnect-impl:compileAndroidMain`; look at the previews against Figma, light and dark.
- [x] Commit: `feat(quickconnect): my code view and the quick connect screen`

### Task 13: Entry points
**Serves:** R3, R10
**Files:** feature/people/people-impl/src/commonMain/kotlin/network/DeveloperNetworkContent.kt (edit), feature/people/people-impl/src/commonMain/kotlin/network/DeveloperNetworkUiState.kt (edit), feature/people/people-impl/src/commonMain/kotlin/network/DeveloperNetworkViewModel.kt (edit), feature/people/people-impl/src/commonMain/kotlin/network/DeveloperNetworkRoute.kt (edit), feature/people/people-impl/src/commonTest/kotlin/network/DeveloperNetworkViewModelTest.kt (edit), feature/people/people-impl/build.gradle.kts (edit), feature/home/home-impl/src/commonMain/kotlin/home/viewmodel/HomeUiState.kt (edit), feature/home/home-impl/src/commonMain/kotlin/home/viewmodel/HomeViewModel.kt (edit), feature/home/home-impl/src/commonTest/kotlin/home/viewmodel/HomeViewModelTest.kt (edit), feature/home/home-impl/build.gradle.kts (edit)
**Pattern:** the `OpenConnectionRequests` effect in DeveloperNetworkViewModel and DeveloperNetworkRoute

- [x] People: put the search field and a scan `IconButton` (QR scanner icon, content description "Quick connect") in a `Row`, the field taking the remaining width. New `DeveloperNetworkEvent.QuickConnectTapped`: a guest gets `SignInToConnect`, a member gets `DeveloperNetworkEffect.OpenQuickConnect`, which the route pushes as `QuickConnectKey(QuickConnectSource.People)`. Add `quickconnect-api` to people-impl.
- [x] Home: `HomeEvent.QuickConnectClicked` sends `HomeEffect.Navigate(QuickConnectKey(QuickConnectSource.Home))` (or the existing push effect `HomeRoute` handles) instead of opening the Community tab. Add `quickconnect-api` to home-impl.
- [x] Tests: `DeveloperNetworkViewModelTest` asserts `OpenQuickConnect` for a member and `SignInToConnect` for a guest; `HomeViewModelTest` asserts the Quick connect key effect.
- [x] Update the People previews so the scan button shows.
- [x] Check: `./gradlew :feature:people:people-impl:testAndroidHostTest :feature:home:home-impl:testAndroidHostTest`.
- [x] Commit: `feat(people): open quick connect from people and home`

### Task 14: Phase checks
**Serves:** NF1, NF2, NF4, R11
**Files:** docs/requirements.md (edit), README.md (edit), .spec/ongoing/phase30-checkin-scanner/walkthrough.md (edit)

- [x] `scripts/lint.sh --format`, then `scripts/lint.sh`, `./gradlew :androidApp:assembleStagingDebug` and the Android tests for every touched module (core network, data, testing, platform, ui; quickconnect-impl, people-impl, home-impl; shared). Report failures only.
- [x] In `README.md` → Quick connect, note that Copy profile link and sponsor booths wait. In `docs/requirements.md`, add the lookup to Connections and a Quick connect entry (scan, member found, first connection, my code, reset).
- [x] In phase 30's walkthrough "Current state", add: reuse `ScannerViewfinder` (`core/ui`) and `CameraPermissionState.openSettings()` from phase 39; update tasks 3+ before resuming.
- [x] Log iOS as deferred and NF3 (device screenshots) as waiting for the user in the walkthrough.
- [x] Check: all commands above pass.
- [x] Commit: `docs: phase 39 checks and requirements`

### Task 15: Preview check against Figma
**Serves:** NF1, NF2
**Files:** feature/quickconnect/quickconnect-impl/src/commonMain/kotlin/scan/MemberFoundSheet.kt (edit), feature/quickconnect/quickconnect-impl/src/commonMain/kotlin/scan/ScanContent.kt (edit), core/ui/src/commonMain/kotlin/components/BottomSheet.kt (edit), core/ui/README.md (edit)
**Pattern:** the `render-previews` skill

Previews rendered on 2026-12-26 differ from Figma:
- [x] Sheet action rows truncate long labels ("Connect wi…", "Scan anot…", "View Wanji…"; worse at 200%): both buttons take `weight(1f)`. Size buttons to their labels as Figma does (the primary wider), and stack them full-width when they don't fit on one line. Fix it in `core/ui` `BottomSheet` (used by `CelebrationSheet`) and in `MemberFoundSheet`'s own row; update `core/ui/README.md`.
- [x] `MemberFoundSheet` matches Figma `136:1989`: centred column with the large avatar on top, name in a large title, headline, tags as a tinted pill with the lightning icon (reuse an existing `core/ui` badge/pill if one fits), "N topics in common" centred over filled (tonal) topic chips, centred note.
- [x] Already connected: hide the "You'll both see each other…" line.
- [x] Camera permission (Ask / OpenSettings): "Show my code instead" and "Find by name or handle" sit right under the primary button, as in Figma `136:2186`, not pinned to the bottom.
- [x] Render again with the `render-previews` skill (light, dark, 200%) and compare with Figma.
- [x] Check: `./gradlew :core:ui:testAndroidHostTest :feature:quickconnect:quickconnect-impl:testAndroidHostTest :feature:quickconnect:quickconnect-impl:compileAndroidMain`, `scripts/lint.sh`.
- [x] Commit: `fix(quickconnect): match the scan sheets to Figma`

### Task 16: Maestro tests
**Serves:** NF3
**Files:** .maestro/tests/quickconnect/*.yaml (new), .maestro/tests/config.yaml (edit), .maestro/flows/quick-connect.yaml (new)
**Pattern:** .maestro/tests/people/ (feature tests) and .maestro/flows/ (screenshot flows); the `device-screenshots` skill

- [x] Feature tests (assertions, no screenshots): open Quick connect from People and from Home; close with ×; switch to My code and back; My code shows name and handle; Reset my code → dialog → Cancel closes it; Reset code shows the toast; Find by name or handle lands on People. Camera scanning can't be automated, so Member found and first connection stay on previews.
- [x] Add `quickconnect/*.yaml` to `.maestro/tests/config.yaml`.
- [x] Screenshot flow `quick-connect.yaml`: Scan (camera permission state), My code, Reset confirm.
- [x] Check: `cd .maestro && maestro check-syntax <file>` for each new file. Running on the phone waits for the user's OK.
- [x] Commit: `test(quickconnect): maestro tests and screenshot flow`

---

Added 2026-12-26: optimistic, offline-queued connection requests (R12). Tasks 17–19 build it; 20–21 repeat the preview check and Maestro tests for what it changes.

### Task 17: core/local: queued connection requests
**Serves:** R12
**Files:** core/local/src/commonMain/kotlin/community/PendingConnectionRequestEntity.kt (new), core/local/src/commonMain/kotlin/community/ConnectionDao.kt (edit) or a new PendingConnectionRequestDao.kt, core/local/src/commonMain/kotlin/database/Android254Database.kt (edit), core/local tests, core/local/README.md (edit)
**Pattern:** `TalkSubmissionEntity`'s `pendingOp` / `idempotencyKey` and its DAO

- [ ] `PendingConnectionRequestEntity(memberId: String @PrimaryKey, note: String?, idempotencyKey: String, queuedAt: Instant)`.
- [ ] DAO: insert (replace), delete by member, delete all, get all, observe all, observe one by member.
- [ ] Register the entity and bump the database version (7 → 8; the database uses destructive migration).
- [ ] Tests for the DAO in the style of the existing core/local tests; README entry.
- [ ] Check: `./gradlew :core:local:testAndroidHostTest`.
- [ ] Commit: `feat(local): store queued connection requests`

### Task 18: core/data: optimistic send, outbox and reads
**Serves:** R12
**Files:** core/domain/src/commonMain/kotlin/connectionrequests/ConnectionRequestRepository.kt (edit, KDoc), core/data/src/commonMain/kotlin/connectionrequests/ConnectionRequestRepositoryImpl.kt (edit), core/data/src/commonMain/kotlin/community/OfflineFirstConnectionRepository.kt (edit), core/data/src/commonMain/kotlin/di/DataModule.kt (edit), core/data tests, core/testing/src/commonMain/kotlin/fakes/FakeConnectionRequestRepository.kt (edit if its behaviour must match), core/data/README.md (edit)
**Pattern:** `OfflineFirstTalkSubmissionRepository` (`write(WriteStrategy.OfflineFirst, …)`, `resendWrite`, `Resendable`) and its tests

Heavy task: run the implementer on Sonnet.

- [ ] `send`: guest → `Unauthorized`, nothing stored. Otherwise `write(WriteStrategy.OfflineFirst)`: store the pending row (new key), push with it. `Synced` → delete the row, apply the reply as today (`RequestSent` → `sentCount + 1`; `Connected` → as today). `Pending` → keep the row, return `Success(RequestSent)`. `NeedsAttention` on the first try → delete the row, return the `Failure` as today.
- [ ] `ConnectionRequestRepositoryImpl` implements `Resendable`: each pending row goes through `resendWrite` with its stored key; `Synced` → delete and apply; `Pending` → keep; a permanent failure → delete silently. Bind it with `single<Resendable> { get<ConnectionRequestRepositoryImpl>() }` beside the talk submissions one, so `ResendRunner(getAll())` picks it up.
- [ ] Reads: `observeRequests().sentCount` adds the queued rows; `observeConnectionState(memberId)` emits `RequestSent` while a row is queued for that member (a fetched `NotConnected` doesn't override it).
- [ ] `withdraw` of a queued member deletes the row and returns `Success(true)` with no call. `clearHeldRequests` and `dropRequestsWith` also delete queued rows.
- [ ] Update `send`'s KDoc (offline: queued, returns `RequestSent`; a queued request refused later is dropped silently) and `withdraw`'s.
- [ ] Tests per R12's Check, on fakes, asserting results (returned values, emitted state, stored rows), not calls.
- [ ] Check: `./gradlew :core:data:testAndroidHostTest :core:testing:testAndroidHostTest :shared:testAndroidHostTest`.
- [ ] Commit: `feat(data): queue connection requests offline`

### Task 19: People: optimistic connect in the UI
**Serves:** R12
**Files:** feature/people/people-impl/src/commonMain/kotlin/profile/MemberProfileViewModel.kt (edit if needed), feature/people/people-impl/src/commonMain/kotlin/network/DeveloperNetworkViewModel.kt (edit if needed), their tests (edit)
**Pattern:** the existing send handling in both ViewModels

- [ ] Offline, Send closes the sheet and the profile / suggestion shows "Requested" right away (the repository now returns `Success(RequestSent)`). Remove any offline-only error path that can no longer happen; keep the first-try failure handling.
- [ ] Tests: with the fake set to queue (offline), send → sheet closed, state Requested; withdraw of a queued request → Connect again.
- [ ] Check: `./gradlew :feature:people:people-impl:testAndroidHostTest`.
- [ ] Commit: `feat(people): optimistic connection requests`

### Task 20: Preview check (requests)
**Serves:** NF1
**Pattern:** the `render-previews` skill

- [ ] Render any preview whose state changed in tasks 18–19 (profile connect button, suggestion card, connect request sheet), light, dark, 200%; show them beside Figma in chat; fix differences. If no preview changed, note that and skip.
- [ ] Commit: `fix(people): match request previews to Figma` (only if something changed)

### Task 21: Maestro: offline request
**Serves:** R12, NF3
**Files:** .maestro/tests/people/offline-connect.yaml (new)
**Pattern:** .maestro/tests/people/profile-connect-remove.yaml

- [ ] Feature test: with airplane mode on (`setAirplaneMode: enabled`), open a member, Connect, Send → "Requested" shows; turn airplane mode off; reopen the profile → still "Requested". Turn airplane mode off in every exit path.
- [ ] Check: `maestro check-syntax`; running on the phone waits for the user's OK.
- [ ] Commit: `test(people): offline connection request`
