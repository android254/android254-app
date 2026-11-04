# Phase 15: Walkthrough

## Current state

- Done: all 23 tasks. Android tests pass in every module, and the airplane-mode test proves a ticket and venue survive a restart offline. RSVP and check-in writes retry with the Persistent strategy. The OfflineFirst strategy and `resendWrite` exist, but no repository uses them yet.
- Next: `/donatello:phase-review`, then `/donatello:phase-archive`. iOS is deferred (Xcode uninstalled).
- Open before any repository switches to real: replace the placeholder `BackendConfig.BASE_URL`, and bind `Context` in the `KoinApplication(appModule)` that `App()` builds, which has none (see Task 15).
- Open: confirm the QR payload format with the backend, and make the check-in UI uppercase typed short codes (see Deviations, Task 13).
- Decided (2026-11-04): session reads fetch and store an uncached parent event before storing sessions. `refresh` does the same through `storeFirstPage`.
- Decided: Task 10's mediator drops IDs found by `chapterEventIds` before appending; `appendToChapterList` stays strict. Task 17 runs before Task 10.
- Known environment: the disk filled up on 2026-11-04 and Robolectric tests failed with "No space left on device". `~/.konan` and `~/Library/Developer/CoreSimulator` were cleared, leaving 17 GB free; Kotlin/Native downloads again when iOS builds return. If that error comes back, free disk space rather than investigating the tests.
- Known environment: Xcode is uninstalled, so plain `./kotlin test` exits 1 from the iOS native compile. Judge results on Android and log iOS as deferred. `./kotlin test -p android` ran every module and exited 0 in Task 22's review; one implementer run reported exit 1 from that command, and the review did not reproduce it.
- Open when Xcode is back: `core/data/test@ios/support/InMemoryDatabase.ios.kt` copies `core/local`'s `Dispatchers.IO` line, which the native compile flags, and `core/network/test/HttpClientTest.kt:138` is flagged with cause unconfirmed.
- Pre-existing: test names with commas in several test files (e.g. `core/network/test/HttpClientTest.kt:109`) trigger "name contains illegal characters" in the native compile. Android tests still run.

## How to verify

- Tasks 1 and 2: `./kotlin test -m network` (Android), then `scripts/lint.sh`.
- Tasks 3 and 4: `./kotlin test -m data -p android`, then `scripts/lint.sh`.
- Task 5: `./kotlin test -m domain -p android`, `./kotlin test -m data -p android`, `./kotlin test -m testing -p android`, then `scripts/lint.sh`.
- Task 6: `./kotlin test -m local -p android`, then `scripts/lint.sh`.
- Task 18: `./kotlin build -m androidApp -p android`, confirm `INTERNET` and `ACCESS_NETWORK_STATE` are in the merged debug manifest under `build/tasks/_androidApp_buildAndroidDebug/`, then `scripts/lint.sh`.
- Task 7: `./kotlin test -m local -p android`, then `scripts/lint.sh`.
- Task 8: `./kotlin test -m data -p android`, then `scripts/lint.sh`.
- Task 9: `./kotlin test -m data -p android`, `./kotlin test -m local -p android`, then `scripts/lint.sh`.
- Task 12: `./kotlin test -m data -p android`, `./kotlin test -m domain -p android`, `./kotlin test -m testing -p android`, then `scripts/lint.sh`.
- Task 13: `./kotlin test -m data -p android`, `./kotlin test -m domain -p android`, `./kotlin test -m testing -p android`, then `scripts/lint.sh`.
- Task 17: `./kotlin test -m local -p android`, then `scripts/lint.sh`.
- Task 10: `./kotlin test -m data -p android`, then `scripts/lint.sh`.
- Task 11: `./kotlin test -m data -p android`, then `scripts/lint.sh`.
- Task 14: `./kotlin test -m data -p android`, then `scripts/lint.sh`.
- Task 15: `./kotlin test -m shared -p android`, `./kotlin build -m androidApp -p android`, then `scripts/lint.sh`.
- Task 16: `./kotlin test -m data -p android`, `./kotlin test -p android`, then `scripts/lint.sh`.
- Task 19: `./kotlin test -m data -p android`, then `scripts/lint.sh`.
- Task 20: `./kotlin test -m data -p android`, then `scripts/lint.sh`.
- Task 21: `./kotlin test -m data -p android`, then `scripts/lint.sh`.
- Task 22: `./kotlin test -m data -p android`, `./kotlin test -p android`, then `scripts/lint.sh`.
- Task 23: `./kotlin test -m data -p android`, then `scripts/lint.sh`.

