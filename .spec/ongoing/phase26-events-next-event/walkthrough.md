# Phase 26: Walkthrough

## Current state

- Branch `feat/events-next-event`, off `fix/events-calendar` at `0aee3e3` (not pushed). All 3 tasks are done and reviewed. Bonus work is also committed: the list-key crash fix, "Add to calendar" with an .ics file, and the calendar digits fix.
- Device check: all 12 event Maestro runs pass on the `medium_phone` emulator (`emulator-5554`, Android 16), across light/dark and font 1.0/2.0, with no crashes. Screenshots are in `build/screenshots/phase26-emulator`. On the Pixel Fold, "Add to calendar" opened Android's "Open with" sheet listing Calendar and Outlook.
- Next: `/donatello:phase-review`, then `/donatello:phase-archive`.
- Open:
  - The "Getting there" text runs its parts together ("…8:30 AM EAT Take the lift…"; "Wi-Fi: Hub-Guest Password: …"). This is outside phase 26.
  - If the cache holds a later event and the refresh then adds an earlier one, the tab stays on the later date.
  - iOS is unverified (Xcode uninstalled), including `IosCalendarService`.

## How to verify

- Task 1: `./kotlin test -p android --include-module=events-impl --include-module=ui`; `./kotlin build -p android`; `grep -rn "1 events" .maestro` prints nothing. Previews: Lead-up tomorrow, In 3 days, Next up ("NEXT UP · 1 EVENT").
- Task 2: `./kotlin test -p android --include-module=events-impl --include-module=testing`. With the Upcoming filter, the tab opens on today when today has an event, otherwise on the next event's date.
- Task 3: `./kotlin test -p android --include-module=events-impl --include-module=ui`; `./kotlin build -p android`; `scripts/lint.sh` (ktlint 0, detekt 0); `git diff --stat 0aee3e3 -- backend docs/api core/domain core/data` prints nothing. Preview: Event today.
- Whole phase on a device: open the Events tab. On a day with an event you see "TODAY · N EVENTS" and the featured card. Otherwise it opens on the next event's date with "TOMORROW", "IN N DAYS" or "NEXT UP".

## Changes by task

### Task 1: Lead-up label and singular count in the day heading
- `EventsUiState.kt` gets `DayLeadUp` (`Today`, `Tomorrow`, `InDays`, `NextUp`), an internal `dayLeadUp(selected, today, isNextEventDate)`, and `EventsUiState.dayLeadUp`, with today taken from `now` in EAT and the next date from `nextEventDate` anchored on today. The day heading shows `<lead-up> · <count>`; the empty day keeps "NO EVENTS".
- `events_count` is now a plurals resource (`EventsCount` is a `PluralStringResource`). This also changes the calendar week row's accessibility text to "1 event", so the Maestro taps in `event-detail.yaml` (1) and `event-rsvp.yaml` (8) were changed from "1 events" to "1 event" (reviewer fix round).
- New `EventsUiStateTest` covers 0, 1, 3, 7 and 8 days (next and not next), a past date, and a next event ten days out. The new previews are Tomorrow, In 3 days and Next up.
- Reviewer NOTE: there is no unit test for the singular count, which lives in the resource. The Next up preview shows it.

