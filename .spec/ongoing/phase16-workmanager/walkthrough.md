# Phase 16: Walkthrough

## Current state

- Done: Task 1 (kmpworkmanager 3.5.0 added, Android minimum raised to API 26, exact-alarm permission removed).
- Next: Task 2 (Android254Application).
- Known environment: iOS builds and tests stay deferred because Xcode is uninstalled. No emulator, `./kotlin run` or `adb`.
- Open: none.

## How to verify

- Task 1: `./kotlin build -m androidApp -p android`, then check the newest merged manifest from `find build -name AndroidManifest.xml -path '*androidApp*'` has `android:minSdkVersion="26"` and no `SCHEDULE_EXACT_ALARM`.

## Changes by task

### Task 1: Add the library and raise the Android minimum
- `libs.versions.toml`: added `kmpworkmanager` 3.5.0 and the `kmpworkmanager` and `kmpworker-testing` libraries.
- `shared/module.yaml`: `kmpworkmanager` under `dependencies@android`, the testing library under `test-dependencies@android`.
- `androidApp/module.yaml`: `settings.android.minSdk: 26`. No other module failed a min SDK check, so only `androidApp` needed it.
- `androidApp/src/AndroidManifest.xml`: declared `xmlns:tools` and removed `SCHEDULE_EXACT_ALARM`.
- No dependency conflicts. The build log shows only Koin compile-time verification warnings.
- NOTE: `shared/module.yaml` uses `$libs.kmpworker.testing`, not the task's `$libs.kmpworker-testing`. The dot form is the repo convention (as with `$libs.sqlite.bundled`) and resolves in the build.
- Tokens: ~89k (implementer ~73k, review ~16k)

## Deviations from spec

None.
