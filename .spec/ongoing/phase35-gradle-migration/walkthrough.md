# Phase 35: Walkthrough

## Current state

- Done: tasks 1–5. Gradle skeleton (baseline 2041 tests), all conventions, standard layout, and `core/domain`, `core/navigation`, `core/ui` building and testing on Gradle (364 tests).
- Builds need `ANDROID_HOME=/Users/donaldisoe/Library/Android/sdk` (this worktree has no `local.properties`).
- Versions: Kotlin 2.4.20, Compose Multiplatform 1.12.1, material3 1.12.0-alpha03 (what Amper resolved), KSP 2.3.12, AGP 9.5.1 (task 10 confirms), JDK 25 toolchain for modules, `build-logic` on 21, compileSdk/targetSdk 37, minSdk 26.
- The Amper build is broken until task 12, on purpose.
- Next: task 6 (core platform, testing, network).
- Conventions: the catalog helper in `build-logic` is `versionCatalog` (not `libs`, which shadows module accessors). A module that sets `compose.resources {}` also lists `alias(libs.plugins.compose.multiplatform)` so the typed accessor exists.
- Open: Room/KSP first runs in task 7. Project deps use `implementation`, `api` only where `module.yaml` had `exported`.

## How to verify

- Task 5: `ANDROID_HOME=… ./gradlew :core:domain:testAndroidHostTest :core:navigation:testAndroidHostTest :core:ui:testAndroidHostTest` passes (364 tests).
- Task 4: `find . -path ./build -prune -o \( -name 'src@*' -o -name 'test@*' \) -print` prints nothing; `git log --follow` on a moved file shows Amper-era history.
- Task 3: `./gradlew -p build-logic build` passes.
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
- Catalog: `jdk = "25"`, `android-compile-sdk = 37`, `android-min-sdk = 26`, `compose-material3 = "1.9.0"` (corrected to `1.12.0-alpha03` in task 5), the `-gradle-plugin` libraries, bundles `compose`, `lifecycle-compose`, `koin-compose`, `test-common`, `test-android`.
- `build-logic` compiles on toolchain 21; modules use the catalog's JDK 25.
- Reviewer NOTE: plugin lookups only run when applied; task 5 is the first real exercise.

### Task 3: Koin, Room, feature and app conventions
- Added `KoinConventionPlugin`, `RoomConventionPlugin`, `FeatureApiConventionPlugin`, `FeatureImplConventionPlugin`, `AndroidApplicationConventionPlugin`; registered in `build-logic/convention/build.gradle.kts`.
- Task text vs spec: `android254.koin` doesn't set `moduleId`. The Koin Gradle plugin 1.2.1 has no such property and already passes `project.path` as `moduleId` (reviewer confirmed with `javap`), which is what R5 asks.
- Task text vs spec: `android254.android.application` doesn't apply `kotlin-android`, because AGP 9 has built-in Kotlin. `targetSdk` = compileSdk (37).
- Reviewer NOTE: Room's `kspAndroid`/`kspIos*` additions are first exercised in task 7.

### Task 4: Move every module to the standard layout
- 1126 `git mv` renames (all R100) across 27 library modules and `androidApp`: 625 `src`, 46 `src@android`, 31 `src@ios`, 255 `test`, 27 `test@android`, 7 `test@ios`, 113 `composeResources`.
- `androidApp`: `.kt` → `src/main/kotlin/`, manifest → `src/main/AndroidManifest.xml`, `res` → `src/main/res`, new `src/main/assets/.gitkeep`. `proguard-rules.pro` stays at the module root.
- `.gitignore`: the four `androidApp/assets/*.properties` entries point at `androidApp/src/main/assets/`.
- The move script stayed in the scratchpad.

### Task 5: core/domain, core/navigation, core/ui on Gradle
- Added `core/domain`, `core/navigation`, `core/ui` build files. Tests: domain 103, navigation 32, ui 229, all passing.
- `build-logic`: renamed the `Project.libs` helper to `versionCatalog` in every convention file; it shadowed the generated `libs` accessor in module scripts.
- Catalog: `compose-material3` → `1.12.0-alpha03`, the version Amper resolved for CMP 1.12.1. `1.9.0` (task 2) lacks `rememberBottomSheetState`. This keeps design.md's "Keep today's versions".
- `core/ui` also applies `alias(libs.plugins.compose.multiplatform)` so the typed `compose.resources {}` accessor resolves (reviewer: harmless, applied once; the package is module-specific so the convention can't set it).
- `core/navigation` adds koin-core and koin-compose directly and uses `api` for its `exported` deps.

## Deviations from spec

None.
