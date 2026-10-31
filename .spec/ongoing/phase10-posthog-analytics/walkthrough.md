# Phase 10: Walkthrough

## Current state

- Tasks 1, 2, 3 done (Analytics interface, screen tracker in the shell, Koin no-op binding with platform override). Task 3 landed before Task 2 (Koin compile-time check).
- Next: Task 8 (PostHog key at build time), then Task 4 (PostHog on Android).
- Task 0 done: the user added the `POSTHOG_API_KEY` GitHub secret and exported it locally (2026-10-31). The key never goes in the walkthrough.
- Known issues: Xcode uninstalled, so iOS builds/tests are deferred.

## How to verify

- Task 1: `./kotlin test -p android` (RecordingAnalyticsTest passes).
- Task 2: `./kotlin test -p android` (ScreenTrackerTest: Home, Home, Events, Home → Home, Events, Home).
- Task 3: `./kotlin test -p android` (AnalyticsModuleTest: no-op default, platform module overrides).

## Changes by task

### Task 0: PostHog key as a build secret
- The user confirmed the GitHub Actions secret `POSTHOG_API_KEY` is set and the key is exported locally (2026-10-31). No files changed.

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

### Task 2: Screen tracker in the shell
- `shared/src/navigation/AppKeys.kt`: `screenName(key)` with explicit names: tab roots "Home", "Events", "Community", "Profile"; placeholders "<Tab>Detail/Item/Supporting/Sheet"; non-AppKey feature keys return "Unknown" (follow-up: feature phases name their keys).
- `shared/src/analytics/ScreenTracker.kt`: dedups by consecutive name; `AppNavigation.kt` calls it from a `LaunchedEffect` keyed on `visibleKeys.lastOrNull()`, `Analytics` via `koinInject()`. A sheet or detail pane over a root counts as its own screen.
- `shared/test/analytics/ScreenTrackerTest.kt`: asserts recorded screens.
- First run blocked on KOIN-D002 (no `Analytics` binding); work was stashed, Task 3 committed, then restored and reviewed.
- NOTE: the tracker is `remember`ed, so a configuration change may reset dedup and log one repeat `$screen` (unverified, not blocking).
- Tokens: ~86k (implementer 71k, review 14k)

## Deviations from spec

None
