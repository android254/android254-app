# Phase 10: Walkthrough

## Current state

- Tasks 1 and 3 done (Analytics interface, Koin no-op binding with platform override).
- Task 2 (screen tracker) is implemented but stashed (`git stash` "phase10 task2 wip"); it needs Task 3's binding to compile (Koin KOIN-D002). Next: pop it, review, commit.
- Open: Task 0 needs the PostHog US project key from the user before Tasks 4 and 5.
- Known issues: Xcode uninstalled, so iOS builds/tests are deferred.

## How to verify

- Task 1: `./kotlin test -p android` (RecordingAnalyticsTest passes).
- Task 3: `./kotlin test -p android` (AnalyticsModuleTest: no-op default, platform module overrides).

## Changes by task

### Task 1: Analytics interface and recording fake
- `core/domain/src/analytics/Analytics.kt`: `interface Analytics` with `track` and `screen`, empty-map defaults, KDoc forbidding personal data in properties.
- `shared/test/analytics/RecordingAnalytics.kt` + `RecordingAnalyticsTest.kt`: records `Call.Track` / `Call.Screen`; package `ke.kotlinke.android254.analytics` to match shared/test naming.
- `core/domain/README.md`: `analytics` added to the package list, plus a short Analytics section.
- `shared/module.yaml`: added `//core/domain` to `dependencies` (not in the task's file list) so shared code and tests can see `Analytics`; Tasks 3 and 4 need it too.
- NOTE: `./kotlin test -p android` passes, 35 tests.
- Tokens: ~78k (implementer 63k, review 15k)

### Task 3: Koin binding with a no-op default
- `shared/src/analytics/NoOpAnalytics.kt`: `object NoOpAnalytics : Analytics`; `appModule` binds `single<Analytics> { NoOpAnalytics }`.
- `shared/src/di/AppModule.kt`: `initKoin(platformModules: List<Module> = emptyList())` loads `appModule` then platform modules; Koin 4.2.2 allows the later override without `allowOverride`.
- `shared/test/di/AnalyticsModuleTest.kt`: both paths through the real `initKoin()`, Koin stopped after each test.
- Done before Task 2: Task 2's `koinInject<Analytics>()` fails Koin's compile-time check (KOIN-D002) without this binding, so the sketch's 2 and 3 aren't really independent.
- NOTE: `initKoin` is a no-op if Koin is already running, so a second call's platform modules are ignored (same as before).
- NOTE: `./kotlin test -p android` passes, 37 tests.
- Tokens: ~71k (implementer 57k, review 15k)

## Deviations from spec

None
