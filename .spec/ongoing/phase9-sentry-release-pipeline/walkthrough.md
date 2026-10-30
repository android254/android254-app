# Phase 9: Walkthrough

## Current state

- Task 1 done: environment and trace sampling (1.0 debug, 0.2 release) come from tested helpers in `Sentry.kt`.
- Task 2 done: `scripts/sentry-release-android.sh` has `prepare` and `upload`; no argument runs preflight, prepare, release build, upload.
- Next: Task 3 (minified Play bundle). It may come back BLOCKED if the bundle isn't minified (Gradle migration decision). Task 4 is also unblocked.
- Tasks 5 and 6 need the user (auth token, phone; Xcode and simulator go-ahead).
- Known environment: a real `sentry-cli` is already on PATH (`/usr/bin` or `/bin`), and a release `mapping.txt` from an earlier build sits under `build/`.

## How to verify

- Task 1: `./kotlin test -p android` passes, and the log shows `SentryOptionsTest` started and completed.
- Task 2: `bash -n scripts/sentry-release-android.sh`; `scripts/sentry-release-android.sh prepare` writes `androidApp/assets/sentry-debug-meta.properties` with a lowercase UUID; `env -u SENTRY_AUTH_TOKEN scripts/sentry-release-android.sh upload` exits 1 with the token message. Delete `androidApp/assets` afterwards.

## Changes by task

### Task 1: Sentry options tests and production sampling
- `shared/src/monitoring/Sentry.kt`: added `sentryEnvironment(isDebug)` and `sentryTracesSampleRate(isDebug)`; `initSentry()` uses them instead of the inline values.
- `shared/test/monitoring/SentryOptionsTest.kt`: kotlin.test, with the five assertions from the task.
- `sentryRelease` takes `versionCode: String`, so the test passes `"1"`, not `1` (the task allowed for this).
- Reviewer NOTE: the `initSentry` wiring has no test; it is one call to each helper.
- Tokens: implementer ~50.2k, reviewer ~14.1k.

### Task 2: Split the mapping script
- `scripts/sentry-release-android.sh`: `prepare` writes the ProGuard UUID asset; `upload` checks the asset (and that its UUID is valid), mapping, `sentry-cli` and token, then runs `sentry-cli debug-files upload --type proguard`. Each failure prints one line and exits 1. The token goes only through the env var.
- The no-argument flow checks for `sentry-cli` and the token before `prepare`, so a missing token fails before the slow build.
- Fixed a pipefail bug, which the original script also had: with no `build/`, `find` aborted silently. The lookup now ends in `|| true`, so the "no mapping" message prints.
- `docs/architecture.md`: the "Crash reporting" bullet describes the two steps and the default flow.
- Reviewer NOTE: the missing-`sentry-cli` and missing-mapping paths weren't exercised, because a real `sentry-cli` and an old mapping are present. Neither the real upload nor the no-argument flow was run.
- Tokens: implementer ~62.2k, reviewer ~20.0k.

## Deviations from spec

None.