## Changes by task

### Task 1: Refresh keeps tokens on transient failures
- `core/network/src/HttpClientFactory.kt`: `refreshAccessTokens` clears the store only on 400 or 401 (and on a 2xx with an undecodable body, as before). A 5xx throws internal `TokenRefreshFailure(Server)` and an exception throws `TokenRefreshFailure(Unreachable)`, both keeping the tokens.
- `core/network/src/result/SafeRequest.kt`: maps `TokenRefreshFailure` to its error before the `IOException` and generic `Exception` branches. This file isn't in the task's Files list; the task allowed mapping through `safeRequest`.
- `core/network/test/TokenRefreshTest.kt`: covers unreachable, 503, 401, 400 and recovery after a transient failure.
- `core/network/README.md`: no edit; it doesn't describe clearing on any failure.
- Reviewer notes: the spec covers neither of these, so both are judgment calls. A refresh status that is neither 5xx nor 400/401 (e.g. 403, 404) keeps the tokens and returns `Failure(Unknown)`. A 2xx refresh reply whose body doesn't decode clears the store and returns `Unauthorized`.
- iOS tests deferred.
- Tokens: ~109k (implementer 86k, review 23k)

### Task 2: `TokenStore.awaitLoaded` hook
- `core/network/src/auth/TokenStore.kt`: adds `suspend fun awaitLoaded() {}` with KDoc. `InMemoryTokenStore` keeps the default.
- `core/network/src/HttpClientFactory.kt`: calls the hook in `tokenSyncPlugin`'s `onRequest` and at the top of the bearer `loadTokens`. `refreshAccessTokens` doesn't await, because a refresh only runs after a request has already loaded tokens.
- `core/network/test/HttpClientTest.kt`: a hand-written `GatedTokenStore` holds the request off the engine until the gate completes, then it carries `Bearer access-1`. The existing "a member call with no tokens sends no authorization header" test covers the default store, so no duplicate was added; the reviewer confirmed this.
- `core/network/README.md`: lists `awaitLoaded`.
- The implementer ran `scripts/lint.sh` (pass); the reviewer didn't rerun it.
- iOS tests deferred.
- Tokens: ~98k (implementer 77k, review 21k)

### Task 3: `core/data` module and error mapping
- `core/data/module.yaml`, `project.yaml`: adds the `kmp/lib` module. `project.yaml` lists `core/data` after `androidApp`.
- `core/data/module.yaml` also has `$libs.sqlite.bundled` as a test dependency, which isn't in the task's list. The iOS `inMemoryDatabase` actual needs it.
- `core/data/src/error/ErrorMapping.kt`, `core/data/test/error/ErrorMappingTest.kt`: `toDomainError` and `toDomainResult` with the R3 mapping. The test file has 17 tests.
- `core/data/test*/support/`: `inMemoryDatabase` and `RobolectricTests` for common, Android and iOS, copied from `core/local`.
- `core/data/README.md`: purpose, dependency rule, test command and an empty Public API section.
- Reviewer notes: `NetworkError.Unknown(418, null)` maps to `Unknown("HTTP 418")` and `Unknown(null, "msg")` keeps `"msg"`, consistent with R3 and tested. The README's "Test support" section doesn't say the iOS actuals are unverified; their KDoc does.
- iOS tests deferred.
- Tokens: ~113k (implementer 91k, review 22k)

### Task 4: `SecureTokenStore`
- `core/data/src/auth/SecureTokenStore.kt`: `awaitLoaded`, `save` and `clear` share one `Mutex` and a `loaded` flag, so a load never overwrites an earlier save or clear. A value that fails to decode is removed. The catch covers `SerializationException` and `IllegalArgumentException`, since a bad `Instant` can throw the latter.
- `core/data/test/auth/SecureTokenStoreTest.kt`: 7 tests with an in-memory `SecureStorage` fake defined in the test file. They cover save and reload, clear and reload, a corrupt value, `null` before load, and a save or clear before load staying in place.
- `core/data/README.md`: lists `SecureTokenStore`.
- iOS tests deferred.
- Tokens: ~94k (implementer 75k, review 19k)

