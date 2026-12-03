# Phase 26: Tasks

Module names differ from paths: the events module is `events-impl`, and core/ui is `ui`. Xcode is uninstalled, so use `-p android --include-module=<name>`, not `-m`. Don't boot an emulator, run `./kotlin run` or use adb.

```
1. Lead-up label and singular count in the day heading      (independent)
2. Open on the next event                                   (independent)
   └─> 3. Today's first event as the featured card; full checks   (after 1 and 2)
```

---

### Task 1: Lead-up label and singular count in the day heading
**Serves:** R2
**Files:** `feature/events/events-impl/src/list/viewmodel/EventsUiState.kt`, `feature/events/events-impl/src/list/EventsContent.kt` (day heading and `EventsPreviewProvider`), `feature/events/events-impl/test/list/viewmodel/` (new or existing test), `core/ui/composeResources/values/strings.xml`, `core/ui/src/resources/Android254Strings.kt`

- [x] In `EventsUiState.kt`, add `sealed interface DayLeadUp` with `Today`, `Tomorrow`, `InDays(days: Int)` and `NextUp` (all `data object`, except the `data class InDays`). Add an internal pure function `dayLeadUp(selected: LocalDate, today: LocalDate, isNextEventDate: Boolean): DayLeadUp?`:
  - `Today` at 0 days;
  - `Tomorrow` at 1;
  - `InDays(n)` at 2–7;
  - `NextUp` at more than 7 days when `isNextEventDate`;
  - otherwise `null`.
  Expose `val dayLeadUp: DayLeadUp?` on `EventsUiState`. `isNextEventDate` is true when `selectedDate` is the first date after today with an event matching the filter in the window. Reuse the existing `nextEventDate` helper, called with today as the anchor.
- [x] Strings: `events_lead_up_today` "Today", `events_lead_up_tomorrow` "Tomorrow", `events_lead_up_in_days` "In %1$d days", `events_lead_up_next` "Next up". Make the count singular-aware: use a plural resource or a separate `events_count_one` "%1$d event", whichever `Android254Strings` already supports. Keep `EventsCount`'s callers working.
- [x] In the day heading, render the overline as `<lead-up> · <count>` in uppercase, the way the existing count overline is styled, and just the count when `dayLeadUp` is null. The empty day keeps "NO EVENTS".
- [x] Tests (assert returned values):
  - `dayLeadUp` for 0, 1, 3 and 7 days;
  - 8 days with `isNextEventDate` true (`NextUp`) and false (`null`);
  - yesterday (`null`).
  - State test: a window whose only upcoming event is 10 days out, with that date selected, gives `NextUp`.
- [x] Previews: add `EventsPreviewProvider` states for Lead-up tomorrow, In 3 days and Next up (one event, "NEXT UP · 1 EVENT"). Keep the existing annotations and `ScreenPreviewWrapper`.
- [x] Check: `./kotlin test -p android --include-module=events-impl --include-module=ui`; `./kotlin build -p android`
- [x] Commit: `feat(events): label the selected day with how soon it is`

### Task 2: Open on the next event
**Serves:** R1
**Files:** `feature/events/events-impl/src/list/viewmodel/EventsViewModel.kt`, `feature/events/events-impl/src/list/viewmodel/EventsUiState.kt`, `feature/events/events-impl/test/list/viewmodel/EventsViewModelTest.kt`

- [ ] Add `dateChosen: Boolean = false` to `EventsUiState`. `SelectDate`, `Previous` and `Next` set it to true. A home chapter change resets it to false.
- [ ] In `EventsViewModel`, when window events arrive and `dateChosen` is false and the filter is Upcoming, set `selectedDate`:
  - to today when today has an event matching Upcoming (ends at or after `now`);
  - otherwise to the window's earliest later date with one (`nextEventDate` anchored on today);
  - otherwise leave it on today.
  Then set `dateChosen = true`. An emission with an empty window before the first refresh finishes doesn't count: pick on the first non-empty emission, or after the refresh completes. Use `setState { copy(...) }`, with no new public API.
