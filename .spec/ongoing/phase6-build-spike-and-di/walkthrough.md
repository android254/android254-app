# Phase 6: Walkthrough

## Current state

- Tasks 1 (Koin spike), 2 (Room spike) and 3 (gate result in docs/architecture.md) done and committed; Android tests pass (2 tests).
- Gate is Android-only for now; iOS runs are skipped until Xcode is installed.
- Next: Task 4 (Koin modules in shared), then Task 5 (remove spike, DI docs).
- Known issues: full Xcode is not installed (/Applications/Xcode.app is a placeholder), so `./kotlin test -p iosSimulatorArm64` cannot run. Check Android only; iOS code must still look correct. BundledSQLiteDriver cannot load sqliteJni under Robolectric on the host JVM, so Android host tests use the framework driver.

## How to verify

- Tasks 1-2: `./kotlin test -m spike -p android` passes (2 tests).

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

## Deviations from spec

- R1: the iOS simulator test run was not performed (Xcode missing). The user chose to treat the gate as Android-only for now; iOS verification is outstanding and should be noted in Task 3.
- R2: Room's Android in-memory builder needs a Context, so Robolectric was added as a test dependency (user-approved). Under Robolectric the BundledSQLiteDriver fails (UnsatisfiedLinkError: sqliteJni), so the Android test uses the framework driver (user-approved); the bundled driver is unverified on Android and iOS runs are unverified. Record in Task 3.
