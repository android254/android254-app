# Phase 10: Walkthrough

## Current state

- Tasks 0, 1, 2, 3, 8, 4, 6 done. Android analytics verified on the user's phone (2026-10-31): `posthog_test` and `$screen` events reached PostHog Activity.
- Next: Task 5 (PostHog on iOS) and Task 7 (verify iOS events), both blocked until Xcode is installed.
- PostHog SDK auto screen views are off (user decision), so `$screen` comes only from ScreenTracker. Lifecycle events stay on.
- The key lives only in the `POSTHOG_API_KEY` GitHub secret and the user's shell; the git-ignored `androidApp/assets/posthog.properties` was generated locally for Task 6.
- Open: formatter changes to 4 analytics files (Analytics.kt, NoOpAnalytics.kt, ScreenTracker.kt, RecordingAnalytics.kt) are uncommitted, waiting on the user (commit as a style commit or revert). They clear the 26 pre-existing lint findings.
- Known issues: Xcode uninstalled, so iOS builds/tests are deferred.

## How to verify

- Task 1: `./kotlin test -p android` (RecordingAnalyticsTest passes).
- Task 2: `./kotlin test -p android` (ScreenTrackerTest: Home, Home, Events, Home → Home, Events, Home).
- Task 3: `./kotlin test -p android` (AnalyticsModuleTest: no-op default, platform module overrides).
- Task 8: `./kotlin test -p android` (PostHogKeyTest). `POSTHOG_API_KEY=phc_test scripts/posthog-key.sh && git status --porcelain` shows no `androidApp/assets` entry. `env -u POSTHOG_API_KEY scripts/posthog-key.sh` removes the file.
- Task 4: `env -u POSTHOG_API_KEY ./kotlin build -m androidApp -p android` passes. `scripts/lint.sh` still shows the 26 pre-existing findings, none in Task 4's files.

- Task 6: with the user's go-ahead, `scripts/posthog-key.sh`, a TEMP `posthog_test` capture, `./kotlin run -m androidApp -p android -d <serial>`, switch tabs; confirm `posthog_test` and `$screen` in PostHog Activity. `./kotlin test -m navigation -p android` covers the crash fix (WithTabTest).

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

### Task 8: PostHog key at build time
- `scripts/posthog-key.sh` (executable): writes `androidApp/assets/posthog.properties` when `POSTHOG_API_KEY` is set, deletes it when unset. It never prints the key, treats a whitespace-only value as unset, and rejects keys containing CR or LF without echoing them.
- `.gitignore`: ignores the generated asset. `shared/src/analytics/PostHogKey.kt`: `posthogApiKey(properties)`. `shared/test/analytics/PostHogKeyTest.kt`: covers all the listed cases.
- `.github/workflows/release.yml`: a "Write PostHog key into the bundle" step before the first bundle build, which fails when the secret is empty.
- `CONTRIBUTING.md`: "Secrets" section for `POSTHOG_API_KEY` and `SENTRY_AUTH_TOKEN` (where each lives, which step uses it, how to rotate it), the local steps, and the rule that contributors need neither.
- NOTE: `scripts/lint.sh` exits 1 both before and after this change, so the findings pre-date Task 8 (reviewer, with the change stashed).
- Tokens: ~87k (implementer 69k, review 19k)

### Task 4: PostHog on Android
- `libs.versions.toml` + `shared/module.yaml`: `posthog-android` 3.75.0 (released 2026-10-30) under `dependencies@android`.
- `shared/src@android/analytics/PostHogAnalytics.kt`: `initPostHog(context, isDebug)` reads the `posthog.properties` asset through `posthogApiKey`. It sets the US host, `IDENTIFIED_ONLY` profiles and the `environment` super property, and returns `false` when there's no key. The file also holds `PostHogAnalytics` and `initKoinWithPostHog()`. Uses `projectToken` (3.75 deprecates `apiKey`).
- `androidApp/src/MainActivity.kt`: `initPostHog` after `initSentry`, then `initKoinWithPostHog()` when it returned true, else `initKoin()`.
- `docs/architecture.md`: new "Analytics" section.
- Fix round (user decision): `captureScreenViews = false`, because the SDK default would add an Activity-level "MainActivity" `$screen` next to ScreenTracker's (R4). Lifecycle events stay on. The architecture.md "Analytics" section says so. Tokens: ~64k (implementer 51k, review 13k).
- NOTE: the unused `error` variable in `readPostHogProperties`'s catch is minor (reviewer).
- Tokens: ~110k (implementer 91k, review 20k)

### Task 6: Verify Android events
- The user confirmed `posthog_test` and `$screen` events in PostHog Activity from the phone (2026-10-31).
- TEMP capture went in `shared/src@android/analytics/PostHogAnalytics.kt` (inside `initPostHog`'s success path), not `MainActivity.kt` as the task says: androidApp can't see Koin, core/domain or the PostHog SDK. Removed afterwards.
- Launch crashed first: `IllegalArgumentException: Type of the key HomeRoot is not supported` (Bundle). Cause predates phase 10 (`dffdd76`, `c7c8d8b`): Nav3's saveable decorator used the NavKey object as its key. Fix, approved by the user: `withTab` in `core/navigation/src/RememberNavigationState.kt` passes `contentKey = "${tab.name}:${entry.contentKey}"` (now `internal`); `core/navigation/test/WithTabTest.kt` added. Commit: `fix: give navigation entries storable state keys`.
- NOTE: no test for two different keys on the same tab; covered by keeping the original contentKey and by KoinNavigationTest (reviewer).
- Escalated to Sonnet (crash investigation and fix).
- Tokens: ~159k (device runs 76k, crash debug + fix 69k, review 14k)

## Deviations from spec

- Task 4: the PostHog Koin module is built in `shared` (`initKoinWithPostHog()`), not in `MainActivity`, because androidApp has no Koin or core/domain dependency. The wiring is the same: the PostHog binding only when a key is present, `NoOpAnalytics` otherwise.
