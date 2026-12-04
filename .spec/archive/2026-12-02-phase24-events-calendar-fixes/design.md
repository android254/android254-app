# Phase 24: Design

### The calendar reads a date window from Room, not the API
**Decision:** Add `observeEvents(chapterId, from, to): Flow<List<Event>>` backed by an `EventDao` query over the chapter's list, filtered by `startsAt`. No API date window.
**Why:** The background sync already stores every event of the home chapter, so the data is local. Paging from the oldest event made the calendar's cost grow with the chapter's history and made online slower than offline.
**Tradeoff:** A chapter that has never been synced shows nothing until its first refresh finishes. Only the home chapter is shown, and the screen refreshes it on open, so this is the first-launch case only.

### A date window is a bounded list
**Decision:** The window read returns `Flow<List<Event>>`, not `PagingData`.
**Why:** The architecture keeps `PagingData` for unbounded lists. Three months of one chapter's meetups is a handful of events.
**Tradeoff:** If a chapter ever runs many events a day, the window would need paging; the API window (contract open question) would come first.

### The window is the selected month plus one month either side
**Decision:** Window = first day of the previous month through the last day of the next month, the same in week and month mode.
**Why:** Moving one week or one month never leaves a loaded window empty for a frame, and the window only changes when the selected month does.
**Tradeoff:** The empty-day hint can't see past the end of next month.

### `refresh` stores the full list; the mediator skips its initial refresh once synced
**Decision:** `refresh(chapterId)` fetches every page and replaces the list as a snapshot (the sync's path). `EventRemoteMediator.initialize()` returns `SKIP_INITIAL_REFRESH` when the chapter's `lastSyncedAt` is set.
**Why:** Both currently cut a synced list back to page one, which the window read would then show as missing events. Following Now in Android, the sync owns freshness.
**Tradeoff:** A refresh is several requests for a long history. The paged reader no longer refreshes on open after a sync; it has no callers after this phase.

### Dots follow the Upcoming/Past filter
**Decision:** A day's dot and workshop mark count only events that match the current filter (maintainer, 2026-12-01).
**Why:** A dot should always mean the list below has something for that day.
**Tradeoff:** Switching to Past changes which days are marked.

### Workshop and RSVP marks stay per-event streams, bounded to the window
**Decision:** Keep `observeSessions(eventId)` and `observeRsvp(eventId)` per event, but only for the window's events, in one combined pipeline. No new repository functions for them.
**Why:** The window holds few events, and `observeSessions` still fetches sessions for past events that sync skipped, which keeps today's workshop marks.
**Tradeoff:** One stream per event in the window; acceptable at meetup volumes.

### Week ↔ month switch slides the selected week into place (2026-12-01)
**Decision:** Add R10. The grid always lays out the selected month's rows. Week mode is that grid clipped to the selected date's row, and the switch animates the clip and offset, so the selected week slides to its month row while the other rows are revealed around it. The implementer picks the duration and easing from the Material 3 motion tokens (maintainer, 2026-12-01).
**Why:** You can follow the selected day through the change, as in most calendar apps. A plain `animateContentSize` would make the selected week jump from the top row to its place in the month as the animation starts. The week can't stay fixed on screen, since the weekday header above the grid doesn't move, so it slides instead.
**Tradeoff:** This goes past the phase goal (data loading and the UI rules). It's included because Task 5 already rewrites `CalendarGrid`. The grid composes a whole month even in week mode, so the hidden rows have to be kept out of semantics and clicks by hand.

### Remove the side drawer (2026-12-01)
**Decision:** Add R11. Delete the app shell's `ModalNavigationDrawer`, `LocalOpenAppMenu` and the Events menu button and its string. Say so in the PR (maintainer, 2026-12-01).
**Why:** The drawer only repeats the four tabs that are already on the bottom bar or rail, only Events opens it, and the docs list it as post-MVP. There's no need for it now.
**Tradeoff:** If a drawer comes back later (Settings or other non-tab destinations), it's rebuilt from scratch. This goes past the phase goal; it's included because it touches the Events header that this phase already rewrites.

### Date and time labels stay in `events-impl`
**Decision:** The list reuses `formatEatTime` and the month and weekday helpers already in `events-impl` (`EventDetailPresentation.kt`), moved to one internal file. Sharing them with Home or `core/ui` is left for later.
**Why:** Keeps the phase on the calendar; Home has its own copies (`HomeLabels.kt`).
**Tradeoff:** Three features still format EAT dates separately.
