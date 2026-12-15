# Phase 30: Walkthrough

## Summary

- The check-in part of the API contract is confirmed: the four check-in endpoints stay Pending, and the app will run on fake data until the backend serves them.
- Members now carry an organiser flag (`isOrganiser`) from the API through the offline cache to the app. It decides who will see "Check people in". The demo member is an organiser.
- Real members read `false` until the backend sends the field.
- A new check-in feature module is set up, with its screen key saved across process death and reported to analytics as `CheckIn`. Its scanner logic is in place: a scan checks the ticket in and gives Checked in, Already checked in or Not on the list, and further scans are ignored while a result is showing. The scanner screen and the three result sheets are drawn, with previews for each camera state (camera permission needed, denied, ready) and each result. The screen now runs for real: it asks for the camera, scans with the phone's camera, and shows each result in a bottom sheet with "Scan next". It isn't linked from anywhere in the app until the next task.

## Needs your decision

1. The backend team hasn't agreed the check-in section yet (#103).
   Suggested: open PR 1 with `Part of #103` and close the issue once they agree.
2. Scanner copy was drafted without Figma: the permission body "The camera reads each ticket’s QR code at the door.", the denied body "Turn it on in your phone’s settings, or type the ticket’s code instead.", Not on the list "No ticket for this event matches <code>.", and "Checking the ticket…".
   Suggested: compare with the Figma frames when the PR 2 screenshots are reviewed.
3. The event's title sits as a small line under the top bar, because the top bar has no subtitle slot. The camera prompts use the QR scanner icon, as there's no camera icon.
   Suggested: check both against Figma with the screenshots.
4. Nobody has looked at the new scanner and result-sheet previews yet.
   Suggested: open them in light, dark and 200% font before PR 2.

## Deviations from spec

None

## Test it yourself

1. Open `docs/api/contract.md` → Attendance. The four check-in endpoints (`check-ins`, `check-ins/undo`, `check-in-summary`, `check-ins/recent`) are marked Pending.
2. In the same file, open People. The `Member` example ends with `"isOrganiser": false`, with a line explaining it.
3. Update the app over an earlier build and sign in. The app opens normally: the local cache is cleared once because its database version went up.

## Evidence

Full check, before each code PR: `./kotlin test -p android && ./kotlin build -m androidApp -p android && scripts/lint.sh --format && scripts/lint.sh`.

| Area | Where | What it covers |
|---|---|---|
| Contract | `docs/api/contract.md` | Attendance read against `core/network/src/attendance/CheckInDtos.kt` and `CheckInApi.kt` |
| Check-in key | `shared` → `AppKeysTest`, `AppModuleTest` | `CheckInKey` survives saved state, reports `CheckIn`, and is one of the app's 18 screens |
| Scanner logic | `checkin-impl` → `CheckInScannerViewModelTest` | Event title, the three results, a second scan after dismissing, and scans ignored while a result shows |
| Scanner UI | `checkin-impl` → `CheckInScannerContent.kt`, `CheckInResultSheet.kt` previews | Each camera state and each result, light, dark and 200% font |
| Organiser flag | `network` → `MembersApiContractTest`; `data` → `PeopleMappersTest` | A payload without `isOrganiser` reads `false`, with `true` reads `true`, and `true` survives the Room cache |

---

*Below this line is for agents.*

## Current state

