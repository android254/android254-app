# Phase 26: Walkthrough

## Current state

- Branch `feat/events-next-event`, off `fix/events-calendar` (not pushed).
- Done: Task 1 (lead-up label and singular count).
- Next: Task 2 (open on the next event).
- iOS tests are edited but not run, because Xcode is uninstalled. The Maestro taps were changed but not run.

## How to verify

- Task 1: `./kotlin test -p android --include-module=events-impl --include-module=ui`; `./kotlin build -p android`; `grep -rn "1 events" .maestro` prints nothing. Previews: Lead-up tomorrow, In 3 days, Next up ("NEXT UP · 1 EVENT").

## Changes by task

### Task 1: Lead-up label and singular count in the day heading
- `EventsUiState.kt` gets `DayLeadUp` (`Today`, `Tomorrow`, `InDays`, `NextUp`), an internal `dayLeadUp(selected, today, isNextEventDate)`, and `EventsUiState.dayLeadUp`, with today taken from `now` in EAT and the next date from `nextEventDate` anchored on today. The day heading shows `<lead-up> · <count>`; the empty day keeps "NO EVENTS".
- `events_count` is now a plurals resource (`EventsCount` is a `PluralStringResource`). This also changes the calendar week row's accessibility text to "1 event", so the Maestro taps in `event-detail.yaml` (1) and `event-rsvp.yaml` (8) were changed from "1 events" to "1 event" (reviewer fix round).
- New `EventsUiStateTest` covers 0, 1, 3, 7 and 8 days (next and not next), a past date, and a next event ten days out. The new previews are Tomorrow, In 3 days and Next up.
- Reviewer NOTE: there is no unit test for the singular count, which lives in the resource. The Next up preview shows it.

## Deviations from spec

None
