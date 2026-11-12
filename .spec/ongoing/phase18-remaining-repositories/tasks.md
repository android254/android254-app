# Phase 18: Tasks

Rules for every task:
- The repository KDoc in `core/domain/src/repository/` is the contract. If a step and the KDoc disagree, follow the KDoc and log the mismatch in the walkthrough. The deviations named in `design.md` are the only exceptions.
- Copy the shape of phase 15's code:
  - `OfflineFirstRsvpRepository` for cache-then-fetch reads.
  - `EventRemoteMediator` for mediators.
  - `core/data/src/write/` for writes.
  - `core/data/test/support/` for API fakes and the in-memory database.
  - `core/local/src/events/` for entities, cross-refs with `position`, and DAOs.
- Module-scoped commands take the last path segment: `-m domain`, `-m network`, `-m local`, `-m data`, `-m testing`, `-m shared`.
- Send build and lint output to a scratchpad log and grep it for `error:`, `FAILED`, `e:`. Never read a full log.
- Don't run an emulator, `./kotlin run` or `adb`. `src@ios` / `test@ios` code is written but not compiled (Xcode uninstalled); log it as deferred.
- Tests assert results (emitted values, returned results, stored rows), not calls. Use hand-written fakes, and no mocking library.
- Entities use plain columns: `String` IDs and enum names, nullable optional fields, and `Instant` through `InstantConverter`. Every public type has KDoc. The schema stays at version 1.
- New DAOs are bound in `localModule` as `singleOf(Android254Database::xDao)`. New repositories are bound in `dataModule` in Task 26, not before.
- Run `scripts/lint.sh --format` once, then `scripts/lint.sh` once, at the end of each task.

```
1. Domain: nullable home chapter + SyncStatus
2. Contract: featured job embeds sponsor (network)
3. remote_keys table (local)
   └─> 6. CursorRemoteMediator (data)
4. cacheThenFetch (data)
5. NetworkPagingSource (data)
7. People schema: chapters, topics, trending (local)
   └─> 8. People schema: members + viewer (local)
         └─> 11. People mappers (data) ─┬─> 12. Member reads + writes ─> 13. searchMembers
                                         ├─> 14. Chapter repository
                                         └─> 15. Topic repository
9. Jobs schema (local) ──── 2, 11 ──> 16. Job mappers + single reads/writes ─> 17. observeJobs
10. Connections + notifications schema (local)
     ├── 3, 11 ─> 18. Connection mappers + list/state ─> 19. Connect, remove, my code
     └── 3 ────> 20. Notification repository
21. Talk schema (local)
     └── 1, 3, 11 ─> 22. Talk mappers + reads ─> 23. saveDraft ─> 24. submit ─> 25. invitePanelist + resend
4–25 ─> 26. DI wiring
26 ─> 27. Docs and roadmap
```

Tasks 21 to 25 (talks) depend only on 1, 3, 4, 6, 8 and 11. If Call for Speakers needs them early, run them right after Task 11.

---

### Task 1: Nullable home chapter and a talk sync status
**Serves:** R1
**Files:** `core/domain/src/people/Member.kt`, `core/domain/src/common/SyncStatus.kt` (new), `core/domain/src/talks/TalkSubmission.kt`, `core/domain/src/repository/TalkSubmissionRepository.kt`, `core/testing/src/`, `core/testing/test/`

- [x] Change `Member.homeChapter` to `Chapter?`, with KDoc saying null means the member hasn't set a home chapter yet.
- [x] Add `sealed interface SyncStatus` in `core/domain/src/common/SyncStatus.kt` with `data object Synced`, `data object Pending` and `data class Failed(val error: DomainError)`. Give each KDoc, saying what the user sees: sent, waiting to send, and rejected with why.
- [x] Add `val sync: SyncStatus = SyncStatus.Synced` as the last parameter of `TalkSubmission`, with KDoc.
- [x] In `TalkSubmissionRepository`, add this to the KDoc of `saveDraft`, `submit` and `invitePanelist`: "When the server can't be reached, the change is stored and this returns `Success` with `sync = Pending`; it is sent later. A queued change the server later rejects leaves `sync = Failed(error)`." For `invitePanelist`, the `sync` is on the submission, and the returned invite has status `Pending`.
- [x] Fix every compile error in `core/testing` from the nullable home chapter, e.g. `FakeChapterRepository`'s `homeChapterId` default and `PeopleFixturesTest` (`homeChapter?.id`). Behaviour stays the same.
- [x] Add a test in `core/domain/test/` that `TalkSubmission(...)` without `sync` has `sync == SyncStatus.Synced`.
- [x] Check: `./kotlin test -m domain`, `./kotlin test -m testing`, then `scripts/lint.sh`
- [x] Commit: `feat(core/domain): let a member have no home chapter and give talk submissions a sync status`

### Task 2: Featured jobs embed their sponsor
**Serves:** R2
**Files:** `docs/api/contract.md`, `core/network/src/community/JobDtos.kt`, `core/network/test/` (jobs contract test and its JSON fixture)

- [x] In `docs/api/contract.md` → Jobs → Models, change the featured example to `"placement": { "type": "FEATURED", "sponsor": { "id": "spn_kasha", "name": "Kasha Health", "logoUrl": "https://cdn.example.com/kasha.png", "websiteUrl": null, "description": null } }`. Add a sentence saying `sponsor` uses the `Sponsor` model from Meetups.
- [x] Add a Changelog line dated 2026-11-12: "`Job.placement` FEATURED embeds the full `sponsor` instead of `sponsorId`, so the app can show a sponsor that no cached event lists."
- [x] Change `JobPlacementDto.Featured` to hold `val sponsor: SponsorDto` (the existing events DTO) in place of `sponsorId`, with KDoc.
- [x] Update the jobs contract test's JSON fixture to the new shape. Assert that a featured job decodes with `sponsor.id == "spn_kasha"` and `sponsor.name == "Kasha Health"`.
- [x] Check: `./kotlin test -m network`, then `scripts/lint.sh`
- [x] Commit: `feat(core/network): embed the sponsor in a featured job's placement`

