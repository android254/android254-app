# Phase 13: Walkthrough

## Current state

- Shipped: `core/network` (Ktor; OkHttp on Android, Darwin on iOS) with a `NetworkJson` for the contract's conventions, `TokenStore` + `InMemoryTokenStore`, bearer auth with one shared refresh on a 401, `NetworkResult`/`NetworkError` per the contract's error table, 11 API services covering all 48 endpoints plus the sign-in URL builder, `Idempotency-Key` on the seven listed writes, and a Koin `networkModule` (`koin-core` only). 107 Android tests; lint clean.
- Contract fixes (2026-11-01): `PUT /v1/me` clears omitted `headline`/`bio`; check-in summary `capacity` and ticket `hall`/`floor` are nullable.
- Review: approved (round 1, tasks 1–15); tasks 16–18 address its five comments.
- Deferred: iOS builds and tests (Xcode uninstalled). Secure token storage → `core/local`. DTO → domain and `NetworkError` → `DomainError` mapping, connectivity → `core/data`.
- Open for `core/data`: validate `TicketDto.shortCode` against `[A-Z0-9]{6}` in the mapping; `core/domain`'s `Ticket` may need nullable `hall`/`floor`.
- Open for `shared`: bind `NetworkConfig` and `TokenStore` and add `networkModule` to `initKoin` with the first real repository; convert `shared` and `core/navigation` Koin modules to the constructor-reference DSL.
- Gotchas: use `kotlin.time.Instant`, not `kotlinx.datetime.Instant`; `IOException` comes from transitive `kotlinx.io`; build with `./kotlin` (no `./gradlew`); no `timeout` in the shell.
- Carried over: none.

## How to verify

- Whole phase: `./kotlin build -m network -p android`, `./kotlin test -m network -p android` (107 tests, every contract endpoint and error row) and `scripts/lint.sh` pass; `core/network/module.yaml` has no `//core/...` dependency and only `koin-core` from Koin.
- Task 1: `./kotlin test -m network -p android` passes; `core/network/module.yaml` has no `//` or `koin` line.
- Task 2: `./kotlin test -m network -p android` passes (`NetworkErrorMappingTest`, one test per R3 row plus `page(null, 20)`).
- Task 3: `./kotlin test -m network -p android` passes (`HttpClientTest`, 4 cases: bearer header, token saved after build, no tokens, auth path without header).
- Task 4: `./kotlin test -m network -p android` passes (`TokenRefreshTest`, 3 cases: refresh then retry succeeds, two concurrent 401s share one refresh, failed refresh clears the store and gives `Unauthorized`).
- Task 5: `./kotlin test -m network -p android` passes (`AuthApiContractTest`, 4 cases: encoded authorize URL, token exchange, sign-out 204, `VALIDATION_FAILED` → `Validation`).
- Task 6: `./kotlin test -m network -p android` passes (`MembersApiContractTest`: get me, get member, search with `q`/`cursor`/`limit` and the last page, update me).
- Task 7: `./kotlin test -m network -p android` passes (`ChaptersApiContractTest`: get chapters, set home, follow, unfollow; `TopicsApiContractTest`: get topics, trending, get my topics, set my topics).
- Task 8: `./kotlin test -m network -p android` passes (`EventsApiContractTest`, 7 cases: chapter events with cursor/limit, `ONLINE` event with `capacity: null`, `IN_PERSON` event, attendees paging, sessions with and without a poll, session with `poll: null`).
- Task 9: `./kotlin test -m network -p android` passes (`RsvpApiContractTest`: get RSVP decoding all four status cases, RSVP and cancel with `Idempotency-Key`, get ticket, `NOT_FOUND` ticket → `NotFound`).
- Task 10: `./kotlin test -m network -p android` passes (`CheckInApiContractTest`: check-in with QR and short-code bodies and `Idempotency-Key`, every result case decoded on check-in and undo, undo with `Idempotency-Key`, summary including `capacity: null`, recent check-ins paging, `CONFLICT` → `Conflict` with its message).
- Task 11: `./kotlin test -m network -p android` passes (`JobsApiContractTest`, 9 cases: search with only the non-null/non-empty filters sent and repeated `workMode`/`topic` params, get job, saved jobs, save and unsave 204).
- Task 12: `./kotlin test -m network -p android` passes (`ConnectionsApiContractTest`: connections paging, get connection, connect with `Idempotency-Key` (201), remove, get my code, reset my code). `scripts/lint.sh` flags none of the task's files.
- Task 13: `./kotlin test -m network -p android` passes (`TalkSubmissionsApiContractTest`, 11 cases: every endpoint, draft with `level: null`, `Idempotency-Key` on submit and invite, `CONFLICT` on save → `Conflict`, ACCEPTED/DECLINED statuses, request bodies).
- Task 14: `./kotlin test -m network -p android` passes (`NotificationsApiContractTest`, 6 cases: paging params and null cursor/limit omitted, all 7 types and 7 target cases decoded, `markRead` 204 → `Success(Unit)` and 404 → `NotFound`, `markAllRead` 204 → `Success(Unit)` and 401 → `Unauthorized`).
- Task 15: `./kotlin build -m network -p android`, `./kotlin test -m network -p android` (104 tests) and `scripts/lint.sh` (ktlint 0, detekt 0) all pass; every public declaration in `core/network/src` appears in `core/network/README.md`; `docs/architecture.md` has a "Network (`core/network`)" section.
- Task 16: `./kotlin test -m network -p android` (105 tests) and `scripts/lint.sh` pass; `RsvpApiContractTest` decodes a ticket with `hall: null` and `floor: null`.
- Task 17: docs only. `docs/api/contract.md` says `PUT /v1/me` clears an omitted `headline`/`bio`, and that the check-in summary's `capacity` can be `null`; `CheckInSummaryDto.capacity` is `Int?` and `NetworkJson` (`explicitNulls = false`) leaves null profile fields out.
- Task 18: `./kotlin build -m network -p android`, `./kotlin test -m network -p android` (107 tests; `NetworkModuleTest` resolves all 11 APIs and one shared `HttpClient`) and `scripts/lint.sh` pass.

