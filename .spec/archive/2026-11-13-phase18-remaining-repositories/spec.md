# Phase 18: Specification

The repository KDoc in `core/domain/src/repository/` is the contract for every repository requirement below. Where this spec and the KDoc disagree, the KDoc wins, and the mismatch is logged in the walkthrough. The only exceptions are the deviations named in `design.md`.

## Requirements

### R1. Domain: nullable home chapter and talk sync status
- `Member.homeChapter` is `Chapter?`. KDoc says null means no home chapter is set yet.
- `SyncStatus` in `core/domain/src/common/` is a sealed interface: `Synced`, `Pending` and `Failed(error: DomainError)`, each with KDoc.
- `TalkSubmission.sync: SyncStatus` defaults to `Synced`.
- The KDoc of `saveDraft`, `submit` and `invitePanelist` says a write that can't reach the server is stored and returns `Success` with `sync = Pending`, and that a queued write later rejected leaves `sync = Failed(error)`.
- Fakes, fixtures and their tests compile and pass unchanged in behaviour.
- **Check:** `./kotlin test -m domain` and `./kotlin test -m testing` pass. `grep -n "homeChapter: Chapter?" core/domain/src/people/Member.kt` matches.

### R2. Featured jobs embed their sponsor
- In the contract, `Job.placement` for `FEATURED` is `{ "type": "FEATURED", "sponsor": Sponsor }`, using the event `Sponsor` shape. A changelog line records the change.
- `JobPlacementDto.Featured` holds `sponsor: SponsorDto`, and the jobs contract test fixture uses the new shape.
- **Check:** `./kotlin test -m network` passes. `docs/api/contract.md` shows no `sponsorId` in the Jobs model.

### R3. Local schema: people, chapters and topics
- Tables for chapters, topics, the viewer's topics, trending topics per chapter (with `count` and `position`), and full member profiles. Profiles cover links in order, followed chapter IDs, topic IDs and a nullable home chapter ID.
- A single-row viewer table names the signed-in member.
- A DAO observes:
  - chapters by `name`
  - topics by `name`
  - the viewer's topics
  - a chapter's trending topics by `position`
  - a member with their links, followed chapters and topics
  - the viewer's member
- Writes:
  - Replace-all writes for chapters, topics, my topics and a chapter's trending list, each in one transaction.
  - An upsert of a member with their relations.
  - Setting the viewer.
  - An upsert of member summaries (`member_summaries`).
  - A clear of the viewer's own rows.
- **Check:** `./kotlin test -m local` passes, with DAO tests asserting query results and order.

### R4. Local schema: jobs, connections, notifications and remote keys
- `remote_keys(listKey, nextCursor)` holds one cursor per paged list.
- Jobs are stored with their topic IDs and an optional sponsor ID, and saved job IDs have a table of their own.
- Connections store `memberId`, `connectedAt` and a `position`, joined to `member_summaries`. A paging source orders them by `position`.
- The viewer's connection code is a single row.
- Notifications store every domain field. A paging source orders them by `createdAt`, newest first, and an unread count counts rows with `isRead` false. Writes cover marking one or all as read.
- Each list has a refresh write that replaces its rows and cursor in one transaction, and an append write.
- **Check:** `./kotlin test -m local` passes, with DAO tests for each query's order and each write's effect.

### R5. Local schema: talk submissions
- A submission row holds every `TalkSubmission` field, plus:
  - `synced`
  - `pendingOp` (`SAVE`, `SUBMIT` or null)
  - `idempotencyKey`
  - `failedError` columns, enough to rebuild a `DomainError`
  - `position`
- Topic IDs are stored in order. Panelists are rows holding the member ID, status, `position`, and the `pendingInviteKey` of an invite not yet sent.
- A paging source orders unsynced rows first, then by `position`.
- Server writes (refresh, append, upsert one) skip rows whose `synced` is false.
- A query returns every unsynced submission with its panelists.
- **Check:** `./kotlin test -m local` passes, including a test that a refresh leaves an unsynced row unchanged.

### R6. Shared data helpers
- `cacheThenFetch` emits the cached value first when there is one, then fetches once per collection, stores the result and lets the cache emit it.
  - A failed fetch with a cache emits nothing more.
  - With no cache, it emits the mapped failure.
  - `Unauthorized` is always emitted.
- `NetworkPagingSource` pages a cursor API. A `null` cursor ends the list, and a failure is `LoadResult.Error(DomainException(mapped error))`.
- `CursorRemoteMediator` refreshes and appends through `remote_keys`, storing each page in one transaction.
  - A `null` cursor ends pagination.
  - A failure is `MediatorResult.Error(DomainException(mapped error))`.
  - `Unauthorized` on the first load is an error, so the guest rule in the KDoc holds.
- **Check:** `./kotlin test -m data` passes, with a test class per helper.

### R7. Member repository
- `OfflineFirstMemberRepository` follows `MemberRepository`'s KDoc.
- `observeMe` and `observeMember` use cache-then-fetch, joining home chapter, followed chapters and topics from Room. `CappedList.totalCount` is the stored ID count, and IDs not in Room are left out of `items`.
- `searchMembers` pages from the network (design: search pages from the network) and upserts each loaded member and summary.
- `updateProfile` and `refresh` store the returned member as the viewer.
- **Check:** `OfflineFirstMemberRepositoryTest` passes under `./kotlin test -m data`.

### R8. Chapter repository
- `OfflineFirstChapterRepository` follows `ChapterRepository`'s KDoc.
- `observeChapters` never fails.
- `observeHomeChapter` reads the viewer's home chapter. It emits `NotFound` when that is null and `Unauthorized` for a guest.
- `setHomeChapter`, `followChapter` and `unfollowChapter` store the returned member as the viewer.
- **Check:** `OfflineFirstChapterRepositoryTest` passes.

