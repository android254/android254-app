# Phase 35: Walkthrough

## Current state

- Shipped (PR #255, Closes #248): the build moved from Amper to Gradle. `build-logic/` convention plugins (`android254.*`) and catalog `[plugins]`/`[bundles]` in `gradle/libs.versions.toml`; every module in the standard KMP layout (1126 `git mv` renames); `iosApp/iosApp.xcodeproj` builds the `Shared` framework; coverage on Kover (54%, unchanged); CI, scripts, docs and skills on Gradle; Amper removed.
- Tests: 2042 pass under `./gradlew testAndroidHostTest` (2041 Amper baseline plus one from #254). Debug and release (R8) build on AGP 9.5.1; lint, configuration cache (NF1) and `android preview` detection (NF3) pass. CI green after one fix (setup-android's default `tools` package no longer exists).
- Versions kept as Amper resolved them: Kotlin 2.4.20, Compose Multiplatform 1.12.1, material3 1.12.0-alpha03, KSP 2.3.12, AGP 9.5.1, JDK 25 toolchain, compileSdk/targetSdk 37, minSdk 26.
- Robolectric 4.16.1 can't run targetSdk 37: Robolectric tests pin `@Config(sdk = [36])`; drop the pins when Robolectric supports 37.
- Deferred: iOS isn't verified (no Xcode). Build the `iosApp` scheme in Xcode and run `./gradlew :shared:iosSimulatorArm64Test`. Release and coverage workflows first run on Gradle after the merge.
- Follow-up: staging/prod flavours ("Android254 [s]", `.staging` app ID, per-flavour keys) are in PR #256, part of #249; the staging Firebase project needs an Android app for `ke.kotlinke.android254.staging` before push works on that build.
- Carried over: none. Review: approved (round 1).

## How to verify

- Whole phase (with `ANDROID_HOME` or `local.properties`): `./gradlew tasks --all`; `./gradlew :androidApp:assembleDebug :androidApp:bundleRelease testAndroidHostTest` (2042 tests); `scripts/lint.sh`; `scripts/coverage.sh` (`coverage: 54`); R3's `find` prints nothing; CI green on PR #255. Deferred (needs Xcode): build the `iosApp` scheme, `./gradlew :shared:iosSimulatorArm64Test`.
- Task 16 (run with `ANDROID_HOME=/Users/donaldisoe/Library/Android/sdk`): `./gradlew tasks --all`; `./gradlew :androidApp:assembleDebug :androidApp:bundleRelease testAndroidHostTest`; `scripts/lint.sh`; `aapt2 dump badging androidApp/build/outputs/apk/debug/androidApp-debug.apk` (package `ke.kotlinke.android254`, versionName `0.1.0`); run `./gradlew :androidApp:assembleDebug` twice and see "Configuration cache entry reused"; `android preview list androidApp` prints "Resolved Gradle project ':androidApp'". Test-results XML sums to 2042. Deferred (needs Xcode): build the `iosApp` scheme in Xcode, `./gradlew :shared:iosSimulatorArm64Test`, `./gradlew :shared:linkDebugFrameworkIosSimulatorArm64`.
- Task 15: `grep -rn '\./kotlin\|module\.yaml\|project\.yaml\|Kotlin Toolchain' README.md CONTRIBUTING.md docs .claude core --include=*.md` finds only historical entries.
- Task 14: `grep -rn '\./kotlin\|build/tasks' .github` finds nothing; `actionlint .github/workflows/*.yml` passes. CI itself runs on the phase PR.
- Task 13: `scripts/coverage.sh` prints `coverage: 54`; `bash -n scripts/*.sh` passes; `grep -rn '\./kotlin\|build/tasks\|androidApp/assets' scripts` finds nothing.
- Task 12: R3's `find` prints nothing; `./gradlew :androidApp:assembleDebug` passes.
- Task 11: `plutil -lint iosApp/iosApp.xcodeproj/project.pbxproj` OK; `./gradlew :shared:tasks --all | grep linkDebugFrameworkIosSimulatorArm64`. Deferred (needs Xcode): build the `iosApp` scheme in Xcode, and `./gradlew :shared:iosSimulatorArm64Test`.
- Task 10: `ANDROID_HOME=… ./gradlew testAndroidHostTest :androidApp:assembleDebug` passes; test-results XML sums to 2041 tests (baseline 2041). `aapt2 dump badging androidApp/build/outputs/apk/debug/androidApp-debug.apk` shows the package, versions and SDKs.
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

### Task 10: shared and androidApp on Gradle
- Added `shared` (kmp.library, kmp.compose, koin, serialization, static `Shared` framework on both iOS targets) and `androidApp` build files. `shared` tests: 141, including the Koin `verify()` check.
- Full run: `./gradlew testAndroidHostTest` → 2041 tests, 0 failures, equal to the baseline (R4).
- `aapt2 dump badging` on the debug APK: package `ke.kotlinke.android254`, versionName 0.1.0, versionCode 1, minSdk 26, targetSdk 37. Amper's `show settings -m androidApp` also says targetSdk 37, so the open item closed with no change.
- Assets: a temporary `posthog.properties` in `androidApp/src/main/assets/` ended up in the APK (then removed).
- Catalog: `compose-hot-reload-runtime-api` 1.2.0 (the version Amper resolved). `shared` lists `coil-compose` itself.
- `@Config(sdk = [36])` added to five `shared` Robolectric tests.
- Reviewer NOTE: Compose UI tooling sits in `androidApp` (debug) and in `shared`'s androidMain via `kmp.compose`; check previews in `shared` still render later. `:shared:tasks --all` lists `linkDebugFrameworkIosSimulatorArm64`.

### Task 11: iOS app on Gradle
- `ViewController.kt` → `shared/src/iosMain/kotlin/`; `iosApp.swift`, `Info.plist`, `Assets.xcassets` → `iosApp/iosApp/`; `iosApp.swift` imports `Shared`.
- Hand-written `iosApp/iosApp.xcodeproj` (plutil-lint clean) with a shared `iosApp` scheme: bundle ID `ke.kotlinke.android254.Android254` (as before), "Compile Kotlin framework" phase running `:shared:embedAndSignAppleFrameworkForXcode`, `FRAMEWORK_SEARCH_PATHS`, `-framework Shared`, Sentry Cocoa 9.29.2 (exact) as a Swift package.
- Fix round: `supabase.properties` is no longer a required resource; a "Copy supabase.properties" phase copies it only when present (it was optional under Amper).
- coil-network-ktor3 and ktor-client-darwin reach the framework through `core:platform` and `core:network`.
- Deleted `iosApp/module.xcodeproj` and `iosApp/module.yaml`; `scripts/supabase-key.sh` and README point at `iosApp/iosApp/supabase.properties`; `.gitignore` updated.
- Reviewer NOTE: check the copy phase's "runs every build" setting (`alwaysOutOfDate = 1`) when Xcode is back.

### Task 12: Remove Amper
- `git rm` of `project.yaml`, `kotlin`, `kotlin.bat` and all remaining `module.yaml` files (deletes only).
- `.gitignore`: added `local.properties` (`.gradle/` was added in task 1; no Amper-only lines were left).

### Task 13: Kover and scripts
- `android254.kmp.library` applies Kover; root `build.gradle.kts` aggregates every module except `:core:ui`, `:androidApp` and `-api` modules, with the old excludes (`*_Impl`, `ComposableSingletons`, `BuildConfig`, `Res`, Koin hints). `core/testing` stays in.
- `scripts/coverage.sh` runs `./gradlew koverXmlReport koverHtmlReport` and reads `build/reports/kover/report.xml`, printing `coverage: N` as before; JaCoCo download and pin removed. `coverage-badge.sh` unchanged.
- Coverage: old 54% (badge on `origin/badges`, since JaCoCo can't run without Amper), new 54% with Kover.
- `sentry-release-android.sh`: `./gradlew :androidApp:bundleRelease`, mapping at `androidApp/build/outputs/mapping/release/mapping.txt`; the bundle/prepare/rebuild/upload order still holds (no AAB path needed). `feature-tests.sh`: default APK `androidApp/build/outputs/apk/debug/androidApp-debug.apk`. Key scripts write to `androidApp/src/main/assets/`. `screenshots.sh` suggests `./gradlew :androidApp:installDebug`. `check-release-backend.sh` unchanged (its `base/assets/` paths are inside the AAB).

### Task 14: CI workflows on Gradle
- `ci.yml`, `feature-tests.yml`, `release.yml`, `coverage.yml`: `gradle/actions/setup-gradle@v4`; JDK 25 then 21 via `actions/setup-java`, with `org.gradle.java.installations.paths=$JAVA_HOME_25_X64` in `~/.gradle/gradle.properties` for the toolchain; `android-actions/setup-android@v3` plus `sdkmanager "platforms;android-37.0" "build-tools;37.0.0"`.
- `ci.yml`: `./gradlew testAndroidHostTest` and `:androidApp:assembleDebug`; lint job unchanged. `release.yml`: `:androidApp:bundleRelease` in both build steps, AAB at `androidApp/build/outputs/bundle/release/*.aab`; order and secrets unchanged. Amper caches and the 25-minute retry wrapper removed; Robolectric cache key hashes `gradle/libs.versions.toml`.
- Also updated `.github/PULL_REQUEST_TEMPLATE.md` (`./gradlew :androidApp:assembleDebug && ./gradlew testAndroidHostTest`) and a stale "toolchain's cache" comment in `coverage.yml`.
- Reviewer NOTE: SDK and JDK setup repeat in four workflows; a composite action could dedupe later. Not run on CI yet (task 16).

### Task 15: Docs and skills
- `docs/architecture.md`: Stack, source sets, build and test commands, the Koin `moduleId` note, the api-module row (now lists `core/domain`, compose-runtime, coroutines), the Robolectric `@Config(sdk = [36])` pin, and a 2026-12-19 Decision for the move. Coverage, Compose UI tests on hold, Firebase-in-code and `moduleId` Decisions marked "superseded in part by the Gradle move" without rewriting them. The phase 6 spike section is labelled historical.
- `README.md`: Gradle project structure and getting started; key setup with the staging env file (`~/.config/android254/staging-app.env`, `set -a; . …; set +a`, `scripts/supabase-key.sh`, `scripts/firebase-key.sh`), files in `androidApp/src/main/assets/` and `iosApp/iosApp/`, rebuild with `./gradlew :androidApp:assembleDebug` (`./gradlew clean` if stale), no `build/tasks` step; `local.properties`/`ANDROID_HOME` for fresh checkouts (also in CONTRIBUTING and architecture).
- Also updated CONTRIBUTING, preferences (Quiet builds, Narrowest command), screenshots, roadmap, track-1 journey, requirements (`module.yaml` → `build.gradle.kts` wording), five `core/*/README.md`, and the `run-on-device` (`ANDROID_SERIAL=<serial> ./gradlew :androidApp:installDebug` + `adb shell am start`) and `device-screenshots` skills.
- Fix round: a find-and-replace had broken one path in architecture.md (`shared/src/androidHostTest/kotlin`); no other broken paths.
- Reviewer NOTE: `./gradlew tasks --all` fails in `generateDebugComposePreviewRunfiles` (`isIncludeAndroidResources` false); named tasks resolve with `--dry-run`. For task 16.

### Task 16: Final checks
- Rebased 16 commits onto `origin/main` (f3c9630, #254). One conflict, in `docs/architecture.md` (both sides appended Decisions); kept both. #254's code edits (`Member.kt`, `TicketCard.kt`, `TicketPresentationTest.kt`) landed at the new `src/commonMain` / `src/commonTest` paths, with no files left in old Amper paths.
- Fixed `./gradlew tasks --all`: the android.application convention now sets `testOptions.unitTests.isIncludeAndroidResources = true` and enables the release host unit test through `beforeVariants` (Compose Preview needs both).
- Fixed `bundleRelease` on a JDK 21 daemon: lint now runs on the JDK 25 toolchain (`lint { toolchain { … } }`) in the application and KMP library conventions.
- `config/detekt/detekt.yml`: test excludes also cover `commonTest`, `androidHostTest` and `iosTest` (the old `**/test/**` no longer matched, so detekt flagged `TooManyFunctions` in 9 test classes). `scripts/lint.sh --format` also reformatted a few Kotlin files.
- Reviewer NOTE: the `beforeVariants` host-test enable adds an empty `:androidApp:testReleaseUnitTest`; no extra tests run.

## Deviations from spec

- R4: two `core/platform` test files gained `@Config(sdk = [36])` (Robolectric can't run the targetSdk 37 host-test manifest). The same pin was added to the `RobolectricTests` base class in `core/local` and `core/data` (task 7), and to five `shared` Robolectric tests (task 10). The tests' assertions are unchanged.
- Convention changes beyond the plan (task 16): lint toolchain on JDK 25 and release host unit tests enabled, both needed for `tasks --all` and `bundleRelease` on the JDK 21 daemon the CI uses; detekt test excludes follow the new source set names.
- Found after archiving, on the first device run (2026-12-19): the app crashed at launch and on the Community tab. No check in the phase launched the APK. Two convention fixes followed: `android254.kmp.compose` turns on Android resources so Compose resources are packaged, and `android254.feature.api` applies the Compose compiler so `@Composable` members in `-api` interfaces match their callers.
