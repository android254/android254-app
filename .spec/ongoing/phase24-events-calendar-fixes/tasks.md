# Phase 24: Tasks

Module names differ from paths (e.g. `local`, `data`, `domain`, `testing`, `events-impl`); get the exact names from `./kotlin show modules`. Xcode is uninstalled: use `-p android --include-module=<name>`, not `-m`.

```
1. EventDao date-window query
   └─> 2. observeEvents(chapterId, from, to) in domain, data and fake
         └─> 4. EventsViewModel and EventsRoute on the window
               └─> 5. Calendar and day-list UI
                     └─> 7. Animate week ↔ month
                           └─> 8. Remove the side drawer
                                 └─> 6. Cleanup and full checks
3. refresh and mediator keep the full list
   (independent of 1–2; must land before 4 is checked on a device)
```

---

### Task 1: EventDao date-window query
**Serves:** R1
**Files:** `core/local/src/events/EventDao.kt`, `core/local/test/events/EventDaoWindowTest.kt` (new; use `test/support/InMemoryDatabase.kt`)

- [x] Add `@Transaction @Query` `observeChapterEventsBetween(chapterId: String, fromInclusive: Instant, toExclusive: Instant): Flow<List<EventWithDetails>>`: events joined to `chapter_event_list` for `chapterId`, with `startsAt >= fromInclusive AND startsAt < toExclusive`, ordered by `startsAt ASC, id ASC`. KDoc like the neighbouring queries (existing file).
- [x] Test: seed two chapters' lists; assert the query returns only the chapter's events inside the bounds, in order; an event exactly at `fromInclusive` is in, exactly at `toExclusive` is out.
- [x] Test: upserting a new in-range event into the chapter list makes it appear in the next emission.
- [x] Check: `./kotlin test -p android --include-module=<core local module>`
- [x] Commit: `feat(local): query a chapter's events by start time window`

### Task 2: `observeEvents(chapterId, from, to)` in domain, data and fake
**Serves:** R1
**Files:** `core/domain/src/repository/EventRepository.kt`, `core/data/src/events/OfflineFirstEventRepository.kt`, `core/data/test/events/OfflineFirstEventRepositoryTest.kt`, `core/testing/src/fakes/FakeEventRepository.kt`, `core/testing/test/fakes/FakeEventRepositoryTest.kt`, `core/testing/README.md`

Heavy task: dispatch the implementer on Sonnet.

