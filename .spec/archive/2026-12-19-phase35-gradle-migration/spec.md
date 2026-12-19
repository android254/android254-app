# Phase 35: Specification

## Requirements

### R1. Gradle builds the project
- A Gradle wrapper (`gradlew`, `gradlew.bat`, `gradle/wrapper/`), `settings.gradle.kts` that includes all 28 Gradle modules (every `project.yaml` module except `iosApp`), a root `build.gradle.kts` and `gradle.properties`.
- `androidApp` builds debug and release. The release build runs R8 with `androidApp/proguard-rules.pro`.
- The app keeps applicationId and namespace `ke.kotlinke.android254`, minSdk 26, versionName `0.1.0`, versionCode 1, and bundles the gitignored assets (`supabase.properties`, `firebase.properties`, `posthog.properties`, `sentry-debug-meta.properties`) when they exist.
- **Check:** `./gradlew :androidApp:assembleDebug :androidApp:bundleRelease` passes. `aapt2 dump badging` (or `apkanalyzer manifest print`) on the debug APK shows the package, minSdk and versionName above.

### R2. Convention plugins and grouped dependencies
- `build-logic/convention` is an included build with the plugins listed in `design.md`, registered by ID in its own `build.gradle.kts`.
- `libs.versions.toml` has `[plugins]` for every Gradle plugin used and `[bundles]` for the groups the conventions add.
- A module's `build.gradle.kts` applies conventions by ID and lists only dependencies its convention doesn't add. No build file outside `build-logic` and the catalog names a version.
- A `-api` feature module's build file is the plugin block and nothing else. An `-impl` module's lists only its own `-api`, other features' `-api` and libraries specific to it.
- **Check:** `grep -rnE '"[0-9]+\.[0-9]+' --include=build.gradle.kts .` (outside `build-logic`) finds nothing. Read `feature/talks/talks-api/build.gradle.kts` and `feature/talks/talks-impl/build.gradle.kts`.

### R3. Standard source layout and no Amper left
- Every module uses the folders in `design.md` → "Standard Gradle KMP source layout". File history is kept (`git mv`).
- `project.yaml`, every `module.yaml`, `kotlin`, `kotlin.bat`, `iosApp/module.xcodeproj` and Amper's `.gitignore` entries are gone.
- **Check:** `find . -path ./build -prune -o \( -name module.yaml -o -name project.yaml -o -name 'src@*' -o -name 'test@*' -o -name kotlin.bat \) -print` prints nothing. `git log --follow` on a moved file (e.g. `core/ui/src/commonMain/kotlin/mvi/Android254ViewModel.kt`) shows its Amper-era commits.

### R4. Tests keep running
- Every common and Android test that `./kotlin test -p android` ran runs under `./gradlew testAndroidHostTest`, including Robolectric, Room and Koin `verify()` tests.
- iOS test source sets compile into `iosTest` (run deferred, see NF2).
- **Check:** `./gradlew testAndroidHostTest` passes. The test count from the Gradle reports is at least the count recorded from `./kotlin test -p android` before the move (task 1 records it in the walkthrough).

### R5. Build behaviour carried over
- The Koin compiler plugin runs in every module that used it, with `moduleId` equal to its Gradle path.
- Room's KSP runs for `android`, `iosArm64` and `iosSimulatorArm64` in `core/local`, and the database's `expect object` constructor still resolves.
- kotlinx.serialization is applied where `module.yaml` enabled it.
- Compose resources keep their packages: `ke.kotlinke.android254.core.ui.resources` (public accessors) and `ke.kotlinke.android254.core.testing.resources`, and default packages elsewhere.
- **Check:** `./gradlew :androidApp:assembleDebug` passes (it fails on a duplicate Koin hints class if two `moduleId`s match). `./gradlew :core:local:testAndroidHostTest` passes. `Res` imports compile unchanged.

### R6. iOS app on Gradle
- `shared` exports a static `Shared` framework for `iosArm64` and `iosSimulatorArm64`, holding what `iosApp/src/ViewController.kt` held.
- `iosApp` is an Xcode project whose build phase runs `./gradlew :shared:embedAndSignAppleFrameworkForXcode`, with Sentry Cocoa 9.29.2 as a Swift package and `supabase.properties` bundled from where `scripts/supabase-key.sh` writes it.
- **Check:** deferred (NF2). The reviewer reads `iosApp/iosApp.xcodeproj/project.pbxproj` for the build phase and package, and `./gradlew :shared:tasks --all` lists `linkDebugFrameworkIosSimulatorArm64`.

### R7. Scripts and CI on Gradle
- `ci.yml`, `feature-tests.yml`, `release.yml` and `coverage.yml` use `gradle/actions/setup-gradle` with caching, and run the Gradle equivalents of today's steps.
- `scripts/coverage.sh` and `scripts/coverage-badge.sh` use Kover's XML report. `core/ui` is excluded.
- `scripts/feature-tests.sh`, `scripts/sentry-release-android.sh`, `scripts/check-release-backend.sh`, `scripts/supabase-key.sh`, `scripts/firebase-key.sh`, `scripts/posthog-key.sh` and `scripts/screenshots.sh` use Gradle commands and the new output and asset paths.
- **Check:** CI on the phase PR is green. `scripts/coverage.sh` prints a percentage. `bash -n` passes for every changed script. `grep -rn '\./kotlin\|build/tasks' scripts .github` finds nothing.

### R8. Docs, skills and the decision
- `docs/architecture.md`: Stack, Source sets, Build and test commands and the Amper-specific Decisions updated, and a new Decision recording the migration and its reasons.
- `README.md`, `CONTRIBUTING.md`, `docs/preferences.md`, `docs/screenshots.md`, `docs/roadmap.md`, `docs/track-1-member-journey.md`, `core/*/README.md` and `.claude/skills/{run-on-device,device-screenshots}/SKILL.md` name Gradle commands.
- **Check:** `grep -rn '\./kotlin\|module\.yaml\|project\.yaml\|Kotlin Toolchain' README.md CONTRIBUTING.md docs .claude core --include=*.md` finds only the historical Decision entries. The PR says `Closes #248`.

## Non-Functional Requirements

- **NF1. Build speed:** Gradle configuration cache and build cache are on in `gradle.properties`. Checked by a second `./gradlew :androidApp:assembleDebug` printing "Configuration cache entry reused".
- **NF2. iOS deferred:** Xcode isn't installed. iOS compile, tests and the Xcode build are listed in the walkthrough as deferred, with the commands to run (`./gradlew :shared:iosSimulatorArm64Test`, an Xcode build of `iosApp`).
- **NF3. Unblocked tooling:** `android preview render` detects the project as a Gradle build. Checked once in the final task; rendering a preview isn't required.
