# Phase 18: Walkthrough

## Current state

- Shipped: real offline-first member, chapter, topic, job, connection, notification and talk submission repositories in `core/data`, with their Room tables, three shared helpers and `dataModule` bindings (#57, PR #168). `shared` still binds the fakes; each feature switches its own (#130).
- Fixed after review: `CursorRemoteMediator` ends on APPEND with no key; a rejected submit keeps its last confirmed status (#170); a queued submit sends the draft save only after an unsaved edit.
- Carried over: none.
- Deferred: `core/platform` (#60–#62); iOS compile and tests (Xcode uninstalled); connect by code stays online-only until Quick connect decides.
- Next phase: one rejected panel invite fails only that invite, not the whole talk (#169, decided by the maintainer).
- Open (backend, #171): talk save sends `panelists = []`; if PUT replaces panelists from the body, saves wipe them.
- Open (sign-in phase): `clearViewer()` keeps the viewer's cached profile. The `searchMembers` and `observeJobs` KDoc still says pages come from the cache.
- Open (Home phase): the trending topics cache can briefly emit an empty list during a refresh.
- Environment: use `./kotlin test -p android --include-module=<name>`; `-m` doesn't exist.

## How to verify

- Whole phase: `./kotlin test -p android` (or per module: `domain`, `network`, `local`, `data`, `testing`, `shared` with `--include-module=`), then `scripts/lint.sh` and `scripts/coverage.sh` (at least 82%).
- Task 1: `./kotlin test -p android --include-module=domain`, `./kotlin test -p android --include-module=testing`, then `scripts/lint.sh`.
- Task 2: `./kotlin test -p android --include-module=network`, then `scripts/lint.sh`.
- Task 3: `./kotlin test -p android --include-module=local`, then `scripts/lint.sh`.
- Task 4: `./kotlin test -p android --include-module=data` (`CacheThenFetchTest`), then `scripts/lint.sh`.
- Task 5: `./kotlin test -p android --include-module=data` (`NetworkPagingSourceTest`), then `scripts/lint.sh`.
- Task 6: `./kotlin test -p android --include-module=data` (`CursorRemoteMediatorTest`), then `scripts/lint.sh`.
- Task 7: `./kotlin test -p android --include-module=local` (`ChapterTopicDaoTest`), then `scripts/lint.sh`.
- Task 8: `./kotlin test -p android --include-module=local` (`MemberDaoTest`), then `scripts/lint.sh`.
- Task 9: `./kotlin test -p android --include-module=local` (`JobDaoTest`), then `scripts/lint.sh`.
- Task 10: `./kotlin test -p android --include-module=local` (`ConnectionDaoTest`, `NotificationDaoTest`), then `scripts/lint.sh`.
- Task 11: `./kotlin test -p android --include-module=data` (`PeopleMappersTest`), then `scripts/lint.sh`.
- Tasks 12–13: `./kotlin test -p android --include-module=data` (`OfflineFirstMemberRepositoryTest`), then `scripts/lint.sh`.
- Task 14: `./kotlin test -p android --include-module=data` (`OfflineFirstChapterRepositoryTest`), then `scripts/lint.sh`.
- Task 15: `./kotlin test -p android --include-module=local` (`ChapterTopicDaoTest`), `./kotlin test -p android --include-module=data` (`OfflineFirstTopicRepositoryTest`), then `scripts/lint.sh`.
- Task 16: `./kotlin test -p android --include-module=local` (`EventDaoTest`), `./kotlin test -p android --include-module=data` (`JobMappersTest`, `OfflineFirstJobRepositoryTest`), then `scripts/lint.sh`.
- Task 17: `./kotlin test -p android --include-module=data` (`OfflineFirstJobRepositoryTest`), then `scripts/lint.sh`.
- Tasks 18–19: `./kotlin test -p android --include-module=data` (`OfflineFirstConnectionRepositoryTest`), then `scripts/lint.sh`.
- Task 20: `./kotlin test -p android --include-module=data` (`NotificationMappersTest`, `OfflineFirstNotificationRepositoryTest`), then `scripts/lint.sh`.
- Task 21: `./kotlin test -p android --include-module=local` (`TalkSubmissionDaoTest`), then `scripts/lint.sh`.
- Task 22: `./kotlin test -p android --include-module=data` (`OfflineFirstTalkSubmissionRepositoryTest`), then `scripts/lint.sh`.
- Tasks 23–25: `./kotlin test -p android --include-module=data` (`OfflineFirstTalkSubmissionWritesTest`), then `scripts/lint.sh`.
- Task 26: `./kotlin test -p android --include-module=data` (`DataModuleTest`), `./kotlin test -p android --include-module=shared`, then `scripts/lint.sh`.
- Task 27: `scripts/lint.sh`, then read each module README against `grep -rhE "^(class|object|interface|val|fun|data class|sealed interface) " <module>/src`.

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

### Task 4: `cacheThenFetch` for single reads
- `core/data/src/read/CacheThenFetch.kt`: `cacheThenFetch` is a `channelFlow`; the fetch waits for the cache's first read, and a failure after a cached value emits nothing unless it's `Unauthorized`. The flow stays open after the fetch. `cacheThenFetchList` wraps it and drops every failure.
- `core/data/test/read/CacheThenFetchTest.kt`: 6 cases, collected on `Dispatchers.Default` with `awaitUntil`/`quietPeriod` (the flow's work runs off the test scheduler, so `advanceUntilIdle` saw nothing). Each test waits 200ms of real time.
- NOTE: the fetch only starts after the cache emits once; Room flows always emit, so this holds for every caller.

### Task 5: `NetworkPagingSource` for searches
- `core/data/src/paging/NetworkPagingSource.kt`: matches the spec signature; modelled on `RecentCheckInsPagingSource` in `NetworkCheckInRepository.kt`.
- `core/data/test/paging/NetworkPagingSourceTest.kt`: plain `kotlin.test` with direct `load` calls. Covers first page (mapped items, nextKey), cursor pass-through on append, null cursor ends the list, `Unreachable` → `DomainError.Network`, `Validation` → `DomainError.Validation`, and a null refresh key.
- NOTE: the test at line 84 uses fully qualified `PagingState`/`PagingConfig`; imports would be tidier.

### Task 6: `CursorRemoteMediator`
- `core/data/src/paging/CursorRemoteMediator.kt`: REFRESH fetches with a null cursor, PREPEND ends at once, APPEND reads `remote_keys` (a row with a null cursor ends the list). On success the page and key are stored in one transaction; failures return `MediatorResult.Error(DomainException(mapped))`. `initialize` returns `LAUNCH_INITIAL_REFRESH`.
- `core/data/test/paging/CursorRemoteMediatorTest.kt`: 4 cases with a queued fake fetch and the in-memory database; asserts stored rows and results.
- APPEND with no key row fetches with a null cursor, taking the task text literally. Not tested.
- NOTE: `EventRemoteMediator.appendNextPage` ends pagination on a missing key, so the two mediators disagree on that case. The safer behaviour would end pagination; REFRESH still seeds the key first.

### Task 7: Chapters, topics and trending topics in Room
- `core/local/src/people/`: `ChapterEntity`, `TopicEntity`, `MyTopicEntity`, `TrendingTopicEntity`, `TrendingTopicWithTopic`, and `ChapterTopicDao` (abstract class). Registered in the database and bound in `localModule`.
- No foreign keys, following the RSVP pattern, so rows can arrive in any order; KDoc says why. `TrendingTopicWithTopic.topic` is nullable for a trending row whose topic isn't cached yet.
- `observeMyTopics` inner-joins `my_topics` (unknown IDs drop out) and orders by name, like `observeTopics`. `replaceMyTopics` uses `clearMine()` inside its transaction.
- `ChapterTopicDaoTest`: order, replace drops missing rows, trending join, replace then observe my topics.
- NOTE: Task 15 must skip or handle a null trending topic. `core/local/README.md` waits for Task 27, which should list these tables and `remote_keys`.

### Task 8: Member profiles and the viewer in Room
- `core/local/src/people/`: `MemberEntity`, `MemberLinkEntity`, `MemberChapterCrossRef`, `MemberTopicCrossRef`, `ViewerEntity`, `MemberWithRelations`, `MemberDao`. Registered and bound.
- Reuses the existing `MemberSummaryEntity` from `core/local/src/events/` for `upsertSummaries` and `summary`.
- `MemberWithRelations` keeps the raw relation rows and exposes `links`, `chapterIds` and `topicIds` sorted by `position`, since `@Relation` can't order.
- Links and cross-refs cascade-delete from `members`; the viewer has no foreign key. `insertMember` REPLACE cascades, then `upsertMember` re-inserts children in the same transaction.
- `clearViewer()` deletes only the `viewer` row, matching R3's narrow reading and overview line 27. Whether sign-out also drops the viewer's cached profile is for the sign-in phase.

### Task 9: Jobs and saved jobs in Room
- `core/local/src/community/`: `JobEntity`, `JobTopicCrossRef`, `SavedJobEntity`, `JobWithTopics`, `JobDao`. Registered and bound.
- `workMode`, `status` and `placement` (`STANDARD`/`FEATURED`) are stored by name. A featured job stores only an indexed `sponsorId` with no foreign key, matching R4 and design.md (the mapper upserts the sponsor into `sponsors`).
- `JobWithTopics.topicIds` is sorted by `position`. Only `job_topics` cascades from `jobs`; saved jobs have no foreign key, like `my_topics`.
- NOTE: `EventDao` only has the protected `upsertSponsorRows`, so Task 16 must add a public `upsertSponsors` (its text already says so) and write sponsor and job in the same transaction.

### Task 10: Connections, the connection code and notifications in Room
- `core/local/src/community/`: `ConnectionEntity`, `ConnectionWithMember`, `ConnectionCodeEntity`, `ConnectionDao`. `core/local/src/notifications/`: `NotificationEntity`, `NotificationDao`. Registered and bound.
- `ConnectionWithMember` inner-joins `member_summaries` (R4); `ConnectionEntity` has no foreign key, because a cascade would delete connections when `upsertSummaries` REPLACEs a summary. A connection without a stored summary is hidden, not lost.
- The DAO assigns `position` itself: `replaceFirstPage` uses the list index, `appendPage` continues after MAX, `insertAtTop` uses MIN-1. The row's own value is ignored (KDoc says so).
- Notification paging orders by `createdAt DESC, id ASC`. `remote_keys` writes are left to the repositories.
- NOTE: Task 18's `observeConnectionState` (on `Connected`) must make sure the summary is stored before `insertAtTop`, or the row won't show until the next page load. Its `ConnectionDto.toEntities(position)` parameter is ignored by the DAO; pass 0 or drop it.

### Task 11: People mappers
- `core/data/src/people/PeopleMappers.kt`: DTO → entity and entity → domain mappers for members, chapters and topics, `ProfileUpdate.toDto()`, and `observeMemberDomain(memberFlow, chapterTopicDao)`.
- `core/data/src/people/MemberGraph.kt`: internal holder returned by `MemberDto.toEntities()` (member, links, chapter IDs, topic IDs); links are positioned by list index.
- `TrendingTopicWithTopic.toDomain()` returns null when the topic isn't cached; Task 15 should `mapNotNull`.
- `observeMemberDomain` loads chapters and topics per member emission, so a chapter or topic rename shows only on the member's next emission. No repository KDoc promises more; the helper's KDoc says so.
- NOTE: a new internal `MemberSummaryEntity.toDomain()` duplicates the private one at `core/data/src/events/EventMappers.kt:194`. Left as is; deleting the private one is a one-line follow-up.
- `core/data/test/people/PeopleMappersTest.kt` covers the mappers.

### Task 12: Member repository: profiles and writes
- `core/data/src/people/OfflineFirstMemberRepository.kt`; `core/data/test/support/FakeMembersApi.kt` (queued results per function); `core/data/test/people/OfflineFirstMemberRepositoryTest.kt` (6 cases).
- `observeMember` upserts only and doesn't call `setViewer`; the task's "same as `observeMe`" means the same cache-then-fetch shape. `observeMe`, `refresh` and `updateProfile` set the viewer.
- Cached flows use `distinctUntilChanged`: Room emitted the fresh member twice (member write, then viewer write).
- `updateProfile` and `refresh` store the member and viewer in one transaction; `updateProfile` reads the member back from Room. `MemberDto` carries only chapter and topic IDs, so uncached ones are left out, as R7 says.
- `onNeedsAttention = {}` is a no-op for these Persistent writes; Task 25 may revisit it.

### Task 13: Member search
- `searchMembers` is `Pager(PagingConfig(pageSize = 20))` over `NetworkPagingSource`; each page upserts members and summaries in one transaction, then maps to `Member`. Class KDoc says search pages from the network.
- 4 `asSnapshot()` tests: two pages in order, a loaded member readable through `observeMember`, the stored summary, and `Validation` surfacing as a `DomainException`. The test `memberDto` helper takes optional `id` and `displayName`.
- The `MemberRepository` interface KDoc (`core/domain/src/repository/MemberRepository.kt:38`) still says pages come from the local cache; left alone per design.md (see Deviations). No task updates it.

### Task 14: Chapter repository
- `core/data/src/people/OfflineFirstChapterRepository.kt`; `core/data/test/support/FakeChaptersApi.kt`; `core/data/test/people/OfflineFirstChapterRepositoryTest.kt` (7 cases).
- `observeHomeChapter` combines the viewer with the chapter list. It emits `NotFound` only when the viewer's `homeChapterId` is null. When the id is set but the chapter isn't cached, it holds back, fetches chapters once per pending id, and emits the chapter when it lands.
- Fix round: the first version emitted `NotFound` for an uncached home chapter, which the KDoc doesn't allow. Added a test for a viewer with a home chapter id and an empty chapter table.
- A failed `getMe` while the home chapter is uncached can emit `Failure(Network)` before the chapter lands; the KDoc allows this.
- `storeViewer` is a private copy of the member repository's helper (not identical); share it if Task 15 needs a third.
- NOTE: class KDoc at lines 32–33 has one over-long line.

### Task 15: Topic repository
- `core/data/src/people/OfflineFirstTopicRepository.kt`; `core/data/test/support/FakeTopicsApi.kt`; `core/data/test/people/OfflineFirstTopicRepositoryTest.kt`.
- Shared `upsertViewer(memberDao, dto)` in `core/data/src/people/ViewerStore.kt`; the member and chapter repositories now call it inside their own transactions (behaviour unchanged). `setMyTopics` stores the viewer and replaces my topics in one transaction.
- Fix round: `observeMyTopics` and `observeTrending` stored only IDs, though the API returns full topics, so a fresh install showed nothing until the catalogue was cached. Added a public non-destructive `ChapterTopicDao.upsertTopics` (in `core/local`, outside the task's file list, with a DAO test) and call it before `replaceMyTopics` / `replaceTrending` in one transaction. Fresh-install tests added for both.
- `observeTrending` still `mapNotNull`s rows whose topic isn't cached; this now only applies before the first reply lands.

### Task 16: Job mappers, job detail and saved jobs
- `core/data/src/community/`: `JobGraph.kt`, `JobMappers.kt`, `OfflineFirstJobRepository.kt`. Tests: `JobMappersTest`, `OfflineFirstJobRepositoryTest`, `FakeJobsApi`.
- `core/local/src/events/EventDao.kt`: protected `upsertSponsorRows` renamed to public `upsertSponsors` (the event-graph write is unchanged), plus `sponsorById`; `EventDaoTest` covers both. `SponsorDto.toEntity()` and `SponsorEntity.toDomain()` in `EventMappers.kt` are now internal.
- A featured job's sponsor is written before the job in one transaction, so the mapper's missing-sponsor `checkNotNull` isn't reachable today. Task 17's `onPage` must keep doing this.
- `JobDto` carries only `topicIds`, so uncached topics are dropped from a job but still counted, like members (Task 11). Tests only cover empty `topicIds`.
- `refresh()` only re-reads saved IDs (guest `Unauthorized` → `Success`), per the task text. The `JobRepository.refresh` KDoc also promises to fetch postings; Task 17 adds that.

### Task 17: Job search
- `observeJobs` is a `NetworkPagingSource` pager (page size 20) with the task's query and filter mapping (new internal `WorkMode.toDto()`). `onPage` writes sponsors, jobs and topic refs in one transaction, then maps from the cache. Class KDoc says search pages from the network.
- Beyond the task text: `refresh()` now fetches the first page of postings (no query or filters) before re-reading saved IDs, as the `JobRepository.refresh` KDoc promises. A postings failure returns `Failure`; a guest's `Unauthorized` on saved IDs still counts as `Success`, so guests get public postings refreshed. `observeJob`'s store uses the same transactional writer.
- `FakeJobsApi` records `searchJobs` requests. Tests: request received, two pages in order, loaded job readable through `observeJob`, `Unreachable` load error, refresh storing postings with topics and sponsor, guest refresh, refresh `Failure(Network)`.
- NOTE: `refreshWithAnUnreachableServerReturnsNetwork` queues 3 replies where 1 is used.

### Task 18: Connection list and state
- `core/data/src/community/`: `ConnectionMappers.kt`, `ConnectionGraph.kt`, `OfflineFirstConnectionRepository.kt`. Tests: `OfflineFirstConnectionRepositoryTest` (6 cases, one for the Task 10 carry), `FakeConnectionsApi`.
- `observeConnectionState` uses a `channelFlow` like `observeEvent`, not `cacheThenFetch`: a fetched `NotConnected` deletes the row, so the cache would emit nothing. Failure rules match `cacheThenFetch` (guest `Unauthorized`; `NotFound`/`Network` only when nothing is cached). The class KDoc says why.
- On `Connected` with no row, the summary is upserted from the cached member profile before `insertAtTop`. `ConnectionStateDto` carries no member, so an uncached member's row stays hidden until the member is cached or the list reloads (documented in KDoc, not tested). Task 19's connect returns the member, so it avoids this.
- `ConnectionDto.toEntities()` takes no position (the DAO assigns it).
- NOTE: a fetched `NotFound` while a connection is cached emits nothing, per the `cacheThenFetch` rules; `observeEvent` deletes and emits `NotFound` instead.

### Task 19: Connect, remove and the connection code
- `OfflineFirstConnectionRepository`: `connectByCode`, `removeConnection` and `resetMyCode` are Persistent writes; `observeMyCode` is `cacheThenFetch` over `observeCode()` with `setCode` as the store. New `ConnectionDto.toConnection` mapper.
- `connectByCode` stores the member graph and summary, then `insertAtTop`, in one transaction, so the new connection shows at once.
- Idempotency key: `Uuid.random().toString()` once per call, captured by the retry lambda, the same approach as the RSVP and check-in repositories (there is no shared helper). The test `aRetriedConnectAfterUnreachableSendsTheSameKeyBothTimes` asserts it via `FakeConnectionsApi.connectKeys` (a test-support change outside the task's file list).
- 7 new tests. No conflict found between task text and KDoc.

### Task 20: Notification repository
- `core/data/src/notifications/`: `NotificationMappers.kt`, `OfflineFirstNotificationRepository.kt`. Tests: `NotificationMappersTest`, `OfflineFirstNotificationRepositoryTest` (13 cases total), `FakeNotificationsApi`.
- Entity `type` stores the domain enum name; `targetType` stores `Event`, `Session`, `TalkSubmission`, `Job`, `Member`, `Topic` or `None`. A `Session` target keeps its event in `targetEventId`.
- `refresh()` fetches the first page (limit 20) and replaces it and its remote key in one transaction, the same result as the mediator's REFRESH (same list key, same `replaceFirstPage`).
- The KDoc's `Failure` lists for `markRead`, `markAllRead` and `refresh` name fewer errors than the shared `toDomainError` can return; that's wording, as in `ConnectionRepository`, so nothing is narrowed.
- `observeNotifications` inherits the open `CursorRemoteMediator` APPEND-without-key behaviour (Task 6).

### Task 21: Talk submissions in Room
- `core/local/src/talks/`: `TalkSubmissionEntity`, `TalkTopicCrossRef`, `PanelistEntity`, `TalkSubmissionWithRelations` (also holds `PanelistWithMember`), `TalkSubmissionDao`, and `TalkSubmissionGraph` (not in the file list): the write type for the `*FromServer` methods, following `EventGraph`. Registered and bound; schema stays at version 1.
- Columns: `abstractText` (avoids the keyword), `materialLinks` as newline-joined text, failed error as `failedErrorType`/`failedErrorField`/`failedErrorMessage`.
- `clearMine()` deletes every submission, unsynced ones included, so a queued change isn't sent for another member. Consistent with R5's "clear of the viewer's own rows".
- `PanelistWithMember.member` is non-null, like `EventAttendeeWithMember` and `ConnectionWithMember`; a missing summary would fail the whole read. Not reachable today: talk and invite replies nest the full `Member`, and `searchMembers` caches summaries. NOTE: Tasks 22/25 must store the summary before the panelist row, or make the field nullable.
- `TalkSubmissionDaoTest`: 8 cases.

### Task 22: Talk mappers and reads
- `core/data/src/talks/`: `TalkMappers.kt`, `OfflineFirstTalkSubmissionRepository.kt` (reads; `saveDraft`, `submit`, `invitePanelist` are `TODO` for Tasks 23–25; `clock` unused until then). Tests: `OfflineFirstTalkSubmissionRepositoryTest` (7 cases), `FakeTalkSubmissionsApi`.
- Outside the file list: public `TalkSubmissionDao.maxPosition()` so appended pages and new rows go after the last row. Covered only through repository tests; no DAO test.
- Each panelist's full member profile and summary are written before the panelist rows, in the same transaction (mediator pages and single fetches).
- The talk reply carries only `topicIds`, so uncached topics are dropped, as for members.
- `toDto()` sends `panelists = []`, following the contract's PUT example, because a domain panelist holds only a `MemberSummary`. The contract doesn't say whether PUT replaces panelists from the body. If it does, saves would wipe panelists; confirm with the backend.

### Task 23: `saveDraft`
- `OfflineFirstTalkSubmissionRepository.saveDraft`; `TalkMappers.kt` gains the local-draft row mapper. Tests: `OfflineFirstTalkSubmissionWritesTest` (online synced; offline pending and listed first; rejected fails and keeps the local title; refresh while pending keeps the local title).
- Both `Synced` and `Pending` read the stored row back and map it, so `Synced` returns the stored server row (same values as the task's "server value", one mapping path).
- Task text vs DAO KDoc: `onSynced` uses `upsertLocal`, not `upsertFromServer`, which skips unsynced rows. The server rows come from `toEntities`, which sets `synced = true` and clears `pendingOp`, failure columns and the idempotency key; position is kept.
- A rejected save sets only the failure columns, so the row stays in `unsynced()`. Nothing re-sends talks yet; the future resend must skip failed rows (`resendWrite` KDoc: a permanent failure stops retrying).
- `saveDraft` on a submitted talk sets the local status to `Draft`, then stores `Failed(Conflict)`; the KDoc only lists the server's `Conflict`. The local row stays `Draft` until the next refresh; `lastSyncedStatusType`/`At` are kept for a later restore.
- On success, `onSynced` replaces local panelists with the reply's. With `toDto()` sending `[]`, panelists can be lost if the server treats it as authoritative (open backend question). `toEntities` also clears `pendingInviteKey`, which matters once Task 25 queues invites.

### Task 24: `submit`
- `OfflineFirstTalkSubmissionRepository.submit` reuses `saveDraft`'s `write(OfflineFirst)` and `storeSyncedSubmission`; `storeFailure` takes an optional row change so a rejected submit reverts without a copied helper. `TalkMappers.kt`: status and pending-op constants made internal, `PENDING_SUBMIT` added. 5 new tests in `OfflineFirstTalkSubmissionWritesTest`.
- Task text vs KDoc: `DomainError.Validation` requires a `reason`, so a missing field gives `Validation(field = "abstract", reason = "Required to submit")`; nothing is stored. Topics map to `topicIds` via `TalkField.jsonName()`.
- `remotePush` sends a pending save before the submit and stops if the save fails. The test asserts the final `Submitted`/`Synced` result and that the queued save reply was used, not request order.
- A rejected submit sets the status to `Draft(lastSyncedStatusAt)` for every row, per the task text. For an already submitted talk (`Conflict`) that shows `Draft` until the next refresh. NOTE: restoring `lastSyncedStatusType`/`At` in `onNeedsAttention` would be more robust; the UI only submits drafts.

### Task 25: `invitePanelist` and resend
- `OfflineFirstTalkSubmissionRepository`: `invitePanelist` (online and queued) and `resendUnsynced`. `TalkMappers.kt`: `PanelInviteStatusDto.toDomain` made internal. `FakeTalkSubmissionsApi` records submit and invite keys (test support, outside the file list). 7 new tests in `OfflineFirstTalkSubmissionWritesTest`, including the overview scenario checking stored keys against the keys the fake received.
- An uncached member returns `Validation(field = "memberId", reason = "Member not found")` and adds no row, following the KDoc (see Deviations).
- Carries handled: `resendUnsynced` skips rows with a stored failure (`aRejectedQueuedSaveIsNotSentAgain`); `storeSyncedSubmission` keeps panelist rows holding a `pendingInviteKey`, and the submission stays unsynced while anything is queued; `storeInviteReply` writes the member and summary before the panelist row in one transaction.
- Resending a queued SUBMIT always pushes the draft save first (R14: "in the same order"), using the draft status from `lastSyncedStatus`; `submit()` itself saves only when a save is queued. Queued invites wait while the submission is pending or rejected.
- Design question: a rejected invite leaves `Failed` on the whole submission (KDoc, R5's one failure per row), so resend skips its other queued changes until a refresh, and a new offline invite on a failed row isn't sent. Per-invite failure would need schema changes.
- NOTE: a successful online invite on a row whose rejected invite left `pendingOp == null` sets `synced = true` while the failure columns remain; check `toDomain` reads `synced` first.

### Task 26: DI wiring
- `core/data/src/di/DataModule.kt`: binds the six new `OfflineFirst*` repositories with `singleOf`, and the talk repository plus a `Resendable` binding that forwards to the same instance. KDoc lists the real repositories. `shared/src/di/RepositoryModule.kt`: comment line only; its bindings are unchanged.
- The talk repository uses a lambda (with a one-line comment). Koin's compile-safety check fails on the defaulted `clock` (KOIN-D001).
- `core/data/test@android/di/DataModuleTest.kt` (the existing file): every new class resolves, and `getAll<Resendable>()` contains the talk instance. The database is overridden with `inMemoryDatabase()`.
- The task text asks the test to check that `OfflineFirstRsvpRepository` is still `Resendable`. It never was, so the talk repository is the only `Resendable` and that check was dropped.

### Task 27: Docs and roadmap
- `core/local/README.md`: sections for the paging, people, community, notifications and talks tables and DAOs, plus updated `Android254Database` accessor and `localModule` DAO lists. `core/data/README.md`: the seven repositories and their methods, the `dataModule` bindings, and a note that they aren't `Syncable` yet. `core/network/README.md`: the featured placement now carries the full `SponsorDto`.
- `docs/architecture.md`: nine Decisions bullets dated 2026-11-12, and Background work departures extended. `docs/roadmap.md`: Track C marks #57 done and says connect by code isn't queued yet (Quick connect decides).
- The `searchMembers` and `observeJobs` KDoc in the domain module still says pages come from the cache. The architecture entry records this; the KDoc isn't changed.
- NOTE: internal helpers (`cacheThenFetch`, `ViewerStore`, `*Graph`) aren't named in the README. The review checked names with grep and lint only, not each sentence against the code.

### Follow-up: `CursorRemoteMediator` end of list
- `core/data/src/paging/CursorRemoteMediator.kt`: APPEND with no key row (or a null cursor) returns end of pagination without fetching, matching `EventRemoteMediator`. Test: `CursorRemoteMediatorTest.appendWithNoKeyRowFinishesWithoutFetching`. Decided by the maintainer after the phase review.

### Follow-up: a rejected submit keeps its last confirmed status (#170)
- `OfflineFirstTalkSubmissionRepository`: a rejected submit (online or on resend) restores `lastSyncedStatusType`/`At` through `restoredLastSynced()` instead of forcing `Draft`; `sync = Failed(error)` is unchanged. Submit keeps the previous confirmed status when it queues. New test in `OfflineFirstTalkSubmissionWritesTest`: an already submitted talk rejected with `Conflict` stays `Submitted(at)`.
- NOTE: `restoredLastSynced()` uses `checkNotNull`; safe while every submit stores a confirmed status first.

### Follow-up: a queued submit sends the draft save only when needed
- `OfflineFirstTalkSubmissionRepository`, `TalkMappers.kt`: a queued submit after an unsaved edit is stored as `pendingOp = SAVE_SUBMIT` (`PENDING_SAVE_THEN_SUBMIT`); resend sends the save first only then. Plain `SUBMIT` sends only the submit. No new column; `TalkSubmissionEntity` KDoc only. Two new tests in `OfflineFirstTalkSubmissionWritesTest`; `FakeTalkSubmissionsApi` records `saveSubmissionIds`.

### Follow-up: flaky paging tests
- CI failed on `OfflineFirstNotificationRepositoryTest.everyTargetTypeComesBackFromThePagedList`: `asSnapshot()` settled on the empty first load before the mediator's REFRESH stored the page. Tests over the notification, connection and talk submission lists now use `awaitItems(count)` / `awaitRefreshFailure()` (`core/data/test/support/PagedLists.kt`, a `PagingDataPresenter` with a 5 s timeout). `OfflineFirstTopicRepositoryTest` waits for the first non-empty trending list. Test-only.
- CI then failed `OfflineFirstEventRepositoryTest.observeEventsReturnsTheChapterEventsInServerOrder` (5 s wait ran out). Probable cause, not reproduced: the presenter was updated on another thread than the one reading it. `awaitPresented` (`PagedPresentation.kt`) now runs the presenter in the test's own dispatcher; `awaitItems`, `awaitRefreshFailure` and both event paging tests use it.
- Root cause found with CI diagnostics (`b592316`): Room 2.8.5's `LimitOffsetPagingSource` registers its observer asynchronously and drops invalidations before its first load completes, and Pager runs that load in parallel with the mediator's REFRESH. A refresh stored in that window left the list empty (reproduced 4/100 under load, 0/100 after the fix). Production fix: `RefreshInvalidatedSources` (internal, one per Pager) and an `onRefreshStored` callback on `CursorRemoteMediator` and `EventRemoteMediator` invalidate the current source after a REFRESH commits. Wired into notifications, connections, talk submissions and events. Regression tests: `CursorRemoteMediatorTest` and `EventRemoteMediatorTest` check the callback fires once after a REFRESH is stored and never on APPEND or a failed REFRESH; `RefreshInvalidatedSourcesTest` checks the newest source is invalidated.
- NOTE: the trending cache query can emit an empty list between the topic upsert and the trending replace, so a screen may briefly show no trending topics during a refresh.

## Deviations from spec

- R4 (Task 10): `ConnectionDao.replaceFirstPage` overwrites each row's `position` with its list index instead of inserting rows as given. Same result when callers pass rows in order.
- R7 (Task 13): `searchMembers` pages from the network, while the `MemberRepository` KDoc says pages come from the local cache. Known deviation per design.md "Search pages from the network", like `observeRecentCheckIns` in phase 15.
- R10 (Tasks 16–17): Task 16's text had `refresh()` re-read only saved job IDs, while the `JobRepository.refresh` KDoc also promises to fetch postings. Following the KDoc, Task 17 added the postings fetch, so the result now matches the KDoc.
- R14 (Task 25): inviting an uncached member returns `Validation(field = "memberId")`, as the `invitePanelist` KDoc says, not the `Failure(Network)` that the task text and R14 give.
