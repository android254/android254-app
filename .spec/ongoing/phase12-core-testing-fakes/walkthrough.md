# Phase 12: Walkthrough

## Current state

- Tasks 1–2 done: `core/testing` module, `FakeSession`, people fixtures, and event/session/venue/speaker/sponsor/ticket fixtures.
- Next: Task 3 (community, talk and notification fixtures).
- iOS checks are deferred (Xcode uninstalled); run `-p android` only.
- Nothing open.

## How to verify

- Tasks 1–2: `./kotlin test -m testing -p android` passes.

## Changes by task

### Task 1: core/testing module, FakeSession and people fixtures
- Added `core/testing/module.yaml`, `README.md`, `src/session/FakeSession.kt`, `src/fixtures/Fixtures.kt`, and tests `test/session/FakeSessionTest.kt` and `test/fixtures/PeopleFixturesTest.kt`. Added `androidx-paging-testing` to `libs.versions.toml` and `core/testing` to `project.yaml`.
- Fixtures: 4 chapters (nairobi, mombasa, kisumu, online), 8 topics, Nairobi trending topics, and 5 members with `me` first. Named vals are public (for example `Fixtures.mombasa`).
- Every member's `avatarUrl` is null, so no fixture points at a real GitHub account. Names and handles are fictional.
- The README already has the "Switching to real" section that Task 11 plans to add (reviewer note).
- Tokens: implementer 86,660 · reviewer 23,023.

### Task 2: Event fixtures
- Event data added to `Fixtures.kt` (one object, no separate file), with `test/fixtures/EventFixturesTest.kt` and README lines.
- Venues `techHub` (with WifiInfo), `mombasaHall` and `lakesideRoom`. Speakers `amina`, `faithSpeaker` (linked to member faith) and `joseph`. Sponsors `savannaCloud` (Host) and `pwaniLabs` (Support). Six events, 4 `meetupSessions` (Talk, Break, Panel, Talk), `meTicket` (`M4XK7Q`) and `brianTicket` (`B7R2KD`).
- `meetup` has 90 of 100 seats taken, so `seatStatus` is `FewLeft(10)`.
- Reviewer note: in `EventFixturesTest.kt` the `kotlin.time.Instant` import comes before `kotlin.test.*`. That only matters if lint enforces import order (Task 11 runs lint).
- Tokens: implementer 86,341 · reviewer 22,385.

## Deviations from spec

None.
