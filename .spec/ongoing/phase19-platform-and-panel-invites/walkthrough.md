# Phase 19: Walkthrough

## Current state

- Branch `feat/platform-services`; plan committed as `docs: plan phase 19`.
- Done: Tasks 1–3 (per-invite sync status, a rejected invite fails only itself, re-sends carry on past it).
- Next: Task 4 (record the #169 decision in docs).
- Open: no test for a rejected *submit* plus a queued invite on resend (Task 3 used a rejected save).
- Known environment: iOS builds deferred (Xcode not installed). Agents never run `./kotlin run`, adb or an emulator.

## How to verify

- Task 1: `./kotlin test -p android --include-module=domain`, `--include-module=local`, `--include-module=data`, `--include-module=testing`, then `scripts/lint.sh`.
- Task 2: `./kotlin test -p android --include-module=data`, then `scripts/lint.sh`.
- Task 3: `./kotlin test -p android --include-module=data`, then `scripts/lint.sh`.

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

### Task 3: Re-sends carry on past a failed invite
- `resendRow` sends the pending save/submit unless the talk's own change failed, re-reads the row, then sends queued invites (no failure) when the talk has `lastSyncedStatusType` and nothing is still queued. `resendPendingWrite` now returns `Unit`; `resendUnsynced` KDoc updated.
- Tests (run via `ResendRunner(listOf(repository)).resendAll()`, since the repository exposes `resendUnsynced()`): `theTalk169ScenarioSendsTheEditAndTheOtherInviteAndFailsOnlyTheRejectedOne`, `aTalkWhoseOwnChangeWasRejectedStillSendsItsQueuedInviteOnResend`, `aTalkNeverConfirmedWhoseFirstSaveWasRejectedKeepsItsQueuedInvitePending`.
- The second test uses a rejected `saveDraft`, not the task's rejected submit (panel submit setup is heavy). Same resend branch; reviewer accepted it.
- NOTE (reviewer): a rejected submit also restores last-synced values through `restoredLastSynced()`, which this test doesn't exercise.

## Deviations from spec

None.
