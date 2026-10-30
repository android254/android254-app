# Phase 9: Walkthrough

## Current state

- Task 1 done: environment and trace sampling (1.0 debug, 0.2 release) come from tested helpers in `Sentry.kt`.
- Next: Task 4 (report toast action errors) or Task 2 (split the mapping script); both are unblocked.
- Tasks 5 and 6 need the user (auth token, sentry-cli, phone; Xcode and simulator go-ahead).
- Known environment: none recorded yet.

## How to verify

- Task 1: `./kotlin test -p android` passes, and the log shows `SentryOptionsTest` started and completed.

## Changes by task

### Task 1: Sentry options tests and production sampling
- `shared/src/monitoring/Sentry.kt`: added `sentryEnvironment(isDebug)` and `sentryTracesSampleRate(isDebug)`; `initSentry()` uses them instead of the inline values.
- `shared/test/monitoring/SentryOptionsTest.kt`: kotlin.test, with the five assertions from the task.
- `sentryRelease` takes `versionCode: String`, so the test passes `"1"`, not `1` (the task allowed for this).
- Reviewer NOTE: the `initSentry` wiring has no test; it is one call to each helper.
- Tokens: implementer ~50.2k, reviewer ~14.1k.

## Deviations from spec

None.
