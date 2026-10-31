# Phase 12: Walkthrough

## Current state

- Tasks 1–3 done: the `core/testing` module, `FakeSession`, and all fixtures (people, events, jobs, connections, talks, notifications).
- Next: Task 4 (auth and member fakes), and then the remaining fakes in Tasks 5–9.
- For Task 9: `TalkSubmission` has no author field, so `observeMySubmissions` emits every seeded submission (Unauthorized for a guest). `leavePanel` drops the panelist whose `member.id` is the viewer. Keep the fixture order for Accepted and Declined entries.
- iOS checks are deferred (Xcode uninstalled); run `-p android` only.
- Nothing open.

## How to verify

- Tasks 1–3: `./kotlin test -m testing -p android` passes.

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

### Task 3: Community, talk and notification fixtures
- Added to `Fixtures.kt`, with `test/fixtures/CommunityFixturesTest.kt` and README lines.
- Jobs: `savannaJob` and `pwaniJob` (featured), `kilimaniJob`, `dhowJob` and `mwanzoJob` (standard), and `closedJob`. Connections: me with brian and faith. `meCode`, and `memberCodes` with a code for every member. Talks: `draftTalk`, `submittedPanel` and `acceptedTalk`. 4 notifications, newest first, 2 of them unread.
- Task text vs. domain: `TalkSubmission` has no author field, so "draftTalk by me" lives only in the KDoc. The reviewer confirmed this doesn't block Task 9 (see Current state). Panelists are invitees, not authors.
- Lint wasn't run. The implementer fixed two lines over 120 characters by hand.
- Tokens: implementer 98,711 · reviewer 19,273.

## Deviations from spec

None.
