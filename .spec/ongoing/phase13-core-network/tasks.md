# Phase 13: Tasks

Shared rules for every task:
- Module `core/network`, package `ke.kotlinke.android254.core.network`. Source goes in `core/network/src/` (platform code in `src@android/` and `src@ios/`), and tests go in `core/network/test/`.
- No `//core/...` dependency; Koin (`koin-core`) only in `di/NetworkModule.kt` (R1, R15). DTOs are `@Serializable` data classes with the `Dto` suffix, and their fields match the contract's JSON names exactly. Don't look at `core/domain`. The contract section named in the task is the only source for shapes.
- Each area follows the same layout: `src/<area>/<Area>Dtos.kt`, `src/<area>/<Area>Api.kt` (an interface with KDoc naming each endpoint, plus `internal class Ktor<Area>Api(client: HttpClient)`), `test/fixtures/<Area>Fixtures.kt` (raw JSON `const val`s copied from the contract's examples) and `test/<area>/<Area>ApiContractTest.kt`.
- Every service function is `suspend` and returns `NetworkResult<T>` through `safeRequest { }` (Task 2). A `204` returns `NetworkResult<Unit>`.
- Contract tests use `kotlin.test` + `runTest` and the `mockClient { request -> … }` helper (Task 3). For each endpoint, assert what was sent (method, path, query, `Idempotency-Key` where required, and the JSON body, compared as a parsed `JsonElement`) and what was decoded (the DTO equals an expected value). Asserting the request is fine here because the request *is* the result for an external service. No mocking library.
- Add each new public declaration to `core/network/README.md`, one line each, in the same commit.
- iOS is deferred: run `-p android` only.
- Quiet builds: send `./kotlin` and `scripts/lint.sh` output to a scratchpad log and grep it for `e:`, `error:` and `FAILED`.

```
1. Module + Json
   └─> 2. NetworkError, NetworkResult, safeRequest, envelopes
         └─> 3. Client, TokenStore, bearer header, mockClient
               └─> 4. Token refresh
                     ├─> 5. Auth API
                     ├─> 6. Members API
                     ├─> 7. Chapters + topics API
                     ├─> 8. Events + sessions API
                     ├─> 9. RSVP + ticket API
                     ├─> 10. Check-in API
                     ├─> 11. Jobs API
                     ├─> 12. Connections API
                     ├─> 13. Talk submissions API
                     └─> 14. Notifications API
                           └─> 15. Docs (needs 5–14)
                                 ├─> 16. Nullable ticket hall/floor (revises 9)
                                 ├─> 17. Contract: profile update, check-in capacity
                                 └─> 18. Koin networkModule
```

---

### Task 1: Module and JSON setup
**Serves:** R1, R2
**Files:** `project.yaml` (edit), `libs.versions.toml` (edit), `core/network/module.yaml` (new), `core/network/src/NetworkJson.kt` (new), `core/network/test/NetworkJsonTest.kt` (new), `core/network/README.md` (new)
**Pattern:** `core/navigation/module.yaml` (serialization settings), `core/testing/README.md` (README layout)

- [x] Add `core/network` to `project.yaml`'s modules, in alphabetical order.
- [x] In `libs.versions.toml`, add `ktor-client-core`, `ktor-client-content-negotiation`, `ktor-serialization-kotlinx-json`, `ktor-client-auth` and `ktor-client-mock` (all `io.ktor`, `version.ref = "ktor"`), next to the existing `ktor-client-okhttp`.
- [x] Create `core/network/module.yaml`: `kmp/lib` for android, iosArm64 and iosSimulatorArm64. Dependencies: ktor core, content negotiation, kotlinx json and auth, plus `kotlinx-coroutines-core`, `kotlinx-datetime` and `kotlinx-serialization-json`. `dependencies@android`: `ktor-client-okhttp`. `dependencies@ios`: `ktor-client-darwin`. Test dependencies: `ktor-client-mock` and `kotlinx-coroutines-test`. Turn serialization on as `core/navigation/module.yaml` does.
- [x] Add `internal val NetworkJson: Json` with `ignoreUnknownKeys = true`, `classDiscriminator = "type"` and `explicitNulls = false` (a missing optional field decodes to `null`). Instants are `kotlin.time.Instant` and dates are `kotlinx.datetime.LocalDate`, each with the ISO serializer the libraries provide.
- [x] Test (`NetworkJsonTest`, with a test-only `@Serializable` sample class): a payload with an unknown extra field decodes; a sealed `{ "type": "WAITLISTED", "position": 3 }` decodes to the right subclass; `"2027-01-22T18:00:00Z"` decodes to the expected `Instant`; `"2027-01-23"` decodes to the expected `LocalDate`; a missing nullable field decodes to `null`.
- [x] Create `core/network/README.md`: one paragraph on what the module is, then a "Public API" list (empty for now; `NetworkJson` is internal).
- [x] Check: `./kotlin test -m network -p android` passes, and `core/network/module.yaml` has no `//` or `koin` line.
- [x] Commit: `feat(core/network): add the module and contract JSON setup`

### Task 2: NetworkError, NetworkResult, safeRequest and envelopes
**Serves:** R3, R6
**Files:** `core/network/src/result/NetworkError.kt` (new), `core/network/src/result/NetworkResult.kt` (new), `core/network/src/result/SafeRequest.kt` (new), `core/network/src/common/Envelopes.kt` (new), `core/network/test/result/NetworkErrorMappingTest.kt` (new), `core/network/README.md` (edit)
**Pattern:** `core/domain/src/result/DomainError.kt` (sealed shape and KDoc style only)

- [x] `sealed interface NetworkError`: `Unreachable`, `Unauthorized`, `Forbidden`, `NotFound` (data objects), `Validation(field: String?, message: String?)`, `Conflict(message: String?)`, `Server(status: Int, message: String?)` and `Unknown(status: Int?, message: String?)`. KDoc on each case names its contract row (`docs/api/contract.md` → Mapping to `DomainError`).
- [x] `sealed interface NetworkResult<out T>` with `Success(value: T)` and `Failure(error: NetworkError)`.
- [x] `internal suspend fun <T> safeRequest(block: suspend () -> HttpResponse, decode: suspend (HttpResponse) -> T): NetworkResult<T>` (or an equivalent signature). A 2xx response decodes; a non-2xx response reads the `ApiErrorDto(code, message, field)` body and maps it by status as R3 lists; an `IOException`, timeout or unresolved host gives `Unreachable`; a body that fails to parse gives `Unknown` (with `message = null` for an unreadable error body). `CancellationException` is rethrown. Add an overload for `204` that returns `Success(Unit)`.
- [x] In `Envelopes.kt`: `@Serializable data class ItemsDto<T>(val items: List<T>)` and `PageDto<T>(val items: List<T>, val nextCursor: String?)`, plus `internal fun HttpRequestBuilder.page(cursor: String?, limit: Int?)` that adds each query parameter only when it isn't null, and `internal fun HttpRequestBuilder.idempotencyKey(key: String)` that sets the `Idempotency-Key` header.
- [x] Test (`NetworkErrorMappingTest`, building a plain `HttpClient(MockEngine)` inline): one test per R3 row (401, 403, 404, 400, 422, 409, 500, 418, an unparseable 500 body, an unparseable 200 body, and a `MockEngine` handler that throws `IOException`), each asserting the returned `NetworkError`, including `field` and `message`. Also test that `page(null, 20)` sends only `limit=20`.
- [x] Add the public declarations to the README.
- [x] Check: `./kotlin test -m network -p android` passes.
- [x] Commit: `feat(core/network): add NetworkError, NetworkResult and error mapping`

### Task 3: Client factory, TokenStore and bearer header
**Serves:** R4
**Files:** `core/network/src/NetworkConfig.kt` (new), `core/network/src/HttpClientFactory.kt` (new), `core/network/src@android/PlatformEngine.android.kt` (new), `core/network/src@ios/PlatformEngine.ios.kt` (new), `core/network/src/auth/TokenStore.kt` (new), `core/network/src/auth/AuthTokensDto.kt` (new), `core/network/test/support/MockClient.kt` (new), `core/network/test/HttpClientTest.kt` (new), `core/network/README.md` (edit)

- [x] `data class NetworkConfig(val baseUrl: String)`: the backend origin, without `/v1`.
- [x] `@Serializable data class AuthTokensDto(accessToken, refreshToken, expiresAt: Instant, memberId)`, from the contract's `AuthTokens` example. `interface TokenStore { val tokens: StateFlow<AuthTokensDto?>; suspend fun save(tokens: AuthTokensDto); suspend fun clear() }`, and `class InMemoryTokenStore(initial: AuthTokensDto? = null) : TokenStore`.
- [x] `internal expect fun platformEngine(): HttpClientEngine`: OkHttp on Android and Darwin on iOS.
- [x] `fun createHttpClient(config: NetworkConfig, tokenStore: TokenStore, engine: HttpClientEngine = platformEngine()): HttpClient`, with `ContentNegotiation` using `NetworkJson`, a default request with base URL `<baseUrl>/v1/` and JSON content type, and the `Auth` bearer provider: `loadTokens` reads `tokenStore.tokens.value`, and `sendWithoutRequest` is true unless the path starts with `/v1/auth/`. A token saved after the client was built must be used on the next call, so drop the provider's cached token when the store changes (or don't cache). Leave `refreshTokens` returning `null` for now; Task 4 fills it in.
- [x] `test/support/MockClient.kt`: `fun mockClient(tokenStore: TokenStore = InMemoryTokenStore(), handler: MockRequestHandler): HttpClient`, which calls `createHttpClient(NetworkConfig("https://api.test"), tokenStore, MockEngine(handler))`, plus a `respondJson(body: String, status: HttpStatusCode = OK)` helper.
- [x] Test (`HttpClientTest`): with tokens, a `GET me` request carries `Bearer <accessToken>`; tokens saved after the client was built are sent on the next call; with no tokens there's no `Authorization` header; a `POST auth/github/token` request never carries one, even with tokens; the request URL is `https://api.test/v1/me`.
- [x] Check: `./kotlin test -m network -p android` passes.
- [x] Commit: `feat(core/network): add the HTTP client, TokenStore and bearer header`

