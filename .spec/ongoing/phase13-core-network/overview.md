# Phase 13: core/network

## Goal

Add the `core/network` module: a Ktor client that speaks the draft API contract (`docs/api/contract.md` v0.1), with DTOs and one API service per contract area, bearer auth with refresh, a typed `NetworkError`, and contract tests that run every endpoint against JSON fixtures. This is roadmap Phase 2, Track A. It lets `core/data` (Track C) build real repositories without waiting for the backend, and when the backend publishes real responses, the failing contract tests show exactly what changed.

## What This Phase Delivers

- A new KMP module `core/network` (android, iosArm64, iosSimulatorArm64) with no project-module dependencies: it doesn't see `core/domain`, `core/local` or Koin.
- An `HttpClient` factory: OkHttp engine on Android and Darwin on iOS, JSON set up for the contract's conventions, and the base URL taken from config.
- A `TokenStore` interface (with an in-memory implementation) that the client reads tokens from. `core/local` gives it secure storage later.
- `Authorization: Bearer` on Token endpoints, and one refresh then one retry on a `401`. A failed refresh clears the tokens.
- `NetworkError` and `NetworkResult<T>`, following the contract's error table.
- DTOs and an API service (interface plus Ktor implementation) for each area: auth, people and topics, meetups, attendance, community, and talks and notifications. That's 48 HTTP endpoints, plus the sign-in URL builder.
- The `Idempotency-Key` header on the seven writes the contract lists.
- Contract tests for every endpoint, using Ktor `MockEngine` and fixtures copied from the contract's examples.

## Out of Scope

- Repositories, DTO → domain mapping and `NetworkError` → `DomainError` mapping: `core/data` (Track C).
- Secure token storage (Keystore, Keychain) and Room: `core/local` (Track B).
- The browser sign-in itself (Custom Tab, `ASWebAuthenticationSession`) and the `android254://auth/callback` deep link: the sign-in feature or `core/platform`.
- Koin bindings for the client and services, and the fake/real switch in `shared`: done when `core/data` adds the first real repository.
- Connectivity monitoring: `core/data`.
- The contract's planned areas, which have no payloads yet.
- Changes to the contract itself. Mismatches found while building go in the walkthrough's deviations for the next backend sync.
- iOS builds and tests (Xcode isn't installed). They're logged as deferred.

## Success Criteria

- `./kotlin test -m network -p android` passes, with a contract test for every endpoint in `docs/api/contract.md` and for every row of the error-mapping table.
- `./kotlin build -m network -p android` passes, and `scripts/lint.sh` passes with no suppressions or baseline.
- `core/network/module.yaml` lists no `//core/...` dependency and no Koin.
- `docs/architecture.md` describes the module, and `core/network/README.md` lists its public API.

## Related Docs

- Roadmap Phase 2 → Track A, module layout and dependency rules: `docs/roadmap.md`
- API contract: `docs/api/contract.md`
- Stack, build commands and error flow: `docs/architecture.md`
- Testing rules: `docs/preferences.md` → Testing
