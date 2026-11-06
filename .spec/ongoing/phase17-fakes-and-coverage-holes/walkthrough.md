# Phase 17: Walkthrough

## Current state

- Done: Task 1 (`FakeConditions`, `FakePagingSource` and `pager` in `core/testing`).
- Next: Task 2, then Tasks 3 and 4 apply conditions to the 11 fakes.
- Known: iOS builds and tests are deferred because Xcode is uninstalled, so common code added here isn't compiled for iOS.
- Known: this branch is cut from `main`, so it doesn't have the flaky-test fix on `fix/core-data-flaky-tests`. A flaky `core/data` failure may come from that.
- Open: the 82% coverage target comes from the 4 Nov report, not a fresh run. Task 17 measures it.

## How to verify

- Task 1: `./kotlin test -m testing -p android`

## Changes by task

### Task 1: `FakeConditions` and its helpers
- Added `core/testing/src/conditions/FakeConditions.kt` and `FakePaging.kt`, with `FakeConditionsTest` and `FakePagingTest`. `core/testing/README.md` has a "Simulating conditions" section. `module.yaml` is unchanged.
- The pager reads `pageSize` when it is created, and each load serves the `pageSize` current at that load, which matches the spec's "next load".
- The five-item test scrolls with `asSnapshot { scrollTo(...) }`, because `asSnapshot` otherwise stops at the prefetch distance.
- NOTE: only the in-order load uses `asSnapshot`. The failure cases use `TestPager`, because `asSnapshot` throws on errors, and it asserts the same results.
- Tokens: ~122k (implementer 100k, review 23k)

## Deviations from spec

None.