### Task 4: Token refresh
**Serves:** R5
**Files:** `core/network/src/HttpClientFactory.kt` (edit), `core/network/src/auth/RefreshRequestDto.kt` (new), `core/network/test/TokenRefreshTest.kt` (new)

- [x] `@Serializable data class RefreshRequestDto(val refreshToken: String)`.
- [x] In the bearer provider's `refreshTokens`: `POST auth/refresh` with the stored refresh token, marked with `markAsRefreshTokenRequest()`. On a 2xx response, save the new `AuthTokensDto` (with the rotated refresh token) and return its bearer tokens. On any failure (non-2xx or exception), call `tokenStore.clear()` and return `null`.
- [x] Make sure a call whose refresh failed comes back through `safeRequest` as `Failure(NetworkError.Unauthorized)`.
- [x] Test (`TokenRefreshTest`, with `mockClient` and a handler that counts calls per path):
  - `GET me` returns 401 once, refresh returns new tokens, and the retry returns 200 → the result is `Success`, the store holds the new access and refresh tokens, and the retry carried the new access token.
  - Two concurrent `GET me` calls (`async`) both get 401 → `auth/refresh` is called exactly once and both calls succeed.
  - The refresh returns 401 → the store's `tokens.value` is `null`, the result is `Failure(Unauthorized)`, and `GET me` was called once.
