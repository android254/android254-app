# Phase 19: Walkthrough

## Current state

- Branch `feat/platform-services`; plan committed as `docs: plan phase 19`.
- Done: Task 1 (`PanelInvite.sync` + panelist failure columns).
- Next: Task 2 (a rejected invite fails only that invite).
- Known environment: iOS builds deferred (Xcode not installed). Agents never run `./kotlin run`, adb or an emulator.

## How to verify

- Task 1: `./kotlin test -p android --include-module=domain`, `--include-module=local`, `--include-module=data`, `--include-module=testing`, then `scripts/lint.sh`.

## Changes by task

### Task 1: `PanelInvite.sync` and per-invite failure columns
- `PanelInvite` gains `sync: SyncStatus = Synced`; `PanelistEntity` gains nullable `failedErrorType/Field/Message` (DB stays at version 1).
- `PanelistWithMember.toDomain()` maps Failed → Pending (key set) → Synced, reusing `FailedErrorColumns.toDomainError()` without widening it.
- New test `aPanelsInvitesReadAsPendingFailedOrSynced` in `OfflineFirstTalkSubmissionRepositoryTest`.
- Outside the file list: `core/local/test/talks/TalkSubmissionDaoTest.kt` (constructor args) and two expectations in `OfflineFirstTalkSubmissionWritesTest` now expect the queued invite `Pending`.

## Deviations from spec

None.