## Changes by task

### Task 1: Module and JSON setup
- Added `core/network` to `project.yaml`; added five ktor entries to `libs.versions.toml` (between `ktor-client-okhttp` and `ktor-client-darwin`).
- New `core/network/module.yaml` (serialization set up as in `core/navigation`), `src/NetworkJson.kt`, `test/NetworkJsonTest.kt`, `README.md` (Public API empty; `NetworkJson` is internal).
- The first pass used `kotlinx.datetime.Instant` after a ClassCastException. The cause was applying `InstantIso8601Serializer` to a `kotlin.time.Instant` field. The fix round switched to `kotlin.time.Instant` with the built-in serializer.
- Reviewer NOTE: the task's Check doesn't need `./kotlin build`; the test run compiles the module.
- Tokens: implementer 64,339 · reviewer 21,595 · fix round 48,371 · re-review 11,475 · total 145,780.

### Task 2: NetworkError, NetworkResult, safeRequest and envelopes
- New `src/result/{NetworkError,NetworkResult,SafeRequest}.kt`, `src/common/Envelopes.kt` (`ItemsDto`, `PageDto`, internal `ApiErrorDto`, `page()`, `idempotencyKey()`), `test/result/NetworkErrorMappingTest.kt` (13 tests); README lists the new public declarations.
- `safeRequest` never throws except `CancellationException`: a transport `IOException` gives `Unreachable` (also during 2xx decode), any other exception gives `Unknown(null, message)`. The 204 overload `safeRequest(block)` returns `Success(Unit)` for any 2xx.
- Reviewer NOTE: an unparseable error body gives `Unknown(status, null)` for every status (`SafeRequest.kt:62-68`). That matches R3's wording, but it affects R5 (see Current state).
- Reviewer NOTE: only the mock `IOException` case is tested. Real OkHttp timeouts and `UnknownHostException` → `Unreachable` aren't checked. The `kotlinx.io` imports are out of alphabetical order.
- Tokens: implementer 91,009 · reviewer 22,041 · total 113,050.
- Follow-up (user request, after Task 3): R3 gained a bullet so 401/403/404 map by status even when the error body is empty or unreadable. `toNetworkError` checks those statuses before parsing, the KDoc is updated, and there are 3 new tests (empty 401, HTML 403, empty 404). 25/25 tests pass. Tokens: implementer 53,739 · reviewer 14,946 · total 68,685.

