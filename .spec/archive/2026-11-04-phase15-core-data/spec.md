# Phase 15: Specification

The repository KDoc in `core/domain/src/repository/` is the contract. Where a requirement here and the KDoc disagree, the KDoc wins and the mismatch is logged in the walkthrough.

## Requirements

### R1. Token refresh keeps the session on transient failures
- When `auth/refresh` answers 400 or 401, the `TokenStore` is cleared and the original call returns `Failure(Unauthorized)`.
- When `auth/refresh` times out, can't connect, or answers 5xx, the stored tokens are kept. The original call returns `Failure(Unreachable)` (no response) or `Failure(Server)` (5xx), and the next 401 tries the refresh again.
- A successful refresh still saves the rotated tokens and retries once; concurrent 401s still share one refresh.
- **Check:** `./kotlin test -m network`; `TokenRefreshTest` has a case for each bullet above, asserting the returned result and `tokenStore.tokens.value`.

### R2. Tokens persist in secure storage and load before the first request
- `SecureTokenStore(secureStorage)` implements `TokenStore`. `save` writes the tokens to `SecureStorage` as JSON under one key and updates `tokens`; `clear` removes the key and sets `tokens` to `null`.
- `TokenStore.awaitLoaded()` suspends until stored tokens are in `tokens`. The client calls it before every request reads the tokens, so a request made right after start-up carries the stored bearer token. `InMemoryTokenStore` returns at once.
- A stored value that isn't valid JSON reads as signed out (`null`) and is removed.
- **Check:** `./kotlin test -m network` (a request is held until `awaitLoaded` completes and then carries the header) and `./kotlin test -m data` (`SecureTokenStoreTest`: save then a new store loads the same tokens; clear then load gives `null`; corrupt value gives `null`).

### R3. Network errors map to domain errors
- `NetworkError.toDomainError()`: `Unreachable` → `Network`; `Unauthorized`, `Forbidden`, `NotFound` → the same case; `Validation(field, message)` → `Validation(field, message ?: "")`; `Conflict(message)` → `Conflict(message)`; `Server(status, message)` and `Unknown(status, message)` → `Unknown(message ?: "HTTP <status>")`, or `Unknown(null)` when both are null.
- `NetworkResult<T>.toDomainResult(transform)` gives `Success(transform(value))` or `Failure(mapped error)`.
- **Check:** `./kotlin test -m data`; `ErrorMappingTest` has one case per `NetworkError` case.

### R4. Connectivity monitor
- `ConnectivityMonitor` in `core/domain` exposes `isOnline: Flow<Boolean>`: the current state on collect, then each change, without repeats.
- Android: true when the active network has internet capability. iOS: true when `NWPathMonitor` reports a satisfied path.
- `FakeConnectivityMonitor(initial = true)` in `core/testing` has `set(online)`.
- `androidApp/src/AndroidManifest.xml` declares `INTERNET` and `ACCESS_NETWORK_STATE` itself.
- **Check:** `./kotlin test -m data` (Android Robolectric test: no active network emits `false`, a connected network emits `true`) and `./kotlin test -m testing` (fake emits the initial value then each `set`, without repeats). iOS logged as deferred.

### R5. Local schema for paged sync
- `event_remote_keys` holds a nullable `nextCursor` and a nullable `lastSyncedAt` per chapter; replacing a chapter's list sets `lastSyncedAt`. `chapter_event_list(chapterId, eventId, position)` lists a chapter's events in server order; deleting an event removes its membership rows.
- `EventDao.pagingSource(chapterId)` pages the chapter's member events by `position`.
- `EventDao.upsertEvents(graphs)` writes many events in one transaction, so a paging source is invalidated once.
- A chapter-scoped clear removes only that chapter's membership rows and remote key; event and session rows stay. `clearEvents()` is gone.
- `SessionDao.upsertSessions` keeps rows for sessions still in the payload (updating them) and deletes only the event's sessions missing from it.
- `MyAttendanceDao.deleteTicket(eventId)` removes one event's ticket.
- `EventDao.deleteEventsByIds(ids)` deletes those events (and, by cascade, their membership rows and sessions); unknown IDs are ignored.
- `EventDao.chapterEventIds(chapterId)` returns the chapter's event IDs in `position` order.
- `DatabaseTransactionRunner.inTransaction(block)` runs `block` in one write transaction: if it throws, none of its writes remain.
- Schema stays at version 1.
- **Check:** `./kotlin test -m local`; tests show a chapter clear leaves the event's sessions readable, paging follows `position`, a second chapter's list is untouched, a session kept across two upserts is still there, `lastSyncedAt` reads back after a replace, `deleteEventsByIds` removes only the named events, and a throwing `inTransaction` block leaves no rows.