### Task 3: Remote keys table
**Serves:** R4
**Files:** `core/local/src/paging/RemoteKeyEntity.kt`, `core/local/src/paging/RemoteKeyDao.kt` (new), `core/local/src/database/Android254Database.kt`, `core/local/src/di/LocalModule.kt`, `core/local/test/`

- [x] Add `@Entity(tableName = "remote_keys") data class RemoteKeyEntity(@PrimaryKey val listKey: String, val nextCursor: String?)`, with KDoc listing the keys used: `connections`, `notifications`, `talk_submissions`.
- [x] Add `RemoteKeyDao` with `suspend fun remoteKey(listKey: String): RemoteKeyEntity?`, `suspend fun upsert(key: RemoteKeyEntity)` and `suspend fun delete(listKey: String)`.
- [x] Register the entity and `abstract fun remoteKeyDao(): RemoteKeyDao` in `Android254Database`. Bind it in `localModule`.
- [x] Test in `core/local/test/` (extend `RobolectricTests`, use `inMemoryDatabase()`): upsert then read returns the row, a second upsert replaces the cursor, and delete leaves `null`.
- [x] Check: `./kotlin test -m local`, then `scripts/lint.sh`
- [x] Commit: `feat(core/local): add a remote keys table for cursor-paged lists`

### Task 4: `cacheThenFetch` for single reads
**Serves:** R6
**Files:** `core/data/src/read/CacheThenFetch.kt` (new), `core/data/test/read/CacheThenFetchTest.kt` (new)

- [x] Add `internal fun <T, D> cacheThenFetch(cached: Flow<T?>, fetch: suspend () -> NetworkResult<D>, store: suspend (D) -> Unit): Flow<DomainResult<T>>`, with this behaviour:
  - Start `fetch` once per collection, alongside reading `cached`.
  - Emit `Success(value)` for each non-null cached value. On a successful fetch, call `store`, so the cache emits the fresh value.
  - On a failed fetch: when the error maps to `DomainError.Unauthorized`, always emit `Failure(Unauthorized)`. Otherwise emit `Failure(mapped)` only when the cache hasn't emitted a value.
  - Don't emit anything for a `null` cache value.

  KDoc it with the emission order.
- [x] Add `internal fun <T, D> cacheThenFetchList(cached: Flow<List<T>>, fetch: suspend () -> NetworkResult<D>, store: suspend (D) -> Unit): Flow<List<T>>` for "never fails" lists. It emits the cached list (including empty), stores on success and ignores every failure.
- [x] Tests:
  - cached then fresh gives `[Success(cached), Success(fresh)]`
  - no cache then fresh gives `[Success(fresh)]`
  - cache then `Unreachable` gives `[Success(cached)]`
  - no cache then `NotFound` gives `[Failure(NotFound)]`
  - cache then `Unauthorized` ends with `Failure(Unauthorized)`
  - the list variant with a failure gives only the cached list

  Use a `MutableStateFlow` as the cache and a lambda as the fetch.
- [x] Check: `./kotlin test -m data`, then `scripts/lint.sh`
- [x] Commit: `feat(core/data): add a cache-then-fetch helper for single reads`

### Task 5: `NetworkPagingSource` for searches
**Serves:** R6
**Files:** `core/data/src/paging/NetworkPagingSource.kt` (new), `core/data/test/paging/NetworkPagingSourceTest.kt` (new)

- [ ] Add `internal class NetworkPagingSource<D : Any, T : Any>(private val fetch: suspend (cursor: String?, limit: Int) -> NetworkResult<PageDto<D>>, private val onPage: suspend (List<D>) -> List<T>) : PagingSource<String, T>()`, with this behaviour:
  - `load` calls `fetch(params.key, params.loadSize)`.
  - On success it returns `LoadResult.Page(onPage(items), prevKey = null, nextKey = nextCursor)`.
  - On failure it returns `LoadResult.Error(DomainException(error.toDomainError()))`.
  - `getRefreshKey` returns `null`.
  - `onPage` both maps and stores (callers upsert into Room there).
- [ ] Tests, using `TestPager` from `paging-testing` or direct `load` calls:
  - the first page and its `nextKey`
  - an append with the cursor passed through
  - a `null` cursor ends the list
  - `Unreachable` gives an `Error` holding `DomainException(Network)`
  - `Validation` gives `DomainException(Validation)`
- [ ] Check: `./kotlin test -m data`, then `scripts/lint.sh`
- [ ] Commit: `feat(core/data): add a network paging source for searches`

### Task 6: `CursorRemoteMediator`
**Serves:** R6
**Files:** `core/data/src/paging/CursorRemoteMediator.kt` (new), `core/data/test/paging/CursorRemoteMediatorTest.kt` (new)

- [ ] Add `internal class CursorRemoteMediator<D : Any, E : Any>(private val listKey: String, private val remoteKeyDao: RemoteKeyDao, private val transactionRunner: DatabaseTransactionRunner, private val fetch: suspend (cursor: String?, limit: Int) -> NetworkResult<PageDto<D>>, private val storePage: suspend (items: List<D>, isRefresh: Boolean) -> Unit) : RemoteMediator<Int, E>()`.
- [ ] `load` behaviour:
  - `REFRESH` fetches with a `null` cursor. `PREPEND` ends at once.
  - `APPEND` reads `remoteKeyDao.remoteKey(listKey)`. It ends when the row exists with a `null` cursor, and fetches with the cursor otherwise.
  - On success, in one `inTransaction`, call `storePage(items, isRefresh)` and upsert the new key. Return `Success(endOfPaginationReached = nextCursor == null)`.
  - On failure, return `MediatorResult.Error(DomainException(mapped))`.
  - `initialize()` returns `LAUNCH_INITIAL_REFRESH`.
- [ ] Tests with an in-memory database:
  - refresh stores the page and the cursor
  - append passes the stored cursor
  - append after a `null` cursor ends without fetching (assert that the result is `endOfPaginationReached`)
  - `Unauthorized` on refresh gives an `Error` holding `DomainException(Unauthorized)`

  Use a list-collecting `storePage`.