- PR 1 (#103) merged as #221. Tasks 3–6 done on branch `feat/checkin-scanner` (PR 2, #104).
- Next: Task 7 (entry point on event detail), then PR 2's screenshots and full check.
- Known issues: iOS can't be built here. `kotlin.bat build` has no quiet flag, so send its output to a log. `kotlin.bat test` can print its JUnit summary and then never exit: run it with a timeout, read the summary, and stop only the process you started. ViewModel tests with a fixed clock can hang once event-day mode is on: use `movingClock`.

## Changes by task

### Task 1: Contract
- `docs/api/contract.md`: the four check-in rows checked against the DTOs and kept Pending; `"isOrganiser": false` and an explaining line added to the People `Member` example; a 2026-12-15 changelog entry.
- Implementer note: the KDoc on `CheckInSummaryDto` says the contract doesn't cover a nullable `capacity`, but it does. The comment is stale.
- Reviewer note: the changelog's "which lets a member check people in at events" is slightly loose, since only organisers can.

### Task 2: Organiser role
- `Member.isOrganiser` (default `false`) through `PeopleDtos.kt`, `MemberEntity`, `PeopleMappers.kt` and the fixtures (`Fixtures.me` only is an organiser). Database version 4 → 5; the destructive fallback clears the cache, so no migration.
- Tests: `MembersApiContractTest` (field missing → false, `true` → true) and a `PeopleMappersTest` round trip through Room.
- `ViewerDataCleanerImplTest` and `MemberDaoTest` also changed, as they build `MemberEntity` directly. They weren't in the task's list.
- The Haiku implementer ran out of turns before reporting. Escalated to Sonnet, which kept its work, removed one added KDoc and ran the check (341 tests pass in `network`, `data`, `testing`).

### Task 3: Check-in module and key
- New `feature/checkin/checkin-api` (`CheckInKey(eventId)`) and `checkin-impl` (`checkInModule`), added to `project.yaml`, `shared/module.yaml` and `appModule`. `CheckInKey` is registered in `AppKeys.kt` with screen name `CheckIn`.
- `checkInModule` isn't empty: it holds `navKeys("checkin", checkInKeyRegistration)`, as `eventsModule` does, so the key is saved across process death.
- Implemented on Sonnet from the start (4 new files).
- Reviewer notes: `AppKeysTest` passes the registration directly, so it wouldn't catch it missing from the Koin module. The `checkInModule` import in `AppModule.kt` is out of alphabetical order (cosmetic).

### Task 4: Scanner ViewModel
- `CheckInScannerUiState.kt` (`CheckInOutcome`, state, events, empty effect), `CheckInScannerViewModel.kt`, bound in `checkInModule`; 5 tests in `CheckInScannerViewModelTest`.
- The title comes from `observeEvent(eventId)`; a failed load leaves it null. A failed check-in only clears `isChecking` until Tasks 11–12 add error handling.
- Implemented on Sonnet from the start (3 new files).
- Reviewer notes: the title flow's `.catch { }` swallows errors silently. No test covers the `isChecking` guard (the fake answers instantly).

### Task 5: Scanner and result sheets UI
- `CheckInScannerContent.kt`, `CheckInResultSheet.kt` and `CameraPanelState.kt` (an extra file, since detekt's MatchingDeclarationName rejected the enum inside the content file), new `checkin_*` strings. `lint --format` also reordered the `checkInModule` import in `AppModule.kt`, fixing Task 3's lint finding.
- `isChecking` shows "Checking the ticket…" as the hint in the Ready state. Entry types reuse the ticket strings. `formatCheckInTime` is a private copy of the events time formatter, which is internal to `events-impl`.
- Not wired to the permission hook yet; Task 6 maps `rememberCameraPermission()` to `CameraPanelState`. The sheet's pane title comes from `Android254BottomSheet` in Task 6.
- Implemented on Sonnet from the start. Reviewer built the app and ran lint (both pass), and read the previews' code without rendering them.
- Reviewer note: `formatCheckInTime` hardcodes AM/PM, which is fine for EAT but not localizable.

### Task 6: Scanner route
- `CheckInScannerRoute.kt` (permission → `CameraPanelState`, `QrScanner` as the viewfinder, the result in `Android254BottomSheet`), the `CheckInKey` entry in `checkInModule`, and `AppModuleTest` expecting 18 screens.
- `CheckInResultSheet.kt` changed too (not in the task's list): the content no longer wraps itself in `BottomSheetContent`, since `Android254BottomSheet` draws it. `checkInResultTitle(result)` supplies the sheet title and pane title, and the preview wraps the content itself.
- The ViewModel binding is a lambda with an `EventId` parameter and a one-line comment, like `TicketViewModel` and `SessionDetailViewModel` in `EventsModule.kt`. "Type the code instead" does nothing until Task 10.
- The Haiku implementer ran out of turns before reporting. Escalated to Sonnet, which fixed two imports and ran the build, the tests (137 + 5) and lint.
- Reviewer notes: nobody has tried `viewModelOf(::CheckInScannerViewModel)` with `parametersOf`; the preferences would prefer it if it resolves. The route keys the ViewModel by event, so each event gets its own.