### Task 5: Connectivity monitor
- `core/domain/src/connectivity/ConnectivityMonitor.kt`: the interface, listed in `core/domain/README.md`.
- `core/data/src/connectivity/PlatformConnectivityMonitor.kt` and the `src@android` and `src@ios` actuals: common code is `expect class PlatformConnectivityMonitor : ConnectivityMonitor` with no constructor. The Android actual takes a `Context` and the iOS actual takes none.
- `core/data/test@android/connectivity/PlatformConnectivityMonitorTest.kt`: pinned to `@Config(sdk = [36])`, because without a manifest Robolectric ran an SDK lacking `registerDefaultNetworkCallback`. The shadow resolves the active network only with default-network-active set and a network ID equal to the `NetworkInfo` type, so the test sets both.
- `core/testing/src/connectivity/FakeConnectivityMonitor.kt` and its test, listed in `core/testing/README.md`.
- Fix round: the first pass added an `expect class PlatformContext` wrapper. The reviewer found it unnecessary, so the fix deleted the three files and `core/data` no longer references it. The plain form compiled first try.
- The re-review confirmed the files are gone and tests and lint pass, but didn't open the new signatures. The Android side is proven by the passing test. The common and iOS declarations rest on the implementer's report.
- Reviewer note: no manifest declares `ACCESS_NETWORK_STATE` and no task adds it. See Current state.
- iOS actual uncompiled; iOS tests deferred.
- Tokens: ~218k (implementer 124k, review 21k, fix round 60k, re-review 13k)

