# Phase 13: Specification

## Requirements

### R1. Module
- `core/network` is a KMP library (android, iosArm64, iosSimulatorArm64) in package `ke.kotlinke.android254.core.network`, listed in `project.yaml`.
- It depends on Ktor, kotlinx (serialization, coroutines, datetime) and `koin-core` only. No `//core/...` module. Koin is used only by the DI module (R15); no other Koin artifact (no `koin-compose`, no compiler plugin).
- Android uses the OkHttp engine and iOS uses the Darwin engine.
- **Check:** `core/network/module.yaml` has no `//` dependency, and its only Koin entry is `$libs.koin.core`. `./kotlin build -m network -p android` passes.

### R2. JSON conventions
- One shared `Json` instance decodes the contract's conventions:
  - unknown fields are ignored
  - sealed types use a `type` discriminator, and enums use `SCREAMING_SNAKE_CASE` names
  - instants are ISO-8601 UTC strings and dates are `YYYY-MM-DD`
  - a missing or `null` optional field decodes to `null`
- **Check:** `NetworkJsonTest` decodes a payload with an extra unknown field, a sealed `type` value, an instant and a date, and asserts the decoded values.

### R3. NetworkError and NetworkResult
- Every service call returns `NetworkResult<T>`: `Success(value)` or `Failure(NetworkError)`. A call never throws, except for coroutine cancellation.
- `NetworkError` follows the contract's mapping table:
  - no response, timeout or DNS failure → `Unreachable`
  - 401 → `Unauthorized`
  - 403 → `Forbidden`
  - 404 → `NotFound`
  - 400 or 422 → `Validation(field, message)`
  - 409 → `Conflict(message)`
  - 5xx → `Server(status, message)`
  - any other status, or a body that can't be parsed → `Unknown(status, message)`, with `message` null when the body is unreadable
  - exception: 401, 403 and 404 carry no fields, so they map by status even when the error body is empty or unreadable (a 401 with an HTML body is still `Unauthorized`)
- `field` and `message` come from the error body (`code`, `message`, `field`).
- **Check:** `NetworkErrorMappingTest` has one test per row above and asserts the returned `NetworkError`.

### R4. Client, base URL and auth header
- `createHttpClient(config, tokenStore, engine)` builds the client. `NetworkConfig.baseUrl` is the backend origin, and every path is under `/v1`. Requests send `application/json`.
- `TokenStore` exposes the current `AuthTokensDto?` and can save and clear tokens. `InMemoryTokenStore` implements it.
- Token endpoints carry `Authorization: Bearer <accessToken>` whenever the store holds tokens, including tokens saved after the client was built. With no tokens, no `Authorization` header is sent.
- The auth-flow endpoints (`/v1/auth/...`) never carry an `Authorization` header.
- **Check:** `HttpClientTest` asserts the header that each case sends: tokens present, tokens saved after the client was built, no tokens, and an auth-flow call.

### R5. Token refresh
- A `401` on a call that sent a token triggers one `POST /v1/auth/refresh` with the stored refresh token, then one retry of the call with the new access token. The new tokens are saved, including the rotated refresh token.
- Concurrent calls that get a `401` together share a single refresh.
- If the refresh fails, the store is cleared and the call returns `Failure(Unauthorized)`. There's no second refresh and no second retry.
- **Check:** `TokenRefreshTest` covers: a refresh that works (the call succeeds and the store holds the new tokens), two concurrent `401`s (the refresh endpoint is hit once), and a refresh that fails (the store is empty and the call returns `Unauthorized`).

### R6. Envelopes, pagination and idempotency
- List replies decode from `{ "items": [...] }`. Paged replies decode from `{ "items": [...], "nextCursor": ... }`, where `nextCursor` is null on the last page.
- Paged calls take `cursor: String?` and `limit: Int?` and send them as query parameters only when they're not null.
- The seven writes the contract's Idempotency section lists take an `idempotencyKey: String` and send it as the `Idempotency-Key` header. The caller creates the key, so a retry can reuse it.
- **Check:** contract tests for paged endpoints assert the query sent and the decoded `nextCursor`. Contract tests for the seven writes assert the `Idempotency-Key` header sent.

### R7. Auth API
- `AuthApi` covers `POST /v1/auth/github/token`, `POST /v1/auth/sign-out` and a `gitHubAuthorizeUrl(redirectUri, state)` builder that returns the URL for `GET /v1/auth/github/authorize` without making a request.
- **Check:** `AuthApiContractTest`.

