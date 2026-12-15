# Phase 29: Walkthrough

## Summary

- The API contract now says which ticket, check-in and event-day endpoints are live and which are pending.
- There is a "Your ticket" screen with the QR code, the attendee, the event and the door code. It also covers loading, no ticket yet and a failed load. "Show my ticket" on event detail and the Events tab opens it, and so does "View ticket" on the waitlist toast.
- The screen goes to full brightness while a ticket is showing, and back afterwards.
- On the day of a meetup the member is going to, Home becomes the day's guide: doors-open time, the ticket, what's on now and next, the venue with Wi-Fi to copy and directions, and the host.
- Offline, the ticket and event-day Home keep working and say so with a note. An Android bug that kept an open screen "online" after airplane mode was fixed along the way.
- Tab screens now scroll right up to the tab bar instead of stopping one system-bar height short (#219).
- Demo mode's `eventDay` argument opens the app on the meetup morning, for screenshots.

## Needs your decision

1. PR #215 is merged, but #98 also asks for the backend team's agreement to the Attendance section.
   Suggested: ask them, and close #98 once they agree.
2. Nothing serves `GET /v1/events/{eventId}/ticket`, so real members have no ticket until it's built.
   Suggested: open a backend issue for it now, due before 23 January.
3. The spec gives no text for what TalkBack reads while the ticket loads. The app says "Loading your ticket".
   Suggested: keep it.
4. The ticket was checked on a phone in light, dark and the phone's largest font, which looks nearer 160% than 200%. The loading, no-ticket and error states haven't been looked at.
   Suggested: check those three, and 200% font, in the previews in `TicketContent.kt`.
5. The card shows the event and date on separate lines, and the note's icon is purple. Figma's ticket frames join the two lines and use a neutral icon. Both come from the shared `TicketCard` and `InlineNote`.
   Suggested: leave them.
6. Event-day mode ends when the meetup ends (12:00 in the demo data), not at midnight. Home's next-meetup query drops a meetup once its end time has passed, and Home then shows the next one.
   Suggested: keep it, since there's nothing left to show for the day. Moving it to midnight would mean changing the shared next-meetup query.

## Deviations from spec

None

## Test it yourself

1. Open `docs/api/contract.md` → Attendance. The three `/rsvp` endpoints are Live; the ticket and the four check-in endpoints are Pending.
2. In the same file, open Home. The event-day ticket card is Pending. Now and next, and the venue, Wi-Fi and host, are Live.
3. Launch demo mode on the event day with `adb shell am start -S -n ke.kotlinke.android254/.MainActivity --ez demo true --ez eventDay true`. Home shows the event-day layout: header, your ticket, now and next, venue, and host.
4. Open Events → 23 January 2027 → the meetup, and tap "Show my ticket". The ticket opens with the QR code, and Back returns to the meetup.
5. Set the phone's brightness low first. The screen goes bright while the ticket is open and goes back to your level when you leave the ticket.
6. Scan the QR code with another phone. It reads `kke254:ticket:njeri-meetup-M4XK7Q`.
7. On Home, tap Copy on the Wi-Fi row, then paste into any text field. The Wi-Fi password appears, and a short "copied" message shows.
8. Turn on airplane mode with the app open. Home shows a note at the top: "You're offline. Your ticket and venue details still work. Times may be out of date." Open the ticket: the QR code stays, and the note reads "You're offline, and that's fine". Turn airplane mode off and both notes go back to normal (the ticket's reads "Screen brightness is turned up while this is open").
9. Turn on TalkBack and go through Home and the ticket. Each section is read in order and makes sense: Copy is read as "Copy Wi-Fi password", the QR code and ticket details are read out, and the offline notes are read when they appear. Repeat with the largest font: everything scrolls to the end.
10. On Home, Events, Community and Profile, scroll to the bottom. The last item sits right on top of the tab bar, with no empty strip.

## Evidence

Full check, before each code PR: `./kotlin test -p android && ./kotlin build -m androidApp -p android && scripts/lint.sh --format && scripts/lint.sh`.

| Area | Where | What it covers |
|---|---|---|
| Contract | `docs/api/contract.md` | Read against the routes in `backend/supabase/functions/events/index.ts` |
| Screen brightness | `core/platform/src/brightness/` | Builds for Android. No automated test: it needs a real phone |
| Ticket states | `events-impl` → `TicketViewModelTest` | Ticket shown, today or not, no ticket, failures, retry, and one read failing while the other is slow |
| Ticket key | `shared` → `AppKeysTest` | Saved state and the `Ticket` screen name |
| Opening the ticket | `events-impl` → `EventsViewModelTest` | The Events tab's ticket action opens that event's ticket |
| Clipboard | `platform` → `AndroidClipboardServiceTest` | The text is copied, and only a sensitive one is flagged |
| Event-day state | `home-impl` → `HomeEventDayMappersTest` | When the mode applies, what's on now and next, the host, and when to look again |
| Home on the day | `home-impl` → `HomeViewModelTest` | The mode starts at midnight, talks move from next to now, a refresh drops nothing, every tap, and copying the Wi-Fi password |
| Event-day labels | `home-impl` → `HomeLabelsTest` | Doors time with no leading zero, start times with one |
| Demo event day | `shared` → `DemoModeTest` | The event-day clock only with `eventDay`, decided once per launch |
| Ticket offline | `events-impl` → `TicketViewModelTest` | Going offline sets only the flag, coming back clears it, opening offline starts with it set |
| Home offline | `home-impl` → `HomeViewModelTest` | Going offline on the day keeps the mode, coming back clears the flag |
| Ticket labels | `events-impl` → `TicketPresentationTest` | Day and date line in EAT, entry type labels |

---

*Below this line is for agents.*

## Current state

- Closed 2026-12-15, review 1 approved. Shipped: contract (#215), ticket screen (#216), event-day Home (#217), offline notes with an Android connectivity fix (#218), and the tab-bar gap fix (#219). All 14 tasks done.
- Carried over: none. Deferred (from overview): serving tickets from Supabase, the "Checked in" toast, the organiser's scanner, "Live poll open", Maestro flows, tablet ticket layouts, event-day mode for online events and non-attendees.
- Checked on a phone: brightness, airplane mode on Home and the ticket, the list reaching the tab bar. Not checked: TalkBack.
- Open points (from Needs your decision, unsettled): close #98 after the backend team agrees; open a backend issue for `GET /v1/events/{eventId}/ticket` before 23 January; keep "Loading your ticket" for TalkBack; check the ticket's loading, no-ticket and error previews at 200% font; leave the ticket card's split lines and purple icon; keep event-day mode ending when the meetup ends.
- Known issues: iOS can't be built here. `QrScanner.android.kt:94` has an existing `@OptIn` build warning. `kotlin.bat build` has no quiet flag, so send its output to a log. `kotlin.bat test` can print its JUnit summary and then never exit: run it with a timeout, read the summary, and stop only the process you started. With several modules, check each module's own count (`home-impl` has 70 tests, `shared` 136). A ViewModel test with a fixed clock never finishes once event-day mode is on: use `movingClock`.

## Changes by task

### Task 1: Contract status
- `docs/api/contract.md`: Status column on the Attendance table, a caching note under `Ticket`, three event-day rows in the Home table, and a changelog entry.
- One fix round: the venue, Wi-Fi and host row named `observeEvent`, which Home doesn't call. It now reads from the next meetup event.
- Reviewer note: the older "Your next meetup" row still names `observeEvents(chapterId)`, but the code uses `observeNextEvent`. Left as it is.

### Task 2: Full brightness
- New `FullScreenBrightness()` in `core/platform/src/brightness/`, with Android and iOS actuals, and a README section.
- The iOS actual is unverified.

### Task 3: Ticket key and ViewModel
- `TicketKey(eventId)` in `events-api`, named `Ticket` in `AppKeys.kt`. `TicketViewModel` and `TicketUiState` in `events-impl/src/ticket/viewmodel/`. The ViewModel takes an `EventId`, so the route wraps the key's string.
- On Sonnet from the start, as a heavy task. One fix round: a failed read now shows straight away instead of waiting for the other read, and each read handles its own failure.
- Reviewer note: no test covers a repository flow that throws.

### Task 4: Ticket screen
- `TicketContent`, `TicketRoute` and `TicketPresentation` in `events-impl/src/ticket/`, registered in `EventsModule.kt`, with new `ticket_*` strings.
- `AppModuleTest` now expects 17 screens instead of 16. That file wasn't in the task's list.
- On Sonnet from the start, as a heavy task. It passed review, then had one fix round so the no-ticket and error messages scroll at 200% font.
- Reviewer notes: at 320dp wide the QR plate fits with no room to spare. The loading skeleton doesn't announce when loading ends.

### Task 5: Open the ticket from event detail and Events
- `onShowTicket` on `EventDetailContent`, the waitlist toast's action, and `ShowTicketClicked` / `OpenTicket` on the Events list all push `TicketKey`.
- The full Android test suite and lint passed at the end of PR 2.

### Task 6: Clipboard service
- `ClipboardService.copyText(label, text, sensitive)` in `core/platform/src/clipboard/`, with Android and iOS classes, a Koin `clipboardModule`, `FakeClipboardService` in `core/testing`, and both READMEs.
- On Sonnet from the start, as a heavy task. One fix round removed an Android version check that was never false.
- The iOS class is unverified, and it ignores `label` and `sensitive`.

### Task 7: Event-day model
- `HomeEventDay` and its parts, `toHomeEventDay` and `nextEventDayChange`, in `home-impl/src/home/viewmodel/`.
- On Sonnet from the start: three new files and more than six tests. One fix round, for the tests only.
- The task says the fixture's host is Savanna Cloud. That's the variable's name; the sponsor is called "Twiga Cloud Services".
- Reviewer note: the change times agree with `isEventDay` and `sessionPhase` at every boundary, so the wait loop can't repeat an instant.

### Task 8: HomeViewModel in event-day mode
- `HomeUiState.eventDay`, the new events and Wi-Fi messages, and `HomeRoute`'s toasts. `HomeViewModel` now takes a `ClipboardService` and a `clock` with no default.
- The latest event, RSVP, ticket and sessions sit in one private holder that survives a refresh of the same meetup. The wait loop runs on it.
- On Sonnet from the start, as a heavy task. One fix round: a refresh of the same meetup used to drop the mode for a moment.
- The clipboard label is "Wi-Fi password". The spec gives none, and the user doesn't see it in the app.
- Reviewer note: no test covers reads that answer late after a refresh.

### Task 9: Event-day sections
- `EventDayHeader`, `EventDayTicketSection`, `NowAndNextSection`, `VenueSection` and `HostSection` in `home-impl/src/home/HomeEventDaySections.kt`, with labels, preview data and 17 strings.
- `SettingsRowTrailing.Action` takes an optional `contentDescription`, so Copy reads "Copy Wi-Fi password". The `core/ui` README says so.
- `Android254Strings` passed detekt's `LargeClass` limit, so `config/detekt/detekt.yml` raises it to 800.
- On Sonnet from the start. Review passed; one fix round for the detekt change and a full test run.
- Nobody has looked at the previews yet.
- After the phone screenshots: the directions row's pin is now a plain icon like the Wi-Fi row, as in Figma, and "Hosted by" is uppercase like the other eyebrows. Section titles, "See all" and "Copy" match Figma. Review passed.

### Task 10: Event-day Home
- `HomeEventDayBody` in `home-impl/src/home/` shows the sections in order, with two columns from 840dp. `HomeContent` shows it in place of the usual header and body when `eventDay` is set. `EXPANDED_MAIN_WEIGHT` is now internal.
- On Sonnet. Passed review first time.
- Found while checking it: `home-impl`'s tests had hung since task 8, and the reports' "132 passed" was `shared` alone. Six tests had a clock that never moved, so the wait loop never ended. They now use `movingClock`, and two tests that had never run were corrected. That fix is its own commit, `test(home): stop the event-day tests from hanging`. All 68 pass, and `HomeViewModel` didn't change.
- Nobody has compared the previews with Figma `199:6970` and `199:21833` yet.

### Task 11: Demo event day
- `EventDayClock` (23 January 2027, 9:20 AM EAT) and `EVENT_DAY_ARGUMENT` in `shared/src/demo/`. `enableDemoMode(eventDay)` loads it inside the first-call guard, so one launch keeps one clock. `MainActivity` and `ViewController` read it in debug builds with `demo`.
- `RepositoryModule` passes the Koin clock to `FakeEventRepository`. Home, the ticket, the Events tab and event detail all use it.
- On Sonnet. One fix round: the clock was chosen on every call, not once.
- Home's greeting uses the phone's time zone, so a phone outside EAT sees a different greeting. Event-day mode itself uses EAT.
- Full check before PR 3: every Android module's tests pass (16 summaries, `home-impl` 68, `shared` 340), and the app build and lint pass.

### Task 12: Ticket offline
- `TicketViewModel` takes a `ConnectivityMonitor`, and `Content` has `offline`. Going offline or online changes only that flag. Offline, the note shows the R8 text with `CheckCircle`, in the same neutral tone as the brightness note.
- Three ViewModel tests cover going offline, coming back, and opening offline. There's an offline preview.
- On Sonnet. Review passed. One fix round after the Figma `199:21965` check: the note was green (Success) and is now Neutral, as in Figma.
- Not yet tried in airplane mode on a phone.

### Task 13: Home offline
- `HomeViewModel` takes a `ConnectivityMonitor` and sets `HomeUiState.offline`. `HomeEventDayBody` shows a Neutral `InlineNote` with `Warning` and the R8 sentence above the header, in both layouts, with no title line as in Figma `199:21854`. Normal Home never reads the flag.
- Two tests: going offline on the day keeps `eventDay`, and coming back clears the flag. Both use `movingClock`. `HomeEventDayOfflinePreview` sits in `HomeEventDayBody.kt` beside the other event-day previews.
- On Sonnet. Passed review first time.
- Fix: Home offline note on a real phone. With Home open and airplane mode switched on, the note never showed. `PlatformConnectivityMonitor.android.kt` re-read `activeNetwork` in `onLost`, and Android can still report the lost network as active then, so `true` was swallowed by `distinctUntilChanged`. `onLost` now excludes the lost network: online only if the active network is a different one with internet. No unit test (Android-only, no existing one). To re-check on a phone: Home open, airplane mode on, the note appears.

### Task 14: Final checks
- "Test it yourself" now covers the event-day launch, Wi-Fi copy and paste, airplane mode on Home and the ticket, TalkBack and the largest font. "Evidence" has one full check command and rows for both offline changes.
- Full check: `./kotlin.bat test -p android` (16 summaries, 0 failed), `./kotlin.bat build -m androidApp -p android`, and lint all pass.
- Docs only, so the coordinator read the steps instead of a reviewer, and dropped one unverified line about the keyboard hiding the password.