### Task 3: Client factory, TokenStore and bearer header
- New `src/NetworkConfig.kt`, `src/HttpClientFactory.kt` (also holds `internal expect fun platformEngine()`, since the task listed no separate expect file), `src/auth/{TokenStore,AuthTokensDto}.kt`, `src@android`/`src@ios` `PlatformEngine` actuals, `test/support/MockClient.kt`, `test/HttpClientTest.kt`; README updated.
- Ktor caches the bearer token, so a `tokenSyncPlugin` installed before `Auth` calls `BearerAuthProvider.clearToken()` whenever the store's tokens change.
- Reviewer NOTE: `seen` in `tokenSyncPlugin` is an unsynchronized `var`. The worst case is a harmless double clear. Task 4's refresh saves go through the same sync.
- Reviewer NOTE: the iOS Darwin actual isn't compiled (iOS deferred).
- Tokens: implementer 94,317 · reviewer 20,030 · total 114,347.

### Task 4: Token refresh
- New `src/auth/RefreshRequestDto.kt`, `test/TokenRefreshTest.kt`. `HttpClientFactory.kt`'s `refreshTokens` now calls `refreshAccessTokens(tokenStore)`: it POSTs `auth/refresh` with `markAsRefreshTokenRequest()`, saves the rotated tokens on 2xx, and on a non-2xx reply or exception clears the store and returns `null` (it rethrows `CancellationException`). README lists `RefreshRequestDto`, although the task's file list left out the README.
- Ktor's `BearerAuthProvider` already makes concurrent 401s share one refresh, so there's no extra mutex. The test checks this.
- 28/28 tests pass.
- Reviewer NOTE: when no refresh token is stored, `refreshAccessTokens` returns `null` without clearing the store. This can't happen in practice.
- Tokens: implementer 93,615 · reviewer 18,003 · total 111,618.

### Task 5: Auth API
- New `src/auth/{AuthApi,AuthDtos}.kt` (public `AuthApi` interface, `internal class KtorAuthApi(client, config)`, `GitHubTokenRequestDto`, `SignOutRequestDto`), `test/fixtures/AuthFixtures.kt` (`AUTH_TOKENS_JSON`, copied from the contract with its `"..."` placeholders kept), `test/auth/AuthApiContractTest.kt`; README updated.
- `gitHubAuthorizeUrl` builds the URL with `URLBuilder` and sends no request. The test pins the encoded form `android254%3A%2F%2Fauth%2Fcallback`.
- 32/32 tests pass.
- Reviewer NOTE: the no-`Authorization` assertion on the exchange runs with an empty token store. The path rule from Task 3 (no bearer on `/v1/auth/`) covers the case where tokens are stored, but this test doesn't exercise it.
- Reviewer NOTE: nothing constructs `KtorAuthApi` outside tests (see Current state, Open).
- Tokens: implementer 85,045 · reviewer 18,641 · total 103,686.

### Task 6: Members API
- New `src/people/{PeopleDtos,MembersApi}.kt` (`MemberDto`, `MemberSummaryDto`, `ProfileUpdateDto`, the `ProfileLinkType` enum and links, the `MembersApi` interface, internal `KtorMembersApi`), `test/fixtures/PeopleFixtures.kt`, `test/people/MembersApiContractTest.kt`; README gained 10 lines.
- `MemberSummaryDto` has no Models entry in the contract, so its fields (`id`, `displayName`, `githubHandle`, `avatarUrl`) come from the contract change log. The nullability of `headline`, `bio`, `homeChapterId` and `avatarUrl` comes from the examples.
- 37/37 tests pass.
- Reviewer NOTE: `MemberSummaryDto`'s KDoc says it's used in connections and panel invites. Since the 2026-10-22 change log entry those nest the full `Member`, and only attendees still use it. The KDoc should say "event attendees".
- Reviewer NOTE: a null `bio` is omitted from the PUT body, and the test asserts that (see Current state, Open).
- Tokens: implementer 85,171 · reviewer 26,362 · total 111,533.