- [x] Check: `./kotlin test -m network -p android` passes.
- [x] Commit: `feat(core/network): refresh the access token once on a 401`

### Task 5: Auth API
**Serves:** R7, R13
**Files:** `core/network/src/auth/AuthDtos.kt` (new), `core/network/src/auth/AuthApi.kt` (new), `core/network/test/fixtures/AuthFixtures.kt` (new), `core/network/test/auth/AuthApiContractTest.kt` (new), `core/network/README.md` (edit)

- [x] Read `docs/api/contract.md` → "Auth" only.
- [x] DTOs: `GitHubTokenRequestDto(code, redirectUri)` and `SignOutRequestDto(refreshToken)`.
- [x] `AuthApi`: `gitHubAuthorizeUrl(redirectUri: String, state: String): String` (no request; returns `<baseUrl>/v1/auth/github/authorize?redirectUri=…&state=…`, URL-encoded), `exchangeGitHubCode(code, redirectUri): NetworkResult<AuthTokensDto>` and `signOut(refreshToken): NetworkResult<Unit>`. `KtorAuthApi(client, config)`.
- [x] Contract tests: the authorize URL equals the expected encoded string for a redirect URI with `://`; the token exchange sends the expected body and decodes the `AuthTokens` fixture; sign-out sends its body and a `204` gives `Success(Unit)`; a `VALIDATION_FAILED` reply on the exchange gives `Validation`.
- [x] Check: `./kotlin test -m network -p android` passes.
- [x] Commit: `feat(core/network): add the auth API`

