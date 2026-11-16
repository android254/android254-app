# Phase 19: Walkthrough

## Current state

- Branch `feat/platform-services`; plan committed as `docs: plan phase 19`.
- Done: Task 1 (`PanelInvite.sync` + panelist failure columns), Task 2 (a rejected invite fails only that invite).
- Next: Task 3 (re-sends carry on past a failed invite).
- Known environment: iOS builds deferred (Xcode not installed). Agents never run `./kotlin run`, adb or an emulator.

## How to verify

- Task 1: `./kotlin test -p android --include-module=domain`, `--include-module=local`, `--include-module=data`, `--include-module=testing`, then `scripts/lint.sh`.
- Task 2: `./kotlin test -p android --include-module=data`, then `scripts/lint.sh`.

## Changes by task

### Task 1: `PanelInvite.sync` and per-invite failure columns
- `PanelInvite` gains `sync: SyncStatus = Synced`; `PanelistEntity` gains nullable `failedErrorType/Field/Message` (DB stays at version 1).
- `PanelistWithMember.toDomain()` maps Failed → Pending (key set) → Synced, reusing `FailedErrorColumns.toDomainError()` without widening it.
- New test `aPanelsInvitesReadAsPendingFailedOrSynced` in `OfflineFirstTalkSubmissionRepositoryTest`.
- Outside the file list: `core/local/test/talks/TalkSubmissionDaoTest.kt` (constructor args) and two expectations in `OfflineFirstTalkSubmissionWritesTest` now expect the queued invite `Pending`.

### Task 2: A rejected invite fails only that invite
- `OfflineFirstTalkSubmissionRepository`: new `storeInviteFailure` (keeps the row, clears its key, writes its failure columns) is `onNeedsAttention` for `invitePanelist` and `resendInvite`; `dropMemberId` removed from `storeFailure`.
- `isSettled` and the re-invite replacement already behaved as R1 needs (reviewer confirmed), so only KDoc changed there.
- `resendUnsynced` lives on `Resendable`, not `TalkSubmissionRepository`, so its KDoc was updated on the class method only (task text assumed the interface).
- Tests: `aRejectedInviteRemovesTheInviteAndFailsTheSubmission` replaced by `aRejectedInviteFailsOnlyThatInviteAndLeavesTheTalkSynced` and `aReInviteAfterARejectedInviteIsPendingWhileOffline`. The "rejected save still Failed" case is already covered by `aRejectedDraftFailsAndKeepsTheLocalTitle`, so no new test.

## Deviations from spec

None.
