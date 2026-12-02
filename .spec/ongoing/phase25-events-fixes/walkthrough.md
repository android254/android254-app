# Phase 25: Walkthrough

## Current state

- Branch `fix/events-followups`, stacked on `fix/events-calendar` (PR #204).
- Done: Tasks 1–5.
- Next: Task 6 (delete the paged event read).
- Open: when a refresh gets a 404, the event detail screen keeps showing the deleted event with only the generic toast. This is outside R4 and needs its own task (Task 5).
- Open: when the sessions fetch fails, `refreshEvent` has already stored the event. Either add a test or soften the KDoc's "a failure keeps what is cached" (reviewer NOTE, Task 4).
- iOS tests are edited but not run, because Xcode is uninstalled.

## How to verify

- Task 1: `grep -rn "EventPlaceholder" shared core feature` prints nothing; `./kotlin build -p android`; `./kotlin test -p android --include-module=shared --include-module=events-impl`
- Task 2: `grep -rn "PlaceholderItem\|PlaceholderList" shared core feature` prints nothing; `./kotlin test -p android --include-module=shared --include-module=ui`; `./kotlin build -p android`. Open `android254://events/<eventId>` to land on that event's detail.
- Task 3: `./kotlin test -p android --include-module=events-impl`; `./kotlin build -p android`. In the `EventsContent` previews, an empty day with a later event shows "Go to …", an empty day without one shows no button, and the offline empty day shows the empty message.
- Task 4: `./kotlin test -p android --include-module=data --include-module=testing`
- Task 5: `./kotlin test -p android --include-module=events-impl`; `grep -rn "refreshError" feature/events` prints nothing. Pulling to refresh on event detail with no network shows the error toast once.

## Changes by task

### Task 1: Rename `EventPlaceholderKey` to `EventDetailKey`
- `EventPlaceholderKey.kt` renamed to `events-api/src/EventsKeys.kt` with `EventDetailKey(eventId)`, plus the `MatchingDeclarationName` suppress that `JobsKeys.kt` uses. `EventPlaceholderRoute.kt` deleted. `EventsModule`, `EventsRoute` and `AppKeys.kt` updated, and the analytics name stays "EventDetail".
- No `shared` test named the old key, so no tests changed.

### Task 2: `events/<eventId>` deep link; remove the placeholder item and list
- `DeepLinks.kt` parses `events/<eventId>` (1–64 chars of `[a-z0-9_-]`) to `[EventsRoot, EventDetailKey]`, and the `item` segment is gone. `PlaceholderItem`, the Events placeholder list and item screens, `PlaceholderListViewModel` with its test, and `placeholder_item_title` are all deleted.
- `AppKeysTest` and both `AppKeysSavedStateTest` files build their config from `appKeyRegistration` and `eventsKeyRegistration`, so they can resolve `EventDetailKey`. The iOS file is edited but not run.
- `shared/test/AppModuleTest.kt` was not in the task's file list. Its installer count changed from 16 to 15 because one registration was removed.
- Deleted the `Android254StringsTest` formatted-accessor test, which had no assertions left once its string was removed (reviewer fix round).
- Implementer ran on Sonnet (planned as a heavy task).

### Task 3: Empty-day action goes to the next event; offline empty day
- `EventsUiState.isEmptyDay` no longer excludes offline. The empty `StateMessage` in `EventsContent` shows "Go to <day>" (new `events_go_to_date` / `EventsGoToDate`), which sends `SelectDate(nextEventDate)`, and shows no button without a next date. `events_show_upcoming` / `EventsShowUpcoming` are removed.
- The existing "The next one is …" body suffix stays, so the empty day shows the suffix and the button together.
- Added three previews (next date, none, offline) and two ViewModel tests (offline empty day; selecting the next date fills `selectedEvents`).
- Reviewer NOTE: the "no next date" preview depends on the preview data having nothing after Jan 24. It wasn't confirmed that `nextEventDate` is null there.

### Task 4: `refreshEvent(id)` in domain, data and fake
- Added `refreshEvent(id): DomainResult<Boolean>` with KDoc to `EventRepository`. `OfflineFirstEventRepository` pulls the event fetch, store and 404-delete into a private `fetchAndStoreEvent`, which `observeEvent` also uses. The sessions fetch and upsert are inline because `storeSessions` swallows errors. `FakeEventRepository` returns success, NotFound and the offline failure. Both READMEs are updated.
- Data tests assert the stored DAO contents rather than `observeEvent` / `observeSessions` emissions, because collecting those refetches and uses up the queued API replies. The reviewer accepted this under "test results".
- Reviewer NOTE: no test covers an event fetch that succeeds followed by a sessions fetch that fails. In that case the event stays stored and the call returns the failure.
- Implementer ran on Sonnet (planned as a heavy task).

### Task 5: Event detail refresh uses `refreshEvent`; the failure toast is an effect
- `EventDetailViewModel.refreshNow` calls `refreshEvent(event.id)` alongside the RSVP refresh, under the 3s timeout. A timeout or either failure sends one `EventDetailEffect.RefreshFailed`. `refreshError` is removed from `Content`. `EventDetailRoute` shows the toast from `CollectEffects`.
- `refreshEventForCancellation` (on the RSVP write path) still calls `refresh(chapterId)`. It wasn't in scope.
- Tests: a failed refresh sends exactly one `RefreshFailed` and ends with `refreshing == false`. A successful refresh, with `refresh(chapterId)` forced to fail, sends no effect. Reviewer NOTE: no test sends the effect on timeout (optional).

## Deviations from spec

None