### Task 6: Members API
**Serves:** R8, R6, R13
**Files:** `core/network/src/people/PeopleDtos.kt` (new), `core/network/src/people/MembersApi.kt` (new), `core/network/test/fixtures/PeopleFixtures.kt` (new), `core/network/test/people/MembersApiContractTest.kt` (new), `core/network/README.md` (edit)

- [x] Read `docs/api/contract.md` → "People and topics" only.
- [x] DTOs for `Member`, `MemberSummary`, the profile update body and any nested types, from the section's Models.
- [x] `MembersApi`: `getMe()`, `getMember(id)`, `searchMembers(query, cursor, limit): NetworkResult<PageDto<MemberDto>>` and `updateMe(body: ProfileUpdateDto)`, each returning `MemberDto` where the contract says `Member`. `MemberSummaryDto` is used later by attendees (Task 8).
- [x] Contract test per endpoint, as the shared rules describe. The search test asserts `q`, `cursor` and `limit` in the query and the decoded `nextCursor`.
- [x] Check: `./kotlin test -m network -p android` passes.
- [x] Commit: `feat(core/network): add the members API`

### Task 7: Chapters and topics API
**Serves:** R8, R13
**Files:** `core/network/src/people/ChapterTopicDtos.kt` (new), `core/network/src/people/ChaptersApi.kt` (new), `core/network/src/people/TopicsApi.kt` (new), `core/network/test/fixtures/PeopleFixtures.kt` (edit), `core/network/test/people/ChaptersApiContractTest.kt` (new), `core/network/test/people/TopicsApiContractTest.kt` (new), `core/network/README.md` (edit)

- [x] Read `docs/api/contract.md` → "People and topics" only.
- [x] DTOs for `Chapter`, `Topic`, trending topics and the request bodies (home chapter, my topics).
- [x] `ChaptersApi`: `getChapters()`, `setHomeChapter(chapterId)`, `followChapter(chapterId)` and `unfollowChapter(chapterId)`. `TopicsApi`: `getTopics()`, `getTrendingTopics(chapterId)`, `getMyTopics()` and `setMyTopics(topicIds)`.
- [x] Contract test per endpoint, as the shared rules describe.
- [x] Check: `./kotlin test -m network -p android` passes.
- [x] Commit: `feat(core/network): add the chapters and topics APIs`

### Task 8: Events and sessions API
**Serves:** R9, R6, R13
**Files:** `core/network/src/events/EventDtos.kt` (new), `core/network/src/events/EventsApi.kt` (new), `core/network/test/fixtures/EventFixtures.kt` (new), `core/network/test/events/EventsApiContractTest.kt` (new), `core/network/README.md` (edit)