### Task 7: Chapters and topics API
- New `src/people/{ChapterTopicDtos,ChaptersApi,TopicsApi}.kt` (`ChapterDto` with nullable `city` and a `ChapterKind` enum `CITY`/`ONLINE`, `TopicDto`, `TrendingTopicDto(topic, count)`, `SetHomeChapterRequestDto`, `SetMyTopicsRequestDto`, both interfaces, internal `KtorChaptersApi`/`KtorTopicsApi`), `test/people/{ChaptersApiContractTest,TopicsApiContractTest}.kt`. `test/fixtures/PeopleFixtures.kt` and the README were also updated.
- Set home, follow, unfollow and set my topics return `MemberDto`, as the contract's responses say. The list endpoints return `ItemsDto`.
- 45/45 tests pass (8 new).
- Implementer NOTE: `getChapters` and `getTopics` are public endpoints, but the client still sends the bearer header when a token is stored. No test checks that a public call sends no token.
- Implementer NOTE: no fixture has `city: null` for an online chapter (the contract leaves this open), so no test decodes a null city.
- Reviewer NOTE: the tests don't assert the `Authorization` header. The Members tests don't either, since the client sets it.
- Tokens: implementer 81,668 · reviewer 26,619 · total 108,287.

### Task 8: Events and sessions API
- New `src/events/{EventDtos,EventsApi}.kt` (`EventDto`, sealed `EventLocationDto` with `@SerialName("IN_PERSON")`/`@SerialName("ONLINE")`, venue, sponsors, session, speakers, poll, the enums `EventStatus`/`SponsorRole`/`SessionFormat` with plain SCREAMING_SNAKE names, the `EventsApi` interface, internal `KtorEventsApi`), `test/fixtures/EventFixtures.kt`, `test/events/EventsApiContractTest.kt`. The README was also updated.
- Attendees reuse `MemberSummaryDto`.
- Implementer NOTE: no test decodes a poll without a sponsor (`poll.sponsor: null`). A string-replace test on the fixture was dropped because it was fragile.
- Reviewer NOTE: `getAttendees` needs a bearer token, but no test asserts the `Authorization` header (same as earlier tasks).
- Tokens: implementer 90,146 · reviewer 28,231 · total 118,377.

### Task 9: RSVP and ticket API
- New `src/attendance/{RsvpDtos,RsvpApi}.kt` (`RsvpDto`, sealed `RsvpStatusDto` with data-object cases and `@SerialName` on the sealed cases only, `TicketDto`, the `EntryType` enum, the `RsvpApi` interface, internal `KtorRsvpApi`), `test/fixtures/AttendanceFixtures.kt`, `test/attendance/RsvpApiContractTest.kt`. The README was also updated.
- The RSVP path is in a private `rsvpPath()` helper to satisfy the `StringLiteralDuplication` lint rule.
- Implementer NOTE: `shortCode` isn't validated against `[A-Z0-9]{6}` (left for the domain mapping). `hall`/`floor` are non-null strings.
- Reviewer NOTE: the ticket path is built inline while the RSVP calls use `rsvpPath()`. This is cosmetic.
- Tokens: implementer 79,092 · reviewer 21,493 · total 100,585.

### Task 10: Check-in API
- New `src/attendance/{CheckInDtos,CheckInApi}.kt` (sealed `CheckInCodeDto` with `QrPayload`/`ShortCode`, sealed `CheckInResultDto` with all three contract cases, `CheckInSummaryDto`, recent check-in DTO, the `CheckInApi` interface, internal `KtorCheckInApi`), `test/attendance/CheckInApiContractTest.kt`. `test/fixtures/AttendanceFixtures.kt` and the README were also updated.
- Task text vs contract: the task gave `checkIn` a single `ticketCode` string, but the contract body is `{ "type": "QR_PAYLOAD"|"SHORT_CODE", "value" }`. User decided the caller passes the type: `checkIn(eventId, code: CheckInCodeDto, idempotencyKey)`.
- The first implementer stopped at this decision with the rest of the task done. A second implementer finished it.
- Reviewer NOTE: the two "decodes every result case" tests (check-in and undo) repeat the same cases list, which could be shared. Two undo tests reuse the key `key-undo-1`. Both are harmless.
- Tokens: implementer 91,915 + 87,147 · reviewer 24,132 · total 203,194.

