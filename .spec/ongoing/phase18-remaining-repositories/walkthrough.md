# Phase 18: Walkthrough

## Current state

- Task 1 done: `Member.homeChapter` is nullable, `SyncStatus` added, `TalkSubmission.sync` defaults to `Synced`.
- Next: Task 2 (featured job embeds sponsor).
- Environment: `./kotlin test -m <module>` doesn't exist. Run module tests with `./kotlin test -p android --include-module=<name>`. A bare run also builds iOS, which fails without Xcode.
- iOS compile and tests are deferred (Xcode uninstalled).

## How to verify

- Task 1: `./kotlin test -p android --include-module=domain`, `./kotlin test -p android --include-module=testing`, then `scripts/lint.sh`.

## Changes by task

### Task 1: Nullable home chapter and a talk sync status
- `core/domain`: `Member.homeChapter` is `Chapter?`; new `common/SyncStatus.kt` (`Synced`, `Pending`, `Failed(error)`); `TalkSubmission.sync` defaults to `Synced`; `TalkSubmissionRepository` KDoc on `saveDraft`, `submit` and `invitePanelist` describes offline queueing.
- `invitePanelist` KDoc is reworded from the task text: `sync = Pending` sits on the submission, and the returned invite has status `Pending`, since `PanelInvite` has no sync field.
- `core/domain/README.md` gained the `SyncStatus` and `TalkSubmission.sync` lines, as its "Adding a model" rule asks (README wasn't in the task's file list).
- `core/testing`: `FakeChapterRepository` and `PeopleFixturesTest` handle the nullable home chapter; behaviour unchanged.
- New domain test: a submission built without a sync status is synced.

## Deviations from spec

None.