- [x] Read `docs/api/contract.md` → "Meetups" only.
- [x] DTOs for `Event` (sealed `EventLocationDto`: `@SerialName("IN_PERSON") InPerson(venue)` and `@SerialName("ONLINE") Online(joinUrl)`; nullable `capacity`), `Venue` (nullable `wifi`), sponsors, `Session`, speakers and poll (nullable, with a nullable sponsor), with enums as the contract lists.
- [x] `EventsApi`: `getChapterEvents(chapterId, cursor, limit)`, `getEvent(id)`, `getAttendees(eventId, cursor, limit)`, `getSessions(eventId)` and `getSession(id)`.
- [x] Contract test per endpoint. Also assert that an `IN_PERSON` and an `ONLINE` event both decode, that `capacity: null` decodes to `null`, and that a session with `poll: null` decodes.
- [x] Check: `./kotlin test -m network -p android` passes.
- [x] Commit: `feat(core/network): add the events and sessions API`

### Task 9: RSVP and ticket API
**Serves:** R10, R6, R13
**Files:** `core/network/src/attendance/RsvpDtos.kt` (new), `core/network/src/attendance/RsvpApi.kt` (new), `core/network/test/fixtures/AttendanceFixtures.kt` (new), `core/network/test/attendance/RsvpApiContractTest.kt` (new), `core/network/README.md` (edit)

- [x] Read `docs/api/contract.md` → "Attendance", the RSVP and ticket rows and their models only.
- [x] DTOs for `Rsvp` (with its sealed status cases) and `Ticket`.
- [x] `RsvpApi`: `getRsvp(eventId)`, `rsvp(eventId, idempotencyKey)`, `cancelRsvp(eventId, idempotencyKey)` and `getTicket(eventId)`.
- [x] Contract test per endpoint. Decode every RSVP status case the contract shows. Assert the `Idempotency-Key` header on RSVP and cancel. Assert that a `NOT_FOUND` ticket reply gives `NotFound`.
- [x] Check: `./kotlin test -m network -p android` passes.
- [x] Commit: `feat(core/network): add the RSVP and ticket API`

### Task 10: Check-in API
**Serves:** R10, R6, R13
**Files:** `core/network/src/attendance/CheckInDtos.kt` (new), `core/network/src/attendance/CheckInApi.kt` (new), `core/network/test/fixtures/AttendanceFixtures.kt` (edit), `core/network/test/attendance/CheckInApiContractTest.kt` (new), `core/network/README.md` (edit)

- [x] Read `docs/api/contract.md` → "Attendance", the check-in rows and their models only.
- [x] DTOs for the check-in request, the sealed check-in result (every case the contract lists), the summary and a recent check-in.
- [x] `CheckInApi`: `checkIn(eventId, ticketCode, idempotencyKey)`, `undoLastCheckIn(eventId, idempotencyKey)`, `getSummary(eventId)` and `getRecentCheckIns(eventId, cursor, limit)`.
- [x] Contract test per endpoint. Decode every check-in result case. Assert the `Idempotency-Key` header on check-in and undo. Assert that a `CONFLICT` reply gives `Conflict` with its message.
- [x] Check: `./kotlin test -m network -p android` passes.
- [x] Commit: `feat(core/network): add the check-in API`

### Task 11: Jobs API
**Serves:** R11, R6, R13
**Files:** `core/network/src/community/JobDtos.kt` (new), `core/network/src/community/JobsApi.kt` (new), `core/network/test/fixtures/CommunityFixtures.kt` (new), `core/network/test/community/JobsApiContractTest.kt` (new), `core/network/README.md` (edit)

- [x] Read `docs/api/contract.md` → "Community", the "Jobs" subsection and its models only.
- [x] DTOs for `Job` and its enums (work mode and the rest, as the contract lists).
- [x] `JobsApi`: `searchJobs(query, workMode, topic, featuredOnly, cursor, limit)`, sending each filter only when it isn't null; `getJob(id)`; `getSavedJobs()`; `saveJob(id)` and `unsaveJob(id)`.
- [x] Contract test per endpoint. The search test asserts that only the non-null filters appear in the query.
- [x] Check: `./kotlin test -m network -p android` passes.
- [x] Commit: `feat(core/network): add the jobs API`