- [ ] Check: `./kotlin test -m data`, then `scripts/lint.sh`
- [ ] Commit: `feat(core/data): add a cursor remote mediator over the remote keys table`

### Task 7: Chapters, topics and trending topics in Room
**Serves:** R3
**Files:** `core/local/src/people/` (new: `ChapterEntity.kt`, `TopicEntity.kt`, `MyTopicEntity.kt`, `TrendingTopicEntity.kt`, `TrendingTopicWithTopic.kt`, `ChapterTopicDao.kt`), `Android254Database.kt`, `LocalModule.kt`, `core/local/test/people/`

- [ ] Add the entities:
  - `ChapterEntity(id, name, city: String?, kind: String, memberCount: Int)` → `chapters`
  - `TopicEntity(id, name)` → `topics`
  - `MyTopicEntity(topicId)` → `my_topics`
  - `TrendingTopicEntity(chapterId, topicId, count: Int, position: Int)` → `trending_topics`, primary key `(chapterId, topicId)`
  - `TrendingTopicWithTopic`, the relation the trending query returns
- [ ] Add `ChapterTopicDao`:
  - `observeChapters(): Flow<List<ChapterEntity>>` by `name`
  - `chaptersByIds(ids): List<ChapterEntity>` and `observeChaptersByIds(ids)`
  - `replaceChapters(list)`
  - `observeTopics()` by `name`, and `topicsByIds(ids)`
  - `replaceTopics(list)`
  - `observeMyTopics(): Flow<List<TopicEntity>>` joining `my_topics`, and `replaceMyTopics(topicIds)`
  - `observeTrending(chapterId): Flow<List<TrendingTopicWithTopic>>` by `position`, and `replaceTrending(chapterId, rows)`

  Each `replace*` deletes and inserts in one `@Transaction`. `clearMine()` deletes `my_topics`.
- [ ] Register the entities and `abstract fun chapterTopicDao()` in the database, and bind it in `localModule`.
- [ ] DAO tests:
  - chapters come back A to Z
  - replace drops rows missing from the new list
  - trending comes back by `position` with its topic joined
  - `replaceMyTopics` then `observeMyTopics` returns those topics
  - `clearMine` empties my topics only
- [ ] Check: `./kotlin test -m local`, then `scripts/lint.sh`
- [ ] Commit: `feat(core/local): store chapters, topics and trending topics`

### Task 8: Member profiles and the viewer in Room
**Serves:** R3
**Files:** `core/local/src/people/` (new: `MemberEntity.kt`, `MemberLinkEntity.kt`, `MemberChapterCrossRef.kt`, `MemberTopicCrossRef.kt`, `ViewerEntity.kt`, `MemberWithRelations.kt`, `MemberDao.kt`), `Android254Database.kt`, `LocalModule.kt`, `core/local/test/people/`

- [ ] Add the entities:
  - `MemberEntity(id, displayName, githubHandle, avatarUrl?, headline?, bio?, homeChapterId?, openToWork, joinedOn: String)` → `members`. `joinedOn` is ISO `LocalDate` text; follow `InstantConverter`'s style if a converter is cleaner.
  - `MemberLinkEntity(memberId, position, type, url)`
  - `MemberChapterCrossRef(memberId, chapterId, position)` for followed chapters
  - `MemberTopicCrossRef(memberId, topicId, position)`
  - `ViewerEntity(@PrimaryKey val slot: Int = 0, val memberId: String)` → `viewer`
- [ ] Add `MemberWithRelations`: the member, links, followed chapter IDs and topic IDs, each sorted by `position`.
- [ ] Add `MemberDao`:
  - `observeMember(id): Flow<MemberWithRelations?>`
  - `observeViewer(): Flow<MemberWithRelations?>`, joining through `viewer`
  - `upsertMember(member, links, chapterIds, topicIds)`, which replaces that member's links and cross-refs in one transaction
  - `setViewer(memberId)`
  - `upsertSummaries(list: List<MemberSummaryEntity>)`
  - `summary(id): MemberSummaryEntity?`
  - `clearViewer()`
- [ ] Register and bind as in Task 7.
- [ ] DAO tests:
  - `upsertMember` then `observeMember` returns links and IDs in order
  - a second upsert with fewer links removes the extra
  - `setViewer` then `observeViewer` emits that member
  - `clearViewer` makes `observeViewer` emit `null`
  - `upsertSummaries` then `summary(id)` returns it
- [ ] Check: `./kotlin test -m local`, then `scripts/lint.sh`
- [ ] Commit: `feat(core/local): store member profiles and the signed-in viewer`

### Task 9: Jobs and saved jobs in Room
**Serves:** R4
**Files:** `core/local/src/community/` (new: `JobEntity.kt`, `JobTopicCrossRef.kt`, `SavedJobEntity.kt`, `JobWithTopics.kt`, `JobDao.kt`), `Android254Database.kt`, `LocalModule.kt`, `core/local/test/community/`

- [ ] Add the entities:
  - `JobEntity` → `jobs`, with every `Job` field as plain columns: `placement` as `STANDARD`/`FEATURED` plus `sponsorId?`; salary as `salaryMinCents?`, `salaryMaxCents?` and `salaryCurrency?`; `status`, `postedAt`, `closesAt?`, `applyUrl` and `description`.
  - `JobTopicCrossRef(jobId, topicId, position)`
  - `SavedJobEntity(jobId)` → `saved_jobs`
- [ ] Add `JobDao`:
  - `observeJob(id): Flow<JobWithTopics?>`
  - `upsertJobs(jobs, topicRefs)`, replacing each job's topic refs, in one transaction
  - `observeSavedJobIds(): Flow<List<String>>`
  - `replaceSavedJobIds(ids)`, `addSavedJob(id)` and `removeSavedJob(id)`
  - `clearMine()`, which deletes saved jobs
- [ ] Register and bind.
- [ ] DAO tests:
  - upsert then observe returns topic IDs in order
  - a re-upsert updates the row
  - add, remove and replace saved IDs give the expected sets
  - `clearMine` empties saved jobs and keeps jobs
