# Phase 30: Walkthrough

## Summary

- The check-in part of the API contract is confirmed, with the four check-in endpoints still Pending; the app runs check-in on fake data until the backend serves them.
- Members carry an organiser flag (`isOrganiser`). Organisers see "Check people in" on an in-person event that hasn't ended; the demo member is an organiser, real members read `false` until the backend sends it.
- The scanner asks for the camera, scans a ticket's QR code and shows Checked in, Already checked in or Not on the list (with only the six-character code) in a bottom sheet with "Scan next".
- "Type the code instead" opens a six-box ticket code field that keeps letters and digits, uppercases them and enables "Check in" at six; it gives the same three results.
- Failures have their own messages: a QR that isn't an Android254 ticket, a network failure with Retry (which never double-checks someone in), not an organiser, an online event and an event that can't be found. An offline note shows while there's no connection, and scans wait for it to return.
- Each finished check-in is tracked as `check_in_completed` with its method, result and time, and no name or code.

## Needs your decision

1. The backend team hasn't agreed the check-in section yet (#103).
   Suggested: PR 1 said `Part of #103`; close the issue once they agree.
2. The Figma frames couldn't be read, so the layout and copy were drafted from the issues. #224 and #226 list what isn't in the issues or Figma.
   Suggested: compare the device screenshots in #224, #226 and PR 4 with the Figma frames before they merge.
3. The ticket code field doesn't take focus when it opens, so the organiser taps it for the keyboard.
   Suggested: add focus on open if the door team finds the extra tap slow.
4. The #106 checks need a phone: scan-to-result time on a low-end phone in dim light (under 1.5 s), Wi-Fi off mid-scan then Retry, TalkBack, and 200% font on the error and offline states.
   Suggested: run "Test it yourself" steps 11–14 on a device and post the findings on #106 before it closes.
