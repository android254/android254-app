# Phase 10: Walkthrough

## Current state

- Task 1 (Analytics interface and recording fake) done.
- Next: Task 2 (screen tracker in the shell), then Task 3 (Koin binding).
- Open: Task 0 needs the PostHog US project key from the user before Tasks 4 and 5.
- Known issues: Xcode uninstalled, so iOS builds/tests are deferred.

## How to verify

- Task 1: `./kotlin test -p android` (RecordingAnalyticsTest passes).

## Changes by task

### Task 1: Analytics interface and recording fake
- `core/domain/src/analytics/Analytics.kt`: `interface Analytics` with `track` and `screen`, empty-map defaults, KDoc forbidding personal data in properties.
- `shared/test/analytics/RecordingAnalytics.kt` + `RecordingAnalyticsTest.kt`: records `Call.Track` / `Call.Screen`; package `ke.kotlinke.android254.analytics` to match shared/test naming.
- `core/domain/README.md`: `analytics` added to the package list, plus a short Analytics section.
- `shared/module.yaml`: added `//core/domain` to `dependencies` (not in the task's file list) so shared code and tests can see `Analytics`; Tasks 3 and 4 need it too.
- NOTE: `./kotlin test -p android` passes, 35 tests.
- Tokens: ~78k (implementer 63k, review 15k)

## Deviations from spec

None
