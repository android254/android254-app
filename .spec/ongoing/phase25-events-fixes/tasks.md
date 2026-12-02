# Phase 25: Tasks

Module names differ from paths: core/local is `local`, core/data is `data`, core/testing is `testing`, the events module is `events-impl`, shared is `shared`. Xcode is uninstalled: use `-p android --include-module=<name>`, not `-m`. iOS-only test files are edited but not run.

```
1. Rename EventPlaceholderKey → EventDetailKey
   └─> 2. events/<eventId> deep link, placeholder item and list removed
3. Empty-day action and offline empty day            (independent)
4. refreshEvent(id) in domain, data and fake
   └─> 5. Event detail refresh uses refreshEvent; toast as an effect
             └─> 6. Delete the paged event read (domain, data, testing, events-impl)
                   └─> 7. Delete EventDao paging queries; full checks
```

---

### Task 1: Rename `EventPlaceholderKey` to `EventDetailKey`
**Serves:** R1
**Files:** `feature/events/events-api/src/EventPlaceholderKey.kt` → `EventsKeys.kt`, `feature/events/events-impl/src/EventPlaceholderRoute.kt` (delete), `feature/events/events-impl/src/EventsModule.kt`, `feature/events/events-impl/src/list/EventsRoute.kt`, `shared/src/navigation/AppKeys.kt`, tests in `shared/test` that name the key

- [x] `git mv` the key file to `feature/events/events-api/src/EventsKeys.kt` and rename the class to `EventDetailKey(eventId: String)`; keep `eventsKeyRegistration`, registering `EventDetailKey`. Add `@file:Suppress("MatchingDeclarationName")` with the same one-line reason `JobsKeys.kt` gives.
- [x] Delete `EventPlaceholderRoute.kt`. Update `EventsModule` (`navigation<EventDetailKey> { key -> EventDetailRoute(key.eventId) }`), `EventsRoute` and `AppKeys.kt` (screen name stays "EventDetail").
- [x] Update any `shared` test that names the old key so it uses `EventDetailKey`.
- [x] Check: `grep -rn "EventPlaceholder" shared core feature` prints nothing; `./kotlin build -p android`; `./kotlin test -p android --include-module=shared --include-module=events-impl`
- [x] Commit: `refactor(events): rename EventPlaceholderKey to EventDetailKey`

### Task 2: `events/<eventId>` deep link; remove the placeholder item and list
**Serves:** R2
**Files:** `shared/src/navigation/DeepLinks.kt`, `shared/src/navigation/AppKeys.kt`, `shared/src/navigation/PlaceholderNavigation.kt`, `shared/src/navigation/PlaceholderScreens.kt`, `shared/src/navigation/PlaceholderListViewModel.kt` (delete), `shared/test/navigation/DeepLinkTest.kt`, `shared/test/navigation/AppKeysTest.kt`, `shared/test/navigation/PlaceholderListViewModelTest.kt` (delete), `shared/test@android/navigation/AppKeysSavedStateTest.kt`, `shared/test@ios/navigation/AppKeysSavedStateTest.kt`, `core/ui/composeResources/values/strings.xml`, `core/ui/src/resources/Android254Strings.kt`, `core/ui/test/resources/Android254StringsTest.kt`

Heavy task: dispatch the implementer on Sonnet.

- [x] In `parseDeepLink`, accept `events/<eventId>` (two segments) and return `DeepLink(Events, listOf(EventsRoot, EventDetailKey(eventId)))`. Valid IDs are 1–64 chars of `[a-z0-9_-]`. Remove the `item` segment, `itemLink`, `ITEM_SEGMENT` and `MIN/MAX_ITEM_ID`. Edit the existing KDoc so it lists the accepted forms truthfully.
- [x] Delete `PlaceholderItem` (class, registration, analytics name, `navigation<PlaceholderItem>`), `PlaceholderItemRoute`, `PlaceholderItemContent` and its preview, `PlaceholderListRoute`, `PlaceholderListViewModel` and their test, and the `placeholder_item_title` string with `PlaceholderItemTitle`, plus any string, import or helper left with no callers.
- [x] Update saved-state and analytics tests that used `PlaceholderItem` to use `EventDetailKey("evt_2701")` (analytics name "EventDetail").
- [x] Tests, `DeepLinkTest`: `android254://events/evt_2701` and `…/evt_2701/` give the Events tab with `[EventsRoot, EventDetailKey("evt_2701")]`; `events/item/3`, `events/EVT_1`, `events/evt%201`, `events//` and a 65-character ID give `null`. Remove the old `events/item/<n>` cases.
- [x] Check: `grep -rn "PlaceholderItem\|PlaceholderList" shared core feature` prints nothing; `./kotlin test -p android --include-module=shared --include-module=ui`; `./kotlin build -p android`
- [x] Commit: `fix(navigation): open an event from events/<eventId> deep links`

