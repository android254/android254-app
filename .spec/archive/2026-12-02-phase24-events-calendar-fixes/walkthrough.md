# Phase 24: Walkthrough

## Current state

- Shipped: the Events calendar reads a month-either-side date window from Room (`observeEvents(chapterId, from, to)`); `refresh(chapterId)` keeps the full chapter list and the mediator skips its initial refresh once synced; `EventsViewModel` and `EventsRoute` have no paging; dots follow the Upcoming/Past filter; calendar components take only what they use, with strings in `Android254Strings`; week ↔ month animates; the side drawer is gone; month arithmetic uses kotlinx-datetime.
- Deferred (overview): API date window, swiping between weeks and months, removing the paged `observeEvents(chapterId)` and `EventRemoteMediator`, sharing date labels with Home or `core/ui`, the "My chapter" chip.
- Open: `scripts/lint.sh` fails only on detekt TooManyFunctions in `EventDao.kt` (deleting the dead paging queries should clear it); Retry does nothing when the home chapter failed to load; `now` goes stale after midnight.
- Not yet checked by the maintainer: Events previews rendered, week ↔ month motion and online/offline on a device, the `events` Maestro flow.
- Next phase (events fixes, planned from the post-phase audit): rename `EventPlaceholderKey` to `EventDetailKey` and fix the `events/item/<id>` deep link; "Show upcoming" and offline empty-day bugs; detail refresh scope and repeating toast; delete the dead paging code.
- `core/navigation/src/LocalAppMenu.kt` now holds only `LocalOpenNotifications` and could be renamed.

## How to verify

- Tests: `./kotlin test -p android --include-module=local --include-module=data --include-module=testing --include-module=events-impl --include-module=shared`
- Build: `./kotlin build -p android`
- Lint: `scripts/lint.sh` (only the known detekt item on `EventDao.kt`)
- Greps print nothing: `grep -rn "Paging\|pagingItems\|PagesChanged" feature/events/events-impl/src/list`; `grep -rn "ModalNavigationDrawer\|LocalOpenAppMenu\|events_open_menu\|EventsOpenMenu" shared core feature`
- No backend or contract change: `git diff --stat main -- backend docs/api` prints nothing.
- Maintainer: render the Events previews (the Past preview has no dot on the upcoming-only day; week and month look right); on a device, watch week ↔ month both ways, compare the calendar online and offline after a sync, and run the `events` Maestro flow.

## Changes by task

### Task 1: EventDao date-window query
- `core/local/src/events/EventDao.kt`: `observeChapterEventsBetween(chapterId, fromInclusive, toExclusive)`, joined to `chapter_event_list` and ordered by `startsAt`, then `id`.
- `core/local/test/events/EventDaoWindowTest.kt` (new): covers the bounds, other chapters, the ID tie-break and a live re-emission. The re-emission test skips intermediate emissions, because the upsert and the list append are separate transactions.
- Reviewer NOTE: no test for the empty-cache case (not required by R1).
### Task 2: `observeEvents(chapterId, from, to)` in domain, data and fake
- `EventRepository`: an `observeEvents(chapterId, from, to)` overload next to the paged one, with KDoc. `OfflineFirstEventRepository` converts the dates to EAT day starts, with `to` plus one day as the exclusive end, and calls `observeChapterEventsBetween`.
- `FakeEventRepository`: implemented over its constructor `val` events through `conditions.read`. It emits once, because the fake has no way to change its events, so the "emits again" bullet doesn't apply. Re-emission is covered by Task 1's DAO test. README list updated.
- Tests: data covers the bounds and another chapter's event; the fake covers the bounds and the order. The fake's tests use a `startingAt` helper so `doorsOpenAt` and `endsAt` move with the start, and the data test's `eventDto` helper gained `chapterId`.
- Fix round: import order (lint). Reviewer NOTE: lint still fails only on Task 1's files (see Current state).
### Task 3: `refresh` and the mediator keep the full chapter list
- `OfflineFirstEventRepository.refresh` fetches every page, then stores them through a new private `storeChapterList`, which `syncChapter` also uses. A failed page writes nothing. `storeFirstPage` stays for the mediator.
- `EventRemoteMediator.initialize()` returns SKIP once `lastSyncedAt` is set and LAUNCH before that. The KDoc is updated.
- Tests: 45 events in pages of 20 are all stored in order; a failed page leaves the old list; `initialize()` both ways. The existing `observeEventsWhenUnreachableStillReturnsTheCachedEvents` now asserts cached events with no fetch.
- Reviewer NOTE: that test's name no longer fits (rename it to e.g. `observeEventsReturnsTheCachedEventsWithoutFetching`). Its `remaining == 1` check tests that no fetch happened rather than a result.
### Task 4: EventsViewModel and EventsRoute on the date window
- `EventsCalendar.kt`: `loadWindow`, `daySummaries` and `EventsDaySummary`, and `nextEventDate`. It also removed `visibleDateRange`, `eventStartsInRange`, `visibleRangeCoverage`, `nextPageCoverageDecision` and `EventsPageCoverageDecision` and their tests, so that part of Task 6 is already done.
- `EventsUiState` and `EventsViewModel` work on `windowEvents` with `refreshing` and `refreshFailed`, and one RSVP/sessions pipeline. `refresh` runs on a chapter change and on Retry (only when a chapter is loaded). The Route only collects. `EventsContent` was changed just enough to compile: dots use `daySummaries`, and the append skeletons are gone.
- Tests: `EventsCalendarTest` covers the window, summaries and next date. `EventsViewModelTest` builds its events from the home chapter's id (`Fixtures.me.homeChapter` is Mombasa), and drives failure and recovery through `FakeConditionsState(offline = …)`. 52 tests pass.
- Reviewer NOTES: a Retry after a home-chapter failure is a visible no-op, and `now` goes stale after midnight without an emission.
### Task 5: Calendar and day-list UI
- `EventsContent.kt`: `CalendarPanel` (also takes `today` and `daySummaries` to pass down), `CalendarGrid` and `SelectedDayList` take only the fields they use. The day list is a `LazyColumn` inside `key(selectedDate, timeFilter)`. `Filters` takes only `timeFilter`.
- `EventDates.kt` (new): `formatEatTime`, `weekday`, `month` and a new `fullMonth`, moved from `EventDetailPresentation.kt`, with one import change in `EventDetailContent.kt`. The list's own AM/PM code and `TimeZone.of` are gone.
- 22 strings in `core/ui` (`strings.xml`, `Android254Strings`): weekday letters, day and state labels, "You're RSVP'd", "Online", "Open menu". The README is unchanged, since no component changed.
- Previews: week, month, Past with an upcoming-only day, empty day with and without a next date, loading, error, offline.
- Reviewer NOTES: `IconButtonLabel`, `startOfWeek` and `Week || Month` are left for Task 6. The previews were judged from the provider, not rendered.

