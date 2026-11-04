# Phase 15: Walkthrough

## Current state

- Done: Tasks 1 and 2 (`core/network` token handling).
- Next: Task 3 (`core/data` module and error mapping).
- Known environment: Xcode is uninstalled, so `./kotlin test` exits 1 from the iOS native compile. Judge results on Android and log iOS as deferred.
- Pre-existing: test names with commas in several test files (e.g. `core/network/test/HttpClientTest.kt:109`) trigger "name contains illegal characters" in the native compile. Android tests still run.
- Open: check `core/network/test/HttpClientTest.kt:138` when Xcode is back. The native compile flags a `runCurrent()` call there with no comma in it, cause unconfirmed.

## How to verify

- Tasks 1 and 2: `./kotlin test -m network` (Android), then `scripts/lint.sh`.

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

## Deviations from spec

None
