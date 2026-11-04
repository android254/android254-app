# Phase 15: Design

### Split epic #55 into several phases
**Decision:** This phase covers the offline event-day slice: token fixes, #58, #59, the `core/local` paged-sync changes, #56 and #64. #57, WorkManager, `core/platform` (#60–#62) and the fakes (#63) each get their own phase.
**Why:** The whole epic is 9 sub-issues across three modules, too much for one reviewable phase. The event-day data is what the offline goal needs first.
**Tradeoff:** The epic's done-when ("the app runs end to end in fake mode") isn't met until the fakes phase.

### Refresh clears tokens only on 400 or 401
**Decision:** `refreshAccessTokens` clears the `TokenStore` only when `auth/refresh` answers 400 or 401. A network exception or a 5xx keeps the tokens, and the original call fails as `Unreachable` or `Server`, so the next request tries the refresh again.
**Why:** On a poor venue network one failed refresh would otherwise sign the user out (epic #55 body).
**Tradeoff:** A server that answers 5xx forever leaves the user "signed in" with failing calls. That is the same as being offline, which the UI already handles.

### Tokens load lazily before the first request
**Decision:** `TokenStore` gains `suspend fun awaitLoaded()` (a no-op by default). The client calls it before reading `tokens.value` on every request. `SecureTokenStore` in `core/data` reads `SecureStorage` once, on the first `awaitLoaded()`, behind a `Mutex`.
**Why:** The client reads `tokens.value` synchronously, so a request made before the stored tokens load would go out unauthenticated (epic #55 body). Loading on first use needs no start-up hook in `shared`.
**Tradeoff:** Changes the public `TokenStore` interface in `core/network`. The default body keeps `InMemoryTokenStore` and test stores unchanged.

### Server errors map to `Unknown`
**Decision:** `NetworkError.Unreachable` → `DomainError.Network`; `Unauthorized`, `Forbidden`, `NotFound` and `Conflict` map one to one; `Validation(field, message)` → `Validation(field, message.orEmpty())`; `Server` and `Unknown` → `Unknown(message)`, with `"HTTP <status>"` when the message is null.
**Why:** `DomainError` has no server case, and the repository KDoc lists `Network` only for "can't reach the server".
**Tradeoff:** Features can't tell a 5xx from other unknown errors. None of the Figma states needs that.

### Connectivity is a domain interface
**Decision:** `ConnectivityMonitor` (`val isOnline: Flow<Boolean>`) lives in `core/domain`. The real one is in `core/data` (Android `ConnectivityManager` callback, iOS `NWPathMonitor`), and `FakeConnectivityMonitor` is in `core/testing`.
**Why:** Features show the Offline `InlineNote` and may depend only on `core/domain`, `core/ui` and `core/platform`.
**Tradeoff:** `core/domain` gets a non-repository interface. It stays pure Kotlin.

### Chapter lists page through a membership table
**Decision:** As agreed on 2026-11-01 and in the roadmap: `event_remote_keys(chapterId, nextCursor)`, `chapter_event_list(chapterId, eventId, position)`, a batch `upsertEvents(graphs)` in one transaction, and a chapter-scoped clear that removes only that chapter's membership rows and cursor, replacing `clearEvents()`. `pagingSource(chapterId)` joins through the membership table by `position`. `upsertSessions` deletes only the sessions missing from the payload. Schema stays at version 1, so there's no migration.
**Why:** Deleting an event cascades to its sessions, so a clear-then-insert refresh would wipe the offline schedule. Membership also lets the server's order and removals show up on refresh.
**Tradeoff:** Events no list refers to stay in the database until a later sweep.

### Repository names describe the strategy
**Decision:** `OfflineFirstEventRepository`, `OfflineFirstRsvpRepository` and `NetworkCheckInRepository`. The classes are public so `shared` can name them in its one-line switch; `dataModule` binds each by its concrete type only, never to the domain interface.
**Why:** The name tells a reader whether Room is the source of truth. Binding only the concrete type keeps `repositoryModule` the one place that decides fake or real.
**Tradeoff:** Mappers, the mediator and API fakes stay `internal`, so the public surface is the three classes, `dataModule`, `SecureTokenStore` and the connectivity monitor.

### Check-in is online-only, with an in-memory summary cache
**Decision:** `NetworkCheckInRepository` keeps the latest summary per event in memory (emitted first on the next collect) and pages recent check-ins straight from `CheckInApi`, with no Room tables.
**Why:** Offline check-in is a Planned area in the contract, and the roadmap's offline set doesn't include check-ins.
**Tradeoff:** The `observeRecentCheckIns` KDoc says "pages come from the local cache". This is a known deviation, to be logged in the walkthrough. Change the KDoc or add tables when offline check-in is planned.

### Repository tests use hand-written API fakes and an in-memory Room database
**Decision:** Repository tests in `core/data/test/` use hand-written fakes of the `*Api` interfaces (queued `NetworkResult`s) and a real in-memory `Android254Database` (Robolectric on Android, the same `inMemoryDatabase()` / `RobolectricTests` pattern as `core/local`). The airplane-mode test uses the real Ktor APIs through `networkModule` with a `MockEngine` `HttpClient` override.
**Why:** Preferences ask for fakes over mocks and assertions on results. DAOs are abstract Room classes, so a real database is simpler than faking them.
**Tradeoff:** `core/data` copies the small test-support files from `core/local` because test source sets aren't shared between modules.

### Sync-ready local schema, following Now in Android (2026-11-02)
**Decision:** The `core/local` event schema is shaped for the Now in Android / droidcon sync strategy without building the sync itself (R5). The remote-key row per chapter also holds `lastSyncedAt`. `EventDao` gains `deleteEventsByIds(ids)` (NiA's `deleteTopics(ids)`) and `chapterEventIds(chapterId)` (droidcon's local ID fetcher for a snapshot diff). `core/local` exposes a `DatabaseTransactionRunner` (droidcon's `Synchronizer.inTransaction`) that runs a block in one Room write transaction. Chapter lists and the `RemoteMediator` stay.
**Why:** The later WorkManager phase will add `Syncable` / `Synchronizer` on these functions, so the schema shouldn't need reshaping then. Our draft contract pages by cursor and has no change-list endpoint, so NiA's `ChangeListVersions` has nothing to store yet.
**Tradeoff:** `lastSyncedAt` and `deleteEventsByIds` have no caller in this phase other than tests. A NiA change-list version column gets added (schema still at version 1) if the contract gains `changelists` endpoints.

### One `write` call, overloaded on strategy (2026-11-04)
**Decision:** Reusable writes share one name and one return type: `write(WriteStrategy.Persistent, ...)` and `write(WriteStrategy.OfflineFirst, ...)`, both returning `WriteResult` (R12, R13). Maintainer's choice in Review 1, replacing the separate `persistentWrite` and `offlineFirstWrite` names.
**Why:** Call sites stay interchangeable and the intent stays visible. Kotlin can't overload identical parameter lists, so the strategy type is what makes it a real overload.
**Tradeoff:** `Pending` is in the return type but can't occur under Persistent, so `toDomainResult` needs a branch that never runs there.

### Persistent writes retry in process (2026-11-04)
**Decision:** `rsvp`, `cancelRsvp`, `checkIn` and `undoLastCheckIn` retry `Unreachable` and 5xx failures up to 3 attempts inside the call, with one `Idempotency-Key` per call (R12). Nothing is stored.
**Why:** RSVP and check-in need a live server answer, so they can't queue. Until now, a lost reply followed by a re-tap sent a new key, which the contract says not to do, and could show a false `AlreadyCheckedIn` at the door.
**Tradeoff:** A failing write takes about 3 s longer to report. A 429 isn't retried, because `core/network` has no case for it.

### OfflineFirst uses a synced flag, not a shared outbox (2026-11-04)
**Decision:** OfflineFirst and `resendWrite` follow intellisoft's model: each feature keeps a `synced` flag and its `Idempotency-Key` on its own row (R13). No outbox table. Built now and tested without a repository caller; the worker stays in the sync and outbox phase. Chosen by the maintainer in Review 1, over a shared outbox table.
**Why:** No new table or handler plumbing, one proven pattern, and simple one-row writes like drafts stay simple.
**Tradeoff:** No order across writes, so save-then-submit and invite-panelist need handling per feature. This changes the roadmap's queue, updated in Task 22. The overload has no production caller until Call for Speakers.
