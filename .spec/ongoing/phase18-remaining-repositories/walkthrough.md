# Phase 18: Walkthrough

## Current state

- Task 1 done: `Member.homeChapter` is nullable, `SyncStatus` added, `TalkSubmission.sync` defaults to `Synced`.
- Task 2 done: featured job placement embeds `SponsorDto`; contract updated.
- Task 3 done: `remote_keys` table with `RemoteKeyDao`, bound in `localModule`.
- Next: Task 4 (`cacheThenFetch`).
- Environment: `./kotlin test -m <module>` doesn't exist. Run module tests with `./kotlin test -p android --include-module=<name>`. A bare run also builds iOS, which fails without Xcode.
- iOS compile and tests are deferred (Xcode uninstalled).

## How to verify

- Task 1: `./kotlin test -p android --include-module=domain`, `./kotlin test -p android --include-module=testing`, then `scripts/lint.sh`.
- Task 2: `./kotlin test -p android --include-module=network`, then `scripts/lint.sh`.
- Task 3: `./kotlin test -p android --include-module=local`, then `scripts/lint.sh`.

## Changes by task

### Task 1: Nullable home chapter and a talk sync status
- `core/domain`: `Member.homeChapter` is `Chapter?`; new `common/SyncStatus.kt` (`Synced`, `Pending`, `Failed(error)`); `TalkSubmission.sync` defaults to `Synced`; `TalkSubmissionRepository` KDoc on `saveDraft`, `submit` and `invitePanelist` describes offline queueing.
- `invitePanelist` KDoc is reworded from the task text: `sync = Pending` sits on the submission, and the returned invite has status `Pending`, since `PanelInvite` has no sync field.
- `core/domain/README.md` gained the `SyncStatus` and `TalkSubmission.sync` lines, as its "Adding a model" rule asks (README wasn't in the task's file list).
- `core/testing`: `FakeChapterRepository` and `PeopleFixturesTest` handle the nullable home chapter; behaviour unchanged.
- New domain test: a submission built without a sync status is synced.

### Task 2: Featured jobs embed their sponsor
- `core/network/src/community/JobDtos.kt`: `JobPlacementDto.Featured` holds `sponsor: SponsorDto` in place of `sponsorId`.
- `docs/api/contract.md`: Job example and `JobPlacement` line embed the sponsor, pointing to Meetups' `Sponsor`; changelog line dated 2026-11-12.
- Contract test fixture updated; new test asserts the featured sponsor's id `spn_kasha` and name `Kasha Health`.
- `core/network/README.md` line for `JobPlacementDto` updated (not in the task's file list).

### Task 3: Remote keys table
- `core/local/src/paging/`: `RemoteKeyEntity` (table `remote_keys`, `listKey` PK, `nextCursor`) and `RemoteKeyDao` (`remoteKey`, `@Upsert upsert`, `delete`), an abstract class like most existing DAOs.
- Registered in `Android254Database`; bound with `singleOf(Android254Database::remoteKeyDao)`. Schema stays at version 1.
- `RemoteKeyDaoTest`: upsert/read, unknown key is null, second upsert replaces the cursor, delete leaves null and keeps other lists.
- The existing `EventRemoteKeyEntity` (`event_remote_keys`) is separate and untouched.

## Deviations from spec

None.
