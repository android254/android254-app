# Phase 24: Specification

## Requirements

### R1. Events by date window
- `EventRepository.observeEvents(chapterId, from, to)` emits the chapter's events whose start falls on an EAT date from `from` to `to`, both inclusive, ordered by `startsAt` then ID.
- It reads Room only, emits again whenever the cached events change, and emits an empty list when nothing is cached. It never fails and never calls the network.
- `FakeEventRepository` implements it over its in-memory events with the same order and bounds.
- **Check:** `core/local`, `core/data` and `core/testing` tests: an event at 00:00 EAT on `from` and at 23:59 EAT on `to` are included, ones a minute outside are not, other chapters' events are not, and a new cached event appears in the next emission.

### R2. Refresh keeps the full chapter list
- `refresh(chapterId)` stores every page of the chapter's events, replacing the chapter's list the way the background sync does, so no event past the first page drops out.
- The events `RemoteMediator` skips its initial refresh when the chapter list has been synced before (`lastSyncedAt` is set), and launches it otherwise.
- **Check:** `core/data` tests: with 45 events served in pages of 20, after `refresh` the chapter's cached IDs are all 45; the mediator's `initialize()` returns `SKIP_INITIAL_REFRESH` after a sync and `LAUNCH_INITIAL_REFRESH` before one.

### R3. Calendar loads its window from Room
- The Events screen observes one window: from the first day of the month before the selected date's month to the last day of the month after it. The window is the same in week and month mode, and changes only when the selected month changes.
- Selecting a date, moving week or month, and switching mode never trigger a network call.
- `EventsRoute` holds no paging code; `EventsViewModel` doesn't use `PagingData`.
- **Check:** `EventsViewModelTest`: moving from 24 Jan 2027 to 10 Mar 2027 shows the fake's March events; `EventsCalendarTest` covers the window for a mid-month date, January (crosses the year back) and December (crosses forward); `grep -n "Paging\|pagingItems" feature/events/events-impl/src/list` finds nothing.

### R4. Refresh, loading and failure states
- When the home chapter is known, and on Retry, the ViewModel calls `refresh(chapterId)` once.
- Loading (skeletons): a refresh is running and the window has no events.
- Offline note: the last refresh failed and the window has events.
- Error state: the home chapter failed to load, or the last refresh failed and the window has no events.
- A changed home chapter clears the window's events and refreshes the new chapter.
- **Check:** `EventsViewModelTest` asserts the emitted state for each: loading, success, refresh failure with and without cached events, Retry recovering, and a home chapter change.

### R5. Dots follow the filter
- A day shows the round event dot only when it has an event matching the Upcoming/Past filter (Upcoming: `endsAt` at or after now; Past: before now), and the square workshop mark only when one of those matching events has a Workshop session.
- **Check:** `EventsCalendarTest` for the day-summary function with Upcoming and Past; the Events previews with the Past filter show no dot on a day with only an upcoming event.

### R6. RSVP and workshop marks for the window only
- The "You're RSVP'd" badge and the workshop mark are worked out only for events in the window, in one pipeline, and update when RSVPs or sessions change.
- **Check:** `EventsViewModelTest`: RSVPing to an event in the window marks it; a Workshop session on an event in the window marks it; an RSVP to an event outside the window doesn't appear in the state.

### R7. Empty-day suggestion
- An empty selected day suggests the earliest later date in the window with an event matching the filter, or no suggestion when there isn't one.
- **Check:** `EventsCalendarTest` or `EventsViewModelTest` on the suggestion value; the empty-day preview.

### R8. Screen follows the UI rules
- `CalendarPanel`, `CalendarGrid` and the day list take only the fields they use, not `EventsUiState`.
- Weekday letters, accessibility labels and states, "You're RSVP'd", "Online" and "Open menu" come from `Android254Strings`.
- The day list is a `LazyColumn`. Event times use the shared EAT time formatting already in `events-impl` (`formatEatTime`), not a second hand-written formatter.
- Previews cover week, month, Past filter, empty day, loading, error and offline, via `@PreviewParameter` and the project's screen preview annotations and wrapper.
- **Check:** read `EventsContent.kt`; render the previews; `./kotlin build -p android`.

### R9. Calendar date code is plain and dead code is gone
- Month moves and month lengths use kotlinx-datetime instead of hand-written `daysInMonth`, `moveMonth` and leap-year code; moving from 31 Jan lands on the last day of February.
- No inline fully qualified names, one-line wrapper composables, always-true conditions or functions left unused by the paging removal (`nextPageCoverageDecision`, `visibleRangeCoverage`, `eventStartsInRange`, `EventsPageCoverageDecision`).
- **Check:** `EventsCalendarTest` (31 Jan 2027 → 28 Feb 2027; 31 Jan 2028 → 29 Feb 2028; Dec → Jan crosses the year); `scripts/lint.sh` passes.

### R10. Week and month mode animate between each other
- Switching from week to month mode animates the calendar's height from one row to the month's rows. At the same time, the row holding the selected date slides from the top of the grid down to its place in the month: the rows before it are revealed from under the weekday header, and the rows after it as the height grows. Switching back reverses this.
- The selected week stays on screen for the whole animation and moves continuously. Its cells are the same at both ends (same dates, dots and selection), so the selected day never jumps, disappears or redraws.
- In week mode, the hidden rows are not shown, can't be tapped and aren't in the accessibility tree; TalkBack reads seven days, as it does today.
- The implementer picks the duration and easing from the Material 3 motion tokens. No other calendar animation is added, though moving between months with five and six rows may animate the height too.
- **Check:** `EventsCalendarTest` on the selected date's row index in the month grid (first row, middle row, last row of a six-row month); the week and month previews render the same as before the change; read the semantics in week mode; the maintainer watches the switch both ways on a device.

### R11. No side drawer
- The app shell has no navigation drawer, and the Events header has no menu button. Every tab stays reachable from the bottom bar or rail.
- `LocalOpenAppMenu` and the `events_open_menu` string are deleted, along with anything else left with no callers.
- The PR description says the drawer was removed because it only repeated the bottom bar's tabs and there's no need for it yet (the docs already list it as post-MVP).
- **Check:** `grep -rn "ModalNavigationDrawer\|LocalOpenAppMenu\|events_open_menu\|EventsOpenMenu" shared core feature` prints nothing; `./kotlin build -p android`; `./kotlin test -p android --include-module=<shared module>`; the walkthrough has the PR note.

## Non-Functional Requirements

- **NF1. Accessibility unchanged:** each day still reads as a radio button with date, today, event count and selected state; the count is always known now that the window is local. Checked by reading the semantics block and on the maintainer's TalkBack pass.
- **NF2. No backend or contract change:** nothing in `backend/` or `docs/api/contract.md` changes. Checked with `git diff --stat main -- backend docs/api`.
