# Phase 26: Walkthrough

## Current state

- Branch `feat/events-next-event`, off `fix/events-calendar` (not pushed).
- Done: Task 1 (lead-up label and singular count) and Task 2 (open on the next event).
- Next: Task 3 (today's first event as the featured card, then the full checks; the implementer runs on Sonnet).
- Known limit: if the cache holds a later event and the refresh then adds an earlier one, the tab stays on the later date. R1 says the pick happens once.
- iOS tests are edited but not run, because Xcode is uninstalled. The Maestro taps were changed but not run.

## How to verify

- Task 1: `./kotlin test -p android --include-module=events-impl --include-module=ui`; `./kotlin build -p android`; `grep -rn "1 events" .maestro` prints nothing. Previews: Lead-up tomorrow, In 3 days, Next up ("NEXT UP · 1 EVENT").
- Task 2: `./kotlin test -p android --include-module=events-impl --include-module=testing`. With the Upcoming filter, the tab opens on today when today has an event, otherwise on the next event's date.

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

## Deviations from spec

None