- [ ] Check: `./kotlin test -m local`, then `scripts/lint.sh`
- [ ] Commit: `feat(core/local): store jobs and saved jobs`

### Task 10: Connections, the connection code and notifications in Room
**Serves:** R4
**Files:** `core/local/src/community/` (new: `ConnectionEntity.kt`, `ConnectionWithMember.kt`, `ConnectionCodeEntity.kt`, `ConnectionDao.kt`), `core/local/src/notifications/` (new: `NotificationEntity.kt`, `NotificationDao.kt`), `Android254Database.kt`, `LocalModule.kt`, `core/local/test/`

- [ ] Add the entities:
  - `ConnectionEntity(memberId PK, connectedAt, position)` → `connections`
  - `ConnectionWithMember`, which joins `member_summaries`
  - `ConnectionCodeEntity(slot = 0 PK, qrPayload)` → `connection_code`
  - `NotificationEntity` → `notifications`, with `id`, `type`, `title`, `body`, `createdAt` and `isRead`, plus the target as `targetType` and the nullable `targetId` and `targetEventId`
- [ ] Add `ConnectionDao`:
  - `pagingSource(): PagingSource<Int, ConnectionWithMember>` by `position`
  - `replaceFirstPage(rows)`, which deletes all and inserts
  - `appendPage(rows)`, where positions continue after the current max
  - `observeConnection(memberId): Flow<ConnectionEntity?>`
  - `insertAtTop(row)`, which takes position `min - 1`
  - `delete(memberId)`
  - `observeCode(): Flow<ConnectionCodeEntity?>` and `setCode(qrPayload)`
  - `clearMine()`, which deletes connections and the code
- [ ] Add `NotificationDao`:
  - `pagingSource()` by `createdAt` desc, then `id`
  - `replaceFirstPage(rows)` and `appendPage(rows)`
  - `observeUnreadCount(): Flow<Int>`
  - `markRead(id)` and `markAllRead()`
  - `clearMine()`
- [ ] Register and bind both DAOs.
- [ ] DAO tests:
  - connections page by position
  - `insertAtTop` comes first
  - `replaceFirstPage` drops old rows but keeps `member_summaries`
  - notifications page newest first
  - the unread count drops after `markRead` and is 0 after `markAllRead`
  - code set and observe
- [ ] Check: `./kotlin test -m local`, then `scripts/lint.sh`
- [ ] Commit: `feat(core/local): store connections, the connection code and notifications`

### Task 11: People mappers
**Serves:** R7, R8, R9
**Files:** `core/data/src/people/PeopleMappers.kt` (new), `core/data/test/people/PeopleMappersTest.kt` (new)

- [ ] Add the DTO → entity mappers:
  - `ChapterDto.toEntity()`
  - `TopicDto.toEntity()`
  - `TrendingTopicDto.toEntity(chapterId, position)`
  - `MemberDto.toEntities()`, returning the member entity, links, chapter IDs and topic IDs
  - `MemberDto.toSummaryEntity()`
- [ ] Add the entity → domain mappers:
  - `ChapterEntity.toDomain()`
  - `TopicEntity.toDomain()`
  - `TrendingTopicWithTopic.toDomain()`
  - `MemberWithRelations.toDomain(chapters: Map<String, ChapterEntity>, topics: Map<String, TopicEntity>)`:
    - `homeChapter` is `null` when the ID is null or not in the map
    - `followedChapters` and `topics` are `CappedList(items = known ones in order, totalCount = stored ID count)`
  - `MemberSummaryEntity.toDomain()`
- [ ] Add a `ProfileUpdate.toDto()` mapper.
- [ ] Add one internal suspend helper, `MemberDao`/`ChapterTopicDao` → `Flow<Member?>`: `observeMemberDomain(memberFlow, chapterTopicDao)`, which loads the referenced chapters and topics by ID and maps. Repositories in Tasks 12 to 15 share it.
- [ ] Tests:
  - a round trip DTO → entities → domain keeps every field
  - an unknown chapter ID gives `homeChapter == null`
  - a topic ID missing from Room is left out of `items` but counted in `totalCount`
  - a bad enum name in an entity throws (validation, as the event mappers do)
- [ ] Check: `./kotlin test -m data`, then `scripts/lint.sh`
- [ ] Commit: `feat(core/data): map members, chapters and topics`

### Task 12: Member repository: profiles and writes
**Serves:** R7
**Files:** `core/data/src/people/OfflineFirstMemberRepository.kt` (new), `core/data/test/support/FakeMembersApi.kt` (new), `core/data/test/people/OfflineFirstMemberRepositoryTest.kt` (new)

- [ ] Add `class OfflineFirstMemberRepository(membersApi: MembersApi, memberDao: MemberDao, chapterTopicDao: ChapterTopicDao, transactionRunner: DatabaseTransactionRunner) : MemberRepository`.
  - `observeMe()` is `cacheThenFetch` over the viewer, fetching `getMe()`. Storing upserts the member and calls `setViewer`.
  - `observeMember(id)` is the same over `observeMember(id)` with `getMember(id)`.
  - `updateProfile(update)` is a Persistent `write` of `updateMe(update.toDto())`. On success it stores the member as the viewer and returns the mapped member.
  - `refresh()` fetches `getMe()` and stores it. It returns `Success(Unit)` or the mapped failure.
  - Leave `searchMembers` as `TODO("Task 13")`.
- [ ] Add `FakeMembersApi` in `core/data/test/support/`, with queued `NetworkResult`s per function, like `FakeRsvpApi`.
- [ ] Tests:
  - `observeMe` with a cached viewer emits the cached then the fresh member
  - with no cache and `Unauthorized` it emits `Failure(Unauthorized)`
  - `observeMember` with `NotFound` and no cache emits `Failure(NotFound)`
  - `updateProfile` success makes `observeMe` emit the new headline
  - `updateProfile` with `Validation("links")` returns that failure and leaves the cache unchanged
  - `refresh` with `Unreachable` returns `Failure(Network)`
