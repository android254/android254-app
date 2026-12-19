# Phase 35: Tasks

All work stays on branch `chore/gradle-migration` and goes out as one PR (`Closes #248`). Between task 3 and task 12 the Amper build is broken on purpose; check only with the Gradle command each task names. Don't boot an emulator, run the app or use adb. Skip iOS builds and tests (Xcode isn't installed) and log them as deferred. Don't add comments or KDoc (`.claude/rules/code-structure.md`). Send Gradle output to a scratchpad log and grep it for `FAILED`, `e:` and `error:`. Tasks 2, 3, 4, 11 and 13 create 3+ files: run them on Sonnet.

```
1. Baseline + Gradle skeleton
   └─> 2. Base conventions ─> 3. Koin, Room, feature, app conventions
                                 └─> 4. Move source layout
                                       └─> 5. core: domain, navigation, ui
                                             └─> 6. core: platform, testing, network
                                                   └─> 7. core: local, data
                                                         └─> 8. Features: all api + events, home, jobs, community impl
                                                               └─> 9. Features: notifications, people, profile, onboarding, talks impl
                                                                     └─> 10. shared + androidApp
                                                                           ├─> 11. iOS app
                                                                           └─> 12. Remove Amper
                                                                                 └─> 13. Kover + scripts
                                                                                       └─> 14. CI workflows
                                                                                             └─> 15. Docs and skills
                                                                                                   └─> 16. Final checks
```

---

### Task 1: Baseline and Gradle skeleton
**Serves:** R1, R4, NF1
**Files:** `settings.gradle.kts`, `build.gradle.kts`, `gradle.properties`, `gradle/wrapper/`, `gradlew`, `gradlew.bat`, `libs.versions.toml` → `gradle/libs.versions.toml`

- [x] Before changing anything, run `./kotlin test -p android` once and record the number of tests run in a new `walkthrough.md` under "Current state" (baseline for R4). Also record the Kotlin, Compose Multiplatform, KSP, AGP and JDK versions from `./kotlin show settings -m shared`.
- [x] `git mv libs.versions.toml gradle/libs.versions.toml`. Add versions `kotlin`, `compose-multiplatform`, `ksp`, `agp`, `koin-compiler-plugin` (already there), `kover` and the matching `[plugins]` entries: `kotlin-multiplatform`, `kotlin-serialization`, `compose-multiplatform`, `compose-compiler`, `android-application`, `android-kmp-library`, `ksp`, `room`, `koin-compiler`, `kover`. Use the recorded versions, and Kover's current stable.
- [x] Add the Gradle wrapper (current stable that supports the recorded AGP) with `gradle wrapper`, committing `gradlew`, `gradlew.bat` and `gradle/wrapper/*`.
- [x] Write `settings.gradle.kts`: `pluginManagement { includeBuild("build-logic") ; repositories { google(); mavenCentral(); gradlePluginPortal() } }`, `dependencyResolutionManagement` with `google()` and `mavenCentral()`, `rootProject.name = "Android254"`, and `include(...)` for every `project.yaml` module except `iosApp`, as Gradle paths (`:core:ui`, `:feature:talks:talks-impl`). Create an empty `build-logic/settings.gradle.kts` so the include resolves (task 2 fills it).
- [x] Write the root `build.gradle.kts` declaring every catalog plugin with `alias(libs.plugins.x) apply false`, and `gradle.properties` with `org.gradle.configuration-cache=true`, `org.gradle.caching=true`, `org.gradle.jvmargs=-Xmx4g`, `kotlin.code.style=official`, `android.useAndroidX=true`.
- [x] Check: `./gradlew help` passes (modules have no build files yet, so they configure as empty projects).
- [x] Commit: `chore(build): add Gradle wrapper, settings and plugin catalog`

### Task 2: Base convention plugins
**Serves:** R2, R5
**Files:** `build-logic/settings.gradle.kts`, `build-logic/convention/build.gradle.kts`, `build-logic/convention/src/main/kotlin/`, `gradle/libs.versions.toml`