### Task 2: Open on the next event
- `EventsUiState.dateChosen` is set by `SelectDate`, `Previous` and `Next`, and reset on a home chapter change. `EventsViewModel` picks the date (today if it has an upcoming event, else the window's next date, else today) once the window holds an event that hasn't ended, or once the refresh settles. Under Past, and when switching filters, the date never moves.
- A past-only cached window now waits for the refresh instead of settling on today (reviewer fix round). A refresh that fails settles on today.
- `FakeEventRepository.addEvent(event)` was added (not in the task's file list) and listed in `core/testing/README.md`. Two existing tests now select today first.
- Tests cover cases (a) to (e) plus the past-only cache. Case (e) uses a February event, because March is outside the January window.
- Reviewer NOTE: the Maestro event flows still reach 23 Jan 2027 from wherever the tab opens. Their month loop makes no taps when the tab is already on January. They were checked by reading the flows, not run.
- The fix round ran on Sonnet.

### Task 3: Today's first event as the featured card; full checks
- `EventsUiState` gets `FeaturedDayEvent`, `FeaturedDayEventKind` and `featuredEvent`, which is non-null only for today under Upcoming with events.
- `EventsContent` shows `EventCardFeatured` first and leaves that event out of the compact cards. Its card and button both send `OpenEventClicked`, which opens `EventDetailKey`.
- New strings: kind, "Doors %1$s" and "Show my ticket". It reuses the `HomeMeetupSessions` plural and `EventsRsvpd`. There are 5 new state tests and an Event today preview.
- Lint fixes (reviewer fix round): braces on three `if`s in `EventsViewModel.kt` from Task 2, and wrapping in `EventsUiStateTest.kt` from Task 1.
- Reviewer NOTE: the NF1 check has to compare against `0aee3e3` (the phase's base), because the local `fix/events-calendar` ref is stale. Against `0aee3e3` it prints nothing.
- Reviewer NOTE: NF2 (200% font, TalkBack) is not checked without a device. The card passes the overline straight to `EventCardFeatured` and doesn't override its semantics.
- The implementer and the fix round ran on Sonnet.

### Fix: crash when the events list draws a row (found on the device)
- The app crashed on the Events tab with "Type of the key EventId(...) is not supported", because a `LazyColumn` row key was the `EventId` wrapper rather than a `String`. The key line predates this phase. It only became reachable once the tab started opening on a date with events. Both keys in `EventsContent.kt` now use `.value`, and no other list keys in events or home use typed IDs.
- No regression test: the repo has no Robolectric setup for Compose UI tests. The Maestro event flows cover it on the device.

### Bonus (at the user's request): "Add to calendar" with an .ics file
- `core/platform` `CalendarService.addEvent(event): DomainResult<Boolean>`.
  - `IcsCalendarFileBuilder` writes RFC 5545: CRLF line endings, lines folded at 75 octets (multi-byte safe), escaping, UTC `DTSTART`/`DTEND`, `UID <id>@android254.ke`, `URL android254://events/<id>`.
  - Android writes `cacheDir/calendar/<id>.ics`, shares it through a `FileProvider` (`${applicationId}.calendar`, declared in `androidApp`), and opens it with `ACTION_VIEW text/calendar`. If no app takes it (`ActivityNotFoundException` or `SecurityException`), it falls back to `ACTION_INSERT` with `CalendarContract` extras.
  - iOS presents the .ics in a share sheet; this is unverified.
- `FakeCalendarService` in `core/testing`.
- `platformModule` now holds the app's single `Clock` binding, moved from `EventsModule`.
- Event detail: both "Add to calendar" buttons (under the RSVP, and the "You're in" sheet's primary action, which then dismisses) send `AddToCalendarClicked`. A failure shows the "Couldn’t open your calendar." toast. `events-impl` now depends on `core/platform`.
- Reviewer NOTEs:
  - the hand-off to a calendar app is only checked on a device;
  - `.ics` files stay in the cache until the OS clears it;
  - `EventsModule`'s ViewModel lambda has no one-line reason comment (it didn't before either).

### Maestro flow fixes
- `event-detail.yaml` and `event-rsvp.yaml` tap the 23 Jan day with `"2027-01-23, 1 event.*"`, because the tab now opens with that day selected, which adds ", selected" to its label.
- Both scroll to the event title before tapping it, because at 2.0 font the month calendar pushes the card below the fold.

### Fix: calendar day numbers cut off at 200% font (found on the device)
- In `CalendarWeekRow`, shared by the month grid and the week row, the day number is now a one-line `BasicText` with `TextAutoSize.StepBased(minFontSize = 8.sp, maxFontSize = labelLarge.fontSize)`. At 1.0 it is unchanged. At 2.0 it shrinks to fit the 48dp circle instead of wrapping and clipping ("26" showed as "2"). The style, colours, touch target and semantics are unchanged. The existing `EventsContentPreview` 200% Month state shows it.
- The Maestro event flows now switch back to Week view after picking 23 Jan, so the event card is on screen even with the offline note or at 2.0 font.

### Maestro flows on the device and emulator
- Further flow fixes, from the Pixel Fold and the emulator:
  - `event-detail` checks for the fixture host "Twiga Cloud Services" (not "Savanna Cloud"), and matches `Amina Yusuf.*` and `.*Wi-Fi.*`.
  - `events` scrolls the filter chips to reach "Past" at 2.0 font.
  - `event-rsvp` scrolls to the RSVP badge, the buttons, the debug-menu options, the waitlist status and the inline failure messages before checking them, and waits for "Sending your RSVP…" to clear before scrolling to a timeout result.
- The lessons are in the `device-screenshots` skill.

## Deviations from spec

None
