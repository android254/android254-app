# Phase 30: Walkthrough

## Summary

- The check-in part of the API contract is confirmed: the four check-in endpoints stay Pending, and the app will run on fake data until the backend serves them.
- Members now carry an organiser flag (`isOrganiser`) from the API through the offline cache to the app. It decides who will see "Check people in". The demo member is an organiser.
- Real members read `false` until the backend sends the field.
- A new check-in feature module is set up, with its screen key saved across process death and reported to analytics as `CheckIn`. Its scanner logic is in place: a scan checks the ticket in and gives Checked in, Already checked in or Not on the list, and further scans are ignored while a result is showing. The scanner screen and the three result sheets are drawn, with previews for each camera state (camera permission needed, denied, ready) and each result. The screen now runs for real: it asks for the camera, scans with the phone's camera, and shows each result in a bottom sheet with "Scan next". Organisers reach it from an in-person event's detail screen with "Check people in"; members who aren't organisers, online events and events that have ended don't show it.

## Needs your decision

1. The backend team hasn't agreed the check-in section yet (#103).
   Suggested: open PR 1 with `Part of #103` and close the issue once they agree.
2. Nobody has looked at the new scanner and result-sheet previews yet.
   Suggested: open them in light, dark and 200% font before PR 2.
3. A QR code that isn't a ticket shows the general "Couldn’t check in" message. Decided: it gets its own message in #227 (see design.md).
   Suggested: test it again after Task 12.

## Deviations from spec

- Design follow-up (27 Dec): the scanner and Home follow the 27 Dec Figma frames, which replace R3's permission explanation screen and earlier copy, and R4's no-ticket rule for organisers on Home. Doors are left out. "Enter code" came with #226, on a screen of our own, since Figma has no phone frame for typing the code.

## Test it yourself

1. Open `docs/api/contract.md` → Attendance. The four check-in endpoints (`check-ins`, `check-ins/undo`, `check-in-summary`, `check-ins/recent`) are marked Pending.
2. In the same file, open People. The `Member` example ends with `"isOrganiser": false`, with a line explaining it.
3. Update the app over an earlier build and sign in. The app opens normally: the local cache is cleared once because its database version went up.
4. Launch demo mode (`adb shell am start -S -n ke.kotlinke.android254/.MainActivity --ez demo true` (the staging debug build is `ke.kotlinke.android254.staging`, so use `-n ke.kotlinke.android254.staging/ke.kotlinke.android254.MainActivity`)) and open Events → 23 January 2027 → the meetup. With Debug menu -> "Event day" set to "Check-in open", the organiser card with "Open check-in scanner" shows below the date and venue.
5. Tap it on a fresh install. The scanner is dark, shows "Starting camera…" and asks for the camera. Deny it: "Camera access is off" with "Open settings". Allow the camera there and return: the camera view shows the checked-in count, four corners, "Scan an attendee’s ticket" and, on a phone with a flash, a Torch button that turns the torch on and off.
6. Scan the demo ticket's QR (`kke254:ticket:njeri-meetup-M4XK7Q`, shown on a second phone or printed). A sheet shows "Checked in" with the name and entry type. Tap Scan next and scan it again: "Already checked in" with the time of the first check-in. Scan a ticket that isn't registered (`kke254:ticket:unknown-ZZ99ZZ`): "Not on the RSVP list" with "This code isn’t for today’s meetup". The raw QR text never shows. Leave a ticket in view after closing its sheet: it isn't read again until it has been out of view for 3 seconds.
7. While a sheet is open, point the camera at a QR code. Nothing changes until you tap Scan next.
8. Press Back on the scanner. You return to the meetup.
9. To see the organiser check-in card in demo mode: Profile -> Debug menu -> "Event day", which sets the app's clock to the January meetup (Sat 23 Jan 2027). Pick "Before doors · 8:00 AM", "Check-in open · 9:20 AM" or "Check-in closed · 12:30 PM", then open Events → 23 January 2027 → the meetup. The card shows in that state, as the demo member is an organiser. The clock keeps ticking from the time you picked. Scan the demo ticket to see the count rise. On Home, the organiser sees their ticket card below the check-in card. Pick "Off" (or Reset) to go back to the real time.
10. Still in demo mode, pick Debug menu -> "Event day" -> "Check-in closed · 12:30 PM". On Home the ticket card is gone and the check-in card stays. Open Events -> Past -> 23 January 2027: the card reads "You organised". Open it: the badge is "You organised", there are no action buttons, the tiles read "RSVP’d" and "Sessions" (no "Seats left"), and Getting there says "Doors opened at". With "View as" set to Member, the same pages read "You RSVP’d" if the member had RSVP’d, otherwise "Event ended".
11. Open any event and pull the page down: the content follows your finger, stiffer the further you go, with a spinner in the gap above it. Release past the spinner and it rests there while it refreshes, then springs back; release early and it springs back at once. A short page pulls the same way.
12. In demo mode, open Home, then pick Debug menu -> "Event day" -> "Before doors", "Check-in open", "Check-in closed" and "Before doors" again, going back to Home after each. Home follows every time: the check-in card changes state, the ticket goes when closed (header "TODAY · MEETUP ENDED") and returns on going back, and the greeting matches the picked time.

