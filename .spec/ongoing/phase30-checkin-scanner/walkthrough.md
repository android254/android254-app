# Phase 30: Walkthrough

## Summary

- The check-in part of the API contract is confirmed: the four check-in endpoints stay Pending, and the app will run on fake data until the backend serves them.
- Members now carry an organiser flag (`isOrganiser`) from the API through the offline cache to the app. It decides who will see "Check people in". The demo member is an organiser.
- Real members read `false` until the backend sends the field.

## Needs your decision

1. The backend team hasn't agreed the check-in section yet (#103).
   Suggested: open PR 1 with `Part of #103` and close the issue once they agree.

## Deviations from spec

None

## Test it yourself

1. Open `docs/api/contract.md` → Attendance. The four check-in endpoints (`check-ins`, `check-ins/undo`, `check-in-summary`, `check-ins/recent`) are marked Pending.
2. In the same file, open People. The `Member` example ends with `"isOrganiser": false`, with a line explaining it.
3. Update the app over an earlier build and sign in. The app opens normally: the local cache is cleared once because its database version went up.

## Evidence

Full check, before each code PR: `./kotlin test -p android && ./kotlin build -m androidApp -p android && scripts/lint.sh --format && scripts/lint.sh`.

| Area | Where | What it covers |
|---|---|---|
| Contract | `docs/api/contract.md` | Attendance read against `core/network/src/attendance/CheckInDtos.kt` and `CheckInApi.kt` |
| Organiser flag | `network` → `MembersApiContractTest`; `data` → `PeopleMappersTest` | A payload without `isOrganiser` reads `false`, with `true` reads `true`, and `true` survives the Room cache |

---

*Below this line is for agents.*

## Current state

- Tasks 1–2 done, so PR 1 (#103) is complete on branch `feat/checkin-contract`, not yet pushed.
- Next: open and merge PR 1, then Task 3 on a new branch from `main` (PR 2, #104).
- Phase 39 (Quick connect) adds `ScannerViewfinder` (`core/ui`) and `CameraPermissionState.openSettings()`: reuse both in phase 30, and update tasks 3+ before resuming.
- Known issues: iOS can't be built here. `kotlin.bat build` has no quiet flag, so send its output to a log. `kotlin.bat test` can print its JUnit summary and then never exit: run it with a timeout, read the summary, and stop only the process you started. ViewModel tests with a fixed clock can hang once event-day mode is on: use `movingClock`.

## Changes by task

### Task 1: Contract
- `docs/api/contract.md`: the four check-in rows checked against the DTOs and kept Pending; `"isOrganiser": false` and an explaining line added to the People `Member` example; a 2026-12-15 changelog entry.
- Implementer note: the KDoc on `CheckInSummaryDto` says the contract doesn't cover a nullable `capacity`, but it does. The comment is stale.
- Reviewer note: the changelog's "which lets a member check people in at events" is slightly loose, since only organisers can.

### Task 2: Organiser role
- `Member.isOrganiser` (default `false`) through `PeopleDtos.kt`, `MemberEntity`, `PeopleMappers.kt` and the fixtures (`Fixtures.me` only is an organiser). Database version 4 → 5; the destructive fallback clears the cache, so no migration.
- Tests: `MembersApiContractTest` (field missing → false, `true` → true) and a `PeopleMappersTest` round trip through Room.
- `ViewerDataCleanerImplTest` and `MemberDaoTest` also changed, as they build `MemberEntity` directly. They weren't in the task's list.
- The Haiku implementer ran out of turns before reporting. Escalated to Sonnet, which kept its work, removed one added KDoc and ran the check (341 tests pass in `network`, `data`, `testing`).