### Task 11: Jobs API
- New `src/community/{JobDtos,JobsApi}.kt` (`JobDto` with nullable `companyLogoUrl`/`salaryRange`/`closesAt`, sealed `JobPlacementDto` with `Standard` and `Featured(sponsorId)`, `SalaryRangeDto(min, max)`, `MoneyDto(amountCents: Long, currency)`, the `WorkMode` enum, the `JobsApi` interface, internal `KtorJobsApi`), `test/fixtures/CommunityFixtures.kt`, `test/community/JobsApiContractTest.kt`. The README was also updated.
- Task text vs contract: the task read as single nullable `workMode`/`topic` filters, but the contract says both may repeat. The code follows the contract (coordinator decision): `searchJobs` takes `List` filters, sends each value as a repeated param, and leaves out the param when the list is empty.
- `saveJob`/`unsaveJob` return `NetworkResult<Unit>` (204). The enum is `WorkMode` with no `Dto` suffix, matching the existing enums.
- The first implementer stopped to ask about the filters and read `core/domain` to do so, which the shared rules forbid. It wrote no code. A second implementer did the task.
- Reviewer NOTE: the contract defines Money only as a convention, so `MoneyDto` lives in `JobDtos.kt`. Later tasks should reuse it.
- Reviewer NOTE: the `JobsApi` KDoc wording "[searchJobs], [getJob] are public" is awkward. Non-blocking.
- Tokens: implementer 75,381 + 89,722 · reviewer 22,101 · total 187,204.

### Task 12: Connections API
- New `src/community/{ConnectionDtos,ConnectionsApi}.kt` (`ConnectionDto` nesting the full `MemberDto`, sealed `ConnectionStateDto` with `NotConnected` and `Connected(since)` on `type`, `ConnectionCodeDto(qrPayload)`, `ConnectRequestDto(qrPayload)`, the `ConnectionsApi` interface, internal `KtorConnectionsApi`), `test/community/ConnectionsApiContractTest.kt`. `test/fixtures/CommunityFixtures.kt` and the README were also updated.
- `Idempotency-Key` is sent on connect only. The contract's header list leaves out the code reset.
- Fix round: the first review found a ktlint import-ordering issue in the test, fixed by hand (no `--format`). The re-review passed.
- Tokens: implementer 91,956 + fix 52,229 · reviewer 23,987 + re-review 13,671 · total 181,843.

### Task 13: Talk submissions API
- New: `core/network/src/talks/TalkDtos.kt`, `talks/TalkSubmissionsApi.kt`, `test/fixtures/TalkFixtures.kt`, `test/talks/TalkSubmissionsApiContractTest.kt`; README updated.
- Save reuses `TalkSubmissionDto` as its body, per the contract; the task text asked for a separate save request DTO (code follows the contract). The only request DTO is `InvitePanelistRequestDto`.
- `saveSubmission` sends no `Idempotency-Key` (not an idempotent write in the contract); submit and invite do.
- Enums `TalkFormat`/`TalkLevel`/`PanelInviteStatus` have no `Dto` suffix; sealed `TalkSubmissionStatusDto` has one. `priorSpeaking` and text fields are non-null.
- Reviewer NOTE: couldn't fully confirm lint flags only the known files; Task 15 covers it.
- Tokens: implementer 102,700 · reviewer 29,453 · total ~132,153.

### Task 14: Notifications API
- New: `core/network/src/notifications/NotificationDtos.kt`, `notifications/NotificationsApi.kt`, `test/notifications/NotificationsApiContractTest.kt`; `NOTIFICATIONS_PAGE_JSON` added to `test/fixtures/TalkFixtures.kt` (as the task lists); README updated.
- Sealed `NotificationTargetDto`: `Event`, `Session`, `TalkSubmission`, `Job`, `Member`, `Topic`, `None` (data object). Enum `NotificationType` has no `Dto` suffix, like `TalkFormat`. `createdAt` is `kotlin.time.Instant`.
- Reviewer NOTE: the `read-all` Unauthorized test builds its error JSON inline instead of using a shared fixture (not blocking).
- Reviewer NOTE: didn't check the target discriminator against the client's `classDiscriminator = "type"`; the fixture decode test passes.
- Tokens: implementer 93,974 · reviewer 20,278 · total ~114,252.

