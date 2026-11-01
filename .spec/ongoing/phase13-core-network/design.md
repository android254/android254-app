# Phase 13: Design

### DTOs are separate from domain models
**Decision:** `core/network` defines its own `@Serializable` DTOs (suffix `Dto`) that mirror the contract's JSON exactly. It never imports `core/domain`.
**Why:** the roadmap's dependency rules keep `core/network` unaware of the domain, and `core/data` owns all mapping. DTOs that follow the wire format make contract drift show up in this module's tests.
**Tradeoff:** the models are written twice, once as DTOs and once in the domain. `core/data`'s mapper tests catch any gap between them.

### Services are interfaces with Ktor implementations, returning `NetworkResult`
**Decision:** each area has an interface (e.g. `EventsApi`) and a `Ktor…Api(client)` implementation. Every function is `suspend` and returns `NetworkResult<T>`, built by one shared `safeRequest { }` helper that maps exceptions and statuses to `NetworkError`.
**Why:** one place maps errors, so R3 is tested once. `core/data` can also replace a service with a hand-written fake in its own tests.
**Tradeoff:** the interfaces add a little boilerplate.

### Tokens come from a `TokenStore` interface
**Decision:** the client reads tokens from a `TokenStore` (`tokens: StateFlow<AuthTokensDto?>`, `save`, `clear`). This phase ships `InMemoryTokenStore`. `core/local` adds the Keystore and Keychain implementation later.
**Why:** `core/network` can't depend on `core/local`. Clearing the store is how a failed refresh signals sign-out, and `core/data` can watch it to set `AuthState.SignedOut`.
**Tradeoff:** tokens don't survive a restart until `core/local` lands. That's fine while the app runs on fakes.

### Bearer auth and refresh use Ktor's `Auth` plugin
**Decision:** use `ktor-client-auth`'s bearer provider. `loadTokens` reads the store, and `refreshTokens` calls `/v1/auth/refresh` (marked as the refresh request), saves the result, or clears the store and returns null when the refresh fails. `sendWithoutRequest` is true except for `/v1/auth/` paths.
**Why:** the plugin already makes concurrent `401`s share one refresh and retries once, which is what the contract asks for.
**Tradeoff:** the plugin caches loaded tokens, so a token saved after sign-in can be missed. The client must drop its cache when the store changes, and R4's "saved after the client was built" test proves it does.

### Fixtures are Kotlin raw strings
**Decision:** contract fixtures live in `core/network/test/fixtures/<Area>Fixtures.kt` as `const val` raw JSON strings, copied from the contract's examples.
**Why:** common tests in `test/` run on Android and iOS, and reading resource files from common test code differs per platform.
**Tradeoff:** swapping in the backend's real responses means pasting JSON into Kotlin, not dropping in files.

### No DI wiring in this phase
**Decision:** `core/network` has no Koin module, and `shared` doesn't bind the client yet.
**Why:** nothing uses the services until `core/data` builds real repositories. The base URL and `TokenStore` source are decided then.
**Tradeoff:** the client isn't exercised in the running app this phase. The contract tests cover it.

### Koin module in core/network, contract fixes from review (2026-11-01)
**Decision:** `core/network` ships a public `networkModule` (`koin-core` only) that binds the `HttpClient` and every API service, and expects the app to supply `NetworkConfig` and `TokenStore`. This supersedes "No DI wiring in this phase". The contract also takes three fixes: `PUT /v1/me` clears omitted optional fields, the check-in summary's `capacity` is nullable, and the ticket's `hall`/`floor` are nullable (R1, R15, R16).
**Why:** the `Ktor…Api` classes are `internal`, so no other module can create them. A module next to the classes keeps them internal. There's no backend yet, so the contract is ours to correct, and keeping it in step keeps the contract tests honest.
**Tradeoff:** `core/network` now depends on Koin, so its consumers are tied to Koin. Binding `NetworkConfig` and `TokenStore` is left to the app, so `networkModule` alone doesn't start. `core/domain`'s `Ticket` may need nullable `hall`/`floor` to match. Task 1 still cites R1 but needs no change, because Task 18 adds the dependency.