### Task 6: Paged-sync schema in `core/local`
- `core/local/src/events/EventRemoteKeyEntity.kt`, `ChapterEventListEntity.kt`: the two new tables, registered in `Android254Database` with the schema still at version 1.
- `core/local/src/events/EventDao.kt`: `upsertEvent` delegates to a shared `writeGraph`, and `upsertEvents` loops over it in one `@Transaction`. `pagingSource` joins `chapter_event_list` and orders by `position`. `clearEvents()` is removed.
- `clearChapterList` and `replaceChapterList` remove the chapter's memberships and remote key; events and sessions stay. `appendToChapterList` keeps the existing `lastSyncedAt`, and creates the key with a `null` `lastSyncedAt` if none exists.
- Foreign keys are enforced, so callers must upsert events before `replaceChapterList` or `appendToChapterList`.
- `core/local/test/events/EventDaoPagingTest.kt`: the `clearEvents` test is replaced by `clearChapterListEmptiesThePageButKeepsEventAndSessions`.
- Fix round: the first pass also dropped `deleteEventEmitsNullAndLeavesOtherEventsLinked` and `sponsorOfDeletedEventCanBeLinkedToAnotherEvent`, which the task didn't ask for. Nothing else covered them, so both are restored. The re-review confirmed neither differs from HEAD.
- Reviewer note: a duplicate event ID in `appendToChapterList` fails on the primary key. See Current state.
- iOS tests deferred.
- Tokens: ~187k (implementer 86k, review 25k, fix round 63k, re-review 14k)
### Task 18: Declare network permissions in the app manifest
- `androidApp/src/AndroidManifest.xml`: declares `INTERNET` and `ACCESS_NETWORK_STATE` above `<application>`, so the app no longer depends on library manifests for them. Both appear in the merged debug manifest.
- Tokens: ~76k (implementer 62k, review 15k)
### Task 7: Stable sessions and `deleteTicket`
- `core/local/src/events/SessionDao.kt`: `upsertSessions` updates payload sessions in place, deletes only the event's sessions missing from the payload and replaces speaker links for payload sessions, still in one transaction. New protected queries `deleteSessionsOfExcept` and `deleteSpeakerLinksOf` run only for a non-empty payload; an empty payload takes the unconditional delete, because Room expands an empty `NOT IN` list to match nothing.
- `core/local/src/attendance/MyAttendanceDao.kt`: `deleteTicket(eventId)` removes only that event's ticket and leaves RSVPs alone.
- Four new `SessionDaoTest` cases and one `MyAttendanceDaoTest` case; all five are in the passing test report (54 tests, 0 failures). `core/local/README.md` updated.
- The first review found no code problems but couldn't run the tests because the disk was full. The re-review ran them after space was freed.
- iOS tests deferred.
- Tokens: ~114k (implementer 79k, review 22k, re-review 12k)
### Task 8: Event mappers
- `core/data/src/events/EventMappers.kt`: `EventDto.toGraph()`, `EventWithDetails.toDomain()`, `SessionDto.toEntities()` and `SessionWithSpeakers.toDomain()`. Stored enum values are the domain names (`Scheduled`, `Talk`, `Host`), and DTO enums are aliased as `*Dto` to avoid name clashes.
- `core/data/test/events/EventMappersTest.kt`: three tests on the in-memory DB. The in-person case expects empty attendees, because no attendee source exists yet (see Deviations), and the Panel test upserts the event first so its poll sponsor resolves.
- Reviewer note: `observeSession(id)` alone, with no event cached, gives `LivePoll(sponsor = null)`. The mapper tolerates it, so it isn't blocking.
- iOS tests deferred.
- Tokens: ~133k (implementer 108k, review 25k)
### Task 9: Event repository, single reads
- `core/data/src/events/OfflineFirstEventRepository.kt`: `observeEvent`, `observeSessions` and `observeSession` read cache-first and fetch on start. `observeEvents` and `refresh` are `TODO` until Task 11.
- The first pass stopped as blocked: `sessions` has a foreign key to `events`, `upsertSessions` deletes an event's other sessions, and `SessionDao` had no single-session delete. The maintainer chose "fetch event first" (see Deviations).
- `core/local/src/events/SessionDao.kt`: new `upsertSession` and `deleteSession`, with five `SessionDaoTest` cases. Both are outside the task's Files list, by that decision.
- `observeSession` takes the parent event from the fetched session's `eventId`.
- `core/data/test/support/FakeEventsApi.kt`: per-function reply queues, plus `Replies.remaining`. `OfflineFirstEventRepositoryTest` has 14 tests, and `data` and `local` pass on Android (44 and 59 tests).
- Reviewer note: `observeEvent` and `observeSession` read `hadCache` separately from the forwarding collector. A cache write between the two reads is unlikely, so it isn't blocking.
- Reviewer note: `observeSessions` sends one extra emission after the fetch, which `distinctUntilChanged` removes when the list is unchanged.
- iOS tests deferred.
- Tokens: ~254k (implementer 112k, blocked-decision pass 119k, review 23k)
### Task 12: RSVP and ticket repository
- `core/data/src/attendance/AttendanceMappers.kt`, `OfflineFirstRsvpRepository.kt`: mappers for every `RsvpStatus` and tickets, and the cache-first repository. `rsvp` and `cancelRsvp` create one idempotency key per call.
- `core/domain/src/attendance/Ticket.kt`: `hall` and `floor` are now `String?` (see Deviations). Other callers pass strings and still compile, and no UI reads these fields.
- `my_rsvps` and `my_tickets` have no foreign key to `events`, so RSVPs and tickets store for uncached events.
- `core/data/test/support/FakeRsvpApi.kt`, `core/data/test/attendance/`: mapper and repository tests. `data` passes on Android (57 tests).
- Reviewer note: `observeTicket` reads `hadCache` with `observeTicket(...).first()`, after the fetch may have started. The reviewer flagged a possible hidden `Network` failure but didn't confirm it, and the tests pass.
- iOS tests deferred.
- Tokens: ~145k (implementer 120k, review 25k)
### Task 13: Check-in repository
- `core/data/src/attendance/CheckInMappers.kt`, `NetworkCheckInRepository.kt`: mappers and the network repository, with a new key per write, an in-memory summary cache, and paged recent check-ins.
- The first pass stopped as blocked: the contract allows `capacity: null` but the domain type didn't. The maintainer chose nullable (see Deviations).
- `core/domain/src/attendance/CheckIn.kt`: `capacity` and `stillToArrive` are `Int?`. `AttendanceTest` gained a null-capacity case, `FakeCheckInRepository` now passes `event.capacity` through instead of `?: 0`, and `core/domain/README.md` is updated. No feature or shared code reads these fields yet.
- `core/data/src/attendance/AttendanceMappers.kt`: `EntryTypeDto.toDomain()` is now `internal` and reused by the check-in mappers.
- `checkIn` sends a code matching `[A-Z0-9]{6}` as `SHORT_CODE` and anything else as `QR_PAYLOAD` (see Deviations).
- `core/data/test/support/FakeCheckInApi.kt`, `NetworkCheckInRepositoryTest.kt`: 15 tests. `domain`, `testing` and `data` pass on Android (77, 102 and 70 tests).
- iOS tests deferred.
- Tokens: ~241k (implementer 132k, blocked-decision pass 83k, review 26k)
### Task 17: Sync-ready event DAO and transaction runner
- `core/local/src/events/EventDao.kt`: `deleteEventsByIds` and `chapterEventIds`.
- `core/local/src/database/DatabaseTransactionRunner.kt`: public interface and internal `RoomTransactionRunner`, bound in `localModule` with `singleOf`.
- `core/local/test/events/EventDaoDeleteTest.kt`, `core/local/test/database/DatabaseTransactionRunnerTest.kt`: delete, ID-order and transaction cases. `LocalModuleTest` resolves the runner, and `local` passes on Android (66 tests).
- The delete and ID-read tests are in the new `EventDaoDeleteTest.kt`, not `EventDaoTest.kt` as the Files list says. The reviewer found this doesn't matter.
- Sponsor and attendee link removal on delete relies on the existing cascade and isn't asserted directly, because nothing reads those links alone.
- iOS tests deferred.
- Tokens: ~115k (implementer 94k, review 21k)
### Task 10: `EventRemoteMediator`
- `core/data/src/events/EventRemoteMediator.kt`: takes `ChapterId` and passes `.value` to the DAO, matching `observeEvents`. The REFRESH write is the internal `storeFirstPage`, which upserts events then calls `replaceChapterList` in one transaction, ready for Task 11's `refresh`.
- APPEND also applies `.distinct()` to the fresh IDs, which the task doesn't ask for, so a page repeating an ID within itself can't hit the primary key. The reviewer accepted it.
- `core/data/test/events/EventRemoteMediatorTest.kt`: all seven listed cases appear by name in the report (77 tests, 0 failures). They use a private `DirectTransactionRunner` because `RoomTransactionRunner` is internal to `core/local`, so rollback isn't covered here. The reviewer accepted that: rollback is tested in `core/local`.
- The implementer saw both files change during its run, from the formatter and an edit it couldn't identify. The reviewer read both in full and found nothing outside the task.
- Reviewer note: `storeFirstPage` has no direct test beyond the mediator's REFRESH.
- Reviewer note: no test calls APPEND with no remote key at all, only with a `null` cursor after a refresh. The code returns end in both cases.
- iOS tests deferred.
- Tokens: ~128k (implementer 101k, review 27k)
### Task 11: `observeEvents` and `refresh`
- `core/data/src/events/OfflineFirstEventRepository.kt`: the constructor now also takes `DatabaseTransactionRunner`. `observeEvents` builds a `Pager` with `EventRemoteMediator`, and `refresh` reuses `storeFirstPage`, then fetches sessions for each event and returns the first failure mapped. A failed session fetch doesn't stop the loop, so pages already stored stay cached.
- `refresh` uses `Clock.System.now()` directly, so Koin has no defaulted parameter to resolve in Task 14. The reviewer accepted it.
- `OfflineFirstEventRepositoryTest`: the task's offline case doesn't use `asSnapshot()`. Plain `asSnapshot()` rethrows the mediator's REFRESH error, and with `onError = { ErrorRecovery.RETURN_CURRENT_SNAPSHOT }` a `ReturnSnapshotStub` escaped in paging-testing 3.5.1 (cause not investigated). `observeEventsWhenUnreachableStillReturnsTheCachedEvents` instead collects with a private `CollectingPresenter`, a `PagingDataPresenter` subclass, and asserts `refresh` is `LoadState.Error` with the cached items in server order. `data` passes on Android (81 tests).
- Escalated to Sonnet: the first pass dropped that test, and the fix round was blocked by the stub.
- Reviewer note: `settle()` is a fixed 200 ms wall-clock wait, which could flake on a very slow CI machine. Waiting for the presenter's state would be sturdier.
- Reviewer note: no test covers a chapter 404 on `refresh`, which the task didn't ask for. The mapping lives in `toDomainError`.
- iOS tests deferred.
- Tokens: ~276k (implementer 112k, review 27k, fix round 64k, Sonnet 58k, re-review 15k)
### Task 14: `dataModule`
- `core/data/src/di/DataModule.kt`: `dataModule` binds `SecureTokenStore` as `TokenStore` and the three repositories by concrete class with `singleOf`, with no lambdas. The `expect` for `dataPlatformModule` is in this file, as the task's Files list says, not in its own file as `localModule` does it.
- `core/data/src@android/di/DataPlatformModule.android.kt`: binds `PlatformConnectivityMonitor` from the app's `Context`. The iOS actual isn't compiled (deferred).
- `core/data/test@android/di/DataModuleTest.kt`: resolves `TokenStore`, `ConnectivityMonitor` and all three repositories. `core/data/README.md` documents what the app must bind.
- Fix round, outside the task's Files list: one run failed `guestGetsUnauthorizedForTheTicketAndNotRespondedForTheRsvp` (expected `[NotResponded]`, was `[]`). It didn't reproduce in three runs. The reviewer traced it to a timing weakness in the test, not a race in the repository: a cold Room open can take longer than the fixed 200 ms `settle()`.
- `core/data/test/support/Awaiting.kt`: shared `awaitUntil` (real time, fails after 5 s) and `quietPeriod()`. It replaces every `settle()` in `OfflineFirstRsvpRepositoryTest`, `OfflineFirstEventRepositoryTest` and `NetworkCheckInRepositoryTest`, including the Task 11 presenter test. Assertions are unchanged from HEAD. `data` passes on Android (84 tests).
- Reviewer note: some single-emission tests no longer wait 200 ms before asserting, so they wouldn't catch an extra emission after the first match. Three tests still prove quiet with `quietPeriod()`.
- Implementer note: the presenter test reads `snapshot()` from the test thread. Its thread safety wasn't confirmed, so look there first if that test flakes.
- iOS deferred.
- Tokens: ~246k (implementer 84k, review 24k, fix round 113k, re-review 25k)
### Task 15: Wire the data layer into `shared`
- `shared/module.yaml`, `shared/src/di/AppModule.kt`: `appModule` includes `networkModule`, `localModule` and `dataModule`, and binds `NetworkConfig`. Repositories stay on their fakes.
- `shared/src/di/BackendConfig.kt`: `BASE_URL` is the placeholder `https://api.example.com`, because `docs/api/contract.md` names no host. Nothing reaches it while repositories are on fakes.
- `shared/src@android/di/AndroidContextModule.kt`, `androidApp/src/MainActivity.kt`: `androidApp` can't see Koin's `Module` type, so `MainActivity` calls `initKoinWithContext(applicationContext)` or `initKoinWithPostHog(applicationContext)`. `shared/src@android/analytics/PostHogAnalytics.kt` is outside the Files list, but that startup path needs the `Context` too.
- `shared/src/di/RepositoryModule.kt`: the switch line is `single<EventRepository> { get<OfflineFirstEventRepository>() }`, not the task's `singleOf(...) { bind<EventRepository>() }`, which would build a second instance because `dataModule` already binds the class. Koin has no `[scope]Of` form for aliasing an existing definition, so the lambda carries a one-line comment.
- `shared/test@android/di/DataWiringTest.kt`: four tests cover the real repositories through an override and the default fakes. `shared` passes on Android (57 tests) and `androidApp` builds. `docs/architecture.md` is updated.
- Reviewer note: no `shared` test resolves `TokenStore` as `SecureTokenStore`, or `ConnectivityMonitor`, through the full `appModule`.
- Reviewer note: `App()` builds its own `KoinApplication(appModule)` with no `Context`. That's harmless while real bindings are unresolved, but it would fail once something resolves a `Context`-dependent binding through it. Check it when a repository switches to real.
- iOS deferred. By reading, `appModule` has everything `dataModule` needs there.
- Tokens: ~144k (implementer 115k, review 29k)
### Task 16: Airplane-mode integration test
- `core/data/test@android/integration/AirplaneModeIntegrationTest.kt`: goes through the Koin graph with the real `createHttpClient`, a signed-in `InMemoryTokenStore` and an in-memory database. New repository instances on the same database simulate the restart. The test waits until both offline fetches reach the engine, then uses `quietPeriod()` and asserts every emission is `Success`.
- The ticket and the event's location, including Wi-Fi, compare equal by value after the restart. `./kotlin test -p android` passes in all modules.
- `core/data/test/fixtures/AirplaneModeFixtures.kt`: Kotlin raw-string JSON constants, not `.json` files as the Files list says, following the phase 13 convention, because the KMP test source set has no test-resources setup. Content is copied from the contract's Event and Ticket examples, and the reviewer accepted it.
- Reviewer note: the offline event is compared through `event.location`, not the whole `Event`, which matches the "same Venue" requirement.
- iOS deferred.
- Tokens: ~137k (implementer 113k, review 24k)
### Task 19: `write` with the Persistent strategy
- `core/data/src/write/WriteStrategy.kt`: `WriteStrategy`, `RetryPolicy`, `WriteResult`, `NetworkError.isRetriable` and `toDomainResult`.
- `core/data/src/write/PersistentWrite.kt`: `pushWithRetry` and `write(WriteStrategy.Persistent, ...)`. `strategy` only selects the overload, so `write` carries `@Suppress("UNUSED_PARAMETER")`; the reviewer accepted this.
- `core/data/test/write/PersistentWriteTest.kt`: nine tests on virtual time, all passing (94 Android tests pass). The six-attempt test asserts 25 s (1, 2, 4, 8, 10), which shows the 10 s cap holds.
- `core/data/README.md`: "Write strategies" section, Persistent only. OfflineFirst waits for Task 22.
- iOS tests deferred.
- Tokens: ~115k (implementer 95k, review 21k)
### Task 20: Retry RSVP writes (revises Task 12)
- `core/data/src/attendance/OfflineFirstRsvpRepository.kt`: `rsvp` and `cancelRsvp` create one idempotency key per call and send through `write(WriteStrategy.Persistent, ...)`. The store and ticket steps moved into `onSynced`, and the returned values are unchanged.
- `core/data/test/attendance/OfflineFirstRsvpRepositoryTest.kt`: four new tests, and 98 Android tests pass. Existing tests needed no changes.
- `FakeRsvpApi` already recorded `idempotencyKeys`, so it is unchanged. The existing `rsvpAndCancelSendAFreshIdempotencyKeyPerCall` covers "two separate calls use different keys", so no new test was added for that case.
- `scripts/lint.sh` was run by the implementer only (pass). The reviewer ran the tests but not lint.
- iOS tests deferred.
- Tokens: ~95k (implementer 76k, review 19k)
### Task 21: Retry check-in writes (revises Task 13)
- `core/data/src/attendance/NetworkCheckInRepository.kt`: `checkIn` and `undoLastCheckIn` create one idempotency key per call and send through `write(WriteStrategy.Persistent, ...)`. The summary refetch and recent-list invalidation moved into `onSynced` through a private `refreshAfterWrite`, replacing the `afterWrite` helper.
- `core/data/test/attendance/NetworkCheckInRepositoryTest.kt`: five new tests, and 103 Android tests pass. Existing tests needed no changes.
- `FakeCheckInApi` already recorded `idempotencyKeys`, so it is unchanged.
- Reviewer note: `onNeedsAttention` is an empty lambda in both calls. That is fine, because the failure comes back through `toDomainResult()`.
- iOS tests deferred.
- Tokens: ~98k (implementer 79k, review 19k)
### Task 22: `write` with the OfflineFirst strategy
- `core/data/src/write/OfflineFirstWrite.kt`: `resendWrite` and the `write(WriteStrategy.OfflineFirst, ...)` overload. `strategy` only selects the overload, so `write` carries `@Suppress("UNUSED_PARAMETER")`, as in Task 19.
- `core/data/test/write/OfflineFirstWriteTest.kt`: five tests. The row update happens in `onSynced`, so "doesn't write the row again" is asserted as `localWrite` running once.
- `core/data/README.md`: OfflineFirst added to "Write strategies". `docs/roadmap.md`: Sync and outbox now describes the `synced` flag, `resendWrite` and per-feature ordering, keeping Covered, Not covered and Open.
- The implementer reported `./kotlin test -p android` exiting 1 from iOS compile errors, with 108 tests. The review didn't reproduce it: the command exited 0 and ran all eight modules with 0 failed (domain 77, navigation 27, ui 225, testing 102, network 113, local 66, shared 57, data 108). The navigation and ui counts are inferred from the log, since those two weren't run by name; 108 was the data module's line, not a project total.
- iOS tests deferred.
- Tokens: ~106k (implementer 82k, review 24k)

