# Phase 35: Design

### Migrate from Amper to Gradle
**Decision:** Replace the Amper build with Gradle in one phase (#248's answer is "migrate").
**Why:** Screenshot tests, Compose UI tests that read string resources, `android preview render`, product flavours (#249), google-services and Kover all need Gradle, and Amper 0.13.0 has none of them.
**Tradeoff:** A large one-off diff that touches every module. Mitigated by doing it on one branch with one PR, so `main` stays green throughout.

### Convention plugins plus catalog bundles
**Decision:** A `build-logic/` included build (Now in Android style) holds convention plugins: `android254.kmp.library`, `android254.kmp.compose`, `android254.kotlin.serialization`, `android254.koin`, `android254.room`, `android254.feature.api`, `android254.feature.impl` and `android254.android.application`. They apply plugins, set targets, namespaces and toolchains, and add each group's shared dependencies. The catalog gets `[plugins]` and `[bundles]` (e.g. `compose`, `koin-compose`, `lifecycle-compose`, `test-common`, `test-android`). Build files carry no versions.
**Why:** 29 modules repeat the same targets, Compose, Koin and test setup. Now in Android is the project's default reference.
**Tradeoff:** One more place to look when a module behaves oddly. Each convention plugin is small and does one job, and `feature.impl` is composed from the others.

### Standard Gradle KMP source layout
**Decision:** Move every module from Amper's folders to Gradle's defaults: `src/` → `src/commonMain/kotlin`, `src@android/` → `src/androidMain/kotlin`, `src@ios/` → `src/iosMain/kotlin`, `test/` → `src/commonTest/kotlin`, `test@android/` → `src/androidHostTest/kotlin`, `test@ios/` → `src/iosTest/kotlin`, `composeResources/` → `src/commonMain/composeResources`. `androidApp` uses `src/main/{kotlin,res,assets}` and `src/main/AndroidManifest.xml`. Moves use `git mv`.
**Why:** Screenshot testing, preview rendering and IDE templates expect it, and no `srcDir` overrides are needed.
**Tradeoff:** Every file path changes, so open branches (phase 30) need a rebase that moves their new files.

### Android KMP library plugin
**Decision:** Library modules use `com.android.kotlin.multiplatform.library`, not `com.android.library`. Host tests are enabled with Android resources included, for Robolectric.
**Why:** It's the AGP 9 way to build KMP libraries; `com.android.library` with KMP is deprecated.
**Tradeoff:** Libraries have no build variants, and the host test task is `testAndroidHostTest`. Flavours (#249) live in `androidApp`, so this doesn't block them.

### Keep today's versions
**Decision:** Pin Kotlin, Compose Multiplatform, KSP, AGP and the JVM toolchain to what Amper 0.13.0 resolves today (`./kotlin show settings` showed Kotlin 2.4.20 and Compose 1.12.1). Library versions don't change.
**Why:** A failure is then the migration's, not an upgrade's.
**Tradeoff:** Upgrades wait for a later phase.

### Namespaces and Koin module IDs from the project path
**Decision:** `android254.kmp.library` sets the Android namespace to `ke.kotlinke.android254.` plus the Gradle path with dots, and the dashes removed (`:feature:talks:talks-impl` → `ke.kotlinke.android254.feature.talks.talksimpl`). `android254.koin` sets the compiler plugin's `moduleId` to the Gradle path (`:feature:talks:talks-impl`), the same value each `module.yaml` sets now. Compose resource packages keep their `module.yaml` values (`core.ui.resources` public, `core.testing.resources`).
**Why:** No module has to repeat it, and the Koin IDs stay unique, which the plugin's cross-module check needs.
**Tradeoff:** Android namespaces may differ from what Amper generated. No code imports a library `R` class, so nothing reads them.

### iOS app through the shared framework
**Decision:** `shared` builds a static `Shared` framework for `iosArm64` and `iosSimulatorArm64`. `iosApp/src/ViewController.kt` moves to `shared/src/iosMain/kotlin`. `iosApp` becomes a plain Xcode project whose build phase runs `./gradlew :shared:embedAndSignAppleFrameworkForXcode`, and Sentry Cocoa 9.29.2 is added as a Swift package in the Xcode project.
**Why:** It's the standard KMP iOS setup, and Gradle has no `ios/app` product.
**Tradeoff:** Xcode isn't installed, so the iOS build is unverified in this phase and logged as deferred.

### Kover for coverage
**Decision:** Kover, applied by the convention plugins and merged at the root, replaces the pinned JaCoCo agent. `scripts/coverage.sh` and the badge read Kover's XML report. `core/ui` stays excluded, `core/testing` stays included.
**Why:** It's Gradle-native, so the custom agent wiring and its separate report step go away.
**Tradeoff:** The percentage may shift a little because Kover counts differently. The PR states the before and after numbers.
