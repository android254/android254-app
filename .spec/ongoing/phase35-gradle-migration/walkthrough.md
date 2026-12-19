# Phase 35: Walkthrough

## Current state

- Done: task 1 (Gradle skeleton, baseline 2041 tests) and task 2 (base conventions `android254.kmp.library`, `.kmp.compose`, `.kotlin.serialization`, five catalog bundles).
- Versions: Kotlin 2.4.20, Compose Multiplatform 1.12.1 (material3 1.9.0), KSP 2.3.12, AGP 9.5.1 (unconfirmed vs Amper; task 10 tests it), JDK 25 toolchain for modules (provisioned in `~/.gradle/jdks`), `build-logic` on 21, compileSdk 37, minSdk 26, Kover 0.9.11.
- Next: task 3 (Koin, Room, feature and application conventions).
- Open: the conventions' catalog lookups and Android target config only run when a module applies them; task 5 is their first real use.

## How to verify

- Baseline tests (before the move): `./kotlin test -p android` → 2041 tests.
- Task 2: `./gradlew -p build-logic build` passes.
- Task 1: `./gradlew help` passes; a second run prints "Configuration cache entry reused".

## Changes by task

### Task 1: Baseline and Gradle skeleton
- `libs.versions.toml` moved to `gradle/` with `kotlin`, `compose-multiplatform`, `ksp`, `agp`, `kover` versions and ten `[plugins]`.
- Added `gradlew`, `gradlew.bat`, `gradle/wrapper/`, `settings.gradle.kts`, root `build.gradle.kts`, `gradle.properties`, empty `build-logic/settings.gradle.kts`.
- AGP 9.5.1 is unconfirmed as Amper's version; task 10's `assembleDebug` is the real test.
- Reviewer NOTE: Task 2 must set minSdk 26 explicitly (Amper default is 24).

### Task 2: Base convention plugins
- `build-logic/settings.gradle.kts` reads the root catalog; `build-logic/convention` has `ProjectExtensions.kt`, `KotlinMultiplatform.kt` and the three plugins.
- Catalog: `jdk = "25"`, `android-compile-sdk = 37`, `android-min-sdk = 26`, `compose-material3 = "1.9.0"` (what Compose 1.12.1's accessor resolves), the `-gradle-plugin` libraries, bundles `compose`, `lifecycle-compose`, `koin-compose`, `test-common`, `test-android`.
- `build-logic` compiles on toolchain 21; modules use the catalog's JDK 25.
- Reviewer NOTE: plugin lookups only run when applied; task 5 is the first real exercise.

## Deviations from spec

None.