### Task 23: Drop the UUID opt-in markers (revises Tasks 12 and 13)
- `core/data/src/attendance/OfflineFirstRsvpRepository.kt` and `core/data/src/attendance/NetworkCheckInRepository.kt`: removed two `@OptIn(ExperimentalUuidApi::class)` annotations and the `ExperimentalUuidApi` import from each. `Uuid` imports and `Uuid.random()` calls stay, and `ExperimentalUuidApi` no longer appears under `core/data`.
- `./kotlin test -m data -p android` compiled and passed without the markers, so the project's Kotlin no longer requires the opt-in.
- The implementer's `scripts/lint.sh` passed. The reviewer didn't rerun lint.
- iOS tests deferred.
- Tokens: ~75k (implementer 59k, review 16k)

## Deviations from spec

- R6, attendee previews (Task 8): `EventDto` has no attendee list, and `docs/api/contract.md` marks `Event.attendees` as open. `toGraph()` writes no previews, so domain attendees are `CappedList(emptyList(), goingCount)`. `toDomain()` already maps cached previews, so they work once the backend gives a source.
- R6, poll sponsor (Task 8): `upsertSessions` writes no sponsor rows, so a poll sponsor resolves only if its row is already cached through `upsertEvent`.
- R6, cold session reads (Task 9): decided by the maintainer on 2026-11-04, because of the `sessions` foreign key. When the parent event isn't cached, `observeSessions` and `observeSession` make one extra `getEvent` call and store the event first. If that call fails, nothing is stored: `observeSessions` emits `emptyList()` and `observeSession` emits the mapped failure. So a session fetch that succeeds can still end in `Failure` or an empty list on a cold read.
- R8, nullable ticket fields (Task 12): `Ticket.hall` and `Ticket.floor` changed to `String?` in `core/domain`, outside the task's Files list. `docs/api/contract.md` and `docs/requirements.md` say they're nullable, and the task's no-`hall`/`floor` test needs it.
- R8, unfetched RSVP (Task 12): a `NotResponded` with no stored row has `updatedAt` at epoch 0, because the device has no better time. The server's reply overwrites it, and the KDoc doesn't constrain it.
- R9, recent check-ins KDoc (Task 13): the `observeRecentCheckIns` KDoc says pages come from the local cache, but `design.md` and the task page them from the network. The code follows the task, and the KDoc is unchanged.
- R9, nullable capacity (Task 13): decided by the maintainer on 2026-11-04. `CheckInSummary.capacity` and `stillToArrive` are `Int?` in `core/domain`, outside the task's Files list, to match `docs/api/contract.md`. A summary with no limit has no `stillToArrive`.
- R9, code type (Task 13): the task doesn't say how to split `qrPayloadOrCode`, so the repository matches `[A-Z0-9]{6}`, the contract's `shortCode` shape. A six-character A-Z0-9 QR payload would be sent as `SHORT_CODE`, and the contract gives no QR format to rule that out. A short code typed in lowercase goes out as `QR_PAYLOAD` and would probably be rejected, so the UI must uppercase typed input, or the repository must.