## Evidence

Full check, before each code PR: `./gradlew testAndroidHostTest && ./gradlew :androidApp:assembleStagingDebug && scripts/lint.sh --format && scripts/lint.sh`.

| Area | Where | What it covers |
|---|---|---|
| Contract | `docs/api/contract.md` | Attendance read against `core/network/src/attendance/CheckInDtos.kt` and `CheckInApi.kt` |
| Check-in key | `shared` → `AppKeysTest`, `AppModuleTest` | `CheckInKey` survives saved state, reports `CheckIn`, and is one of the app's 18 screens |
| Scanner logic | `checkin-impl` → `CheckInScannerViewModelTest` | Event title, the three results, a second scan after dismissing, and scans ignored while a result shows |
| Scanner UI | `checkin-impl` → `CheckInScannerContent.kt`, `CheckInResultSheet.kt` previews | Each camera state and each result, light, dark and 200% font |
| Entry point | `events-impl` → `EventDetailViewModelTest` | "Check people in" only for an organiser, an in-person event, and one that hasn't ended; tapping it opens check-in |
| Organiser flag | `network` → `MembersApiContractTest`; `data` → `PeopleMappersTest` | A payload without `isOrganiser` reads `false`, with `true` reads `true`, and `true` survives the Room cache |

---

*Below this line is for agents.*

## Current state

- #224 (`feat/checkin-scanner`) has every review fix, the Figma scanner, the organiser card and ticket on Home, the ended-event wording, pull to refresh, and the error handling from the pre-merge audit. Main is merged up to #273 (26 Dec).
- Don answered on Slack (20 Dec): organisers are always Going with a ticket and don't take seats; the role stays profile-wide (known issue for more chapters); online events RSVP with no limit, no ticket, no check-in. The contract records it; the backend part is Pending, and the app needs no change because event detail already shows what the API returns.
- Review fixes (27 Dec): check-in is offered only in demo mode, and the camera permission is re-read on resume.
- #224 is merged (28 Dec, squashed as `fe2109f`). #226 is merged too (28 Dec, `db8e33f`). #227 (`feat/checkin-reliability`, tasks 11–13) is rebuilt on that `main`: one message per failure, safe retries, an offline state and analytics. Checked on a phone (28 Dec) in both themes at 100% and 200% font: offline, no connection, server problem and not an organiser. Not checked on a phone: a QR code that isn’t a ticket, signed out, online event, missing event, TalkBack. Next: the #106 device checks.
- Not in #224: the online event detail screen (still "Online event details aren't available yet"), and what Cancel RSVP does for an organiser (open in the contract).
- Checked on a device (27 and 28 Dec): the scanner, results in both themes, Home, past events and pull to refresh. Not checked: the camera and count error states.
- Known issues: iOS can't be built here. Gradle builds are slow and noisy: send `./gradlew` output to a log and grep it for `e:` and `FAILED`. Needs `local.properties` with `sdk.dir`. ViewModel tests with a fixed clock can hang once a screen waits on the clock: use `movingClock`. Demo mode's `Fixtures.me` is an organiser, so the demo doesn't make organisers Going; that would hide the RSVP scenarios.
- #226 (`feat/checkin-manual-code`, tasks 8–10) has #224 merged in and follows the 27 Dec frames: "Enter code" in the scanner’s bottom row opens a quick sheet that grows to a full screen for many people; both and the scanned-ticket result share `CheckInPanel`. Reviewed on a phone on 28 Dec: rotating with a half-typed code keeps the code, the cursor and the keyboard layout; failures, slow checks, 200% font and a short screen hold up.
- Phase 39 (Quick connect) adds `ScannerViewfinder` (`core/ui`) and `permanentlyDenied` on `CameraPermissionStatus.NotGranted`. The check-in scanner still uses `hasAnswered`.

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