### Task 3: Empty-day action goes to the next event; offline empty day
**Serves:** R3
**Files:** `feature/events/events-impl/src/list/viewmodel/EventsUiState.kt`, `feature/events/events-impl/src/list/EventsContent.kt`, `feature/events/events-impl/test/list/viewmodel/EventsViewModelTest.kt`, `core/ui/composeResources/values/strings.xml`, `core/ui/src/resources/Android254Strings.kt`

- [ ] `isEmptyDay` = not loading, not error, and `selectedEvents` empty (drop the `!isOffline` term).
- [ ] In the day list's empty `StateMessage`, when `nextEventDate` is non-null pass `actionLabel` = new string `events_go_to_date` "Go to %1$s" (`EventsGoToDate`) with `dayHeading(nextEventDate)`, and `onAction` = `onEvent(EventsEvent.SelectDate(nextEventDate))`; when it's null pass no action. Delete `events_show_upcoming` / `EventsShowUpcoming` if nothing else uses it.
- [ ] Tests, `EventsViewModelTest` (assert emitted state): offline (refresh failed) with window events but none on the selected day gives `isEmptyDay == true` and `isOffline == true`; after `SelectDate(state.nextEventDate!!)` the state's `selectedEvents` is non-empty.
- [ ] Previews (`EventsPreviewProvider`): the empty day with a next date shows "Go to …", without one shows no button, and add an offline empty day. Keep the existing annotations and `ScreenPreviewWrapper`.
- [ ] Check: `./kotlin test -p android --include-module=events-impl`; `./kotlin build -p android`
- [ ] Commit: `fix(events): go to the next event from an empty day`

### Task 4: `refreshEvent(id)` in domain, data and fake
**Serves:** R4
**Files:** `core/domain/src/repository/EventRepository.kt`, `core/data/src/events/OfflineFirstEventRepository.kt`, `core/data/test/events/OfflineFirstEventRepositoryTest.kt`, `core/data/README.md`, `core/testing/src/fakes/FakeEventRepository.kt`, `core/testing/test/fakes/FakeEventRepositoryTest.kt`, `core/testing/README.md`

Heavy task: dispatch the implementer on Sonnet.

- [ ] Add `suspend fun refreshEvent(id: EventId): DomainResult<Boolean>` to `EventRepository`, with KDoc in the file's format: fetches the event and its sessions and stores both; `Success(true)` or the first failure mapped; a 404 deletes the cached event and returns `Failure(NotFound)`; Guest: allowed (public).
- [ ] Implement it in `OfflineFirstEventRepository` with the existing `getEvent` and sessions calls and the same storage and 404 handling `observeEvent` / `observeSessions` use (reuse their code paths rather than copy them). Add it to the repository's line in `core/data/README.md`.
- [ ] Implement it in `FakeEventRepository`: `Success(true)` for a known event, `Failure(NotFound)` for an unknown one, and the conditions' failure when offline, like the fake's other reads. Add it to `core/testing/README.md`'s list.
- [ ] Tests (data, existing setup): a fetched event with a new title and sessions is what `observeEvent` and `observeSessions` emit after `refreshEvent`, which returns `Success(true)`; a 404 returns `Failure(NotFound)` and the cached event is gone; an unreachable server returns the failure and the cache is unchanged.
- [ ] Tests (fake): known event → `Success(true)`; unknown → `Failure(NotFound)`; offline → failure.
- [ ] Check: `./kotlin test -p android --include-module=data --include-module=testing`
- [ ] Commit: `feat(data): refresh a single event and its sessions`

### Task 5: Event detail refresh uses `refreshEvent`; the failure toast is an effect
**Serves:** R4
**Files:** `feature/events/events-impl/src/detail/viewmodel/EventDetailViewModel.kt`, `feature/events/events-impl/src/detail/viewmodel/EventDetailUiState.kt`, `feature/events/events-impl/src/detail/EventDetailRoute.kt`, `feature/events/events-impl/src/detail/EventDetailContent.kt` (only if it reads `refreshError`), `feature/events/events-impl/test/detail/viewmodel/EventDetailViewModelTest.kt`

