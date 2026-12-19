# Phase 35: Walkthrough

## Current state

- Done: tasks 1–9. Gradle skeleton (baseline 2041 tests), conventions, standard layout, all core modules (1344 tests), all 18 feature modules (556 impl tests).
- Builds need `ANDROID_HOME=/Users/donaldisoe/Library/Android/sdk` (this worktree has no `local.properties`).
- Versions: Kotlin 2.4.20, Compose Multiplatform 1.12.1, material3 1.12.0-alpha03, KSP 2.3.12, AGP 9.5.1 (task 10 confirms), JDK 25 toolchain for modules, `build-logic` on 21, compileSdk/targetSdk 37, minSdk 26.
- Robolectric 4.16.1 tops out at SDK 36: pin Robolectric tests with `@Config(sdk = [36])`, on a shared base class where one exists. Expect this in `shared`.
- Gradle `implementation` doesn't expose what Amper exposed transitively: modules list such libraries themselves.
- Open: Amper's app targetSdk was probably below 37; task 10 checks and matches it. Task 15: architecture.md's api-module rule must mention `core/domain` (see task 8).
- The Amper build is broken until task 12, on purpose. Next: task 10 (shared + androidApp, full test count vs baseline).

## How to verify

- Task 9: the five impl modules' `testAndroidHostTest` pass (282 tests).
- Task 8: `ANDROID_HOME=… ./gradlew :feature:events:events-impl:testAndroidHostTest :feature:home:home-impl:testAndroidHostTest :feature:jobs:jobs-impl:testAndroidHostTest :feature:community:community-impl:testAndroidHostTest` passes (274 tests).
- Task 7: `ANDROID_HOME=… ./gradlew :core:local:testAndroidHostTest :core:data:testAndroidHostTest` passes (536 tests).
- Task 6: `ANDROID_HOME=… ./gradlew :core:platform:testAndroidHostTest :core:testing:testAndroidHostTest :core:network:testAndroidHostTest` passes (444 tests).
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

### Task 6: core/platform, core/testing, core/network on Gradle
- Added `core/platform`, `core/testing`, `core/network` build files. Tests: platform 37, testing 251, network 156, all passing.
- `core/testing` sets only `packageOfResClass` (no public accessors, as in its `module.yaml`).
- Added `@Config(sdk = [36])` to `ImageLoaderFactoryTest` and `CameraPermissionTest` (`core/platform/src/androidHostTest`): Robolectric 4.16.1 rejects the host-test manifest's targetSdk 37. Assertions unchanged; matches the pin the module's other Robolectric tests already have.
- Reviewer NOTE: no convention-level fix exists (`withHostTest` has no targetSdk; `robolectric.enabledSdks` only filters). Drop the pins once Robolectric supports SDK 37.

### Task 7: core/local and core/data on Gradle
- Added `core/local` (kmp.library, koin, room, serialization) and `core/data` build files. Tests: local 148, data 388, all passing.
- `@Config(sdk = [36])` added once to each module's `RobolectricTests.android.kt` base class (16 local and 21 data tests failed on targetSdk 37 without it).
- No Room schema JSON: `Android254Database` sets `exportSchema = false`.
- Room KSP ran for `kspAndroid`; iOS KSP deferred.

### Task 8: Feature api modules and four impl modules
- Nine `-api` build files, each only `plugins { id("android254.feature.api") }`; four impl build files (events, home, jobs, community). Tests: events 139, home 70, jobs 57, community 8.
- `FeatureApiConventionPlugin` now also adds `:core:domain`, compose-runtime and kotlinx-coroutines-core (all `implementation`) to every api module, because community-api, onboarding-api and notifications-api need them and R2 keeps api files to the plugin block. Every api module can now import `core/domain`; architecture.md's module rule gets updated in task 15.
- `events-impl` lists `coil-compose` itself; Amper exposed it transitively through core/ui (reviewer: keep core/ui's coil as `implementation`).
- `home-impl` keeps the default resource package.

### Task 9: Remaining feature impl modules
- Build files for notifications, people, profile, onboarding and talks impl. Tests: notifications 20, people 53, profile 62, onboarding 42, talks 105.
- Paging and datetime listed where `module.yaml` had them (core/domain keeps them `implementation`); paging-testing in `commonTest` for notifications, people, talks. Resource packages stay default.

## Deviations from spec

- R4: two `core/platform` test files gained `@Config(sdk = [36])` (Robolectric can't run the targetSdk 37 host-test manifest). The same pin was added to the `RobolectricTests` base class in `core/local` and `core/data` (task 7). The tests' assertions are unchanged.