### Task 15: Docs and full check
- `scripts/lint.sh --format` reformatted `NetworkJson.kt`, `common/Envelopes.kt`, `result/SafeRequest.kt`, `NetworkJsonTest.kt`, `result/NetworkErrorMappingTest.kt`. The reviewer confirmed these are formatting only.
- `NetworkErrorMappingTest.kt`: removed the unused `parameter` import and renamed `validationBody` → `VALIDATION_BODY` (detekt property naming).
- `docs/architecture.md`: new "Network (`core/network`)" section. It notes that the `Ktor*Api` classes have no public factory yet. README needed no change.
- Coverage: all 49 endpoint rows in `docs/api/contract.md` hit a `*ContractTest`, matched by path (not by method).
- Reviewer NOTE: README checked by name presence, not one line each. The architecture section's "every endpoint has a contract test" claim wasn't re-verified by the reviewer.
- Tokens: implementer 87,743 · reviewer 22,301 · total ~110,044.

### Task 16: Nullable ticket hall and floor (revises Task 9)
- `docs/api/contract.md`: one sentence under the ticket model saying `hall` and `floor` are `null` when the venue has no hall or floor (the example JSON keeps values); Changelog line dated 2026-11-01.
- `TicketDto.hall` and `floor` are `String?`, with updated KDoc.
- New fixture `TICKET_NO_HALL_OR_FLOOR_JSON` and test "GET ticket decodes a ticket with a null hall and floor"; the existing ticket test is unchanged.
- Reviewer NOTE: a grep for `.hall`/`.floor` uses outside `core/network` didn't run (glob error); nothing outside the module depends on `core/network` yet.
- Tokens: implementer 67,656 · reviewer 15,189 · total ~82,845.

### Task 17: Contract wording for profile update and check-in capacity
- `docs/api/contract.md`: a sentence under the people and topics table (`PUT /v1/me` replaces the profile; an omitted or `null` `headline`/`bio` clears it); `CheckInSummary.capacity` is nullable (`null` = no limit), and `stillToArrive` isn't computed when it's `null`; one Changelog line dated 2026-11-01.
- Reviewer confirmed no code change is needed: `CheckInSummaryDto.capacity` is `Int?`, `ProfileUpdateDto` leaves nulls out, and `CheckInApiContractTest` already decodes a null capacity.
- Reviewer NOTE: the `CheckInSummary` JSON example still shows only `capacity: 100`, which is fine.
- Tokens: implementer 57,124 · reviewer 16,277 · total ~73,401.

### Task 18: Koin network module
- `core/network/module.yaml`: `$libs.koin.core` only. New `di/NetworkModule.kt` (`networkModule`) and `test/di/NetworkModuleTest.kt` (`koinApplication`, 2 tests).
- Fix round (user request): bindings use the constructor-reference DSL `singleOf(::KtorXApi) { bind<XApi>() }` instead of the task text's `single<XApi> { KtorXApi(get()) }`. That also covers `KtorAuthApi`, which takes `NetworkConfig` too. `HttpClient` stays `single { createHttpClient(get(), get()) }` with a comment, since `singleOf(::createHttpClient)` made Koin look up the defaulted `engine` param.
- `docs/preferences.md`: new "Dependency injection" section recording the constructor-reference style (user decision).
- README: `networkModule` line; the "no Koin" sentence now says `koin-core` is only for `networkModule`. `docs/architecture.md`: the "no public factory yet" note is replaced with `networkModule` and the bindings the app must supply, and the "Public surface" line is updated.
- Reviewer NOTE: Koin 4.2.2's constructor DSL is inline (a `get()` per param) with no reflection, so it works on iOS without the compiler plugin. The implementer's reflection worry doesn't hold.
- Implementer NOTE: the `HttpClient` single has no `onClose`; add `onClose { it?.close() }` if the app ever restarts Koin.
- Tokens: implementer 76,342 · reviewer 16,091 · fix-round implementer 64,714 · re-review 14,604 · total ~171,751.

## Deviations from spec

- Task 10: `CheckInSummaryDto.capacity` is `Int?`, though the contract's summary model shows it non-null (user decision). `Event.capacity` is null for unlimited events, so a summary for one could fail to decode. This is a contract question for the backend.