- [ ] In `refreshNow`, call `eventRepository.refreshEvent(current.event.id)` instead of `refresh(current.event.chapterId)`; keep the RSVP refresh and the 3-second timeout.
- [ ] Add `data object RefreshFailed : EventDetailEffect`. On a timeout or either failure, `sendEffect(EventDetailEffect.RefreshFailed)` once and set `refreshing = false`. Remove `refreshError` from `EventDetailUiState.Content` and every reader.
- [ ] In `EventDetailRoute`, remove the `LaunchedEffect` on `refreshFailed` and show the error toast from `CollectEffects` on `RefreshFailed`.
- [ ] Tests, `EventDetailViewModelTest` (fakes from `core/testing`, assert emitted state and effects): with the fake failing, `RefreshPulled` emits exactly one `RefreshFailed` and the state ends with `refreshing == false`; with the fake succeeding, no `RefreshFailed` is emitted and the content shows the fake's event. Remove or update tests that read `refreshError`.
- [ ] Check: `./kotlin test -p android --include-module=events-impl`; `grep -rn "refreshError" feature/events` prints nothing
- [ ] Commit: `fix(events): refresh only the open event on event detail`

### Task 6: Delete the paged event read
**Serves:** R5
**Files:** `core/domain/src/repository/EventRepository.kt`, `core/data/src/events/OfflineFirstEventRepository.kt`, `core/data/src/events/EventRemoteMediator.kt` (delete), `core/data/test/events/EventRemoteMediatorTest.kt` (delete), `core/data/test/events/OfflineFirstEventRepositoryTest.kt`, `core/data/README.md`, `core/testing/src/fakes/FakeEventRepository.kt`, `core/testing/test/fakes/FakeEventRepositoryTest.kt`, `core/testing/README.md`, `feature/events/events-impl/module.yaml`

- [ ] Remove `observeEvents(chapterId): Flow<PagingData<Event>>` from `EventRepository`, `OfflineFirstEventRepository` and `FakeEventRepository`, with their tests. Delete `EventRemoteMediator` and its test, and the events registration with `RefreshInvalidatedSources` if one exists. Remove `storeFirstPage`, `EVENT_PAGE_SIZE`'s stale KDoc (or the constant, if unused), and any import, Koin binding or helper left with no callers.
- [ ] Remove `paging.compose` and `paging.testing` from `feature/events/events-impl/module.yaml`, and `paging.common` too if the module still compiles without it. Leave paging in `core/domain`, `core/data`, `core/local` and `core/testing` (other repositories page).
- [ ] Update `core/data/README.md`'s `OfflineFirstEventRepository` line (no paged read; `refresh` stores the full list, as the requirements doc says) and remove the paged entry from `core/testing/README.md`.
- [ ] Check: `grep -rn "EventRemoteMediator\|PagingData<Event>" core feature` prints nothing; `./kotlin test -p android --include-module=data --include-module=testing --include-module=events-impl`; `./kotlin build -p android`
- [ ] Commit: `refactor(data): remove the unused paged event read`

### Task 7: Delete EventDao's paging queries; full checks
**Serves:** R5, NF1
**Files:** `core/local/src/events/EventDao.kt`, `core/local/test/events/EventDaoPagingTest.kt`, `core/local/test/events/EventDaoWindowTest.kt`

- [ ] Delete `EventDao.pagingSource(chapterId)` and `appendToChapterList`. Keep `remoteKey`, `replaceChapterList` and `event_remote_keys`.
- [ ] In the tests, delete cases that only cover the removed functions (delete `EventDaoPagingTest.kt` if nothing else is left in it, moving any remaining non-paging cases to a fitting test file), and seed `EventDaoWindowTest` with `replaceChapterList` instead of `appendToChapterList`, keeping its assertions.
- [ ] Check: `grep -rn "appendToChapterList" core` prints nothing; `./kotlin test -p android --include-module=local --include-module=data`; `scripts/lint.sh --format`, then `scripts/lint.sh` passes with no detekt findings; `./kotlin build -p android`; `git diff --stat main -- backend docs/api` prints nothing.
- [ ] Commit: `refactor(local): remove the unused event paging queries`
