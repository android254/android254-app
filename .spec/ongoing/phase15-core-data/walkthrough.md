# Phase 15: Walkthrough

## Current state

- Done: Task 1 (refresh keeps tokens on transient failures).
- Next: Task 2 (`TokenStore.awaitLoaded` hook).
- Known environment: Xcode is uninstalled, so `./kotlin test` exits 1 from the iOS native compile. Judge results on Android and log iOS as deferred.
- Pre-existing: a test name in `core/network/test/HttpClientTest.kt:78` contains a comma and triggers "name contains illegal characters" in the native compile. Android tests still run.

## How to verify

- Task 1: `./kotlin test -m network` (Android), then `scripts/lint.sh`.

## Changes by task

### Task 1: Refresh keeps tokens on transient failures
- `core/network/src/HttpClientFactory.kt`: `refreshAccessTokens` clears the store only on 400 or 401 (and on a 2xx with an undecodable body, as before). A 5xx throws internal `TokenRefreshFailure(Server)` and an exception throws `TokenRefreshFailure(Unreachable)`, both keeping the tokens.
- `core/network/src/result/SafeRequest.kt`: maps `TokenRefreshFailure` to its error before the `IOException` and generic `Exception` branches. This file isn't in the task's Files list; the task allowed mapping through `safeRequest`.
- `core/network/test/TokenRefreshTest.kt`: covers unreachable, 503, 401, 400 and recovery after a transient failure.
- `core/network/README.md`: no edit; it doesn't describe clearing on any failure.
- Reviewer notes: the spec covers neither of these, so both are judgment calls. A refresh status that is neither 5xx nor 400/401 (e.g. 403, 404) keeps the tokens and returns `Failure(Unknown)`. A 2xx refresh reply whose body doesn't decode clears the store and returns `Unauthorized`.
- iOS tests deferred.
- Tokens: ~109k (implementer 86k, review 23k)

## Deviations from spec

None
