# Phase 35: Walkthrough

## Current state

- Done: task 1 (Gradle wrapper 9.9.4, settings with 28 modules, plugin catalog in `gradle/libs.versions.toml`).
- Baseline (R4): `./kotlin test -p android` ran 2041 tests, all passing.
- Versions: Kotlin 2.4.20, Compose Multiplatform 1.12.1, KSP 2.3.12, AGP 9.5.1 (from the Gradle cache; Amper doesn't print it), JDK 25 (Amper default; local `java` is 21), compileSdk 37, Kover 0.9.11. The app keeps minSdk 26 (Amper's default is 24).
- Next: task 2 (base convention plugins). It must set minSdk 26 explicitly, and the JDK 25 toolchain may need provisioning.
- Open: `.gradle/` isn't gitignored until task 12; don't stage it.

## How to verify

- Baseline tests (before the move): `./kotlin test -p android` → 2041 tests.
- Task 1: `./gradlew help` passes; a second run prints "Configuration cache entry reused".

## Changes by task

### Task 1: Baseline and Gradle skeleton
- `libs.versions.toml` moved to `gradle/` with `kotlin`, `compose-multiplatform`, `ksp`, `agp`, `kover` versions and ten `[plugins]`.
- Added `gradlew`, `gradlew.bat`, `gradle/wrapper/`, `settings.gradle.kts`, root `build.gradle.kts`, `gradle.properties`, empty `build-logic/settings.gradle.kts`.
- AGP 9.5.1 is unconfirmed as Amper's version; task 10's `assembleDebug` is the real test.
- Reviewer NOTE: Task 2 must set minSdk 26 explicitly (Amper default is 24).

## Deviations from spec

None.
