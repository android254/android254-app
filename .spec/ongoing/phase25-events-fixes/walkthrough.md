# Phase 25: Walkthrough

## Current state

- Branch `fix/events-followups`, stacked on `fix/events-calendar` (PR #204).
- Done: Tasks 1–2.
- Next: Task 3 (empty-day action goes to the next event; offline empty day).
- iOS tests are edited but not run, because Xcode is uninstalled.

## How to verify

- Task 1: `grep -rn "EventPlaceholder" shared core feature` prints nothing; `./kotlin build -p android`; `./kotlin test -p android --include-module=shared --include-module=events-impl`
- Task 2: `grep -rn "PlaceholderItem\|PlaceholderList" shared core feature` prints nothing; `./kotlin test -p android --include-module=shared --include-module=ui`; `./kotlin build -p android`. Open `android254://events/<eventId>` to land on that event's detail.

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

## Deviations from spec

None
