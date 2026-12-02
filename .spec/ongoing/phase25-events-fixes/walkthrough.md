# Phase 25: Walkthrough

## Current state

- Branch `fix/events-followups`, stacked on `fix/events-calendar` (PR #204).
- Done: Task 1.
- Next: Task 2 (events/<eventId> deep link; remove the placeholder item and list).

## How to verify

- Task 1: `grep -rn "EventPlaceholder" shared core feature` prints nothing; `./kotlin build -p android`; `./kotlin test -p android --include-module=shared --include-module=events-impl`

## Changes by task

### Task 1: Rename `EventPlaceholderKey` to `EventDetailKey`
- `EventPlaceholderKey.kt` renamed to `events-api/src/EventsKeys.kt` with `EventDetailKey(eventId)`, plus the `MatchingDeclarationName` suppress that `JobsKeys.kt` uses. `EventPlaceholderRoute.kt` deleted. `EventsModule`, `EventsRoute` and `AppKeys.kt` updated, and the analytics name stays "EventDetail".
- No `shared` test named the old key, so no tests changed.

## Deviations from spec

None