- [ ] Check: `./kotlin test -m data`, then `scripts/lint.sh`
- [ ] Commit: `feat(core/data): add the offline-first member repository`

### Task 13: Member search
**Serves:** R7
**Files:** `OfflineFirstMemberRepository.kt`, its test

- [ ] Implement `searchMembers(query)` as `Pager(PagingConfig(pageSize = 20)) { NetworkPagingSource(...) }.flow`. Fetch with `membersApi.searchMembers(query, cursor, limit)`. In `onPage`, upsert each member with its relations and its summary in one transaction, then map to `Member`.
- [ ] Add a KDoc note on the class that search pages from the network, not the cache (design: search pages from the network).
- [ ] Tests, with `asSnapshot()`:
  - two pages arrive in order
  - a loaded member is then readable through `observeMember(id)` with no further fetch queued
  - its summary is stored
  - `Validation` gives a refresh `LoadState.Error` holding `DomainException(Validation)`
- [ ] Check: `./kotlin test -m data`, then `scripts/lint.sh`
- [ ] Commit: `feat(core/data): search members from the network and cache what loads`

### Task 14: Chapter repository
**Serves:** R8
**Files:** `core/data/src/people/OfflineFirstChapterRepository.kt` (new), `core/data/test/support/FakeChaptersApi.kt` (new), its test

- [ ] Add `class OfflineFirstChapterRepository(chaptersApi, membersApi, chapterTopicDao, memberDao, transactionRunner) : ChapterRepository`:
  - `observeChapters()` is `cacheThenFetchList` over `observeChapters()` with `getChapters()`, storing through `replaceChapters`.
  - `observeHomeChapter()` reads the viewer.
    - The viewer has a home chapter that's in Room: emit `Success(chapter)`.
    - The viewer exists with no home chapter: emit `Failure(NotFound)`.
    - Fetch `getMe()` once per collection. A failure with no viewer emits the mapped failure, so a guest gets `Unauthorized`.
  - `setHomeChapter`, `followChapter` and `unfollowChapter` are Persistent `write`s. On success they store the returned member as the viewer and return `Success(Unit)`.
  - `refresh()` fetches and replaces chapters.
- [ ] Tests:
  - cached chapters then fresh ones, A to Z
  - a failed refresh keeps the cached list and the flow doesn't fail
  - `observeHomeChapter` with a viewer whose home chapter is null emits `Failure(NotFound)`
  - a guest emits `Failure(Unauthorized)`
  - `setHomeChapter` success makes `observeHomeChapter` emit the new chapter
  - `followChapter` with `NotFound` returns `Failure(NotFound)`
- [ ] Check: `./kotlin test -m data`, then `scripts/lint.sh`
- [ ] Commit: `feat(core/data): add the offline-first chapter repository`

### Task 15: Topic repository
**Serves:** R9
**Files:** `core/data/src/people/OfflineFirstTopicRepository.kt` (new), `core/data/test/support/FakeTopicsApi.kt` (new), its test

- [ ] Add `class OfflineFirstTopicRepository(topicsApi, chapterTopicDao, memberDao, transactionRunner) : TopicRepository`:
  - `observeTopics()` is `cacheThenFetchList` with `getTopics()` → `replaceTopics`.
  - `observeMyTopics()` is the same with `getMyTopics()` → `replaceMyTopics`. A guest's `Unauthorized` is ignored, so it emits the empty cache.
  - `observeTrending(chapterId)` uses `getTrendingTopics` → `replaceTrending` with `position` from the reply order. `NotFound` leaves the cache empty.
  - `setMyTopics(ids)` is a Persistent `write`. On success it stores the returned member as the viewer and replaces my topics with its `topicIds`.
- [ ] Tests:
  - topics A to Z
  - a guest's `observeMyTopics` emits `[]` and never fails
  - trending keeps the server's order by count
  - an unknown chapter emits `[]`
  - `setMyTopics` success makes `observeMyTopics` emit the new set
  - `Validation("topicIds")` returns that failure
- [ ] Check: `./kotlin test -m data`, then `scripts/lint.sh`
- [ ] Commit: `feat(core/data): add the offline-first topic repository`

### Task 16: Job mappers, job detail and saved jobs
**Serves:** R10
**Files:** `core/data/src/community/JobMappers.kt`, `core/data/src/community/OfflineFirstJobRepository.kt` (new), `core/data/test/support/FakeJobsApi.kt` (new), tests

- [ ] Mappers:
  - `JobDto.toEntities()` returns the job entity, its topic refs and the `SponsorEntity` for a featured job.
  - `JobWithTopics.toDomain(topics, sponsor)` builds `JobPlacement.Featured(sponsor)` from the stored sponsor.
  - A featured row whose sponsor is missing throws.
  - Use the events module's `SponsorDto` → `SponsorEntity` → `Sponsor` mappers. Make them `internal` if they're `private`.
- [ ] Add `class OfflineFirstJobRepository(jobsApi, jobDao, eventDao /* sponsors */, chapterTopicDao, transactionRunner) : JobRepository`:
  - `observeJob(id)` is `cacheThenFetch` with `getJob(id)`.
  - `observeSavedJobIds()` is `cacheThenFetchList` with `getSavedJobs()` → `replaceSavedJobIds`.
  - `setSaved(id, saved)` is a Persistent `write` of `saveJob` or `unsaveJob`, then `addSavedJob` or `removeSavedJob`.
  - `refresh()` re-reads saved IDs. It returns `Success(Unit)` when that answers `Unauthorized` (a guest), and the mapped failure otherwise.
  - Leave `observeJobs` as `TODO("Task 17")`.

  Use whichever DAO already upserts sponsors. If none does, add `upsertSponsors` to `EventDao` with a test.
- [ ] Tests:
  - a featured job round-trips with its sponsor name
  - `observeJob` emits cached then fresh
  - `NotFound` with no cache gives `Failure(NotFound)`
  - `setSaved(true)` then `observeSavedJobIds` contains it
  - `setSaved` with `Unreachable` (after retries) returns `Failure(Network)` and leaves the set unchanged
  - a guest's `refresh` returns `Success`
