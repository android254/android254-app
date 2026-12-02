# Phase 25: Walkthrough

## Current state

- Shipped:
  - `EventDetailKey`, and `android254://events/<eventId>` deep links; the placeholder Events item and list screens are gone.
  - On an empty day, "Go to <day>" selects the next event's date, and the empty message also shows offline.
  - Event detail refreshes only the open event with `refreshEvent`. A failure shows one toast; an event deleted on the server shows the error state.
  - The unused paged event read (`observeEvents(chapterId)`, `EventRemoteMediator`, `EventDao` paging queries) is deleted.
- Approved in review round 1. PR #205, stacked on #204 (`fix/events-calendar`).
- Open: a deleted event shows the generic error copy; dedicated "no longer exists" copy would be a design decision. iOS tests are edited but not run (Xcode uninstalled).
- Carried over: none. The overview's Out of Scope audit items remain for a later phase.

## How to verify

- Whole phase: `./kotlin build -p android`; `./kotlin test -p android --include-module=shared --include-module=ui --include-module=events-impl --include-module=data --include-module=testing --include-module=local`; `scripts/lint.sh` (ktlint 0, detekt 0); `grep -rn "EventPlaceholder\|PlaceholderItem\|PlaceholderList\|EventRemoteMediator\|PagingData<Event>\|appendToChapterList" shared core feature` prints nothing; `git diff --stat main -- backend docs/api` prints nothing. On a device, `adb shell am start -d "android254://events/<eventId>"` opens that event's detail.
- Task 1: `grep -rn "EventPlaceholder" shared core feature` prints nothing; `./kotlin build -p android`; `./kotlin test -p android --include-module=shared --include-module=events-impl`
- Task 2: `grep -rn "PlaceholderItem\|PlaceholderList" shared core feature` prints nothing; `./kotlin test -p android --include-module=shared --include-module=ui`; `./kotlin build -p android`. Open `android254://events/<eventId>` to land on that event's detail.
- Task 3: `./kotlin test -p android --include-module=events-impl`; `./kotlin build -p android`. In the `EventsContent` previews, an empty day with a later event shows "Go to …", an empty day without one shows no button, and the offline empty day shows the empty message.
- Task 4: `./kotlin test -p android --include-module=data --include-module=testing`
- Task 5: `./kotlin test -p android --include-module=events-impl`; `grep -rn "refreshError" feature/events` prints nothing. Pulling to refresh on event detail with no network shows the error toast once.
- Task 6: `grep -rn "EventRemoteMediator\|PagingData<Event>" core feature` prints nothing; `./kotlin test -p android --include-module=data --include-module=testing --include-module=events-impl`; `./kotlin build -p android`
- Task 7: `grep -rn "appendToChapterList" core` prints nothing; `./kotlin test -p android --include-module=local --include-module=data`; `scripts/lint.sh` (ktlint 0, detekt 0); `./kotlin build -p android`; `git diff --stat main -- backend docs/api` prints nothing.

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

### Task 6: Delete the paged event read
- Removed the paged `observeEvents(chapterId)` from `EventRepository`, `OfflineFirstEventRepository` and `FakeEventRepository`, with their tests. `EventRemoteMediator` (which held `storeFirstPage`) and its test are deleted. `EVENT_PAGE_SIZE` stays because `fetchAllChapterEvents` uses it, and its KDoc was rewritten.
- `events-impl/module.yaml` no longer has any paging dependency (common, compose, testing).
- `core/domain/README.md` (not in the task's file list) is updated too, because it named the paged read. `docs/architecture.md` still mentions `EventRemoteMediator` in a dated decision-log entry, and it was left as is.
- Implementer ran on Sonnet (many files across modules).

### Task 7: Delete EventDao's paging queries; full checks
- Removed `EventDao.pagingSource`, `appendToChapterList` and the now-unused `maxChapterPosition`. `remoteKey`, `replaceChapterList` and `event_remote_keys` stay. `EventDaoPagingTest.kt` is deleted. Its chapter-list and remote-key cases moved to a new `EventDaoChapterListTest.kt`, and its `deleteEvent` cases moved to `EventDaoDeleteTest.kt`. `EventDaoWindowTest` is now seeded with `replaceChapterList`. `core/local/README.md` is updated.
- Lint-only fixes outside the task's file list: `OfflineFirstEventRepository.kt` (`null -> {}` after the formatter added braces), `OfflineFirstEventRepositoryTest.kt` (chain continuation), `DeepLinks.kt` (if/else braces) and `EventDetailRoute.kt` (an unused import).

### Follow-ups (after Task 7, at the user's request)
- `refreshEvent` when only the sessions fetch fails: the behavior is kept. The fresh event is stored, the cached sessions are kept, and the failure is returned. The `EventRepository.refreshEvent` KDoc and `core/data/README.md` now say this. A new data test covers the case.
- A deleted event on event detail: when a refresh gets `NotFound`, the screen clears the visible event and shows the `Error` state, the same one shown when opening a missing event, with no `RefreshFailed` toast. Other failures and timeouts are unchanged. `FakeEventRepository.removeEvent(id)` was added and documented in `core/testing/README.md`. New ViewModel test. Implementer ran on Sonnet.

## Deviations from spec

None