### R8. People and topics API
- Services and DTOs for every endpoint in the contract's "People and topics" section: me, members and search, profile update, home chapter, chapter follow and unfollow, chapters, topics, trending topics, and my topics (read and replace).
- **Check:** `MembersApiContractTest` and `ChaptersApiContractTest`.

### R9. Meetups API
- Services and DTOs for every endpoint in the contract's "Meetups" section: chapter events (paged), event, attendees (paged), event sessions and session. That includes the sealed `location` (`IN_PERSON` with `venue`, `ONLINE` with `joinUrl`), nullable `capacity`, sponsors, speakers and polls.
- **Check:** `EventsApiContractTest` decodes both location types and a `null` capacity.

### R10. Attendance API
- Services and DTOs for every endpoint in the contract's "Attendance" section: RSVP read, RSVP, cancel RSVP, ticket, check-in, undo, check-in summary and recent check-ins (paged), with every sealed result case.
- **Check:** `RsvpApiContractTest` and `CheckInApiContractTest` decode every sealed case the contract shows.

### R11. Community API
- Services and DTOs for every endpoint in the contract's "Community" section: jobs (search with filters, paged), job, saved jobs (read, save, unsave), connections (paged), connection, connect by code, remove, my code and reset code.
- **Check:** `JobsApiContractTest` and `ConnectionsApiContractTest`.

### R12. Talks and notifications API
- Services and DTOs for every endpoint in the contract's "Talks and notifications" section: my submissions (paged), submission, save, submit, invite panelist, leave a panel, notifications (paged), mark read and mark all read.
- **Check:** `TalkSubmissionsApiContractTest` and `NotificationsApiContractTest`.

### R13. Contract test coverage
- Every endpoint has a `MockEngine` contract test that asserts what the app sends (method, path, query, required headers, JSON body) and what it decodes from a fixture copied from the contract's example payload.
- Every write that returns `204` decodes to `Success(Unit)`.
- Fixtures are Kotlin raw strings under `core/network/test/fixtures/`, one file per area, so the same tests run on Android and iOS without reading resource files.
- **Check:** each endpoint in `docs/api/contract.md` appears in a `*ContractTest`, and `./kotlin test -m network -p android` passes.

### R14. Docs
- `core/network/README.md` lists the public API, one line per declaration. `docs/architecture.md` describes the module (client, auth, errors, contract tests) and lists it in the module table.
- **Check:** read both files.

### R15. DI module
- A public `val networkModule: Module` (Koin DSL) binds a single `HttpClient` built with `createHttpClient(get<NetworkConfig>(), get<TokenStore>())` (platform engine), and binds each of the 11 API interfaces (`AuthApi`, `MembersApi`, `ChaptersApi`, `TopicsApi`, `EventsApi`, `RsvpApi`, `CheckInApi`, `JobsApi`, `ConnectionsApi`, `TalkSubmissionsApi`, `NotificationsApi`) as a single to its `Ktor…Api` implementation.
- `networkModule` doesn't bind `NetworkConfig` or `TokenStore`. The app supplies them, and `shared` decides the base URL, the `TokenStore` source and the fake/real switch later.
- **Check:** `NetworkModuleTest` starts an isolated Koin application with `networkModule` plus a test module that supplies `NetworkConfig` and `InMemoryTokenStore`, and asserts that every API interface resolves and that `HttpClient` resolves to the same instance twice.

### R16. Contract fixes from review
- `docs/api/contract.md` states that `PUT /v1/me` replaces the profile: an omitted or `null` optional field (`headline`, `bio`) clears it.
- The check-in summary's `capacity` is nullable in the contract (`null` = unlimited, as for `Event.capacity`), and `stillToArrive` isn't computed when it's `null`.
- The ticket's `hall` and `floor` are nullable in the contract and in `TicketDto`.
- Each fix adds a dated line to the contract's Changelog.
- **Check:** `RsvpApiContractTest` decodes a ticket with `hall` and `floor` both `null`. Read the contract's profile update, check-in summary and ticket sections.

## Non-Functional Requirements

- **NF1. Lint:** `scripts/lint.sh` passes. Violations are fixed in the code, never suppressed and never baselined.
- **NF2. iOS deferred:** iOS isn't built or tested in this phase (Xcode isn't installed). The walkthrough logs it as deferred.
