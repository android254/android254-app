# Phase 29: Walkthrough

## Current state

- Done: tasks 1–2 (status shape and fixtures; list order and `startSubmission(id)`).
- Next: task 3 (saving and discarding changes; Sonnet).
- Until task 6: `SubmitTalkViewModel` calls `startSubmission()` with no ID, so the form always opens a new draft.
- Turn limits: implementers hit their 25-turn limit with a build still running in the background. Tell them to run
  the Check and lint in the foreground and report only after they finish.
- Open: `Fixtures.scheduledTalk`'s slot uses invented event and session IDs (`event-nairobi-2027-02-meetup`,
  `session-nairobi-2027-02-offline-sync`) that match no event fixture. Align them before task 11 (View session opens
  `EventDetailKey(slot.eventId)`) and task 16 (demo screenshots).
- Known issues: `./kotlin test -m <module>` without `-p android` exits 1 because Xcode isn't set up for the iOS native
  compile. Always pass `-p android`, as the task Checks do.

## How to verify

- Task 1: `./kotlin test -p android --include-module=domain --include-module=network --include-module=local
  --include-module=data --include-module=testing --include-module=talks-impl`; `scripts/lint.sh`.
- Task 2: `./kotlin test -p android --include-module=local --include-module=data --include-module=testing
  --include-module=talks-impl` (order for both `decidedFirst` values, new draft with a draft present, start by ID,
  unknown ID → `NotFound`).

## Changes by task

### Task 1: Contract, status shape and fixtures
- Contract: `PUT` on a `SUBMITTED` talk while the call is open (Pending); `SUBMITTED.editedAt`, `ACCEPTED.submittedAt`
  and `slot`, `DECLINED.submittedAt`.
- Domain `Submitted(at, editedAt)`, `Accepted(submittedAt, slot)`, `Declined(submittedAt)`, and
  `talks/models/TalkSlotDomain.kt`. DTOs, `TalkMappers`, the Room entity and fixtures carry them.
- Room: nullable `editedAt` and `slot*` columns; database version 3 → 4 (destructive fallback, `exportSchema = false`).
- Fixtures: `submittedTalk`, `declinedTalk`, `scheduledTalk` (slot 23 Feb 2027, 15:30Z, "Android254 February meetup").
- The fake and its test needed no change; `TalkDetailsContent.kt` only gained `is` checks.
- Round trips are tested by decoding in the contract test, through the mappers and in the DAO. No test encodes the new
  statuses back to JSON.
- Fix round: lint formatting and removed KDoc on `TalkSlotDto` and the new fixtures. Implementer ran on Sonnet (heavy
  task, as planned).
- Reviewer NOTE: the slot's IDs match no event fixture (see Current state).

### Task 2: List order and starting a chosen talk
- `observeMySubmissions(decidedFirst)`: Room sorts by a status rank in `TalkSubmissionDao`'s paging query; the fake
  sorts with a `listRank` helper.
- `startSubmission(id = null)`: no ID always makes a new draft (the fake's resume-newest path is gone); an ID returns
  that talk or `NotFound`.
- `SubmitTalkViewModelTest` uses a private `StartingTalk` wrapper that starts the chosen draft by ID, until task 6
  passes the key's ID; a new test opens a blank draft when a draft exists.
- Escalated to Sonnet: Haiku ran out of turns partway. A fix round then fixed two `data` tests that didn't compile and
  a `BracesOnIfStatements` lint error in the fake.

## Deviations from spec

None
