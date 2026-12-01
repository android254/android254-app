# Phase 24: Walkthrough

## Current state

- Tasks 1–2 done: the Room date-window query, and `EventRepository.observeEvents(chapterId, from, to)` in data and in the fake. Next: Task 3 (refresh and mediator keep the full list), then Task 4.
- Module names differ from paths: core/local is `local`, core/data is `data`, core/testing is `testing`. Get the others from `./kotlin show modules`. Use `-p android --include-module=<name>` (no Xcode).
- Agents must not search outside the repo (a `find /` in Task 1 set off macOS folder prompts). Gradle's log gives the test counts.
- Known lint failures from Task 1: ktlint in `core/local/test/events/EventDaoWindowTest.kt:46,63`, and detekt TooManyFunctions on `EventDao.kt`. These are open, to fix before Task 6's lint check.
- `scripts/lint.sh --format` also touches files outside the task. Revert those.
- Open: the R10 week ↔ month animation (Task 7) runs after Task 5.

## How to verify

- Task 1: `./kotlin test -p android --include-module=local`
- Task 2: `./kotlin test -p android --include-module=data --include-module=testing`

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

## Deviations from spec

None.