- [ ] Check: `./kotlin test -m data`, then `scripts/lint.sh`
- [ ] Commit: `feat(core/data): add job detail and saved jobs`

### Task 17: Job search
**Serves:** R10
**Files:** `OfflineFirstJobRepository.kt`, its test

- [ ] Implement `observeJobs(query, filters)` with `NetworkPagingSource`.
  - Fetch with `searchJobs(query.ifBlank { null }, filters.workModes mapped to the DTO enum, filters.topics ids, filters.featuredOnly.takeIf { it }, cursor, limit)`.
  - In `onPage`, upsert jobs, topic refs and sponsors, then map.
- [ ] Add a class KDoc note: search pages from the network.
- [ ] Tests:
  - the API fake receives the query and filters it was given (the request is the result here)
  - two pages arrive in the server's order
  - a loaded job is readable through `observeJob` afterwards
  - `Unreachable` gives `LoadState.Error(DomainException(Network))`
- [ ] Check: `./kotlin test -m data`, then `scripts/lint.sh`
- [ ] Commit: `feat(core/data): search jobs from the network and cache what loads`

### Task 18: Connection list and state
**Serves:** R11
**Files:** `core/data/src/community/ConnectionMappers.kt`, `core/data/src/community/OfflineFirstConnectionRepository.kt` (new), `core/data/test/support/FakeConnectionsApi.kt` (new), tests

- [ ] Mappers:
  - `ConnectionDto.toEntities(position)` returns the connection row and the member's entities and summary.
  - `ConnectionWithMember.toDomain()` returns a `Connection`.
  - `ConnectionStateDto.toDomain()`.
- [ ] Add `class OfflineFirstConnectionRepository(connectionsApi, connectionDao, memberDao, remoteKeyDao, transactionRunner) : ConnectionRepository`:
  - `observeConnections()` is a `Pager` with `CursorRemoteMediator(listKey = "connections")` over `connectionDao.pagingSource()`. `storePage` upserts members and summaries, then calls `replaceFirstPage` or `appendPage`.
  - `observeConnectionState(memberId)` emits `Success(Connected(since))` from a cached row, then fetches `getConnection`.
    - `Connected` stores the row with `position = min - 1`, if it's new.
    - `NotConnected` deletes the row and emits `Success(NotConnected)`.
    - A failure follows `cacheThenFetch`'s rules.

  Leave the writes as `TODO("Task 19")`.
- [ ] Tests:
  - two mediator pages give connections newest first
  - a guest's first load is `LoadState.Error(DomainException(Unauthorized))`
  - the state of a cached connection is `Connected` then the fetched value
  - a fetched `NotConnected` removes it from the list
  - `NotFound` with no cache gives `Failure(NotFound)`
- [ ] Check: `./kotlin test -m data`, then `scripts/lint.sh`
- [ ] Commit: `feat(core/data): page connections and read connection state`

### Task 19: Connect, remove and the connection code
**Serves:** R11
**Files:** `OfflineFirstConnectionRepository.kt`, its test

- [ ] `connectByCode(qrPayload)` is a Persistent `write` with one `Idempotency-Key` per call, using the same key-generation helper as `OfflineFirstRsvpRepository`. On success it stores the member and summary, and calls `insertAtTop`. It returns the `Connection`.
- [ ] `removeConnection(memberId)` is a Persistent `write`. On success it calls `delete(memberId)`.
- [ ] `observeMyCode()` is `cacheThenFetch` over `observeCode()` with `getMyCode()` → `setCode`. `resetMyCode()` is a Persistent `write` that stores and returns the new payload.
- [ ] Tests:
  - connect success puts the member first in `observeConnections` and makes their state `Connected`
  - `Conflict` returns `Failure(Conflict)` and stores nothing
  - a retried connect after `Unreachable` sends the same key both times (the key is the result here)
  - remove success drops the connection
  - the code is emitted cached then fresh
  - reset replaces the cached code
  - a guest's `observeMyCode` emits `Failure(Unauthorized)`
- [ ] Check: `./kotlin test -m data`, then `scripts/lint.sh`
- [ ] Commit: `feat(core/data): connect, disconnect and manage the connection code`

### Task 20: Notification repository
**Serves:** R12
**Files:** `core/data/src/notifications/NotificationMappers.kt`, `core/data/src/notifications/OfflineFirstNotificationRepository.kt` (new), `core/data/test/support/FakeNotificationsApi.kt` (new), tests

- [ ] Mappers `NotificationDto.toEntity()` and `NotificationEntity.toDomain()` cover every `NotificationTarget` case, including `None`. An unknown `targetType` throws.
- [ ] Add `class OfflineFirstNotificationRepository(notificationsApi, notificationDao, remoteKeyDao, transactionRunner) : NotificationRepository`:
  - `observeNotifications()` is a `Pager` with `CursorRemoteMediator(listKey = "notifications")`.
  - `observeUnreadCount()` is `notificationDao.observeUnreadCount()`.
  - `markRead(id)` and `markAllRead()` are Persistent `write`s, which update Room on success.
  - `refresh()` fetches the first page, then calls `replaceFirstPage` and sets the remote key, in one transaction. It returns `Success(Unit)` or the mapped failure.
- [ ] Tests:
  - every target type round-trips
  - pages come newest first
  - the unread count is 2, then 1 after `markRead`, then 0 after `markAllRead`
  - `markRead` with `NotFound` leaves the count unchanged
  - a guest's unread count is 0 and `refresh` returns `Failure(Unauthorized)`
- [ ] Check: `./kotlin test -m data`, then `scripts/lint.sh`
- [ ] Commit: `feat(core/data): add the offline-first notification repository`

### Task 21: Talk submissions in Room
**Serves:** R5
**Files:** `core/local/src/talks/` (new: `TalkSubmissionEntity.kt`, `TalkTopicCrossRef.kt`, `PanelistEntity.kt`, `TalkSubmissionWithRelations.kt`, `TalkSubmissionDao.kt`), `Android254Database.kt`, `LocalModule.kt`, `core/local/test/talks/`