5. PRs 2–4 are stacked. Main squash-merges, so after each merge the next PR still carries the merged commits.
   Suggested: after each merge, rebase the next branch onto main and force-push it, in order (#224 → #226 → PR 4).

## Deviations from spec

- A Retryable failure also has a text "Scan next" under Retry, so the organiser can move on without retrying (the task gives Retryable only Retry).
- Manual entry hides while a failure shows, and returns with the typed code once the failure is dismissed.

## Test it yourself

Use a phone with a camera. Launch demo mode: `adb shell am start -S -n ke.kotlinke.android254/.MainActivity --ez demo true`. Have the demo QR codes ready on a second phone or printed: `kke254:ticket:njeri-meetup-M4XK7Q` (registered), `kke254:ticket:unknown-ZZ99ZZ` (not registered) and `https://example.com` (not a ticket).

**Entry point**
1. Open Events → 23 January 2027 → the meetup. An outlined "Check people in" button shows below the RSVP actions. It doesn't show on an online event or one that has ended (the demo member is an organiser).
2. Tap it. Press Back on the scanner: you return to the meetup.

**Camera permission**
3. On a fresh install, the scanner asks for the camera. Deny it: the screen says the camera is off and suggests typing the code. Allow it: the camera view shows with "Point the camera at the ticket’s QR code".

**Scanning, the three results**
4. Scan `kke254:ticket:njeri-meetup-M4XK7Q`. A sheet shows "Checked in" with the name and entry type. Tap Scan next and scan it again: "Already checked in" with the time of the first check-in.
5. Scan `kke254:ticket:unknown-ZZ99ZZ`: "Not on the list" with "No ticket for this event matches ZZ99ZZ." The raw QR text never shows.
6. While a sheet is open, point the camera at another QR code. Nothing changes until you tap Scan next.
7. Scan `https://example.com`: "This isn’t an Android254 ticket" with "Scan next". Tap it and the camera comes back.

**Manual code**
8. Tap "Type the code instead". Six slots and a "Check in" button show, and the button is off until all six are filled. Type `m4x-k7q`: the dash is dropped, letters turn uppercase and the slots read M4XK7Q. Check in: "Checked in" (or "Already checked in" if step 4 ran).
9. Dismiss the sheet, type `ZZ99ZZ` and check in: "Not on the list" with ZZ99ZZ. Special characters and spaces never show in the slots.

**Offline and Retry**
10. Turn on airplane mode. A "You’re offline. Check-ins need a connection." note shows, scans are ignored and "Check in" is off. Turn it off and the note goes away.
11. Turn airplane mode on just after a scan so the check-in fails: "Couldn’t check them in" with Retry and "Scan next". Turn it off and tap Retry: a result sheet shows. If the first try had reached the server, the retry shows "Checked in" and doesn’t create a second check-in.

**Manual checks for #106 (post the results on the issue)**
12. Speed: on a low-end phone in dim venue-like light, scan the demo ticket several times. The result should show in under 1.5 s each time. Note the phone model.
13. TalkBack: go through the permission screen, the scanner, the code field (it is read as "Ticket code") and each result sheet. A sheet announces its result when it opens, and the offline note is announced.
14. 200% font: set the font to the largest size and check the permission screen, scanner, manual code slots, each sheet, and the error and offline states. Everything scrolls and nothing is cut off.

## Evidence

Full check, before each code PR: `./kotlin test -p android && ./kotlin build -m androidApp -p android && scripts/lint.sh --format && scripts/lint.sh`.

| Area | Where | What it covers |
|---|---|---|
| Contract | `docs/api/contract.md` | Attendance read against `core/network/src/attendance/CheckInDtos.kt` and `CheckInApi.kt` |
| Check-in key | `shared` → `AppKeysTest`, `AppModuleTest` | `CheckInKey` survives saved state, reports `CheckIn`, and is one of the app's 18 screens |
| Scanner logic | `checkin-impl` → `CheckInScannerViewModelTest` | Event title, the three results, a second scan after dismissing, and scans ignored while a result shows |
| Scanner UI | `checkin-impl` → `CheckInScannerContent.kt`, `CheckInResultSheet.kt` previews | Each camera state and each result, light, dark and 200% font |
| Entry point | `events-impl` → `EventDetailViewModelTest` | "Check people in" only for an organiser, an in-person event, and one that hasn't ended; tapping it opens check-in |
| Manual code | `checkin-impl` → `CheckInScannerViewModelTest`; `core/ui` → `ManualCodeField` previews | Code filtered to six uppercase characters, submit only when full, same check as a scan |
| Retry and offline | `checkin-impl` → `CheckInScannerViewModelTest` | Failure kinds, Retry without a double check-in (lost reply lands, genuine earlier check-in stays), scans ignored offline |
| Error and offline UI | `checkin-impl` previews | Every failure and the offline note, light, dark and 200% font |
| Analytics | `checkin-impl` → `CheckInScannerViewModelTest` | `check_in_completed` with `method`, `result` and `duration_ms` only |
| Organiser flag | `network` → `MembersApiContractTest`; `data` → `PeopleMappersTest` | A payload without `isOrganiser` reads `false`, with `true` reads `true`, and `true` survives the Room cache |

---

*Below this line is for agents.*

## Current state

- All 14 tasks are done. PR 1 (#103) merged as #221. PR 2 (#104) is #224, base main. PR 3 (#105) is #226, base `feat/checkin-scanner`.
- PR 4 (#106, tasks 11–14) is committed on `feat/checkin-reliability`, branched from `feat/checkin-manual-code`; not pushed yet. Full check passes (1815 tests, build, lint).
- Next: device screenshots of the error and offline states, then PR 4 with base `feat/checkin-manual-code`. After each merge, rebase the next PR onto main (squash merges) with the maintainer's OK to force-push. Then `/donatello:phase-review` and `/donatello:phase-archive`.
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

### Task 7: Entry point on event detail
- `events-impl` depends on `checkin-api`. `EventDetailViewModel` takes `MemberRepository` and the app's `Clock`; `canCheckIn` is organiser + `InPerson` + `now < endsAt`. `CheckInClicked` → `OpenCheckIn`, and the route pushes `CheckInKey`. An outlined "Check people in" button with the QR scanner icon sits below the RSVP actions, with a preview state.
- Tests: organiser, not an organiser, ended, online (through the `UnsupportedOnline` state), and the click effect.
- The first Sonnet run was interrupted when the session ended; a fresh Sonnet run fixed one test that didn't compile and ran the events tests (140), the app build and lint.
- One fix round: the Koin binding didn't pass the clock, so the demo event-day clock was ignored. The clock is now required and injected, as in `TicketViewModel`.
- Reviewer notes: `canCheckIn` doesn't flip if the event ends while the screen is open. The binding's untyped `get()`s depend on the constructor's parameter order.

### Fix after the PR 2 screenshots: Not on the list text
- The device screenshots showed Not on the list quoting the raw QR text ("kke254:ticket:unknown-ZZ99ZZ"). R5 now says only the six-character code shows. The ViewModel derives it (a bare code as is, or the part after the last `-` of a ticket payload), `CheckInOutcome.NotOnList.code` is nullable, and a new string "No ticket for this event matches this code." covers no code. Previews cover both cases; 2 tests.
- Implemented on Sonnet, passed review first time. Reviewer notes: typed codes must be uppercased before checking (Task 9 does this); a bare six-character QR that isn't a ticket shows as a code.

### Task 8: ManualCodeField in core/ui
- `core/ui/src/components/ManualCodeField.kt` (new): six monospace slots (titleMedium in the mono family) over a hidden `BasicTextField`; the active slot gets a primary border while focused. Characters keyboard, Done action. Previews: empty, `M4X`, `M4XK7Q`, disabled. README entry added.
- A public `filterManualCode(input)` (A–Z/0–9, uppercase, six) is kept so Task 9's ViewModel reuses the same rule.
- Haiku ran out of turns but finished after a restart; a Sonnet run started in parallel was stopped. Review: PASS. Reviewer note: the slots should hold at 200% (56dp slot, one glyph), but the previews haven't been looked at.

### Task 9: Manual code in the ViewModel
- State gains `isManualEntryOpen`, `manualCode` and a derived `canSubmitCode` (six characters, not checking); events `TypeCodeClicked`, `ManualCodeChanged` (through core/ui's `filterManualCode`) and `ManualCodeSubmitted`, which goes through the same `checkIn()` as a scan. Dismissing a result clears the code; the manual entry stays open. 6 new tests (12 in checkin-impl).
- Implemented on Sonnet, review PASS. Reviewer notes: `MANUAL_CODE_LENGTH = 6` is defined privately in both the ViewModel's state and `ManualCodeField`, so they could drift; no test for a submit ignored while a result shows (`checkIn()` guards it).

### Task 10: Manual code on the screen
- When manual entry is open, a section replaces "Type the code instead" under the camera panel in every camera state: `ManualCodeField` ("Ticket code") and a filled "Check in" button enabled by `canSubmitCode`; IME Done submits only when enabled. `imePadding()` keeps it above the keyboard (the camera panel shrinks). New strings `CheckInManualCodeLabel`, `CheckInManualCodeSubmit`; previews for manual entry empty and full.
- Implemented on Sonnet, review PASS. Reviewer notes: the field doesn't take focus when it opens, so the organiser taps it for the keyboard (R6 doesn't ask for it; a `FocusRequester` would add it); a small preview refactor (`PREVIEW_EVENT_TITLE`).

### Task 11: Retry, no double check-ins, offline
- State gains `failure: CheckInFailure?` (Retryable, NotATicket, NotOrganiser, OnlineEvent, EventNotFound) and `isOffline`; `DomainError` maps Forbidden → NotOrganiser, Conflict → OnlineEvent, NotFound → EventNotFound, Validation → NotATicket, else Retryable. `RetryClicked` resends the last payload; `FailureDismissed` clears the failure and keeps a typed code.
- The earliest Retryable attempt time is kept per payload and cleared on success or any other failure. A retry answered with AlreadyCheckedIn stamped at or after it shows `CheckedIn(entryType = null)`.
- The ViewModel now takes `Clock` and `ConnectivityMonitor`. Offline ignores scans and turns `canSubmitCode` off. Scans and submits are blocked while a failure shows, until it is dismissed or retried (Task 12's UI must give every failure a way out).
- 7 new tests (19 in checkin-impl), including a lost reply that lands (CheckedIn) and a genuine earlier check-in that fails and is retried (stays AlreadyCheckedIn).
- Implemented on Sonnet. The first review flagged the missing earlier check-in test and a stale attempt time; a fix round added both, and the re-review passed.

### Task 12: Error and offline UI
- A failure replaces the camera panel with a `StateMessage` (Error): Retryable "Couldn’t check them in" with Retry and a text "Scan next"; NotATicket "This isn’t an Android254 ticket" with "Scan next"; NotOrganiser, OnlineEvent and EventNotFound with Close. Manual entry hides while a failure shows and comes back with the typed code kept; `canSubmitCode` is false meanwhile.
- Offline: an `InlineNote` (Warning) above the camera panel, "You’re offline. Check-ins need a connection.", announced through a polite live region. 13 new strings; previews for every failure and offline.
- Implemented on Sonnet. The first review found the manual field stayed visible and did nothing during a failure, and a Retryable failure had no way to move on; a fix round hid it and added "Scan next" under Retry. Re-review passed.

### Task 13: Analytics
- `Analytics` injected (last constructor parameter; one more `get()` in the commented Koin lambda). Each finished attempt tracks `check_in_completed` with only `method` (`scan`/`code`, kept on Retry), `result` (`checked_in`, `already_checked_in`, `not_on_list`, `failed`) and `duration_ms` from that scan, submit or Retry tap to its result. A lost reply resolved on Retry records `checked_in`, as shown. 3 new tests (22 in checkin-impl).
- Implemented on Sonnet, review PASS. Reviewer notes: `failed` mixes network errors with not-a-ticket, not-organiser and the rest (R9's closed set); `duration_ms` is 0 in tests (fixed clock), so the arithmetic is untested.
