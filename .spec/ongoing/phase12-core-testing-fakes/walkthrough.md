# Phase 12: Walkthrough

## Current state

- Task 1 done: `core/testing` module, `FakeSession` and the people fixtures (chapters, topics, members, trending topics).
- Next: Task 2 (event fixtures).
- iOS checks are deferred (Xcode uninstalled); run `-p android` only.
- Nothing open.

## How to verify

- Task 1: `./kotlin test -m testing -p android` passes (6 tests).

## Changes by task

### Task 1: core/testing module, FakeSession and people fixtures
- Added `core/testing/module.yaml`, `README.md`, `src/session/FakeSession.kt`, `src/fixtures/Fixtures.kt`, and tests `test/session/FakeSessionTest.kt` and `test/fixtures/PeopleFixturesTest.kt`. Added `androidx-paging-testing` to `libs.versions.toml` and `core/testing` to `project.yaml`.
- Fixtures: 4 chapters (nairobi, mombasa, kisumu, online), 8 topics, Nairobi trending topics, and 5 members with `me` first. Named vals are public (for example `Fixtures.mombasa`).
- Every member's `avatarUrl` is null, so no fixture points at a real GitHub account. Names and handles are fictional.
- The README already has the "Switching to real" section that Task 11 plans to add (reviewer note).
- Tokens: implementer 86,660 · reviewer 23,023.

## Deviations from spec

None.