- [x] `build-logic/settings.gradle.kts` reads the root catalog (`versionCatalogs { create("libs") { from(files("../gradle/libs.versions.toml")) } }`) and includes `:convention`. `build-logic/convention/build.gradle.kts` uses `kotlin-dsl`, depends `compileOnly` on the Kotlin, AGP, Compose, KSP, Room, Koin compiler and Kover Gradle plugins (add their `-gradle-plugin` artifacts to `[libraries]`), and registers each plugin ID in `gradlePlugin { plugins { … } }`.
- [x] Add a `Project.libs` extension and a `configureKotlinMultiplatform()` helper. `android254.kmp.library` (`KmpLibraryConventionPlugin`) applies `kotlin-multiplatform` and `android-kmp-library`, declares targets `androidLibrary` (compileSdk and minSdk 26 from the catalog, namespace from the project path as in `design.md`, host tests enabled with `isIncludeAndroidResources = true`), `iosArm64` and `iosSimulatorArm64`, sets the JVM toolchain to the recorded JDK, and adds `kotlin("test")` to `commonTest`.
- [x] `android254.kmp.compose` (`KmpComposeConventionPlugin`) applies `compose-multiplatform` and `compose-compiler` and adds the `compose` bundle to `commonMain` and `compose.uiTooling` to `androidMain`.
- [x] `android254.kotlin.serialization` applies `kotlin-serialization` and adds `kotlinx-serialization-json` to `commonMain`.
- [x] Add `[bundles]`: `compose` (runtime, foundation, material3, ui, components-resources, ui-tooling-preview, as catalog libraries for the Compose Multiplatform artifacts), `lifecycle-compose` (viewmodel-compose, runtime-compose), `koin-compose` (koin-core, koin-compose, koin-compose-viewmodel), `test-common` (kotlinx-coroutines-test), `test-android` (robolectric, junit, androidx-test-core).
- [x] Check: `./gradlew -p build-logic build` passes.
- [x] Commit: `chore(build): add base KMP, Compose and serialization convention plugins`

### Task 3: Koin, Room, feature and app conventions
**Serves:** R2, R5
**Files:** `build-logic/convention/src/main/kotlin/`, `build-logic/convention/build.gradle.kts`

- [x] `android254.koin` (`KoinConventionPlugin`) applies the Koin compiler plugin, sets its `moduleId` option to `project.path`, and adds `koin-core` to `commonMain`.
- [x] `android254.room` (`RoomConventionPlugin`) applies `ksp` and `room`, sets `room { schemaDirectory("$projectDir/schemas") }`, adds `room-runtime` and `sqlite-bundled` to `commonMain`, and adds `room-compiler` to `kspAndroid`, `kspIosArm64` and `kspIosSimulatorArm64`.
- [x] `android254.feature.api` applies `kmp.library` and `kotlin.serialization` and adds `project(":core:navigation")` to `commonMain`.
- [x] `android254.feature.impl` applies `kmp.library`, `kmp.compose` and `koin`; adds `:core:ui`, `:core:domain`, `:core:navigation`, `:core:platform` and the `koin-compose` and `lifecycle-compose` bundles to `commonMain`; and adds `:core:testing` and the `test-common` bundle to `commonTest`.
- [x] `android254.android.application` applies `android-application`, `kotlin-android` (or the Kotlin plugin AGP needs), `compose-compiler` and `compose-multiplatform`, sets compileSdk, targetSdk, minSdk 26, the JVM toolchain, and enables R8 for `release` with `proguard-rules.pro`. applicationId and version stay in `androidApp`'s own build file.
- [x] Register all five IDs. Check: `./gradlew -p build-logic build` passes.
- [x] Commit: `chore(build): add Koin, Room, feature and application convention plugins`

### Task 4: Move every module to the standard layout
**Serves:** R3

