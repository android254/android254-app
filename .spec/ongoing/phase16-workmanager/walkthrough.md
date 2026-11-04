# Phase 16: Walkthrough

## Current state

- Done: Task 1 (kmpworkmanager 3.5.0, Android minimum API 26, exact-alarm permission removed) and Task 2 (`Android254Application` owns Sentry, PostHog and Koin startup).
- Next: Task 3 (EventDao queries), then Task 4 (sync contract). The user asked to stop after Task 4.
- Known environment: iOS builds and tests stay deferred because Xcode is uninstalled. No emulator, `./kotlin run` or `adb`.
- Open: none.

## How to verify

- Task 1: `./kotlin build -m androidApp -p android`, then check the newest merged manifest from `find build -name AndroidManifest.xml -path '*androidApp*'` has `android:minSdkVersion="26"` and no `SCHEDULE_EXACT_ALARM`.
- Task 2: `./kotlin build -m androidApp -p android`, the merged manifest names `Android254Application`, and `grep -n "initSentry\|initPostHog\|initKoin" androidApp/src/MainActivity.kt` prints nothing.

## Changes by task

### Task 1: Add the library and raise the Android minimum
- `libs.versions.toml`: added `kmpworkmanager` 3.5.0 and the `kmpworkmanager` and `kmpworker-testing` libraries.
- `shared/module.yaml`: `kmpworkmanager` under `dependencies@android`, the testing library under `test-dependencies@android`.
- `androidApp/module.yaml`: `settings.android.minSdk: 26`. No other module failed a min SDK check, so only `androidApp` needed it.
- `androidApp/src/AndroidManifest.xml`: declared `xmlns:tools` and removed `SCHEDULE_EXACT_ALARM`.
- No dependency conflicts. The build log shows only Koin compile-time verification warnings.
- NOTE: `shared/module.yaml` uses `$libs.kmpworker.testing`, not the task's `$libs.kmpworker-testing`. The dot form is the repo convention (as with `$libs.sqlite.bundled`) and resolves in the build.
- Tokens: ~89k (implementer ~73k, review ~16k)

### Task 2: Move app-wide startup into an Application class
- `androidApp/src/Android254Application.kt` (new): `onCreate` computes `isDebug` and `packageInfo`, then starts Sentry, PostHog and Koin in that order, falling back to `initKoinWithContext` when PostHog didn't start.
- `androidApp/src/AndroidManifest.xml`: `android:name=".Android254Application"`.
- `androidApp/src/MainActivity.kt`: startup calls and unused imports removed. It keeps `enableEdgeToEdge`, `super.onCreate`, deep links, the image loader and `App()`.
- No new test: `androidApp` has no test setup and this is glue.
- NOTE: R1 also lists background work in the startup order. That arrives with `Sync.initialize` in Task 10.
- Tokens: ~81k (implementer ~63k, review ~18k)

## Deviations from spec

None.
