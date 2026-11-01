# Phase 13: Walkthrough

## Current state

- Tasks 1–2 are done and committed (module + JSON; NetworkError, NetworkResult, safeRequest, envelopes).
- Next: Task 3 (client factory, TokenStore, bearer header).
- Open for Task 4: an unparseable error body maps to `Unknown(status, null)` even for 401, as R3 literally says. So a failed refresh with an empty-body 401 isn't `Unauthorized` on its own. Task 4 must map a failed refresh to `Failure(Unauthorized)` explicitly, or use JSON error bodies in its tests.
- Known issues: iOS checks deferred (Xcode uninstalled); run `-p android` only. Use `kotlin.time.Instant` (built-in serializer, no annotation), not the deprecated `kotlinx.datetime.Instant` / `InstantIso8601Serializer`. `IOException` comes from `kotlinx.io`, a transitive Ktor dependency that module.yaml doesn't declare.

## How to verify

- Task 1: `./kotlin test -m network -p android` passes; `core/network/module.yaml` has no `//` or `koin` line.
- Task 2: `./kotlin test -m network -p android` passes (`NetworkErrorMappingTest`, one test per R3 row plus `page(null, 20)`).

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

## Deviations from spec

None.