- [ ] Add `TalkSubmissionEntity` → `talk_submissions`, with these columns:
  - every `TalkSubmission` field: `materialLinks` as newline-joined text, `level?`, and the status as `statusType` plus `statusAt?`
  - `synced: Boolean`
  - `pendingOp: String?` (`SAVE`, `SUBMIT`)
  - `idempotencyKey: String?`
  - `failedErrorType: String?`, `failedErrorField: String?` and `failedErrorMessage: String?`
  - `lastSyncedStatusType` and `lastSyncedStatusAt`, so a failed submit can return to its last draft time
  - `position: Int`
- [ ] Add the relations:
  - `TalkTopicCrossRef(submissionId, topicId, position)`
  - `PanelistEntity(submissionId, memberId, status, position, pendingInviteKey: String?)`, joined to `member_summaries`
  - `TalkSubmissionWithRelations`
- [ ] Add `TalkSubmissionDao`:
  - `pagingSource()`, ordered by `synced` ascending, then `position`
  - `observeSubmission(id): Flow<TalkSubmissionWithRelations?>` and `submission(id)` (one-shot)
  - `upsertLocal(entity, topicIds, panelists)` for app writes
  - `upsertFromServer(rows)`, `replaceFirstPageFromServer(rows)` and `appendPageFromServer(rows)`. All three skip IDs whose stored row has `synced = false`, and `replaceFirstPageFromServer` deletes only synced rows.
  - `unsynced(): List<TalkSubmissionWithRelations>`
  - `delete(id)`
  - `minPosition(): Int?`
  - `clearMine()`
- [ ] Register and bind.
- [ ] DAO tests:
  - unsynced rows page before synced ones
  - `replaceFirstPageFromServer` keeps an unsynced row and its local title
  - `upsertFromServer` doesn't overwrite an unsynced row
  - `unsynced()` returns only unsynced rows with their panelists in order
  - a panelist joins its member summary
- [ ] Check: `./kotlin test -m local`, then `scripts/lint.sh`
- [ ] Commit: `feat(core/local): store talk submissions with their pending writes`

### Task 22: Talk mappers and reads
**Serves:** R13
**Files:** `core/data/src/talks/TalkMappers.kt`, `core/data/src/talks/OfflineFirstTalkSubmissionRepository.kt` (new), `core/data/test/support/FakeTalkSubmissionsApi.kt` (new), tests

- [ ] Mappers:
  - `TalkSubmissionDto.toEntities(position)` returns a synced row with no pending op, its topic refs, the panelist rows, and the panel members' entities and summaries.
  - `TalkSubmissionWithRelations.toDomain(topics)` sets `sync`:
    - `Synced` when `synced` and no failure
    - `Pending` when not synced and no failure
    - `Failed(error)` rebuilt from the `failedError*` columns
  - `TalkSubmission.toDto()` for the save request.
  - `DomainError.toColumns()` and its reverse, in this file.
- [ ] Add `class OfflineFirstTalkSubmissionRepository(talkSubmissionsApi, talkSubmissionDao, memberDao, chapterTopicDao, remoteKeyDao, transactionRunner, clock: Clock = Clock.System) : TalkSubmissionRepository`:
  - `observeMySubmissions()` is a `Pager` with `CursorRemoteMediator(listKey = "talk_submissions")`, storing through the `…FromServer` writes.
  - `observeSubmission(id)` is `cacheThenFetch` with `getSubmission(id)` → `upsertFromServer`.
  - `leavePanel(id)` is a Persistent `write`, which calls `delete(id)` on success.
  - Leave the three queued writes as `TODO("Task 23–25")`.
- [ ] Tests:
  - a draft, a submitted, an accepted and a panel submission round-trip
  - pages arrive in server order
  - a guest's first load is `LoadState.Error(Unauthorized)`
  - `observeSubmission` emits cached then fresh
  - `NotFound` with no cache gives `Failure(NotFound)`
  - `leavePanel` success removes it from the cache
- [ ] Check: `./kotlin test -m data`, then `scripts/lint.sh`
- [ ] Commit: `feat(core/data): read talk submissions offline-first`

### Task 23: Save a draft offline
**Serves:** R14
**Files:** `OfflineFirstTalkSubmissionRepository.kt`, `core/data/test/talks/OfflineFirstTalkSubmissionWritesTest.kt` (new)

- [ ] Implement `saveDraft(submission)` with `write(WriteStrategy.OfflineFirst, …)`:
  - **`localWrite`:** `upsertLocal` with `Draft(lastSavedAt = clock.now())`, `synced = false`, `pendingOp = SAVE`, no failure. A new ID gets `position = (minPosition() ?: 0) - 1`.
  - **`remotePush`:** `saveSubmission(id, toDto())`.
  - **`onSynced`:** upsert the server row as synced, clearing the pending op, key and failure.
  - **`onNeedsAttention`:** keep the local fields, and store the failure columns.
- [ ] Map the result with a private `toTalkResult()`. `Synced` gives `Success(server value)`. `Pending` gives `Success(the stored submission, sync = Pending)`, read back from the DAO. `NeedsAttention` gives `Failure(error)`.
- [ ] Tests, using a `TestScope` with the virtual clock so retries don't wait:
  - online, the result and `observeSubmission` are `Synced`
  - with the fake returning `Unreachable` every time, the result is `Success` with `sync = Pending`, and the list shows it first
  - `Validation("title")` returns `Failure(Validation)`, and `observeSubmission` shows `sync = Failed(Validation)` with the local title kept
  - a refresh while pending leaves the local title
- [ ] Check: `./kotlin test -m data`, then `scripts/lint.sh`
- [ ] Commit: `feat(core/data): save talk drafts offline and send them later`

### Task 24: Submit offline
**Serves:** R14
**Files:** `OfflineFirstTalkSubmissionRepository.kt`, `OfflineFirstTalkSubmissionWritesTest.kt`

