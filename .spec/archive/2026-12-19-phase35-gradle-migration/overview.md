# Phase 35: Gradle Migration

## Goal

Move the build from Amper (`./kotlin`, `project.yaml`, `module.yaml`) to Gradle, with the build configuration and the dependencies that modules share grouped in convention plugins and catalog bundles. This settles #248: screenshot tests, Compose UI tests that read string resources, `android preview render`, product flavours (#249), the google-services plugin and Kover all need Gradle.

## What This Phase Delivers

- A Gradle build (`./gradlew`) for all 29 modules, with the Android app building debug and release (R8) as it does today.
- A `build-logic/` included build with convention plugins (`android254.kmp.library`, `.kmp.compose`, `.kotlin.serialization`, `.koin`, `.room`, `.feature.api`, `.feature.impl`, `.android.application`). Each module's `build.gradle.kts` lists only what is unique to it.
- `libs.versions.toml` with `[plugins]` and `[bundles]` (Compose, Koin, lifecycle, testing), and no versions in build files.
- Every module in the standard Gradle KMP layout (`src/commonMain/kotlin`, `src/androidMain`, `src/iosMain`, `src/commonTest`, `src/androidHostTest`, `src/iosTest`, `src/commonMain/composeResources`).
- The iOS app as a plain Xcode project that builds the `shared` framework through Gradle.
- Coverage on Kover instead of the pinned JaCoCo agent.
- CI, release, coverage and feature-test workflows, the scripts, the docs and the agent skills all on Gradle, with no Amper files left.

## Out of Scope

- Using what Gradle unlocks: screenshot tests, Compose UI tests, product flavours and the `.staging` app (#249), the google-services plugin, the Sentry Gradle plugin. Each gets its own phase.
- Version upgrades. Kotlin, Compose Multiplatform, KSP and the libraries stay on the versions Amper 0.13.0 uses today.
- Converting `shared` and `core/navigation` Koin modules to the constructor-reference style (already deferred in the preferences doc).
- Running the iOS build and tests: Xcode isn't installed, so iOS checks are written down and deferred.
- Phase 30 (check-in scanner) runs in parallel on its own branch. Whichever merges second ports the other's build changes.

## Success Criteria

- `./gradlew :androidApp:assembleDebug` and `./gradlew :androidApp:bundleRelease` pass, and the debug APK has applicationId `ke.kotlinke.android254`, minSdk 26, versionName `0.1.0`.
- `./gradlew testAndroidHostTest` passes, with at least as many tests as `./kotlin test -p android` ran before the move.
- `scripts/lint.sh` passes.
- `find . -name module.yaml -o -name project.yaml -o -name 'src@*' -o -name kotlin.bat` (outside `build/`) finds nothing.
- CI on the phase PR is green, on the Gradle workflows.
- `android preview render` detects the project (it rejected the Amper build).
- `docs/architecture.md` records the decision, and #248 is closed by the PR.

## Related Docs

- `docs/architecture.md`: Stack, Modules, Build and test commands, and the Decisions on Koin `moduleId`, coverage, Compose UI tests on hold and Firebase in code.
- `docs/preferences.md`: Quiet builds and Narrowest command name `./kotlin` commands that change here.
- Issues #248 (this decision) and #249 (flavours, next).