### Task 12: Connections API
**Serves:** R11, R6, R13
**Files:** `core/network/src/community/ConnectionDtos.kt` (new), `core/network/src/community/ConnectionsApi.kt` (new), `core/network/test/fixtures/CommunityFixtures.kt` (edit), `core/network/test/community/ConnectionsApiContractTest.kt` (new), `core/network/README.md` (edit)

- [x] Read `docs/api/contract.md` → "Community", the "Connections" subsection and its models only. Replies nest the full `Member` (reuse `MemberDto` from Task 6).
- [x] DTOs for `Connection`, the connect-by-code request and the connection code.
- [x] `ConnectionsApi`: `getConnections(cursor, limit)`, `getConnection(memberId)`, `connect(code, idempotencyKey)`, `removeConnection(memberId)`, `getMyCode()` and `resetMyCode()`.
- [x] Contract test per endpoint. Assert the `Idempotency-Key` header on connect.
- [x] Check: `./kotlin test -m network -p android` passes.
- [x] Commit: `feat(core/network): add the connections API`

### Task 13: Talk submissions API
**Serves:** R12, R6, R13
**Files:** `core/network/src/talks/TalkDtos.kt` (new), `core/network/src/talks/TalkSubmissionsApi.kt` (new), `core/network/test/fixtures/TalkFixtures.kt` (new), `core/network/test/talks/TalkSubmissionsApiContractTest.kt` (new), `core/network/README.md` (edit)

- [x] Read `docs/api/contract.md` → "Talks and notifications", the "Talk submissions" subsection and its models only. Panelists nest the full `Member` (reuse `MemberDto`).
- [x] DTOs for `TalkSubmission` (nullable `level`, sealed status), `PanelInvite`, and the save and invite request bodies.
- [x] `TalkSubmissionsApi`: `getMySubmissions(cursor, limit)`, `getSubmission(id)`, `saveSubmission(id, body)`, `submit(id, idempotencyKey)`, `invitePanelist(id, memberId, idempotencyKey)` and `leavePanel(id)`.
- [x] Contract test per endpoint. Decode a draft with `level: null`. Assert the `Idempotency-Key` header on submit and invite. Assert that a `CONFLICT` reply on save gives `Conflict`.
- [x] Check: `./kotlin test -m network -p android` passes.
- [x] Commit: `feat(core/network): add the talk submissions API`

### Task 14: Notifications API
**Serves:** R12, R6, R13
**Files:** `core/network/src/notifications/NotificationDtos.kt` (new), `core/network/src/notifications/NotificationsApi.kt` (new), `core/network/test/fixtures/TalkFixtures.kt` (edit), `core/network/test/notifications/NotificationsApiContractTest.kt` (new), `core/network/README.md` (edit)

- [x] Read `docs/api/contract.md` → "Talks and notifications", the "Notifications" subsection and its models only.
- [x] DTOs for `Notification` and its sealed target (every case the contract lists).
- [x] `NotificationsApi`: `getNotifications(cursor, limit)`, `markRead(id)` and `markAllRead()`.
- [x] Contract test per endpoint. Decode every target case. Assert that the `204` writes give `Success(Unit)`.
- [x] Check: `./kotlin test -m network -p android` passes.
- [x] Commit: `feat(core/network): add the notifications API`

### Task 15: Docs and full check
**Serves:** R13, R14, NF1
**Files:** `docs/architecture.md` (edit), `core/network/README.md` (edit)

- [x] Coverage: list every endpoint row in `docs/api/contract.md` and confirm each appears in a `*ContractTest`. Add any that are missing to the area's test, or report them.
- [x] `docs/architecture.md`: add a "Network (`core/network`)" section covering `createHttpClient`, `NetworkConfig`, `TokenStore` (in memory until `core/local`), bearer auth and refresh, `NetworkResult` and `NetworkError`, the `Idempotency-Key` convention, and contract tests with raw-string fixtures. Add `core/network` wherever the doc lists modules.
- [x] Check the README lists every public declaration, one line each.
- [x] Check: `./kotlin build -m network -p android`, `./kotlin test -m network -p android` and `scripts/lint.sh` all pass (run `scripts/lint.sh --format` first).
- [x] Commit: `docs(core/network): document the network module`