### R6. Event repository: one event, sessions, refresh
- `OfflineFirstEventRepository` implements `observeEvent`, `observeSessions`, `observeSession` and `refresh(chapterId)` as their KDoc says: cached value first when there is one, then the fresh one after a fetch started on collect.
- A failed fetch with a cache emits nothing more; the cache stays. With no cache, `observeEvent` and `observeSession` emit the mapped failure (`NotFound` for a 404, `Network` when unreachable). `observeSessions` never fails.
- A 404 for a cached event or session deletes it locally and then emits `Failure(NotFound)`.
- `refresh(chapterId)` replaces the chapter's first page (membership, cursor, events) and each of those events' sessions, and returns the first failure mapped.
- Mappers: event, venue (with Wi-Fi), sponsors with role, attendee previews, sessions, speakers and polls go DTO → Entity on write and Entity → Domain on read.
- **Check:** `./kotlin test -m data`; tests assert the emitted sequence (e.g. `[cached, fresh]`, `[cached]` after a failure, `[Failure(NotFound)]` with no cache), and mapper tests assert a DTO read back through Room equals the expected domain model.

### R7. Paged chapter events
- `observeEvents(chapterId)` pages from `EventDao.pagingSource(chapterId)` with a `RemoteMediator`.
- Refresh loads the first page from `getChapterEvents(chapterId, cursor = null)` and replaces only that chapter's membership and cursor. Append loads the stored cursor and adds membership after the last position; a `null` cursor ends pagination. Prepend ends at once.
- An event already in the chapter's list (it moved between pages on the server) doesn't fail the append. The mediator drops IDs found by `chapterEventIds` before adding membership, so the event keeps its earlier position. Its row is still updated and the new cursor is still stored. `appendToChapterList` stays strict.
- A failed load returns `MediatorResult.Error(DomainException(mapped error))`, and cached pages stay.
- **Check:** `./kotlin test -m data`; `EventRemoteMediatorTest` calls `load` for REFRESH and APPEND and asserts the stored membership order, cursor and `endOfPaginationReached`, and that a failure leaves the rows unchanged.

### R8. RSVP and ticket repository
- `OfflineFirstRsvpRepository` follows the `RsvpRepository` KDoc.
- `observeRsvp` emits the cached RSVP (or `NotResponded` when none) then the fresh one, and never fails; a guest gets `NotResponded`.
- `rsvp` and `cancelRsvp` send a new `Idempotency-Key` per call, store the returned RSVP, and return it. After `rsvp` the ticket is fetched and stored when the RSVP is Going; `cancelRsvp` deletes the cached ticket.
- `observeTicket` emits the cached ticket then the fresh one; a 404 deletes the cache and emits `Failure(NotFound)`; a 401 emits `Failure(Unauthorized)`; unreachable with no cache emits `Failure(Network)`.
- **Check:** `./kotlin test -m data`; tests assert emitted sequences and returned results, including that `observeRsvp` emits the new status after `rsvp`.

### R9. Check-in repository
- `NetworkCheckInRepository` follows the `CheckInRepository` KDoc, except that recent check-ins page from the network (see design.md).
- `checkIn` and `undoLastCheckIn` send a new `Idempotency-Key` per call and map the result to `CheckedIn`, `AlreadyCheckedIn` or `NotOnList`; failures map as R3.
- `observeSummary` emits the last summary held in memory for that event, then the fresh one; a successful check-in or undo refetches it, so open collectors see the new counts.
- `observeRecentCheckIns` pages `getRecentCheckIns` newest first, and a successful check-in or undo invalidates it. Errors arrive as `LoadState.Error(DomainException)`.
- **Check:** `./kotlin test -m data`; tests assert each `CheckInResult`, the summary sequence after a check-in, and the paged items with `asSnapshot()`.

