# Phase 24: Events calendar fixes

## Goal

Make the Events calendar read a date window straight from Room instead of paging through a chapter's whole history, and bring the screen in line with the project rules. Today, online, the calendar loads every past event page by page before it can show this week, and its paging is driven from the Route.

## What This Phase Delivers

- A Room-backed read of a chapter's events between two EAT dates, exposed as `EventRepository.observeEvents(chapterId, from, to)`, with a matching fake.
- `refresh(chapterId)` and the events `RemoteMediator` no longer cut a synced chapter list back to its first page.
- `EventsViewModel` rebuilt on the date window: no `PagingData`, no `PagesChanged`, no paging logic in `EventsRoute`.
- Calendar dots that follow the Upcoming/Past filter.
- Calendar and day-list composables that take only the fields they need, with user-visible text in `Android254Strings`, a `LazyColumn` day list and kotlinx-datetime date arithmetic.
- An animated switch between week and month mode, where the selected week slides into its place in the month and stays on screen the whole time.
- No side drawer: the app shell's drawer and the Events "Open menu" button are removed.

## Changes From Current Behaviour

| Area | Today | After this phase |
|---|---|---|
| Loading online | Opening Events refreshes the chapter list down to its first page, then the Route pulls page after page from the API until the visible week is covered. Jumping months ahead pulls every page in between. | The calendar reads the visible month and the month either side from Room. Opening the screen runs one full refresh in the background; moving around the calendar never waits on the network. |
| Loading offline | Works from the synced list, so offline is faster and more complete than online. | Same path online and offline: Room first, refresh on top. |
| Event detail's refresh | `refresh(chapterId)` replaces the chapter list with the first page, so a later calendar read loses events past page one. | `refresh(chapterId)` stores the full list, as the background sync does. |
| Skeletons | Shown while pages load, and as extra rows under the day list while the next page appends. | Shown only while the window has no cached events and the first refresh is still running. No append skeletons. |
| Dots | Every event day shows a round dot (and a square for a workshop), whatever the filter. | Dots show only for events that match the Upcoming/Past filter, so a dot always means the list has something for that day. |
| Empty-day "next event" hint | Picks the next event from whatever pages happened to be loaded. | Picks the next matching event in the loaded window (up to the end of next month). An event later than that isn't suggested. |
| Workshop square for past events | Each visible event's sessions were fetched from the network when missing. | Unchanged: sessions are still observed per event, but only for events in the window. |
| Day list | A scrolling `Column`. | A `LazyColumn`; scroll resets when the date or filter changes, as today. |
| Week ↔ month switch | The calendar jumps between one row and the full month. | The calendar's height animates; the selected week slides from the top row to its place in the month while the rows above and below it are revealed, and the reverse happens on collapse. It never disappears or jumps. |
| Side drawer | Events' menu button opens an app drawer listing Home, Events, Community and Profile, the same tabs as the bottom bar or rail. | Removed, with the button. The bottom bar or rail is the only tab navigation. Called out in the PR description. |
| Text | Weekday letters, accessibility labels, "You're RSVP'd", "Online" and "Open menu" are hard-coded English. | They come from `Android254Strings`; the visible English wording stays the same. |

## Out of Scope

- An API date window (`?from=&to=` in the contract). Room holds the synced list, so the calendar doesn't need it until a chapter's history is too large to sync.
- Swiping between weeks and months (`HorizontalPager`).
- Removing the paged `observeEvents(chapterId)` and `EventRemoteMediator`; they stay, unused by the calendar, until a later phase decides their fate.
- Sharing date and time labels with Home (`HomeLabels.kt`) or moving them to `core/ui`, and translating month and weekday names.
- The disabled "My chapter" chip.
- Archiving `phase23-people` (separate PR).

## Success Criteria

- `./kotlin build -p android` passes, and the module tests named in each task pass.
- `EventsRoute` contains no paging code, and `EventsViewModel` has no `PagingData`, `cachedIn` or `PagesChanged`.
- After a refresh of a chapter with more than one page of events, every event is still in the chapter list (test in `core/data`).
- The Events previews show dots only for days with events that match the filter.
- Switching between week and month mode animates, with the selected week visible and moving smoothly the whole time (maintainer check on a device).
- No drawer code remains (`ModalNavigationDrawer`, `LocalOpenAppMenu`, `events_open_menu`), and the PR description says the drawer was removed and why.
- On a device, with the network off after a sync, the calendar shows the same events as with it on (maintainer check).

## Related Docs

- Architecture: paging and bounded-list decision (`docs/architecture.md`, "Unbounded list reads return `Flow<PagingData<T>>`"), chapter event lists and snapshot sync (phase 15 and 16 entries).
- Requirements: Events repository and fakes (`docs/requirements.md`, events and paging sections).
- Contract: `docs/api/contract.md`, the open question on a date window for chapter events (unchanged by this phase).
- Rules: `.claude/rules/android-ui.md`, `.claude/rules/code-structure.md`; preferences in `docs/preferences.md`.