### Task 16: Nullable ticket hall and floor (revises Task 9)
**Serves:** R16, R10, R13
**Files:** `docs/api/contract.md` (edit), `core/network/src/attendance/RsvpDtos.kt` (edit), `core/network/test/fixtures/AttendanceFixtures.kt` (edit), `core/network/test/attendance/RsvpApiContractTest.kt` (edit)
**Pattern:** `core/network/src/events/EventDtos.kt` (nullable `room`)

- [ ] `docs/api/contract.md` → "Attendance", the ticket model (around lines 370–380): mark `hall` and `floor` nullable, with one sentence saying they're `null` when the venue has no hall or floor. Add a Changelog line dated 2026-11-01.
- [ ] `TicketDto`: make `hall` and `floor` `String?` and update their KDoc.
- [ ] Add a fixture for a ticket with `"hall": null` and `"floor": null`, and a test that decodes it and asserts both are `null`. Keep the existing ticket test as it is.
- [ ] Check: `./kotlin test -m network -p android` and `scripts/lint.sh` pass.
- [ ] Commit: `fix(core/network): make ticket hall and floor nullable`

### Task 17: Contract wording for profile update and check-in capacity
**Serves:** R16
**Files:** `docs/api/contract.md` (edit)

- [ ] "People and topics" → `PUT /v1/me`: add one sentence saying the PUT replaces the profile, and an omitted or `null` optional field (`headline`, `bio`) clears it.
- [ ] "Attendance" → check-in summary model (around lines 400–410): mark `capacity` nullable (`null` = unlimited, as for `Event.capacity`), and change the `stillToArrive` note to say the app doesn't compute it when `capacity` is `null`.
- [ ] Add one Changelog line dated 2026-11-01 covering both changes.
- [ ] Check: read both sections. No code changes: `CheckInSummaryDto.capacity` is already `Int?`, and `ProfileUpdateDto` already leaves null fields out.
- [ ] Commit: `docs(api): clear omitted profile fields and allow a null check-in capacity`

### Task 18: Koin network module
**Serves:** R15, R1, R14
**Files:** `core/network/module.yaml` (edit), `core/network/src/di/NetworkModule.kt` (new), `core/network/test/di/NetworkModuleTest.kt` (new), `core/network/README.md` (edit), `docs/architecture.md` (edit)
**Pattern:** `shared/src/di/RepositoryModule.kt`

- [ ] `module.yaml`: add `$libs.koin.core` only (no `koin-compose`, no compiler plugin).
- [ ] `NetworkModule.kt`: `val networkModule: Module = module { … }` with `single<HttpClient> { createHttpClient(get(), get()) }` and one `single<XApi> { KtorXApi(get()) }` for each of the 11 API interfaces. Don't bind `NetworkConfig` or `TokenStore`. Add KDoc saying the app must supply both.
- [ ] `NetworkModuleTest`: use `koinApplication { modules(testModule, networkModule) }` (not the global `startKoin`), where `testModule` supplies `NetworkConfig("https://example.test")` and `InMemoryTokenStore()`. Assert that each of the 11 interfaces resolves, and that `get<HttpClient>()` returns the same instance twice. Close the application after the test.
- [ ] Add `networkModule` to `core/network/README.md`, one line. In `docs/architecture.md` → "Network (`core/network`)", replace the "no public factory yet" note with `networkModule` and what the app must bind.
- [ ] Check: `./kotlin build -m network -p android`, `./kotlin test -m network -p android` and `scripts/lint.sh` all pass (run `scripts/lint.sh --format` first).
- [ ] Commit: `feat(core/network): add the Koin network module`