- [ ] Implement `submit(id)`:
  - Read the stored submission. If none exists, return `Failure(NotFound)`.
  - If `missingFields()` isn't empty, return `Failure(Validation(field))` and store nothing. `field` is the first missing `TalkField` as its JSON name: `title`, `abstract`, `outline`, `level`, `topicIds` or `panelists`.
  - Otherwise use `write(OfflineFirst, …)`:
    - **`localWrite`:** keep the draft's status in `lastSyncedStatus*`, set `Submitted(at = now)`, `synced = false`, `pendingOp = SUBMIT` and a new `idempotencyKey`.
    - **`remotePush`:** if the row had an unsynced `SAVE` before this call, first `saveSubmission`. Then `submit(id, key)`.
    - **`onSynced`:** store the server row as synced.
    - **`onNeedsAttention`:** set the status back to `Draft(lastSavedAt = lastSyncedStatusAt)` and store the failure.
  - Map the result with `toTalkResult()`.
- [ ] Tests:
  - a draft missing its abstract returns `Failure(Validation("abstract"))` and the row is unchanged
  - online, the result is `Submitted` and `Synced`
  - offline, the result is `Submitted` with `sync = Pending`
  - a draft saved offline then submitted offline sends the save before the submit once the fake is back (assert the server fake's final stored state, which is the result)
  - `Conflict` puts it back to `Draft` with `sync = Failed(Conflict)`
- [ ] Check: `./kotlin test -m data`, then `scripts/lint.sh`
- [ ] Commit: `feat(core/data): submit talks offline and send the draft first`

### Task 25: Panel invites offline, and re-sending
**Serves:** R14
**Files:** `OfflineFirstTalkSubmissionRepository.kt`, `OfflineFirstTalkSubmissionWritesTest.kt`

- [ ] Implement `invitePanelist(id, memberId)`. These checks return before anything is stored:
  - no stored submission returns `Failure(NotFound)`
  - a submission that isn't `TalkFormat.Panel` returns `Failure(Validation("panelists", …))`
  - a `memberId` not in `member_summaries` returns `Failure(Network)`

  Otherwise use `write(OfflineFirst, …)`:
  - **`localWrite`:** add a `PanelistEntity` with status `Pending`, the next position and a new `pendingInviteKey`, and mark the submission unsynced.
  - **`remotePush`:** `invitePanelist(id, memberId, key)`.
  - **`onSynced`:** replace the panelist row from the reply, clear its key, and mark the submission synced when nothing else is pending.
  - **`onNeedsAttention`:** remove the pending panelist row and store the failure on the submission.

  `Pending` and `Synced` return `Success(PanelInvite)`, and `NeedsAttention` returns `Failure(error)`.
- [ ] Make the class implement `Resendable`. `resendUnsynced()` goes through `unsynced()`, and for each row:
  - re-push `SAVE` or `SUBMIT` with `resendWrite`, the stored key and the same callbacks as Tasks 23 and 24
  - then re-push each panelist with a `pendingInviteKey`
- [ ] Tests:
  - inviting to a talk (not a panel) returns `Failure(Validation)`
  - an uncached member returns `Failure(Network)` and adds no row
  - offline, the invite is stored as `Pending` and the submission is `Pending`
  - `Conflict` removes the invite and marks the submission `Failed(Conflict)`
  - **The overview's scenario:**
    1. With the fake offline, save a draft, invite a cached member and submit.
    2. Bring the fake back and call `resendUnsynced()`.
    3. The submission is `Submitted` and `Synced`, the invite is `Pending` from the server reply, and the fake received the same idempotency keys that were stored.
- [ ] Check: `./kotlin test -m data`, then `scripts/lint.sh`
- [ ] Commit: `feat(core/data): queue panel invites and re-send pending talk writes`

### Task 26: DI wiring
**Serves:** R15
**Files:** `core/data/src/di/DataModule.kt`, `core/data/test/di/DataModuleTest.kt` (new, or the existing equivalent), `shared/test/` if the data module can't start alone

- [ ] In `dataModule`, add `singleOf(::OfflineFirstMemberRepository)`, `…Chapter…`, `…Topic…`, `…Job…`, `…Connection…` and `…Notification…`, plus `singleOf(::OfflineFirstTalkSubmissionRepository) { bind<Resendable>() }`. If a defaulted `clock` parameter stops a constructor reference from resolving, use a lambda with a one-line comment saying why (preferences → Dependency injection).
- [ ] Update `dataModule`'s KDoc to list the real repositories.
- [ ] Add a Koin test that starts `dataModule` + `localModule` with test bindings (in-memory database, a `NetworkConfig`, and an Android `Context` from Robolectric). It asserts:
  - each of the seven classes resolves
  - `getAll<Resendable>()` contains the `OfflineFirstTalkSubmissionRepository` instance
  - `OfflineFirstRsvpRepository` (or whatever was already bound as `Resendable`) is still there
- [ ] Confirm `shared/src/di/RepositoryModule.kt` is unchanged. Add a line to its comment listing the classes now available to switch to.
- [ ] Check: `./kotlin test -m data`, `./kotlin test -m shared`, then `scripts/lint.sh`
- [ ] Commit: `feat(core/data): bind the seven new repositories`

### Task 27: Docs and roadmap
**Serves:** R16
**Files:** `core/local/README.md`, `core/data/README.md`, `core/network/README.md`, `docs/architecture.md`, `docs/roadmap.md`

- [ ] List every new public declaration from Tasks 1 to 26 in its module's README. Compare against `grep -rhE "^(class|object|interface|val|fun|data class|sealed interface) " <module>/src`.
- [ ] Add this phase's decisions from `design.md` to `docs/architecture.md` → Decisions, dated 2026-11-12, in the existing one-paragraph style. Keep "Repository names state their strategy" as it is, and extend the Background work section's departures with "the new repositories aren't `Syncable` yet".
- [ ] In `docs/roadmap.md` → Track C, mark the remaining repositories done (#57), and note that connect by code isn't queued yet (Quick connect decides).
- [ ] Check: `scripts/lint.sh`, then read each README section against the grep.
- [ ] Commit: `docs: record the remaining repositories in the module READMEs, architecture and roadmap`