### R9. Topic repository
- `OfflineFirstTopicRepository` follows `TopicRepository`'s KDoc.
- `observeTopics`, `observeMyTopics` and `observeTrending` never fail. A guest's `observeMyTopics` emits an empty list.
- `setMyTopics` stores the returned member and replaces the viewer's topics.
- **Check:** `OfflineFirstTopicRepositoryTest` passes.

### R10. Job repository
- `OfflineFirstJobRepository` follows `JobRepository`'s KDoc, except that `observeJobs` pages from the network (design: search pages from the network).
- `observeJobs` passes the query, work modes, topics and featured flag to the API, and upserts each loaded job.
- `observeJob` uses cache-then-fetch.
- `observeSavedJobIds` never fails, and a guest gets an empty list.
- `setSaved` adds or removes the saved row after the server confirms.
- `refresh` re-reads saved IDs and returns `Success` for a guest.
- A featured job maps its embedded sponsor.
- **Check:** `OfflineFirstJobRepositoryTest` passes.

### R11. Connection repository
- `OfflineFirstConnectionRepository` follows `ConnectionRepository`'s KDoc.
- `observeConnections` pages through `CursorRemoteMediator`, newest `connectedAt` first.
- `observeConnectionState` emits `Connected(since)` from a cached row, then the fetched state. The fetched state stores or deletes the row.
- `connectByCode` and `removeConnection` are Persistent with one `Idempotency-Key` per call. A new connection goes to the top of the list, and a removed one leaves it.
- `observeMyCode` uses cache-then-fetch on the code row, and `resetMyCode` stores the new code.
- **Check:** `OfflineFirstConnectionRepositoryTest` passes.

### R12. Notification repository
- `OfflineFirstNotificationRepository` follows `NotificationRepository`'s KDoc.
- `observeNotifications` pages through `CursorRemoteMediator`, newest first.
- `observeUnreadCount` counts cached unread rows and never fails, so a guest gets 0.
- `markRead` and `markAllRead` update Room after the server confirms.
- `refresh` replaces the first page.
- **Check:** `OfflineFirstNotificationRepositoryTest` passes.

### R13. Talk submission reads
- `OfflineFirstTalkSubmissionRepository` follows `TalkSubmissionRepository`'s KDoc for reads.
- `observeMySubmissions` pages through `CursorRemoteMediator`.
- `observeSubmission` uses cache-then-fetch.
- Topics and panelists are joined from Room.
- `sync` is `Synced`, `Pending` or `Failed(error)` from the row's columns.
- `leavePanel` is Persistent and deletes the cached submission on success.
- **Check:** `OfflineFirstTalkSubmissionRepositoryTest` passes.

### R14. Talk submission writes queue offline
- **`saveDraft`:**
  - It stores the draft with `Draft(lastSavedAt = now)`, unsynced, with pending op `SAVE`, then pushes.
  - Returns:
    - `Success` with `sync = Synced` and the server's draft when the push succeeds
    - `Success` with `sync = Pending` when the retries run out
    - `Failure(error)` when the server rejects it, leaving the local draft with `sync = Failed(error)`
- **`submit`:**
  - It returns `Failure(Validation(field))` before anything is stored when `missingFields()` isn't empty. `field` names the first missing field in `TalkField` order, using the contract's JSON names.
  - Otherwise it stores `Submitted(at = now)` unsynced, with pending op `SUBMIT` and a new key. Then it pushes the unsynced draft first, and the submit after it.
  - A permanent failure puts the row back to `Draft` with `sync = Failed(error)`.
- **`invitePanelist`:**
  - It returns `Failure(Validation)` when the submission isn't a panel.
  - It returns `Failure(Network)` without storing anything when the member isn't in `member_summaries`.
  - Otherwise it stores a `Pending` invite with its own key, then pushes it.
- **Re-send:** `resendUnsynced()` re-pushes every unsynced row with its stored keys, in the same order and with the same outcomes.
- **Check:** `OfflineFirstTalkSubmissionWritesTest` passes, including the scenario in the overview's success criteria.

### R15. DI wiring
- `localModule` binds each new DAO by function reference.
- `dataModule` binds the seven repositories by concrete class, and `OfflineFirstTalkSubmissionRepository` also as `Resendable`.
- `repositoryModule` is unchanged.
- **Check:** a test in `core/data` or `shared` resolves all seven classes and checks that `getAll<Resendable>()` includes the talk repository. `./kotlin test -m shared` passes.

### R16. Docs
- `core/local/README.md`, `core/data/README.md` and `core/network/README.md` list the new public declarations.
- `docs/architecture.md` → Decisions gains this phase's lasting decisions.
- The roadmap's Track C marks #57 done.
- **Check:** each README's list matches `grep -rhE "^(class|object|interface|val|fun) "` over the module's `src/` for the new files.

## Non-Functional Requirements

- **NF1. Guests are detected by the server:** a real repository learns that the viewer is a guest from an `Unauthorized` reply, as `OfflineFirstRsvpRepository` does. It never reads `FakeSession`. Checked by each repository test's guest case, which uses an API fake returning `Unauthorized`.
- **NF2. Tests assert results:** tests assert emitted values, returned results and stored rows, with hand-written `*Api` fakes and an in-memory database, and no `verify` on calls. The exception is a test of how many requests a retry sends, where the requests are the result. Checked in review.
- **NF3. Schema stays at version 1:** no migration, and export stays off. Checked by `grep -n "version = 1" core/local/src/database/Android254Database.kt`.
