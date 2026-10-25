# Phase 6: Walkthrough

## Current state

- All 5 tasks done and committed (Koin spike, Room spike, gate result, Koin appModule in shared, spike removed + DI docs). Android tests pass.
- iOS verified (uncommitted): `./kotlin test -m shared -p iosSimulatorArm64` and `./kotlin build -m shared -p iosSimulatorArm64` pass; `./kotlin run -m iosApp` launches on the simulator and stays alive. App() content confirmed on screen manually.
- Room iOS test verified: run from spike commit cb5fef5 in a throwaway worktree, `./kotlin test -m spike -p iosSimulatorArm64` passed. docs/architecture.md updated with iOS results (uncommitted).
- Next: /donatello:phase-review, then /donatello:phase-archive.
- Known issues: `xcode-select` points at Command Line Tools, so set `DEVELOPER_DIR=/Applications/Xcode.app/Contents/Developer` for iOS commands. BundledSQLiteDriver cannot load sqliteJni under Robolectric on the host JVM (Android host tests used the framework driver).

## How to verify

- Tasks 1-2: `./kotlin test -m spike -p android` passes (2 tests).
- Task 5: `git grep -n spike -- project.yaml` empty; `./kotlin build -m shared -p android` and `./kotlin test -m shared -p android` pass.
- Task 4: `./kotlin test -m shared -p android`, `./kotlin build -m androidApp -p android` and (with DEVELOPER_DIR) `./kotlin build -m shared -p iosSimulatorArm64` pass.
- iOS (with DEVELOPER_DIR): `./kotlin test -m shared -p iosSimulatorArm64` passes (includes `AppModuleTest`); `./kotlin run -m iosApp` launches on a simulator. The `App()` content was confirmed on screen manually.

## Changes by task

### Task 1: Koin spike
- Added Koin core 4.2.2 and Koin compiler plugin 1.2.1 to `libs.versions.toml`; added `spike` to `project.yaml`.
- New `spike` kmp/lib module (android, iosArm64, iosSimulatorArm64) with `SpikeModule.kt` (DSL module) and `SpikeModuleTest.kt`.
- The compiler plugin builds on Android with no fallback needed, so Task 3 should record "plugin used".
- iOS test code compiles; the iOS test run was not possible (no Xcode).

### Task 2: Room spike
- Room 2.8.5 (runtime + compiler via KSP), androidx.sqlite bundled 2.6.2 added to `libs.versions.toml`; KSP processor enabled in `spike/module.yaml`.
- `SpikeEntity`, `SpikeDao`, `SpikeDatabase` in `spike/src/`; the `expect object ... : RoomDatabaseConstructor` with `@ConstructedBy` resolves the KSP-generated code from common, so no source-set workaround was needed (no per-platform builder files; each test builds the DB inline).
- Android test in `spike/test@android` (Robolectric 4.16.1, androidx.test core 1.7.0, ext junit 1.3.0; must use `org.junit.Test`), iOS test in `spike/test@ios` (unverified).
- Reviewer NOTE: record the no-workaround result and the `@ConstructedBy` approach in Task 3.

### Task 3: Record the gate result
- `docs/architecture.md`: replaced the Metro/Room spike-gate paragraph with a result table (Koin 4.2.2 + compiler plugin 1.2.1, plugin used; Room 2.8.5 + sqlite-bundled 2.6.2, no KSP workaround), the working module.yaml settings and the Robolectric/framework-driver caveat; iOS recorded as unverified.
- DI row of the Stack table now Koin; `shared/` row of the Modules table now "Koin modules".
- Reviewer NOTE: other Metro mentions in the doc, if any, are left for Task 5.

### Task 4: Koin modules in shared
- Added koin-compose to the catalog; `shared/module.yaml` has Koin core, koin-compose and the compiler plugin.
- `shared/src/di/AppModule.kt`: `appModule` (named `appName` = "Android254") and idempotent `initKoin()` (guards via `KoinPlatformTools.defaultContext().getOrNull()` since GlobalContext isn't in iOS common).
- `App()` reads `appName` with `koinInject`; `initKoin()` called from `MainActivity.onCreate` and iOS `viewController()`. `AppModuleTest` added.
- Reviewer NOTE: `App()`'s `@Preview` moved to `AppPreview()` wrapping `KoinApplication`. iOS app launch not verified.

### Task 5: Remove the spike and update docs
- Deleted `spike/` and its `project.yaml` entry; removed Room/SQLite catalog entries (Koin and Robolectric kept).
- `docs/architecture.md`: added "Dependency injection" section; gate-result section kept as historical record, noting the spike was deleted.

## Deviations from spec

- R1: the iOS simulator test run was not performed (Xcode missing). The user chose to treat the gate as Android-only for now; iOS verification is outstanding and should be noted in Task 3.
- R2: Room's Android in-memory builder needs a Context, so Robolectric was added as a test dependency (user-approved). Under Robolectric the BundledSQLiteDriver fails (UnsatisfiedLinkError: sqliteJni), so the Android test uses the framework driver (user-approved); the bundled driver is unverified on Android and the iOS run later passed (see Current state). Record in Task 3.