### Review fixes (#224)
- Failed check-in: `CheckInScannerUiState.checkInFailed`, a `FailureDismissed` event and an Error `StateMessage` with "Scan next" in `CheckInScannerContent`. New strings `CheckInFailedTitle` / `CheckInFailedBody`. PR #227 replaces it with full error states.
- The event-title `.catch` no longer swallows: a failed load sets `eventFailed` (title stays null).
- "Type the code instead" removed from the scanner (it returns in #226), with `onTypeCode`; the camera-denied body no longer mentions typing the code.
- The ticket prefix and `[A-Z0-9]{6}` rule moved to the domain: `CheckInResult.NotOnList.displayCode`. The ViewModel just reads it.
- One AM/PM formatter: `Instant.formatEatClockTime(padHour, withPeriod)` in `core/domain/time/EatClock.kt`, used by check-in, events (`formatEatTime` deleted) and home (`HomeLabels`, which keeps its zero-padded hours). It lives outside UI code, so AM/PM aren't hard-coded in a UI file.
- `CheckInResultSheetContent` takes `headline` and `body` only. `CheckInResultSheet` builds the title, actions and body once; the Route uses the modal frame and the preview an inline `BottomSheetContent` frame.
- Tests: `AttendanceTest` (display code), `EatClockTest`, two new `CheckInScannerViewModelTest` cases.

### Fix after the PR 2 screenshots: Not on the list text
- The device screenshots showed Not on the list quoting the raw QR text ("kke254:ticket:unknown-ZZ99ZZ"). R5 now says only the six-character code shows. The ViewModel derives it (a bare code as is, or the part after the last `-` of a ticket payload), `CheckInOutcome.NotOnList.code` is nullable, and a new string "No ticket for this event matches this code." covers no code. Previews cover both cases; 2 tests.
- Implemented on Sonnet, passed review first time. Reviewer notes: typed codes must be uppercased before checking (Task 9 does this); a bare six-character QR that isn't a ticket shows as a code.

### Task 8: ManualCodeField in core/ui
- `core/ui/src/commonMain/kotlin/components/ManualCodeField.kt` (new): six monospace slots (titleMedium in the mono family) over a hidden `BasicTextField`; the active slot gets a primary border while focused. Characters keyboard, Done action. Previews: empty, `M4X`, `M4XK7Q`, disabled. README entry added.
- A public `filterManualCode(input)` (A–Z/0–9, uppercase, six) is kept so Task 9's ViewModel reuses the same rule.
- Haiku ran out of turns but finished after a restart; a Sonnet run started in parallel was stopped. Review: PASS. Reviewer note: the slots should hold at 200% (56dp slot, one glyph), but the previews haven't been looked at.

### Task 9: Manual code in the ViewModel
- State gains `isManualEntryOpen`, `manualCode` and a derived `canSubmitCode` (six characters, not checking); events `TypeCodeClicked`, `ManualCodeChanged` (through core/ui's `filterManualCode`) and `ManualCodeSubmitted`, which goes through the same `checkIn()` as a scan. Dismissing a result clears the code; the manual entry stays open. 6 new tests (12 in checkin-impl).
- Implemented on Sonnet, review PASS. Reviewer notes: `MANUAL_CODE_LENGTH = 6` is defined privately in both the ViewModel's state and `ManualCodeField`, so they could drift; no test for a submit ignored while a result shows (`checkIn()` guards it).

### Task 10: Manual code on the screen
- When manual entry is open, a section replaces "Type the code instead" under the camera panel in every camera state: `ManualCodeField` ("Ticket code") and a filled "Check in" button enabled by `canSubmitCode`; IME Done submits only when enabled. `imePadding()` keeps it above the keyboard (the camera panel shrinks). New strings `CheckInManualCodeLabel`, `CheckInManualCodeSubmit`; previews for manual entry empty and full.
- Implemented on Sonnet, review PASS. Reviewer notes: the field doesn't take focus when it opens, so the organiser taps it for the keyboard (R6 doesn't ask for it; a `FocusRequester` would add it); a small preview refactor (`PREVIEW_EVENT_TITLE`).
- Rework after #224 merged (28 Dec): the section under the camera is replaced by `CodeEntrySheet`, one surface that opens as a quick sheet over the camera and grows to a full screen (`ManualEntryMode.Quick`/`Full`), so the field, keyboard and a half-typed code carry over. The full screen opens directly when the camera is off or failed, and the camera stops behind it. `CheckInPanel` shows the count and every result (photo, badge, colour) and is also used by the scanned-ticket result sheet. `recentCheckIns` holds the last 20 people checked in this session. `ManualCodeField` is now a thin wrapper over `TextField` with the placeholder and help line Don asked for, and `MANUAL_CODE_LENGTH` is public. `TextField` gains `keyboardActions`. Typed codes skip the repeat-scan guard. Torch and "Enter code" stack when their labels don’t fit side by side.

### Figma copy (#224)
- Scanner bar title "Check-in" (event-detail button stays "Check people in"); hint "Hold the ticket QR up to the camera"; all three result sheets titled "Ticket scanned".
- Each sheet leads with a `StatusBadge`: "Checked in · 9:21 AM" (Success, from the check-in instant), "Already checked in · 9:05 AM" (Warning, plus "Check their ID if this looks wrong"), "Not on the RSVP list" (Error, "Unknown ticket", "This code isn't for today's meetup"). Buttons: Next attendee, Scan next, Scan again.
- `CheckInOutcome.CheckedIn` carries `checkedInAt`; `CheckInOutcome.NotOnList` is now a data object, so the ticket code is no longer shown. Unused strings removed.

### Organiser check-in card (#224)
- New `OrganiserCheckInCard` and `OrganiserCheckInCardState` (`BeforeDoors`, `Open`, `Closed`) in `core/ui`, free of domain types so Home's event day can reuse it. Documented in `core/ui/README.md`; `organiser_check_in_*` strings replace `event_detail_check_in`.
- Event detail shows it below the date and venue rows and above Seats, in place of the outlined button. It appears for organisers of in-person events on the event's day in EAT only. States are by `doorsOpenAt` and `endsAt`: "Check-in opens 9:15 AM" with "141 expected"; "Check-in open" with "12 of 141 checked in" and a progress bar; "Check-in closed" with the count, the same progress bar and no button.
- `EventDetailViewModel` takes `CheckInRepository`, observes `observeSummary` only for organisers, and keeps `EventDetailUiState.Content.checkIn` (`EventCheckIn(phase, checkedIn)`). A failed or unloaded summary leaves `checkedIn` null, so the count line and bar are hidden. `canCheckIn` is now derived (card shown and not closed).
- Left out on purpose: the door ("DOOR 1"), the offline "as of … waiting to sync" state (#227) and "View check-in list".
- Tests: five `EventDetailViewModelTest` cases (before doors, open with count, closed, another day, non-organiser) replace the three old `canCheckIn` ones.
- Known limit: the phase is worked out when state changes, so a screen left open across the doors time or the end time updates on the next event, summary or member emission, not on a timer.

### Event day moves the clock (#224)
- Replaces the earlier "Event day" scenario, which moved the January meetup to today and put "Before doors" on tomorrow late in the evening. The meetup now keeps its fixture date (Sat 23 Jan 2027, EAT) and the debug menu moves the app's clock instead.
- New `DebugClock` in `core/testing` (`conditions/DebugClock.kt`) reads `FakeConditionsState.eventDay`. Off: the real time. Before doors: 8:00 AM (30 min before doors); Check-in open: 9:20 AM (20 min after the start); Check-in closed: 12:30 PM (30 min after the end), all on 23 Jan 2027, and it keeps ticking from the moment the scenario is read after being picked. `EventDayScenario.clockStart()` gives each time.
- Demo mode binds it as `Clock` (`DemoMode.kt`). The `--ez eventDay true` launch flag now selects Check-in open (9:20 AM, ticking) on the same switchboard, so `EventDayClock` is gone; no Maestro flow or skill uses the flag. `FakeCheckInRepository` stamps check-ins with the injected clock (default still a fixed instant) and `FakeEventRepository` no longer moves events (`eventsFor` removed); `observeNextEvent` re-reads the clock on each conditions change. Events, Home, Ticket, Session detail and the event detail card already take `Clock` from Koin.
- Debug menu: "Event day" now has a line "Sets the app's clock to the January meetup (Sat 23 Jan 2027).", and the options read "Off", "Before doors · 8:00 AM", "Check-in open · 9:20 AM", "Check-in closed · 12:30 PM" (times from `formatEatClockTime`). Reset turns it off.
- Changes apply without a restart for screens fed by the events flows (they re-emit when conditions change). A screen that reads the clock once, such as the Events tab's selected date, keeps it until reopened.
- Tests: `DebugClockTest` (each phase, ticking, switching, off), `DemoModeTest` (launch flag starts at 9:20 AM), `FakeEventRepositoryTest` (override tests removed), `DebugMenuViewModelTest` kept.

### Result sheet layout (#224)
- `CheckInResultSheet.kt`: the content is now centred to match Figma: a 48dp `Avatar` (initials, or "?" for Not on the RSVP list), the status chip, the name as a SemiBold `titleLarge`, then the detail line in `bodySmall`, with 8dp gaps and 16dp vertical padding. Copy, actions and previews are unchanged (View list, Undo check-in and Add as walk-in stay out).
- `CheckInScannerContent.kt`: the top bar uses the close icon ("Close") instead of the back arrow, still running the same back action.

### Gradle move (#224)
- Main moved the build from Amper to Gradle. `origin/main` is merged in. `EatClock`, `OrganiserCheckInCard` and their tests landed under `src/commonMain/kotlin` and `src/commonTest/kotlin`. The two check-in modules now use `build.gradle.kts` (`android254.feature.api` and `android254.feature.impl`) and are in `settings.gradle.kts`. `events-impl` and `shared` depend on them. The old `module.yaml` files and `project.yaml` are gone.

### Attendee avatar on the result sheet (#224)

- `CheckInResult` `CHECKED_IN` and `ALREADY_CHECKED_IN` gain an optional `attendeeAvatarUrl` (contract changelog 2026-12-19; the backend fills it from `members.avatar_url`). It is carried through the DTOs, mappers, domain model and `CheckInOutcome`, and `CheckInResultSheet` passes it to `Avatar`. Initials show when it is null; "Not on the list" keeps "?".
- `FakeCheckInRepository` fills it from the matching fixture member, so the demo and debug app show the Figma placeholder avatars.
- Tests: `CheckInMappersTest` (present and omitted) and a scanner ViewModel test. The sheet preview with an avatar uses a placeholder URL, so it renders initials offline.

### Main merged and Don's answers (#224)

- Merged main up to #270 (8b5686c). Conflicts: the contract changelog and `docs/requirements.md` kept both sides; `RepositoryModule` keeps main's demo switch for connections and passes the clock to `FakeCheckInRepository`.
- The debug menu has "View as" (Organiser or Member), so testers can see whose view they're in. It drives the demo profile's organiser badge, the check-in card and the fake scanner's permission; Event day still only moves the clock.
- Merged main up to #273. The contract changelog kept both sides; `AppModuleTest` now expects 24 entry installers, since both sides added one.
- `DebugClock.kt`: removed the KDoc the review flagged.
- `docs/api/contract.md`: Attendance records Don's 20 Dec decisions (organisers always `GOING` with a ticket, not counted in `goingCount` or against `capacity`; online events have no limit), the open question about an organiser cancelling, and the profile-wide known issue.

### Organisers see the event as organisers (#224)

- An organiser runs the event, so the app never asks them to RSVP or shows them a ticket. The backend contract is unchanged and members see no change.
- `checkInPhase` in `core/domain/rules` is shared by event detail, the Events list and Home.
- Event detail, the Events list and Home show "You're organising"; on the event day the list and Home open the scanner directly. The debug menu says "Check-in closed" moves the meetup to Past.

### Review fixes (27 Dec)
- Check-in is offered only when it can work: new `CheckInAvailability` (`core/domain`), true only in demo mode. Outside it an organiser sees Home, the Events list and event detail as a member does; the Profile badge is unchanged. Bind it to the live path together with `NetworkCheckInRepository`.
- The camera permission is re-read on resume, so a grant in system Settings shows on return. It has no automated test: `core/platform` has no Compose UI test dependencies.

### Tasks 11–13: Failures, retry, offline and analytics
- `CheckInFailure` replaces the two failure flags and covers scans and typed codes. `canRetry` gives "Try again", `endsCheckIn` closes code entry and gives "Close", which leaves check-in.
- `NetworkCheckInRepository` keeps the `Idempotency-Key` of a check-in that got no clear answer and reuses it for the same ticket for 2 minutes. This replaces the spec's comparison of the server's and the phone's clocks. A scan and a typed code share a key only when the QR payload ends in `-` and the ticket code, as the demo's does.
- A check-in gives up after 15 seconds, and loading the count afterwards holds the result back for at most 2.
- `OfflineNote` shows on the scanner and in code entry while `ConnectivityMonitor` reports offline.
- `check_in_completed` is tracked with `method`, `result` and `duration_ms`.
