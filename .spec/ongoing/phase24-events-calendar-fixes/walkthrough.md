# Phase 24: Walkthrough

## Current state

- Task 1 done: `EventDao.observeChapterEventsBetween` (Room date-window query) with tests. Next: Task 2 (`observeEvents(chapterId, from, to)` in domain, data and fake; heavy, Sonnet).
- Module names differ from paths: core/local is `local`. Get the others from `./kotlin show modules`. Use `-p android --include-module=<name>` (no Xcode).
- Agents must not search outside the repo (a `find /` in Task 1 set off macOS folder prompts). Gradle's log gives the test counts.
- Open: the R10 week ↔ month animation (Task 7) runs after Task 5.

## How to verify

- Task 1: `./kotlin test -p android --include-module=local`

## Changes by task

### Task 1: EventDao date-window query
- `core/local/src/events/EventDao.kt`: `observeChapterEventsBetween(chapterId, fromInclusive, toExclusive)`, joined to `chapter_event_list` and ordered by `startsAt`, then `id`.
- `core/local/test/events/EventDaoWindowTest.kt` (new): covers the bounds, other chapters, the ID tie-break and a live re-emission. The re-emission test skips intermediate emissions, because the upsert and the list append are separate transactions.
- Reviewer NOTE: no test for the empty-cache case (not required by R1).

## Deviations from spec

None.
