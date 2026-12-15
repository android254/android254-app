# Phase 29: Walkthrough

## Current state

- Done: task 1 (contract, status shape and fixtures).
- Next: task 2 (list order and starting a chosen talk).
- Open: `Fixtures.scheduledTalk`'s slot uses invented event and session IDs (`event-nairobi-2027-02-meetup`,
  `session-nairobi-2027-02-offline-sync`) that match no event fixture. Align them before task 11 (View session opens
  `EventDetailKey(slot.eventId)`) and task 16 (demo screenshots).
- Known issues: `./kotlin test -m <module>` without `-p android` exits 1 because Xcode isn't set up for the iOS native
  compile. Always pass `-p android`, as the task Checks do.

## How to verify

- Task 1: `./kotlin test -p android --include-module=domain --include-module=network --include-module=local
  --include-module=data --include-module=testing --include-module=talks-impl`; `scripts/lint.sh`.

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

## Deviations from spec

None