- [ ] The Past filter at open, and switching filters, never move the date.
- [ ] Tests, `EventsViewModelTest` (fakes from `core/testing`, fixed clock, assert emitted state):
  - (a) An event today keeps `selectedDate == today`.
  - (b) No event today and one 4 days out gives `selectedDate == today + 4`.
  - (c) No upcoming event gives today and `isEmptyDay`.
  - (d) `SelectDate(today + 1)`, then a new event added to the fake, keeps `today + 1`.
  - (e) A home chapter change to a chapter whose next event is on another date moves to that date.
  - Update existing tests that assumed the tab always opens on today.
- [ ] Check: `./kotlin test -p android --include-module=events-impl`
- [ ] Commit: `feat(events): open the Events tab on the next event`

### Task 3: Today's first event as the featured card; full checks
**Serves:** R3, NF1, NF2
**Files:** `feature/events/events-impl/src/list/viewmodel/EventsUiState.kt`, `feature/events/events-impl/src/list/EventsContent.kt` (the day list and `EventsPreviewProvider`), `feature/events/events-impl/src/list/EventsRoute.kt` (only if navigation changes), `feature/events/events-impl/test/list/viewmodel/EventsViewModelTest.kt`, `core/ui/composeResources/values/strings.xml`, `core/ui/src/resources/Android254Strings.kt`

Heavy task: dispatch the implementer on Sonnet. Read `core/ui/README.md` (EventCard) first.

- [ ] In `EventsUiState.kt`, add a small UI model `FeaturedDayEvent(eventId, kind: Meetup | Workshop, startsAt, endsAt, title, venue: String?, doorsOpenAt, isOnline, going: Boolean, attendeeNames: List<String>, extraAttendees: Int, sessionCount: Int)`, and `val featuredEvent: FeaturedDayEvent?`.
  - It's non-null only when `selectedDate` is today, the filter is Upcoming, and `selectedEvents` isn't empty. It's built from the first of `selectedEvents`.
  - Workshop when the event has a Workshop session, using the same test as the calendar's square mark.
  - `going` comes from the same RSVP data the "You're RSVP'd" badge uses.
  - Attendees come from `Event.attendees` and `goingCount`, the way Home builds its meetup card.
  `selectedEvents` stays as is, and the day list skips the featured event in its compact cards.
- [ ] In `EventsContent`, show `EventCardFeatured` above the compact cards when `featuredEvent` is set:
  - **Overline:** "MEETUP · <start> – <end> EAT" or "WORKSHOP · …", using `events-impl`'s shared EAT time formatting.
  - **Venue line:** "<venue> · Doors <time>", or the existing "Online" string.
  - **RSVP badge:** `StatusBadge("You're RSVP'd", Success, showIcon = true)` when going.
  - **Attendees** and **sessions label:** "N SESSIONS".
  - **Action label:** "Show my ticket" when `going` and not online, otherwise the existing `home_meetup_action` string.
  - `onAction` and `onClick` both send the event that opens `EventDetailKey(eventId)` (the same event the compact card sends).
  New strings: `events_kind_meetup` "Meetup", `events_kind_workshop` "Workshop", `events_doors` "Doors %1$s", `events_show_ticket` "Show my ticket". Reuse existing strings where one already says the same thing.
- [ ] Tests (assert state):
  - Today with two events (09:30 meetup, 14:30 workshop): `featuredEvent` is the 09:30 one with `kind == Meetup`, and `going` matches the fake RSVP.
  - Selecting tomorrow gives `featuredEvent == null`.
  - Today under Past gives `null`.
  - An online event today has `isOnline == true`.
- [ ] Previews: add an Event today state (featured meetup, RSVP'd, plus the compact workshop) to `EventsPreviewProvider`, matching Figma `2396:16427`. The screen annotations already cover dark, 200% font and 412 wide.
- [ ] Check: `./kotlin test -p android --include-module=events-impl --include-module=ui`; `./kotlin build -p android`; `scripts/lint.sh --format`, then `scripts/lint.sh` passes; `git diff --stat fix/events-calendar -- backend docs/api core/domain core/data` prints nothing.
- [ ] Commit: `feat(events): feature today's event on the Events tab`
