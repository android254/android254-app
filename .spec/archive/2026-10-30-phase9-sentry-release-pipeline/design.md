# Phase 9: Design

### Sentry KMP SDK in shared, one project for both platforms
**Decision:** `io.sentry:sentry-kotlin-multiplatform` 0.29.0 is initialised from `shared` through `initSentry()`. Android and iOS both report to `org-5n/android-254`, and events are told apart by OS.
**Why:** the user chose shared KMP coverage and a single project named for the app (2026-10-30).
**Tradeoff:** iOS depends on linking sentry-cocoa through the Kotlin Toolchain's `swiftPackage`, which is still unverified (R6).

### Manual mapping upload instead of the Sentry Gradle plugin
**Decision:** the ProGuard UUID asset and the `sentry-cli` mapping upload are done by `scripts/sentry-release-android.sh`.
**Why:** the project builds with the Kotlin Toolchain, not Gradle, so the plugin can't run.
**Tradeoff:** the script has to keep the UUID and the build matched. It is split into prepare and upload so CI builds only once (R2).

### PII off
**Decision:** `sendDefaultPii = false`.
**Why:** the user chose it until the privacy policy (due for store submission) says otherwise.
**Tradeoff:** Sentry still derives a coarse location from the connection IP unless "Prevent Storing of IP Addresses" is turned on in project settings.
