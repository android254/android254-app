# Phase 25: Specification

## Requirements

### R1. The event detail key is named for what it opens
- The navigation key for the event detail screen is `EventDetailKey(eventId: String)` in `feature/events/events-api/src/EventsKeys.kt`, registered in `eventsKeyRegistration`. It opens `EventDetailRoute`, and analytics names the screen "EventDetail" as before.
- No `EventPlaceholderKey` or `EventPlaceholderRoute` remains.
- **Check:** `grep -rn "EventPlaceholder" shared core feature` prints nothing; `./kotlin build -p android`; `./kotlin test -p android --include-module=shared` (saved-state and analytics-name tests use `EventDetailKey`).

### R2. Event deep links open the event
- `parseDeepLink("android254://events/<eventId>")` returns the Events tab with the stack `[EventsRoot, EventDetailKey(eventId)]`. One trailing `/` is allowed. The ID is 1 to 64 characters of `a-z`, `0-9`, `_` and `-`; anything else returns `null`.
- `events/item/<n>` returns `null`. The other tabs' patterns (`<tab>`, `<tab>/detail/<depth>`) are unchanged.
- `PlaceholderItem`, its screen and string, and the unused placeholder Events list (`PlaceholderListRoute`, `PlaceholderListViewModel`) are deleted.
- **Check:** `DeepLinkTest`: `events/evt_2701` and `events/evt_2701/` give that stack; `events/item/3`, `events/EVT_1`, `events/evt%201`, `events//` (empty ID) and a 65-character ID give `null`; `grep -rn "PlaceholderItem\|PlaceholderList" shared core feature` prints nothing.

### R3. An empty day offers the next matching event
- When the selected day has no event matching the filter, the empty message shows. When `nextEventDate` is set, it has an action "Go to <day heading>" that selects that date; with no next date there is no action.
- The empty message also shows when the screen is offline (the last refresh failed but the window has events), below the offline note.
- **Check:** `EventsViewModelTest`: offline with window events and none on the selected day gives `isEmptyDay`; selecting `nextEventDate` gives non-empty `selectedEvents`. Previews: empty day with a next date (shows "Go to …"), without one (no action), and offline empty day.

### R4. Detail refresh is one event, and its failure shows once
- `EventRepository.refreshEvent(id: EventId): DomainResult<Boolean>` fetches the event and its sessions and stores both. It returns `Success(true)`, or the first failure mapped; a 404 deletes the cached event and returns `Failure(NotFound)`. Guest: allowed (public). `FakeEventRepository` implements it.
- Pull-to-refresh on event detail calls `refreshEvent(eventId)` and `refreshRsvp(eventId)`, not `refresh(chapterId)`.
- A failed or timed-out refresh sends one `EventDetailEffect.RefreshFailed`, and the Route shows the "couldn't refresh" toast from it. The toast doesn't come back on recomposition or when returning to the screen.
- **Check:** `core/data` tests for `refreshEvent` (stores the fresh event and sessions; 404 deletes and returns `NotFound`; unreachable keeps the cache and returns the failure); `core/testing` fake tests; `EventDetailViewModelTest`: a failed refresh emits `RefreshFailed` once and ends with `refreshing = false`, and a successful one shows the refreshed event.

### R5. No paged event read remains
- `EventRepository` has no `observeEvents(chapterId): Flow<PagingData<Event>>`. `EventRemoteMediator`, `EventDao.pagingSource` and `EventDao.appendToChapterList` are deleted with their tests, and the fake has no paged read.
- `event_remote_keys` and `EventDao.remoteKey` stay for the sync's `lastSyncedAt`.
- events-impl has no paging dependency it doesn't use. `core/data/README.md` and `core/testing/README.md` describe the event repository as it is.
- **Check:** `grep -rn "EventRemoteMediator\|PagingData<Event>\|appendToChapterList" core feature` prints nothing; `./kotlin test -p android` for `local`, `data`, `testing` and `events-impl`; `scripts/lint.sh` passes (the detekt TooManyFunctions on `EventDao` is gone).

## Non-Functional Requirements

- **NF1. No backend or contract change:** `git diff --stat main -- backend docs/api` prints nothing. `refreshEvent` uses the existing event and sessions endpoints.
