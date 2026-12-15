# Phase 30: Tasks

Module names differ from paths: `core/data` is `data`, `core/network` is `network`, `core/local` is `local`, `core/testing` is `testing`, `core/ui` is `ui`, and the features are `checkin-impl` and `events-impl`. Use `-p android --include-module=<name>`, not `-m`. On Windows the wrapper is `kotlin.bat`. Don't boot an emulator, run `./kotlin run` or use adb. Don't add comments or KDoc (see `.claude/rules/code-structure.md`). Copy uses the typographic apostrophe (’). Every new string goes in `core/ui/composeResources/values/strings.xml` with an accessor in `core/ui/src/resources/Android254Strings.kt`. ViewModel tests use `movingClock`, not a fixed clock (see phase 29's known issues), and `RecordingAnalytics` and `FakeConnectivityMonitor` from `core/testing`.

```
PR 1 (#103)   1. Contract ─> 2. Organiser role

PR 2 (#104)   3. Check-in module and key ─> 4. Scanner ViewModel ─> 5. Scanner and result sheets UI
                                                                 ─> 6. Scanner route ─> 7. Entry point on event detail

PR 3 (#105)   8. ManualCodeField in core/ui ─┐
              9. Manual code in the ViewModel ┴─> 10. Manual code on the screen

PR 4 (#106)   11. Retry, no double check-ins, offline ─> 12. Error and offline UI ─> 13. Analytics ─> 14. Final checks
```

## Pull requests

- One branch and one PR per sub-issue, in the order above. Each starts from `main` after the one before it is merged.
- Each PR has `Closes #<its issue>`. Before opening it, run `./kotlin test -p android`, `./kotlin build -m androidApp -p android` and `scripts/lint.sh`.
- #103 also needs the backend team's agreement. If that hasn't happened, PR 1 says `Part of #103` and the issue stays open.
- #106 closes only after the findings (scan-to-result time, low light, flaky Wi-Fi) are posted on the issue.

## Screenshots

No Maestro. After the last coding task of PRs 2, 3 and 4, stop and give the maintainer that PR's list with the launch command. The maintainer takes the shots on a real phone and shares the folder. The main session then views every image, compares it with Figma and lists what needs fixing. The PR is opened once they look right.

Take each shot in light and dark at normal font size. Take the ones marked (200%) again at 200% font, in light only. Name files like `scanner-light.png`. The demo ticket's QR reads `kke254:ticket:njeri-meetup-M4XK7Q`; show it from a second phone or print it.

Launch with `adb shell am start -S -n ke.kotlinke.android254/.MainActivity --ez demo true`.

| PR | Shot | How to get there |
|---|---|---|
| 2 | `event-detail-organiser` | Events → 23 January 2027 → the meetup |
| 2 | `scanner-permission` | Tap Check people in on a fresh install |
| 2 | `scanner` (200%) | Allow the camera |
| 2 | `result-checked-in` (200%) | Scan the demo ticket |
| 2 | `result-already` (200%) | Scan next, then scan it again |
| 2 | `result-not-on-list` (200%) | Scan any other QR code |
| 3 | `manual-code-empty` (200%) | Tap Type the code instead |
| 3 | `manual-code-full` | Type `M4XK7Q` |
| 4 | `scanner-offline` (200%) | Airplane mode on |
| 4 | `scanner-error` (200%) | Debug menu → fail network, then scan the demo ticket |

---

### Task 1: Contract
**Serves:** R1
**Files:** docs/api/contract.md (edit)

- [x] In Attendance, check each check-in row against `core/network/src/attendance/CheckInDtos.kt` and `CheckInApi.kt`; keep all four check-in endpoints marked Pending and fix any shape that differs from the DTOs.
- [x] In People, add `isOrganiser` to the `Member` example (`false`) and a line under it: "`isOrganiser`: whether the member can check people in at events. `false` when omitted."
- [x] Add a changelog entry dated 2026-12-15: check-in endpoints confirmed as Pending, served on fakes until the backend adds them; `Member` gains `isOrganiser`.
- [x] Check: read Attendance and People against the DTOs.
- [x] Commit: `docs: confirm the check-in contract and add Member.isOrganiser`

### Task 2: Organiser role
**Serves:** R2
**Files:** core/domain/src/people/Member.kt (edit), core/network/src/people/PeopleDtos.kt (edit), core/local/src/people/MemberEntity.kt (edit), core/local/src/database/Android254Database.kt (edit), core/data/src/people/PeopleMappers.kt (edit), core/testing/src/fixtures/PeopleFixtures.kt (edit), core/data/test/people/PeopleMappersTest.kt (edit), core/network/test/people/MembersApiContractTest.kt (edit), core/network/test/fixtures/PeopleFixtures.kt (edit)
**Pattern:** the `acceptsMentees` field, which takes the same path through every file listed

- [x] Add `val isOrganiser: Boolean = false` as the last property of `Member`, and an `@property` line in its existing KDoc.
- [x] Add `val isOrganiser: Boolean = false` to the member DTO and `isOrganiser` to `MemberEntity`; map it both ways in `PeopleMappers.kt`. Raise the database `version` from 4 to 5.
- [x] Set `isOrganiser = true` on `Fixtures.me` only.
- [x] Tests: a member payload without `isOrganiser` decodes to `false` and one with `true` decodes to `true` (`MembersApiContractTest`); DTO → entity → domain keeps `true` (`PeopleMappersTest`).
- [x] Check: `./kotlin test -p android --include-module=network --include-module=data --include-module=testing`
- [x] Commit: `feat(people): organiser role on the member profile`

### Task 3: Check-in module and key
**Serves:** R3, R4
**Files:** feature/checkin/checkin-api/module.yaml (new), feature/checkin/checkin-api/src/CheckInKeys.kt (new), feature/checkin/checkin-impl/module.yaml (new), feature/checkin/checkin-impl/src/CheckInModule.kt (new), project.yaml (edit), shared/module.yaml (edit), shared/src/di/AppModule.kt (edit), shared/src/navigation/AppKeys.kt (edit), shared/test/navigation/AppKeysTest.kt (edit)
**Pattern:** feature/events/events-api/src/EventsKeys.kt and feature/events/events-impl/module.yaml

- [x] Create `checkin-api` with `@Serializable data class CheckInKey(val eventId: String) : NavKey` (same shape as `TicketKey`), and `checkin-impl` depending on `checkin-api`, `core/ui`, `core/domain`, `core/navigation`, `core/platform` and the same Compose and Koin libraries as `events-impl`, with `core/testing` and coroutines-test for tests. Set the Koin compiler `moduleId` to `:feature:checkin:checkin-impl`.
- [x] Add an empty `val checkInModule = module { }` in `CheckInModule.kt`, include it in `appModule`, and add both modules to `project.yaml` and `shared/module.yaml`.
- [x] Register `CheckInKey` for saved state and name the screen `CheckIn` in `AppKeys.kt`.
- [x] Test in `AppKeysTest`: `CheckInKey` survives saved state and reports `CheckIn`.
- [x] Check: `./kotlin test -p android --include-module=shared`
- [x] Commit: `feat(checkin): add the check-in feature module and key`

### Task 4: Scanner ViewModel
**Serves:** R5, R4
**Files:** feature/checkin/checkin-impl/src/scanner/viewmodel/CheckInScannerUiState.kt (new), feature/checkin/checkin-impl/src/scanner/viewmodel/CheckInScannerViewModel.kt (new), feature/checkin/checkin-impl/src/CheckInModule.kt (edit), feature/checkin/checkin-impl/test/scanner/viewmodel/CheckInScannerViewModelTest.kt (new)
**Pattern:** feature/events/events-impl/src/ticket/viewmodel/TicketViewModel.kt

- [x] `sealed interface CheckInOutcome` in the UiState file: `CheckedIn(attendeeName, entryType: EntryType?)`, `AlreadyCheckedIn(attendeeName, firstCheckedInAt: Instant)`, `NotOnList(code)`, mapped from `CheckInResult`. `CheckInScannerUiState(eventTitle: String?, isChecking: Boolean, result: CheckInOutcome?)`, `sealed interface CheckInScannerEvent` with `QrScanned(payload)` and `ResultDismissed`, and an empty `sealed interface CheckInScannerEffect`.
- [x] `CheckInScannerViewModel(eventId: EventId, eventRepository, checkInRepository)` extends `Android254ViewModel`. It loads the event's title. `QrScanned` calls `checkIn(eventId, payload)` and sets `result`; it's ignored while `isChecking` or while `result` isn't null. `ResultDismissed` clears `result`.
- [x] Bind it in `checkInModule` with `viewModelOf(::CheckInScannerViewModel)`.
- [x] Tests on `FakeCheckInRepository` and `FakeEventRepository`, asserting state: the title loads; the demo QR gives `CheckedIn`; a second scan after dismissing gives `AlreadyCheckedIn`; an unknown payload gives `NotOnList`; a scan while a result is showing changes nothing.
- [x] Check: `./kotlin test -p android --include-module=checkin-impl`
- [x] Commit: `feat(checkin): scanner ViewModel`

### Task 5: Scanner and result sheets UI
**Serves:** R4, R5, NF1, NF3
**Files:** feature/checkin/checkin-impl/src/scanner/CheckInScannerContent.kt (new), feature/checkin/checkin-impl/src/scanner/CheckInResultSheet.kt (new), core/ui/composeResources/values/strings.xml (edit), core/ui/src/resources/Android254Strings.kt (edit)
**Pattern:** feature/events/events-impl/src/ticket/TicketContent.kt

- [x] `CheckInScannerContent(eventTitle, camera: CameraPanelState, isChecking, onBack, onAllowCamera, onTypeCode, viewfinder: @Composable () -> Unit)` in an `Android254Scaffold` with a top bar ("Check people in", event title below). `CameraPanelState` is `NeedsPermission`, `Denied` or `Ready`: `NeedsPermission` shows a `StateMessage` with "Allow camera"; `Denied` says the camera is off and to type the code instead; `Ready` shows the `viewfinder` slot with the hint "Point the camera at the ticket’s QR code". A "Type the code instead" text button sits below.
- [x] `CheckInResultSheetContent(result: CheckInOutcome, onScanNext)` built on `BottomSheetContent` with `primaryAction = BottomSheetAction("Scan next")`: "Checked in" with the name and the entry type when it isn't null; "Already checked in" with the name and "First checked in at <h:mm a>" in EAT; "Not on the list" with the code. Its title is the pane title so TalkBack announces it.
- [x] Previews at the bottom of each file: `@Android254ScreenPreviews` for the content in each camera state (a placeholder box for the viewfinder) and `@Android254ComponentPreviews` for the sheet with a `@PreviewParameter` over the three results.
- [x] Check: `./kotlin build -m androidApp -p android`, then look at the previews.
- [x] Commit: `feat(checkin): scanner screen and result sheets`

### Task 6: Scanner route
**Serves:** R4, R5
**Files:** feature/checkin/checkin-impl/src/scanner/CheckInScannerRoute.kt (new), feature/checkin/checkin-impl/src/CheckInModule.kt (edit), shared/test/AppModuleTest.kt (edit)
**Pattern:** feature/events/events-impl/src/ticket/TicketRoute.kt

- [x] `CheckInScannerRoute(key: CheckInKey, onBack)`: `val viewModel: CheckInScannerViewModel = koinViewModel { parametersOf(EventId(key.eventId)) }`, collects state, maps `rememberCameraPermission()` to `CameraPanelState`, passes `QrScanner(onScanned = { viewModel.onEvent(QrScanned(it)) })` as the viewfinder, and shows `CheckInResultSheetContent` in `Android254BottomSheet` while `result` isn't null, sending `ResultDismissed` on Scan next or dismiss.
- [x] Register the entry for `CheckInKey` in `checkInModule` the way `eventsModule` registers `TicketKey`.
- [x] Update `AppModuleTest` to expect 18 screens.
- [x] Check: `./kotlin test -p android --include-module=shared --include-module=checkin-impl` and `./kotlin build -m androidApp -p android`
- [x] Commit: `feat(checkin): open the scanner from its key`

### Task 7: Entry point on event detail
**Serves:** R3
**Files:** feature/events/events-impl/module.yaml (edit), feature/events/events-impl/src/detail/viewmodel/EventDetailUiState.kt (edit), feature/events/events-impl/src/detail/viewmodel/EventDetailViewModel.kt (edit), feature/events/events-impl/src/detail/EventDetailContent.kt (edit), feature/events/events-impl/src/detail/EventDetailRoute.kt (edit), feature/events/events-impl/test/detail/viewmodel/EventDetailViewModelTest.kt (edit), core/ui/composeResources/values/strings.xml (edit), core/ui/src/resources/Android254Strings.kt (edit)
**Pattern:** how `onShowTicket` reaches `TicketKey` in the same files

- [x] Add `//feature/checkin/checkin-api` to `events-impl`. Inject `MemberRepository`; add `canCheckIn: Boolean` to the UiState, true when `observeMe()` succeeds with `isOrganiser`, the event is `InPerson`, and it hasn't ended by the clock.
- [x] Add `CheckInClicked` / an `OpenCheckIn` effect; the route pushes `CheckInKey(eventId)`. Show an outlined "Check people in" button in `EventDetailContent` when `canCheckIn`, and add it to an existing preview state.
- [x] Tests: organiser + in-person upcoming event → `canCheckIn` true; not an organiser, an online event, or an ended event → false; `CheckInClicked` emits `OpenCheckIn`.
- [x] Check: `./kotlin test -p android --include-module=events-impl`
- [x] Commit: `feat(events): organisers open check-in from the event`

### Task 8: ManualCodeField in core/ui
**Serves:** R6, NF1
**Files:** core/ui/src/components/ManualCodeField.kt (new), core/ui/README.md (edit)
**Pattern:** core/ui/src/components/SearchField.kt

- [x] `ManualCodeField(value: String, onValueChange: (String) -> Unit, label: String, modifier, enabled = true, onDone: () -> Unit = {})`: a single-line field showing six character slots, monospace-styled from the theme's type roles, `KeyboardCapitalization.Characters`, `ImeAction.Done`. It filters to `[A-Za-z0-9]`, uppercases, and caps at six before calling `onValueChange`.
- [x] README entry with Use when / Don't use when / previews, as the other components have.
- [x] Previews with `@Android254ComponentPreviews`: empty, partial (`M4X`), full (`M4XK7Q`), disabled.
- [x] Check: `./kotlin build -m androidApp -p android`, then look at the previews.
- [x] Commit: `feat(ui): ManualCodeField`

### Task 9: Manual code in the ViewModel
**Serves:** R6
**Files:** feature/checkin/checkin-impl/src/scanner/viewmodel/CheckInScannerUiState.kt (edit), feature/checkin/checkin-impl/src/scanner/viewmodel/CheckInScannerViewModel.kt (edit), feature/checkin/checkin-impl/test/scanner/viewmodel/CheckInScannerViewModelTest.kt (edit)

- [x] Add `isManualEntryOpen`, `manualCode` and a derived `canSubmitCode` (six characters, not checking) to the state; events `TypeCodeClicked`, `ManualCodeChanged(value)` (filtered and uppercased, capped at six), `ManualCodeSubmitted`.
- [x] `ManualCodeSubmitted` checks in `manualCode` and shows the result like a scan; when the result is dismissed, `manualCode` is cleared.
- [x] Tests: `"m4x-k7q9"` becomes `"M4XK7Q"`; `canSubmitCode` is false at five characters and true at six; submitting `M4XK7Q` gives `CheckedIn`; an unknown six-character code gives `NotOnList`; the code is empty after dismissing.
- [x] Check: `./kotlin test -p android --include-module=checkin-impl`
- [x] Commit: `feat(checkin): manual code entry in the scanner ViewModel`

### Task 10: Manual code on the screen
**Serves:** R6, NF1
**Files:** feature/checkin/checkin-impl/src/scanner/CheckInScannerContent.kt (edit), feature/checkin/checkin-impl/src/scanner/CheckInScannerRoute.kt (edit), core/ui/composeResources/values/strings.xml (edit), core/ui/src/resources/Android254Strings.kt (edit)

- [x] When `isManualEntryOpen`, show a section under the camera panel with `ManualCodeField` (label "Ticket code") and a filled "Check in" button enabled by `canSubmitCode`; IME Done submits when enabled. "Type the code instead" opens it. It works in every camera state.
- [x] Add previews for manual entry empty and full.
- [x] Check: `./kotlin build -m androidApp -p android`, then look at the previews.
- [x] Commit: `feat(checkin): type a ticket code at the door`

### Task 11: Retry, no double check-ins, offline
**Serves:** R7, R8
**Files:** feature/checkin/checkin-impl/src/scanner/viewmodel/CheckInScannerUiState.kt (edit), feature/checkin/checkin-impl/src/scanner/viewmodel/CheckInScannerViewModel.kt (edit), feature/checkin/checkin-impl/test/scanner/viewmodel/CheckInScannerViewModelTest.kt (edit)
**Pattern:** the offline handling in feature/events/events-impl/src/ticket/viewmodel/TicketViewModel.kt

- [x] Add `failure: CheckInFailure?` (`Retryable`, `NotATicket`, `NotOrganiser`, `OnlineEvent`, `EventNotFound`) and `isOffline` to the state. Map `DomainError`: `Forbidden` → `NotOrganiser`, `Conflict` → `OnlineEvent`, `NotFound` → `EventNotFound`, `Validation` → `NotATicket`, anything else → `Retryable`. Add `RetryClicked`, which sends the same code again, and `FailureDismissed`.
- [x] Remember the clock time a failed attempt started, per code. If the retry for that code returns `AlreadyCheckedIn` with `firstCheckedInAt` at or after it, show `CheckInOutcome.CheckedIn(attendeeName, entryType = null)` instead.
- [x] Collect `ConnectivityMonitor`; while offline, `isOffline` is true, scans are ignored and `canSubmitCode` is false.
- [x] Tests with `FakeConditions` and `FakeConnectivityMonitor`: a scanned payload that isn't a ticket (e.g. `https://example.com`) gives `NotATicket`, not `Retryable` or a result; a network failure gives `Retryable`, and Retry after the network returns gives `CheckedIn`; a lost reply (first call lands, reported as failed) followed by Retry gives `CheckedIn`, not `AlreadyCheckedIn`; a non-organiser gets `NotOrganiser`; going offline sets `isOffline` and ignores a scan; coming back clears it.
- [x] Check: `./kotlin test -p android --include-module=checkin-impl`
- [x] Commit: `feat(checkin): retry without double check-ins, and an offline state`

### Task 12: Error and offline UI
**Serves:** R7, R8, NF1, NF2, NF3
**Files:** feature/checkin/checkin-impl/src/scanner/CheckInScannerContent.kt (edit), feature/checkin/checkin-impl/src/scanner/CheckInScannerRoute.kt (edit), core/ui/composeResources/values/strings.xml (edit), core/ui/src/resources/Android254Strings.kt (edit)

- [x] Show `failure` as a `StateMessage` over the camera panel: `Retryable` → "Couldn’t check them in" / "Check your connection and try again." with Retry; `NotOrganiser` → "You can’t check people in here" / "Only this event’s organisers can."; `OnlineEvent` → "This event is online" / "Online events have no door check-in."; `EventNotFound` → "Couldn’t find this event" / "Go back and open it again."; `NotATicket` → "This isn’t an Android254 ticket" / "Scan the QR code on the attendee’s ticket, or type their code." with "Scan next", which dismisses it and resumes scanning. Each but Retryable and NotATicket has only Close.
- [x] Show an offline note at the top while `isOffline`: "You’re offline. Check-ins need a connection." Announce it with a polite live region.
- [x] Add previews for each failure and for offline (screen annotations, so 200% font is covered).
- [x] Check: `./kotlin build -m androidApp -p android`, then look at the previews.
- [x] Commit: `feat(checkin): error and offline states`

### Task 13: Analytics
**Serves:** R9
**Files:** feature/checkin/checkin-impl/src/scanner/viewmodel/CheckInScannerViewModel.kt (edit), feature/checkin/checkin-impl/test/scanner/viewmodel/CheckInScannerViewModelTest.kt (edit)
**Pattern:** feature/jobs/jobs-impl/src/detail/JobDetailViewModel.kt

- [ ] Inject `Analytics` and `Clock`. When a check-in finishes, track `check_in_completed` with `method` (`scan` or `code`), `result` (`checked_in`, `already_checked_in`, `not_on_list`, `failed`) and `duration_ms` from the scan or submit to the result. Send no name or code.
- [ ] Tests with `RecordingAnalytics`: a scan that checks in records one event with `method=scan`, `result=checked_in` and a `duration_ms` key; a failed code records `method=code`, `result=failed`; properties never contain the code.
- [ ] Check: `./kotlin test -p android --include-module=checkin-impl`
- [ ] Commit: `feat(checkin): track check-in results and timing`

### Task 14: Final checks
**Serves:** NF1, NF2, NF4

- [ ] Run `./kotlin test -p android`, `./kotlin build -m androidApp -p android`, `scripts/lint.sh --format` and `scripts/lint.sh`. Fix any failures in this phase's files.
- [ ] Update `docs/requirements.md` and `docs/architecture.md` only if a task changed something they describe beyond this phase (they're promoted on archive otherwise).
- [ ] Write the walkthrough's How to verify, including the manual #106 checks: scan-to-result time on a low-end phone in dim light (target under 1.5 s), Wi-Fi off mid-scan then Retry, TalkBack through the scanner and each sheet, 200% font.
- [ ] Commit: `docs: phase 30 walkthrough`