- [x] For each of the 28 non-iOS modules, `git mv` per `design.md` → "Standard Gradle KMP source layout": `src` → `src/commonMain/kotlin` (move through a temporary name, since the target is inside `src`), `src@android` → `src/androidMain/kotlin`, `src@ios` → `src/iosMain/kotlin`, `test` → `src/commonTest/kotlin`, `test@android` → `src/androidHostTest/kotlin`, `test@ios` → `src/iosTest/kotlin`, `composeResources` → `src/commonMain/composeResources`. Do it with a script in the scratchpad; don't commit the script.
- [x] `androidApp`: `src/*.kt` → `src/main/kotlin/`, `src/AndroidManifest.xml` → `src/main/AndroidManifest.xml`, `res` → `src/main/res`. Create `src/main/assets/` with a `.gitkeep`, and change the `.gitignore` entry `androidApp/assets/sentry-debug-meta.properties` to `androidApp/src/main/assets/sentry-debug-meta.properties` (add the other three `.properties` assets if they're ignored elsewhere).
- [x] Leave `iosApp` as is (task 11) and leave every `module.yaml` in place (task 12).
- [x] Check: `find . -path ./build -prune -o \( -name 'src@*' -o -name 'test@*' \) -print` prints nothing, and `git status` shows renames only (`R` entries), no deletes and adds.
- [x] Commit: `refactor(build): move sources to the standard Gradle KMP layout`

### Task 5: core/domain, core/navigation, core/ui on Gradle
**Serves:** R1, R2, R4, R5
**Files:** `core/domain/build.gradle.kts`, `core/navigation/build.gradle.kts`, `core/ui/build.gradle.kts`

- [x] Write each build file from its `module.yaml`: apply conventions, list only dependencies the conventions don't add. `core/ui` uses `kmp.library` + `kmp.compose`, adds `coil-compose`, `kotlinx-coroutines-core` and the `lifecycle-compose` bundle, and sets `compose.resources { packageOfResClass = "ke.kotlinke.android254.core.ui.resources"; publicResClass = true }`.
- [x] Check: `./gradlew :core:domain:testAndroidHostTest :core:navigation:testAndroidHostTest :core:ui:testAndroidHostTest` passes.
- [x] Commit: `chore(build): build core domain, navigation and ui with Gradle`

### Task 6: core/platform, core/testing, core/network on Gradle
**Serves:** R1, R2, R4, R5
**Files:** `core/platform/build.gradle.kts`, `core/testing/build.gradle.kts`, `core/network/build.gradle.kts`

- [x] Write each build file from its `module.yaml`, keeping its `@android` and `@ios` dependencies in `androidMain` and `iosMain`, and `test-dependencies@android` as the `test-android` bundle in `androidHostTest`. `core/testing` sets `packageOfResClass = "ke.kotlinke.android254.core.testing.resources"`.
- [x] Check: `./gradlew :core:platform:testAndroidHostTest :core:testing:testAndroidHostTest :core:network:testAndroidHostTest` passes.
- [x] Commit: `chore(build): build core platform, testing and network with Gradle`

### Task 7: core/local and core/data on Gradle
**Serves:** R1, R2, R4, R5
**Files:** `core/local/build.gradle.kts`, `core/data/build.gradle.kts`, `core/local/schemas/`

- [x] `core/local` applies `kmp.library`, `koin`, `room` and `kotlin.serialization`; `core/data` applies `kmp.library`, `koin` and `kotlin.serialization`. Both add `sqlite-framework` and the `test-android` bundle to `androidHostTest`.
- [x] Commit the schema JSON Room writes to `core/local/schemas/` if it generates one.
- [x] Check: `./gradlew :core:local:testAndroidHostTest :core:data:testAndroidHostTest` passes, including the Room DAO tests.
- [x] Commit: `chore(build): build core local and data with Gradle`

### Task 8: Feature api modules and the first four impl modules
**Serves:** R1, R2, R4
**Files:** `feature/*/*-api/build.gradle.kts`, `feature/{events,home,jobs,community}/*-impl/build.gradle.kts`

- [x] Each of the nine `-api` build files is only `plugins { id("android254.feature.api") }`.
- [x] Each impl applies `android254.feature.impl` and lists only its own `-api`, other features' `-api` and libraries its `module.yaml` has that the convention doesn't add (e.g. paging). `home-impl`'s Compose resources keep their default package.
- [x] Check: `./gradlew :feature:events:events-impl:testAndroidHostTest :feature:home:home-impl:testAndroidHostTest :feature:jobs:jobs-impl:testAndroidHostTest :feature:community:community-impl:testAndroidHostTest` passes.
- [x] Commit: `chore(build): build feature api modules and four impl modules with Gradle`

### Task 9: Remaining feature impl modules
**Serves:** R1, R2, R4
**Files:** `feature/{notifications,people,profile,onboarding,talks}/*-impl/build.gradle.kts`

- [x] Same pattern as task 8 for `notifications-impl`, `people-impl`, `profile-impl`, `onboarding-impl` and `talks-impl`.
- [x] Check: `./gradlew :feature:notifications:notifications-impl:testAndroidHostTest :feature:people:people-impl:testAndroidHostTest :feature:profile:profile-impl:testAndroidHostTest :feature:onboarding:onboarding-impl:testAndroidHostTest :feature:talks:talks-impl:testAndroidHostTest` passes.
- [x] Commit: `chore(build): build remaining feature impl modules with Gradle`

### Task 10: shared and androidApp on Gradle
**Serves:** R1, R4, R5, R6
**Files:** `shared/build.gradle.kts`, `androidApp/build.gradle.kts`

- [x] `shared` applies `kmp.library`, `kmp.compose`, `koin` and `kotlin.serialization`; depends on every module `shared/module.yaml` lists; adds `material3-adaptive-navigation-suite`, `sentry-kotlin-multiplatform` and Compose hot reload's runtime API to `commonMain`, `posthog-android` and `kmpworkmanager` to `androidMain`, and `kmpworker-testing`, `koin-test` and the `test-android` bundle to `androidHostTest`. Declare the iOS framework: `binaries.framework { baseName = "Shared"; isStatic = true }` on both iOS targets.
- [x] `androidApp` applies `android254.android.application`, sets `namespace` and `applicationId` to `ke.kotlinke.android254`, `versionName = "0.1.0"`, `versionCode = 1`, and depends on `:shared`, `androidx-activity-compose`, `coil-network-ktor3`, `ktor-client-okhttp` and Compose UI tooling.
- [x] Check: `./gradlew :shared:testAndroidHostTest :androidApp:assembleDebug` passes (the Koin `verify()` test in `shared` is the cross-module check). Then `./gradlew testAndroidHostTest` passes, and its test count (sum of `testsuite` `tests` attributes under `*/build/test-results/`) is at least the baseline in the walkthrough.
- [x] Commit: `chore(build): build shared and the Android app with Gradle`

### Task 11: iOS app on Gradle
**Serves:** R6, NF2
**Files:** `iosApp/`, `shared/src/iosMain/kotlin/`

- [x] `git mv iosApp/src/ViewController.kt shared/src/iosMain/kotlin/ViewController.kt` (keep its package and function name).
- [x] Replace `iosApp/module.xcodeproj` with `iosApp/iosApp.xcodeproj`: one app target `iosApp` with `iosApp.swift`, `Info.plist`, `Assets.xcassets` (moved with `git mv` from `iosApp/src/` to `iosApp/iosApp/`) and the gitignored `iosApp/iosApp/supabase.properties` as a bundle resource; a "Compile Kotlin framework" run-script phase before Compile Sources running `cd "$SRCROOT/.." && ./gradlew :shared:embedAndSignAppleFrameworkForXcode`; `FRAMEWORK_SEARCH_PATHS` set to `$(SRCROOT)/../shared/build/xcode-frameworks/$(CONFIGURATION)/$(SDK_NAME)`; `OTHER_LDFLAGS` with `-framework Shared`; and Sentry Cocoa 9.29.2 (`https://github.com/getsentry/sentry-cocoa.git`, product `Sentry`) as a Swift package. Use the bundle ID from the current Xcode project.
- [x] Update `iosApp.swift` to `import Shared`, and update `scripts/supabase-key.sh`'s iOS path to `iosApp/iosApp/supabase.properties`. Update the iOS lines in `.gitignore` (drop `module.xcodeproj` and `KotlinMultiplatformLinkedPackage` entries, add `iosApp/iosApp.xcodeproj/xcuserdata`).
- [x] Check: `./gradlew :shared:tasks --all | grep linkDebugFrameworkIosSimulatorArm64` prints the task. Log the Xcode build and `./gradlew :shared:iosSimulatorArm64Test` as deferred in the walkthrough.
- [x] Commit: `chore(ios): build the iOS app from the shared framework with Gradle`

### Task 12: Remove Amper
**Serves:** R3

- [x] `git rm` `project.yaml`, every `module.yaml`, `kotlin` and `kotlin.bat`. Remove Amper-only `.gitignore` lines (`.kotlin` stays, Gradle's Kotlin daemon uses it); add `.gradle/` and `local.properties`.
- [x] Check: R3's `find` command prints nothing, and `./gradlew :androidApp:assembleDebug` still passes.
- [x] Commit: `chore(build): remove Amper`

### Task 13: Kover and scripts
**Serves:** R7
**Files:** `build-logic/convention/`, `build.gradle.kts`, `scripts/coverage.sh`, `scripts/coverage-badge.sh`, `scripts/feature-tests.sh`, `scripts/sentry-release-android.sh`, `scripts/check-release-backend.sh`, `scripts/firebase-key.sh`, `scripts/posthog-key.sh`, `scripts/screenshots.sh`

- [x] `android254.kmp.library` applies Kover. The root `build.gradle.kts` applies Kover, adds every module except `:core:ui`, `:androidApp` and `:feature:*:*-api` as `kover(project(...))`, and keeps whatever class excludes `scripts/coverage.sh` has today.
- [x] Rewrite `scripts/coverage.sh` to run `./gradlew koverXmlReport` (Android host tests) and read the line coverage percentage from `build/reports/kover/report.xml`, printing it in the same format as today so `scripts/coverage-badge.sh` keeps working. Remove the JaCoCo download and pin.
- [x] Point the other scripts at Gradle: `./gradlew :androidApp:assembleDebug` and `androidApp/build/outputs/apk/debug/androidApp-debug.apk` in `feature-tests.sh`; `./gradlew :androidApp:bundleRelease`, `androidApp/build/outputs/bundle/release/` and `androidApp/build/outputs/mapping/release/mapping.txt` in `sentry-release-android.sh`; `androidApp/src/main/assets/` in the key scripts and `check-release-backend.sh`; `./gradlew :androidApp:installDebug` in `screenshots.sh`'s message.
- [x] Check: `bash -n` on each changed script passes; `scripts/coverage.sh` prints a percentage; `grep -rn '\./kotlin\|build/tasks\|androidApp/assets' scripts` finds nothing. Record the old and new coverage numbers in the walkthrough.
- [x] Commit: `chore(build): switch coverage to Kover and point scripts at Gradle`

### Task 14: CI workflows on Gradle
**Serves:** R7
**Files:** `.github/workflows/ci.yml`, `.github/workflows/feature-tests.yml`, `.github/workflows/release.yml`, `.github/workflows/coverage.yml`

- [x] Each Gradle job sets up the recorded JDK with `actions/setup-java` and Gradle with `gradle/actions/setup-gradle`, and drops the `./kotlin` caching and the 25-minute retry wrapper.
- [x] `ci.yml`: tests with `./gradlew testAndroidHostTest`, builds with `./gradlew :androidApp:assembleDebug`, lint step unchanged. `feature-tests.yml`: `./gradlew :androidApp:assembleDebug`. `release.yml`: `./gradlew :androidApp:bundleRelease` in both build steps, and the AAB path and artifact glob `androidApp/build/outputs/bundle/release/*.aab`. `coverage.yml`: runs `scripts/coverage.sh` as before.
- [x] Check: `grep -rn '\./kotlin\|build/tasks' .github` finds nothing; `actionlint` passes if installed. CI itself is checked on the PR in task 16.
- [x] Commit: `ci: build, test and release with Gradle`

### Task 15: Docs and skills
**Serves:** R8
**Files:** `docs/architecture.md`, `README.md`, `CONTRIBUTING.md`, `docs/preferences.md`, `docs/screenshots.md`, `docs/roadmap.md`, `docs/track-1-member-journey.md`, `core/*/README.md`, `.claude/skills/run-on-device/SKILL.md`, `.claude/skills/device-screenshots/SKILL.md`

- [x] `docs/architecture.md`: Stack row "Build" → Gradle with `build-logic` conventions and the catalog at `gradle/libs.versions.toml`; the Source sets paragraph → the standard layout; Build and test commands → `./gradlew` equivalents (`testAndroidHostTest`, `:<path>:testAndroidHostTest`, `:androidApp:installDebug`); the Koin `moduleId` note → set by `android254.koin`. Add a Decision dated 2026-12-19: moved from Amper to Gradle, with the reasons from #248 and the tradeoffs from this phase's `design.md`. Mark the coverage, Compose UI tests on hold and Firebase-in-code Decisions as "superseded in part by the Gradle move" without rewriting them.
- [x] `docs/preferences.md` → "Quiet builds" and "Narrowest command": `./gradlew` instead of `./kotlin`, e.g. `./gradlew :core:domain:testAndroidHostTest`.
- [x] Replace `./kotlin` commands and Amper file names in the other listed files. In `run-on-device`, `./kotlin run -m androidApp -d <serial>` becomes `./gradlew :androidApp:installDebug` with `ANDROID_SERIAL=<serial>` plus an `adb shell am start` line; keep the skill's rules about the backend files and update their paths.
- [x] Check: R8's `grep` finds only historical Decision entries.
- [x] Commit: `docs: describe the Gradle build`

### Task 16: Final checks
**Serves:** R1–R8, NF1, NF3

- [ ] Run `./gradlew :androidApp:assembleDebug :androidApp:bundleRelease testAndroidHostTest` and `scripts/lint.sh` (after `scripts/lint.sh --format` if needed; ktlint now also sees the `.gradle.kts` files). All pass.
- [ ] Check the debug APK with `aapt2 dump badging` (or `apkanalyzer`) for package `ke.kotlinke.android254`, minSdk 26 and versionName `0.1.0`.
- [ ] Run `./gradlew :androidApp:assembleDebug` a second time and confirm "Configuration cache entry reused" (NF1).
- [ ] Run `android preview render --help` from the repo root, or the command the `android-cli` skill gives for detecting the project, and confirm it detects a Gradle build (NF3).
- [ ] If phase 30 has merged to `main`, rebase, move its new files to the standard layout and turn its `module.yaml` into a `build.gradle.kts`; then rerun the first step.
- [ ] Rewrite the walkthrough's "Current state", "How to verify" (including the deferred iOS commands) and "Deviations from spec".
- [ ] Commit: `chore(build): final Gradle migration checks` (only if files changed)
