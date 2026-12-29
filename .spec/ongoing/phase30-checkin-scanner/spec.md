# Phase 30: Specification

## Requirements

### R1. Check-in contract
- The Attendance section of `docs/api/contract.md` lists `POST /v1/events/{eventId}/check-ins`, `…/check-ins/undo`, `…/check-in-summary` and `…/check-ins/recent` as Pending, with the request and `CheckInResult` shapes the app uses.
- `Member` gains `isOrganiser` (boolean, `false` when omitted), documented in People with an example, and a changelog entry records both changes.
- The open point on `observeRecentCheckIns` stays open; nothing in this phase depends on it.
- **Check:** read the Attendance and People sections against `CheckInDtos.kt` and `PeopleDtos.kt`.

### R2. Organiser role
- `Member.isOrganiser` is `true` only when the payload says so; a payload without the field maps to `false`.
- The flag survives the Room cache: a member read back from the database keeps it.
- In fixtures, `Fixtures.me` is an organiser (matching `FakeCheckInRepository`'s default organisers) and other members aren't.
- **Check:** `PeopleMappersTest` and `MembersApiContractTest` in `core/data` and `core/network`.

### R3. Entry point
- Event detail shows "Check people in" when the signed-in member is an organiser, the event is in person, and it hasn't ended. Otherwise the action isn't shown.
- Tapping it opens the check-in screen for that event (`CheckInKey(eventId)`), and Back returns to the event.
- **Check:** `EventDetailViewModelTest`; on a phone in demo mode, Events → the meetup → Check people in.

### R4. Scanner screen
- The screen shows the event's title, the camera viewfinder with the hint "Point the camera at the ticket’s QR code", and a way to type the code instead.
- Without camera permission it shows a message with "Allow camera". If permission is denied for good, it says so and points to manual entry. Manual entry works in every permission state.
- On iOS the viewfinder area shows `QrScanner`'s "not available" message, and manual entry works.
- **Check:** `CheckInScannerContent` previews; on a phone, first launch asks for the camera.

### R5. Result sheets
- A scan or a submitted code shows a bottom sheet with one of three results:
  - Checked in: the attendee's name and entry type.
  - Already checked in: the attendee's name and the time of the first check-in (EAT).
  - Not on the list: the ticket's six-character code (the part after the last `-` of a `kke254:ticket:` payload, or the typed code). The raw QR text is never shown; if no code can be read from it, the sheet shows no code.
- Each sheet has "Scan next", which closes it and resumes scanning. Closing it any other way also resumes scanning.
- While a check-in is in progress, or a sheet is open, further scans are ignored.
- **Check:** `CheckInScannerViewModelTest`; sheet previews for all three results.

### R6. Manual code
- The code field takes letters and digits only, uppercases them, and stops at six characters.
- "Check in" is enabled only at six characters. Submitting checks the code in and shows the same three results as scanning. After a result, the field is cleared.
- **Check:** `CheckInScannerViewModelTest`; `ManualCodeField` previews.

### R7. Failure and retry
- A failed check-in shows a message that says what failed and what to do. A connection or server problem offers Try again, which sends the same code again and is disabled while offline.
- `Forbidden` says the member isn't an organiser for this event, and `Conflict` says an online event has no door check-in. An expired sign-in and an event that can’t be found also get their own messages. None of these four offers Try again: Close leaves check-in.
- A scanned QR code that isn't an Android254 ticket (`Validation`) gets its own message, "This isn’t an Android254 ticket", with "Scan next". It isn't shown as Not on the list or as a connection error.
- No double check-ins: when the server never clearly answered, checking the same ticket in again within 2 minutes, scanned or typed, sends the same `Idempotency-Key`. The backend then returns its first response, so the result is Checked in and not Already checked in. A check-in with no reply gives up after 15 seconds.
- **Check:** `CheckInScannerViewModelTest` with `FakeConditions` failures; `NetworkCheckInRepositoryTest`.

### R8. Offline
- While `ConnectivityMonitor` reports offline, the screen shows "You’re offline. Check-ins need a connection." Scanning is paused and "Check in" is disabled. Both come back when the connection returns.
- **Check:** `CheckInScannerViewModelTest`; on a phone, airplane mode on and off.

### R9. Analytics
- Each finished check-in tracks `check_in_completed` with `method` (`scan` or `code`), `result` (`checked_in`, `already_checked_in`, `not_on_list` or `failed`) and `duration_ms` (from the scan or submit to the result). No names or codes are sent.
- Opening the screen is tracked through the existing screen tracking as `CheckIn`.
- **Check:** `CheckInScannerViewModelTest` with a recording `Analytics` fake; `AppKeysTest` for the screen name.

## Non-Functional Requirements

- **NF1. States and previews:** every state (permission needed, scanning, checking, each result sheet, error, offline) has a preview in light, dark and 200% font, using the core/ui wrappers and grouped annotations. Checked in the preview pane and by the reviewer.
- **NF2. Accessibility:** a result sheet announces its result when it opens; the code field is labelled; everything scrolls at 200% font. Checked with TalkBack on a phone.
- **NF3. Tokens and copy:** theme roles and spacing tokens only, no raw hex or ad-hoc dp. Copy is sentence case with the typographic apostrophe, and errors say what failed and then what to do. Checked by the reviewer and against Figma screenshots.
- **NF4. Speed:** on a low-end Android phone in venue-like light, a scan shows its result within 1.5 s on demo data. Measured by hand for #106 and posted on the issue.
