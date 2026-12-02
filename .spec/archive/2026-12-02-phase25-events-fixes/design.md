# Phase 25: Design

### The event detail key is `EventDetailKey`
**Decision:** Rename `EventPlaceholderKey` to `EventDetailKey` in `feature/events/events-api/src/EventsKeys.kt`, named like `JobDetailKey` in `JobsKeys.kt` (maintainer, 2026-12-02).
**Why:** It's the real key for the event detail screen, not a placeholder; analytics already reports it as "EventDetail".
**Tradeoff:** The serialized class name changes, so a back stack saved by an older build with this key won't restore. Process-death restore across an app update is the only case.

### Event deep links are `android254://events/<eventId>`
**Decision:** `events/<eventId>` opens `[EventsRoot, EventDetailKey(eventId)]`. The `events/item/<n>` form, `PlaceholderItem` and the placeholder Events list are removed (maintainer, 2026-12-02).
**Why:** A notification or shared link needs to open a real event, and the path mirrors a web URL.
**Tradeoff:** An ID that doesn't exist still opens the detail screen, which shows its not-found state. The parser checks only the ID's characters.

### The empty-day action goes to the next matching event
**Decision:** On an empty day, the action reads "Go to <day>" and selects `nextEventDate`; with no next date in the window there is no action (maintainer, 2026-12-02).
**Why:** "Show all upcoming" switched to the Upcoming filter, so under Upcoming it did nothing, and there is no "all upcoming" view.
**Tradeoff:** No action when the next event is beyond the window (after next month).

### Detail refresh refreshes one event
**Decision:** Add `EventRepository.refreshEvent(id): DomainResult<Boolean>`, which fetches and stores that event and its sessions. The detail screen's pull-to-refresh uses it instead of `refresh(chapterId)`. The refresh-failed toast becomes an `EventDetailEffect`.
**Why:** `refresh(chapterId)` now fetches every page of the chapter and every event's sessions, which can't finish within the detail screen's 3-second limit on a long history. A toast driven by a state flag shows again on recomposition.
**Tradeoff:** Pulling on detail no longer refreshes the rest of the chapter; the background sync and the Events screen do that.

### Delete the paged event history
**Decision:** Remove `observeEvents(chapterId): Flow<PagingData<Event>>`, `EventRemoteMediator`, `EventDao.pagingSource` and `appendToChapterList`. Keep `event_remote_keys` and `EventDao.remoteKey`, which the sync uses for `lastSyncedAt`.
**Why:** Since phase 24 the calendar reads a date window and nothing calls the paged read. Fixing its first-page-only REFRESH would be work on dead code.
**Tradeoff:** A future "all events" list would need a paged read again. This departs from Now in Android only in dropping an unused reader.