## Deviations from spec

None.
### Task 7: Animate between week and month mode
- `EventsCalendar.kt`: `selectedWeekRow(selectedDate)`, tested on August 2026 (six rows): 1 Aug → 0, 20 Aug → 3, 31 Aug → 5.
- `EventsContent.kt`: `CalendarGrid` always lays out the month's rows in a clipped `CalendarWeeksLayout`; one `animateFloatAsState` progress (`DURATION_MEDIUM_MILLIS`, `emphasizedDecelerate`) drives height and offset, snaps under reduce motion, and doesn't animate on first composition.
- Week and month share one `CalendarWeekRow`; week mode's seven dates match the month's selected row, so no deviation. In week mode the other rows get `clearAndSetSemantics {}` and no `selectable`.
- Reviewer NOTE: preview rendering and the device motion check remain the maintainer's.
### Task 8: Remove the side drawer
- `AppShell.kt`: no `ModalNavigationDrawer`, `drawerState`, `ModalDrawerSheet` or `LocalOpenAppMenu` provider; the shell renders content and bar or rail directly.
- `EventsRoute`, `EventsContent`, `EventsHeader`: `onOpenMenu` and the menu button removed; the header keeps the logo, title and notifications button. Previews updated. `events_open_menu` / `EventsOpenMenu` deleted.
- `core/navigation/src/LocalAppMenu.kt` kept (task said delete): it also holds `LocalOpenNotifications`, still used by the shell and the Events header; only `LocalOpenAppMenu` was removed. Renaming the file is a possible follow-up.
- Reviewer NOTE: `Android254Icons.Menu` stays; `IconCatalog.kt` still references it.
- PR note: the side drawer was removed because it only repeated the bottom bar's tabs and isn't needed yet.
### Task 6: Cleanup and full checks
- `EventsCalendar.kt`: `moveMonth`, `daysInMonth` and `isLeapYear` replaced by kotlinx-datetime `plus/minus(…, DateTimeUnit.MONTH)`; `moveCalendar` behaves as before. `startOfWeek` wrapper removed.
- `EventsContent.kt`: `IconButtonLabel` removed (call sites use `IconButton`), inline `kotlin.time.Duration` names imported, an unused import dropped, and two inline `if`s from Task 7 given braces for lint.
- The always-true `Week || Month` check was already gone after Task 7; its replacement (`calendarMode == Month || index == selectedRow`) is a real condition and stays. Coverage code was already removed in Task 4.
- Tests: `moveCalendar` month cases (31 Jan → 28 Feb 2027, 31 Jan → 29 Feb 2028, 15 Dec 2027 ↔ 15 Jan 2028) and week ±7 days. Moving back from 28 Feb gives 28 Jan; the test asserts that.
- `EventDaoWindowTest.kt`: ktlint fixes from `--format`. Lint still fails on the detekt TooManyFunctions on `EventDao.kt`, left for the maintainer.
- Maestro flow not run (no device permission).
- Reviewer NOTE: NF2 holds (no backend or contract diff).