- [x] Add `fun observeEvents(chapterId: ChapterId, from: LocalDate, to: LocalDate): Flow<List<Event>>` to `EventRepository` with KDoc in the file's format: emits the chapter's cached events whose start falls on an EAT date from `from` to `to` inclusive, ordered by `startsAt` then ID; reads the cache only; never fails; empty when nothing is cached; Guest: allowed (public).
- [x] Implement in `OfflineFirstEventRepository`: convert `from` to the instant of 00:00 EAT on `from` and `to` to 00:00 EAT on the day after `to` (use `core/domain/src/time/Eat.kt`'s zone), call `eventDao.observeChapterEventsBetween`, map with `EventWithDetails::toDomain`.
- [x] Implement in `FakeEventRepository` over its in-memory events, same bounds and order, emitting again when its events change. Add the function to `core/testing/README.md`'s list.
- [x] Tests (data, with the existing test setup): an event at 00:00 EAT on `from` and one at 23:59 EAT on `to` are emitted; events one minute outside are not; another chapter's event is not.
- [x] Tests (fake): the same bounds, and the emitted order.
- [x] Check: `./kotlin test -p android --include-module=<core data module>` and `--include-module=<core testing module>`
- [x] Commit: `feat(data): observe a chapter's events between two dates`

### Task 3: `refresh` and the mediator keep the full chapter list
**Serves:** R2
**Files:** `core/data/src/events/OfflineFirstEventRepository.kt`, `core/data/src/events/EventRemoteMediator.kt`, `core/data/test/events/OfflineFirstEventRepositoryTest.kt`, `core/data/test/events/EventRemoteMediatorTest.kt`

- [x] Change `refresh(chapterId)` to fetch every page (`fetchAllChapterEvents`) and store them as the chapter's full list in one transaction, the way `syncChapter` does (reuse its code path rather than copy it). Keep the return contract in the KDoc; update the KDoc text if it describes only the first page.
- [x] In `EventRemoteMediator.initialize()`, return `SKIP_INITIAL_REFRESH` when `eventDao.remoteKey(chapterId)?.lastSyncedAt` is not null, otherwise `LAUNCH_INITIAL_REFRESH`. Update the class KDoc to say so.
- [x] Test: with 45 events served in pages of 20, after `refresh` `eventDao.chapterEventIds` holds all 45 IDs in `startsAt` order, and a failed page leaves the previous list unchanged.
- [x] Test: `initialize()` returns `LAUNCH_INITIAL_REFRESH` with no remote key and `SKIP_INITIAL_REFRESH` after a stored sync.
- [x] Check: `./kotlin test -p android --include-module=<core data module>`
- [x] Commit: `fix(data): keep a chapter's full event list on refresh`

### Task 4: EventsViewModel and EventsRoute on the date window
**Serves:** R3, R4, R5, R6, R7
**Files:** `feature/events/events-impl/src/calendar/EventsCalendar.kt`, `feature/events/events-impl/src/list/viewmodel/EventsUiState.kt`, `feature/events/events-impl/src/list/viewmodel/EventsViewModel.kt`, `feature/events/events-impl/src/list/EventsRoute.kt`, `feature/events/events-impl/src/list/EventsContent.kt` (only what's needed to compile), `feature/events/events-impl/test/calendar/EventsCalendarTest.kt`, `feature/events/events-impl/test/list/viewmodel/EventsViewModelTest.kt`

Heavy task: dispatch the implementer on Sonnet.

- [x] In `EventsCalendar.kt` add `loadWindow(selectedDate): EventsDateRange` (first day of the previous month to the last day of the next month), `daySummaries(events, workshopEventIds, filter, now): Map<LocalDate, EventsDaySummary>` with `data class EventsDaySummary(val eventCount: Int, val hasWorkshop: Boolean)` counting only events matching the filter, and `nextEventDate(events, after, filter, now): LocalDate?`.
- [x] Rework `EventsUiState`: keep `selectedDate`, `calendarMode`, `timeFilter`, `homeChapter`, `now`, `rsvpedEventIds`, `workshopEventIds`; replace the paging fields with `windowEvents: List<Event>`, `refreshing: Boolean`, `refreshFailed: Boolean`, `homeChapterLoading`, `homeChapterError`; derive `daySummaries`, `selectedEvents`, `nextEventDate`, `isLoading`, `isOffline`, `isError` per R4. Remove `PagesChanged`, `sessionsReady`, `rangeCovered` and the append and pagination flags; keep the sealed `EventsEvent` and `EventsEffect` (drop `EventsEffect.Retry`; Retry is handled in the ViewModel).
- [x] Rework `EventsViewModel`: `combine(homeChapter, window distinct)` → `flatMapLatest { eventRepository.observeEvents(chapter.id, window.start, window.endInclusive) }` into `windowEvents`; one pipeline that combines `observeRsvp` and `observeSessions` for the window's events into `rsvpedEventIds` and `workshopEventIds`; call `refresh(chapterId)` when the home chapter first arrives or changes and on `EventsEvent.Retry`, setting `refreshing` and `refreshFailed` from the `DomainResult` with `onSuccess`/`onFailure`. Remove `PagingData`, `cachedIn` and `pageEvents`.
- [x] Strip `EventsRoute` to collecting state and effects and calling `EventsContent`; no `collectAsLazyPagingItems`, `snapshotFlow` or coverage code. Make `EventsContent` compile against the new state with the smallest change (Task 5 restructures it).
- [x] Tests, `EventsCalendarTest`: `loadWindow` for 15 Jun 2027, 10 Jan 2027 (window starts 1 Dec 2026) and 20 Dec 2027 (ends 31 Jan 2028); `daySummaries` with Upcoming and Past on a day holding one past and one upcoming event; `nextEventDate` with and without a later match. Delete tests of removed functions.
- [x] Tests, `EventsViewModelTest` (fakes from `core/testing`, assert emitted state only): loading then success; moving to March shows March's events; refresh failure with cached window events gives `isOffline`, without gives `isError`; Retry after a failure clears it; RSVP and Workshop marks for an in-window event; a home chapter change replaces the events.
- [x] Check: `./kotlin test -p android --include-module=<events impl module>` and `grep -rn "Paging\|pagingItems\|PagesChanged" feature/events/events-impl/src/list` prints nothing
- [x] Commit: `fix(events): load the calendar from a cached date window`

### Task 5: Calendar and day-list UI
**Serves:** R5, R7, R8, NF1
**Files:** `feature/events/events-impl/src/list/EventsContent.kt`, `feature/events/events-impl/src/detail/EventDetailPresentation.kt`, `feature/events/events-impl/src/EventDates.kt` (new, internal), `core/ui/composeResources/values/strings.xml`, `core/ui/src/resources/Android254Strings.kt`

Read `core/ui/README.md` first and reuse existing components.

- [x] Change `CalendarPanel(selectedDate, calendarMode, onEvent)`, `CalendarGrid(dates, selectedDate, today, daySummaries, onEvent)` and the day list (`selectedDate`, `events`, `rsvpedEventIds`, `isEmptyDay`, `nextEventDate`, callbacks) to take only these fields. Dots and the workshop mark read `daySummaries[date]`.
- [x] Move `formatEatTime` and the month and weekday helpers from `EventDetailPresentation.kt` into `EventDates.kt` (internal) and use them for the list's time line and the week, month and day labels; delete the list's own AM/PM code and `TimeZone.of("Africa/Nairobi")`.
- [x] Add strings for the weekday letters, the day's accessibility label and states ("today", "selected", "%d events", "Today, selected", "Today", "Selected", "Not selected"), "You're RSVP'd", "Online" and "Open menu", and use them; the visible English stays the same.
- [x] Make the day list a `LazyColumn` whose state is keyed on the selected date and filter.
- [x] Update `EventsPreviewProvider`: week, month, Past filter with an upcoming-only day (no dot), empty day with and without a next date, loading, error, offline. Keep `@Android254ScreenPreviews`, `@Android254WidePreviews` and `ScreenPreviewWrapper`.
- [x] Check: `./kotlin build -p android`; render the Events previews and confirm the Past preview shows no dot on the upcoming-only day.
- [x] Commit: `fix(events): pass calendar components only what they use`

### Task 6: Cleanup and full checks
**Serves:** R9, NF2
**Files:** `feature/events/events-impl/src/calendar/EventsCalendar.kt`, `feature/events/events-impl/src/list/EventsContent.kt`, `feature/events/events-impl/test/calendar/EventsCalendarTest.kt`, `.maestro/flows/events.yaml` (only if a selector broke)

- [x] Replace `daysInMonth`, `moveMonth` and `isLeapYear` with kotlinx-datetime month arithmetic (`plus(1, DateTimeUnit.MONTH)` clamps the day); keep `moveCalendar`'s behaviour.
- [x] Remove `nextPageCoverageDecision`, `visibleRangeCoverage`, `eventStartsInRange`, `EventsPageCoverageDecision` if Task 4 left any, the `IconButtonLabel` and `startOfWeek` wrappers, the always-true `Week || Month` check, and every inline fully qualified name (import instead).
- [x] Tests: `moveCalendar` month mode from 31 Jan 2027 → 28 Feb 2027, 31 Jan 2028 → 29 Feb 2028, 15 Dec 2027 → 15 Jan 2028 and back; week mode ±7 days.
- [x] Check: `scripts/lint.sh --format`, then `scripts/lint.sh`; `./kotlin build -p android`; `git diff --stat main -- backend docs/api` prints nothing. The `events` Maestro flow runs only with the maintainer's OK (no emulator or device without permission).
- [x] Commit: `refactor(events): use kotlinx-datetime and drop unused calendar code`

### Task 7: Animate between week and month mode
**Serves:** R10, NF1
**Files:** `feature/events/events-impl/src/list/EventsContent.kt`, `feature/events/events-impl/src/calendar/EventsCalendar.kt`, `feature/events/events-impl/test/calendar/EventsCalendarTest.kt`

Read `core/ui/README.md` first; if it lists motion tokens or an animation helper, use it.

- [x] In `EventsCalendar.kt` add `selectedWeekRow(selectedDate): Int`, the 0-based row of `selectedDate` in its month grid (the same rows `CalendarGrid` draws in month mode).
- [x] Make `CalendarGrid` always lay out the selected month's rows. Animate one progress value between week (0) and month (1) on `calendarMode`, with duration and easing taken from the Material 3 motion tokens. At 0 the visible height is one row and the content is offset up by `selectedWeekRow` rows, so the selected row sits where the week row is today; at 1 the height is the full month and the offset is 0. Interpolate both with the same progress, so the selected row slides down to its month position while the rows above appear from under the header and the rows below appear as the height grows. Clip to the visible height. No animation on first composition.
- [x] Keep the selected week's cells identical at both ends (same composables, dates, dots and selection), so nothing jumps or redraws. If week mode's seven dates don't match the selected row in month mode (e.g. the month grid blanks other months' days), stop and report it as a deviation rather than hiding it.
- [x] In week mode (and while collapsed), keep the hidden rows out of clicks and semantics (e.g. `clearAndSetSemantics {}` plus no click handler on rows outside the clip), so TalkBack reads seven days as it does today.
- [x] Tests, `EventsCalendarTest`: `selectedWeekRow` for a date in the first row, a middle row, and the last row of a six-row month.
- [x] Check: `./kotlin test -p android --include-module=<events impl module>` and `./kotlin build -p android`; render the Events week and month previews and confirm they look as they did after Task 5. The motion itself is the maintainer's device check (no emulator or device without permission).
- [x] Commit: `feat(events): animate the calendar between week and month`

### Task 8: Remove the side drawer
**Serves:** R11
**Files:** `shared/src/navigation/AppShell.kt`, `core/navigation/src/LocalAppMenu.kt` (delete), `feature/events/events-impl/src/list/EventsRoute.kt`, `feature/events/events-impl/src/list/EventsContent.kt`, `core/ui/composeResources/values/strings.xml`, `core/ui/src/resources/Android254Strings.kt`

- [x] In `AppShell.kt`, remove the `ModalNavigationDrawer`, `drawerState`, `ModalDrawerSheet` and the `LocalOpenAppMenu` provider; the shell renders its content and bottom bar or rail directly. Keep `AppShellPreviewProvider`'s cases.
- [x] Delete `core/navigation/src/LocalAppMenu.kt`. Remove `onOpenMenu` from `EventsRoute`, `EventsContent` and `EventsHeader`, and the menu `IconButton`; the rest of the header keeps its place. Update the Events previews.
- [x] Delete `events_open_menu` and `EventsOpenMenu`, and any import or helper left with no callers.
- [x] Add to the walkthrough's Task 8 entry a line starting `PR note:` saying that the side drawer was removed because it only repeated the bottom bar's tabs and isn't needed yet.
- [x] Check: the R11 grep prints nothing; `./kotlin build -p android`; `./kotlin test -p android --include-module=<shared module>`.
- [x] Commit: `refactor(navigation): remove the unused side drawer`