### R10. DI wiring with a one-line switch
- `dataModule` in `core/data` binds `SecureTokenStore` as `TokenStore`, `ConnectivityMonitor`, and each real repository by its concrete class, using `singleOf` references per the preferences.
- `shared` loads `networkModule`, `localModule`, `dataModule` and a `NetworkConfig`, and binds the Android `Context`. `repositoryModule` still binds every repository to its fake and binds `ConnectivityMonitor` to the real one.
- Changing one line of `repositoryModule` switches `EventRepository`, `RsvpRepository` or `CheckInRepository` to real.
- **Check:** `./kotlin test -m data` (`DataModuleTest` resolves each binding) and `./kotlin test -m shared` (a test that overrides one line with the real class resolves it). The app still launches on fakes (manual, only with the user's permission to run a device).

### R11. Ticket and venue survive airplane mode
- With the real Ktor APIs on a `MockEngine`, a real in-memory database and the real repositories, the ticket and the event's venue are loaded once online. After the engine starts failing every request as unreachable, new repository instances on the same database still emit the same ticket and venue, with no failure.
- **Check:** `./kotlin test -m data -p android`; `AirplaneModeIntegrationTest` passes, and so does `./kotlin test -p android` as CI runs it.

### R12. `write` with the Persistent strategy
- `write(WriteStrategy.Persistent, remotePush, onSynced, onNeedsAttention, policy)` in `core/data` pushes first and stores nothing beforehand. It retries only on `NetworkError.Unreachable` and `NetworkError.Server`. Every other failure, including a 429 (`Unknown`), stops at once.
- `RetryPolicy` defaults to 3 attempts, waiting 1 s then 2 s, doubling, capped at 10 s. Cancellation is never swallowed.
- It returns `WriteResult`: `Synced(value)` after `onSynced`, or `NeedsAttention(error)` after `onNeedsAttention`, on any failure including retries running out. It never returns `Pending`, because nothing is stored to retry later.
- `rsvp`, `cancelRsvp`, `checkIn` and `undoLastCheckIn` send through this overload. Each call creates one `Idempotency-Key` and reuses it on every attempt.
- If the app dies mid-retry the attempt is gone. RSVP and check-in stay online-only.
- **Check:** `./kotlin test -m data -p android`; tests assert returned results and the keys the API received.

### R13. `write` with the OfflineFirst strategy
- `write(WriteStrategy.OfflineFirst, localWrite, remotePush, onSynced, onNeedsAttention, policy)` in `core/data` runs `localWrite`, then pushes with the same retry rules as R12.
- It returns `Synced(value)` after `onSynced`; `Pending` when attempts ran out on a retriable failure, with the row left unsynced; or `NeedsAttention(error)` after `onNeedsAttention` on a permanent failure.
- `resendWrite(remotePush, onSynced, onNeedsAttention, policy)` does the same without `localWrite`, for re-sending a row that's already stored.
- Pending state is a `synced` flag on each feature's own entity, so this phase adds no table. A caller stores its `Idempotency-Key` on the row, so a re-send reuses it.
- Nothing in this phase calls this overload from a repository, and nothing re-sends in the background. The sync and outbox phase adds the worker.
- **Check:** `./kotlin test -m data -p android`; tests use a small in-memory row with a `synced` flag and assert the result and the row's state.

## Non-Functional Requirements

- **NF1. Dependency rules:** `core/data` depends only on `core/domain`, `core/network`, `core/local`, Koin core, coroutines, datetime, serialization and paging. No feature or `core/ui` dependency. Checked by reading `core/data/module.yaml`.
- **NF2. Documented surface:** `core/data/README.md` lists every public declaration, one line each, by package, kept current in each task. `core/local`, `core/network`, `core/domain` and `core/testing` READMEs are updated in the tasks that change them.
- **NF3. iOS deferred:** `src@ios` and `test@ios` code is written but not compiled (Xcode uninstalled), and each such task logs it as deferred.
- **NF4. Lint:** `scripts/lint.sh` passes at the end of each task.
