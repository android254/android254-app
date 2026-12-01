# Phase 24: Walkthrough

## Current state

- Tasks 1–3 done: the Room date-window query, `observeEvents(chapterId, from, to)` in data and in the fake, and `refresh` and the mediator keeping the full list. Next: Task 4 (ViewModel and Route on the window; heavy, Sonnet).
- Follow-up: `EventRemoteMediator.load(REFRESH)` still stores only the first page if paging triggers an explicit refresh. R2 doesn't cover it, and the paged reader has no callers after this phase.
- Module names differ from paths: core/local is `local`, core/data is `data`, core/testing is `testing`. Get the others from `./kotlin show modules`. Use `-p android --include-module=<name>` (no Xcode).
- Agents must not search outside the repo (a `find /` in Task 1 set off macOS folder prompts). Gradle's log gives the test counts.
- Known lint failures from Task 1: ktlint in `core/local/test/events/EventDaoWindowTest.kt:46,63`, and detekt TooManyFunctions on `EventDao.kt`. These are open, to fix before Task 6's lint check.
- `scripts/lint.sh --format` also touches files outside the task. Revert those.
- Open: the R10 week ↔ month animation (Task 7) runs after Task 5.

## How to verify

- Task 1: `./kotlin test -p android --include-module=local`
- Task 2: `./kotlin test -p android --include-module=data --include-module=testing`
- Task 3: `./kotlin test -p android --include-module=data`

## Changes by task

### Task 1: EventDao date-window query
- `core/local/src/events/EventDao.kt`: `observeChapterEventsBetween(chapterId, fromInclusive, toExclusive)`, joined to `chapter_event_list` and ordered by `startsAt`, then `id`.
- `core/local/test/events/EventDaoWindowTest.kt` (new): covers the bounds, other chapters, the ID tie-break and a live re-emission. The re-emission test skips intermediate emissions, because the upsert and the list append are separate transactions.
- Reviewer NOTE: no test for the empty-cache case (not required by R1).
### Task 2: `observeEvents(chapterId, from, to)` in domain, data and fake
- `EventRepository`: an `observeEvents(chapterId, from, to)` overload next to the paged one, with KDoc. `OfflineFirstEventRepository` converts the dates to EAT day starts, with `to` plus one day as the exclusive end, and calls `observeChapterEventsBetween`.
- `FakeEventRepository`: implemented over its constructor `val` events through `conditions.read`. It emits once, because the fake has no way to change its events, so the "emits again" bullet doesn't apply. Re-emission is covered by Task 1's DAO test. README list updated.
- Tests: data covers the bounds and another chapter's event; the fake covers the bounds and the order. The fake's tests use a `startingAt` helper so `doorsOpenAt` and `endsAt` move with the start, and the data test's `eventDto` helper gained `chapterId`.
- Fix round: import order (lint). Reviewer NOTE: lint still fails only on Task 1's files (see Current state).
### Task 3: `refresh` and the mediator keep the full chapter list
- `OfflineFirstEventRepository.refresh` fetches every page, then stores them through a new private `storeChapterList`, which `syncChapter` also uses. A failed page writes nothing. `storeFirstPage` stays for the mediator.
- `EventRemoteMediator.initialize()` returns SKIP once `lastSyncedAt` is set and LAUNCH before that. The KDoc is updated.
- Tests: 45 events in pages of 20 are all stored in order; a failed page leaves the old list; `initialize()` both ways. The existing `observeEventsWhenUnreachableStillReturnsTheCachedEvents` now asserts cached events with no fetch.
- Reviewer NOTE: that test's name no longer fits (rename it to e.g. `observeEventsReturnsTheCachedEventsWithoutFetching`). Its `remaining == 1` check tests that no fetch happened rather than a result.

## Deviations from spec

None.
