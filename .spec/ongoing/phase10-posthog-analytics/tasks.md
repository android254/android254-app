# Phase 10: Tasks

```
0. PostHog key as a build secret (the user)
1. Analytics interface and recording fake
   └─> 3. Koin binding with a no-op default
         ├─> 2. Screen tracker in the shell
         ├─> 4. PostHog on Android            (needs 8)
         │     └─> 6. Verify Android events     (needs 0 and the user's phone)
         └─> 5. PostHog on iOS                (needs 8 and Xcode)
               └─> 7. Verify iOS events         (needs 0 and the user's go-ahead for the simulator)
8. PostHog key at build time
```

---

### Task 0: PostHog key as a build secret
**Serves:** R6
**Files:** none

- [x] The user adds the PostHog US project API key (`phc_…`) as the GitHub Actions secret `POSTHOG_API_KEY`, and exports `POSTHOG_API_KEY` in their local shell for test runs. The key never goes in chat, the walkthrough, or git. Don't start Task 6 or 7 without it.
- [x] Check: the user confirms both. The walkthrough records that it's done, not the key.
- [x] Commit: none.

### Task 1: Analytics interface and recording fake
**Serves:** R1
**Files:** `core/domain/src/analytics/Analytics.kt`, `shared/test/analytics/RecordingAnalytics.kt`, `shared/test/analytics/RecordingAnalyticsTest.kt`, `core/domain/README.md`

- [x] Add `interface Analytics` in package `ke.kotlinke.android254.core.domain.analytics`, matching the existing `core/domain` package naming. It has `fun track(event: String, properties: Map<String, Any> = emptyMap())` and `fun screen(name: String, properties: Map<String, Any> = emptyMap())`, with KDoc saying properties must not hold personal data.
- [x] Add `class RecordingAnalytics : Analytics` in `shared/test`, recording each call as a `sealed interface Call { data class Track(...); data class Screen(...) }` in a `calls: List<Call>`.
- [x] Test: tracking `"a"` then screening `"Home"` leaves `calls == listOf(Call.Track("a", emptyMap()), Call.Screen("Home", emptyMap()))`.
- [x] Mention `analytics` in `core/domain/README.md` if it lists packages.
- [x] Check: `./kotlin test -p android`.
- [x] Commit: `feat(domain): add Analytics interface`

### Task 2: Screen tracker in the shell
**Serves:** R4
**Files:** `shared/src/analytics/ScreenTracker.kt`, `shared/src/navigation/AppNavigation.kt` (or `AppShell.kt`, wherever the visible key is known), `shared/test/analytics/ScreenTrackerTest.kt`

- [x] Add `fun screenName(key: NavKey): String`, which returns a stable name per destination (for example the tab or key's route name), not `key::class.simpleName`, which R8 obfuscates. Put the names next to the keys in `AppKeys.kt` if that fits the existing structure.
- [x] Add `class ScreenTracker(private val analytics: Analytics)` with `fun onVisible(key: NavKey)`, which calls `analytics.screen(screenName(key))` only when the name differs from the last one tracked.
- [x] Call `ScreenTracker.onVisible` from the shell whenever the top visible key changes, using `LaunchedEffect` keyed on that key, and get `Analytics` with `koinInject()`.
- [x] Test with `RecordingAnalytics`: feeding Home, Home, Events, Home records the screens `["Home", "Events", "Home"]` (use the real placeholder keys' names).
- [x] Check: `./kotlin test -p android`.
- [x] Commit: `feat: track screen views from the navigation shell`

### Task 3: Koin binding with a no-op default
**Serves:** R5
**Files:** `shared/src/di/AppModule.kt`, `shared/src/analytics/NoOpAnalytics.kt`, `shared/test/di/AnalyticsModuleTest.kt`

- [x] Add `object NoOpAnalytics : Analytics` and bind `single<Analytics> { NoOpAnalytics }` in `appModule`, so the app runs before a platform implementation is supplied.
- [x] Let platforms override it: `initKoin(platformModules: List<Module> = emptyList())` adds the given modules after `appModule`, so a later `single<Analytics>` wins (check that Koin override behaviour is allowed, or use `allowOverride`).
- [x] Test: starting Koin with `appModule` plus a module binding `RecordingAnalytics` resolves `RecordingAnalytics`; with `appModule` alone, it resolves `NoOpAnalytics`. Stop Koin after each test.
- [x] Check: `./kotlin test -p android`.
- [x] Commit: `feat: bind Analytics in Koin`

### Task 4: PostHog on Android
**Serves:** R2, R6, NF1
**Files:** `libs.versions.toml` (edit), `shared/module.yaml` (edit), `shared/src@android/analytics/PostHogAnalytics.kt` (new), `androidApp/src/MainActivity.kt` (edit), `docs/architecture.md` (edit)
**Pattern:** `shared/src/monitoring/Sentry.kt`

- [ ] Add the current `com.posthog:posthog-android` version to the catalog, and add it under `dependencies@android` in `shared/module.yaml`. Check the version on Maven Central and the setup on posthog.com/docs/libraries/android.
- [ ] Add `initPostHog(context, isDebug): Boolean`. It reads `posthog.properties` from `context.assets` (null if the asset is missing) and passes the text to `posthogApiKey` (Task 8). With no key, it returns `false` without setting up PostHog. Otherwise it calls `PostHogAndroid.setup` with the key, host `https://us.i.posthog.com` and `personProfiles = IDENTIFIED_ONLY`, registers the super property `environment` (`development` or `production`), and returns `true`. Never log the key.
- [ ] Add `class PostHogAnalytics : Analytics`, which forwards to `PostHog.capture` and `PostHog.screen`.
- [ ] In `MainActivity.onCreate`, call `initPostHog(applicationContext, isDebug)` after `initSentry` and before `initKoin`. Pass `module { single<Analytics> { PostHogAnalytics() } }` to `initKoin` only when it returned `true`; otherwise call `initKoin()` so `NoOpAnalytics` stays bound.
- [ ] Add an "Analytics" section to `docs/architecture.md`: the interface, platform implementations, host, environment property, no person profiles before sign-in, and the key from `POSTHOG_API_KEY` through `scripts/posthog-key.sh` (no key → no-op; the release workflow requires the secret).
- [ ] Check: with `POSTHOG_API_KEY` unset, `./kotlin build -m androidApp -p android`; `scripts/lint.sh`.
- [ ] Commit: `feat: send analytics to PostHog on Android`

### Task 5: PostHog on iOS
**Serves:** R3, R6, NF1
**Files:** `shared/module.yaml` (edit), `shared/src@ios/analytics/PostHogAnalytics.kt` (new), `iosApp/src/ViewController.kt` (edit), `scripts/posthog-key.sh` (edit), `.gitignore` (edit), `docs/architecture.md` (edit)
**Pattern:** `shared/src@android/analytics/PostHogAnalytics.kt`

- [ ] Add posthog-ios under `dependencies@ios` as a `swiftPackage` (current version from github.com/PostHog/posthog-ios), the same way sentry-cocoa is declared.
- [ ] Extend `scripts/posthog-key.sh` to also write the key into a gitignored file bundled into the iOS app, in the same `posthog.apiKey=<key>` format. Find how the Kotlin Toolchain bundles iOS resources; don't write the key into the committed `iosApp/src/Info.plist`. If there's no way to bundle the file, stop and report BLOCKED.
- [ ] Add the iOS `initPostHog(isDebug): Boolean` and `PostHogAnalytics` with the same behaviour as Android: read the bundled file through `posthogApiKey`; no key → `false`, nothing set up; otherwise key, host, identified-only profiles, `environment` super property. Wire it in `viewController()` the way Task 4 does on Android.
- [ ] Update the "Analytics" section's iOS line.
- [ ] Check: `export DEVELOPER_DIR=/Applications/Xcode.app/Contents/Developer`; `./kotlin build -m shared -p iosSimulatorArm64`. If Xcode is still missing, stop and report BLOCKED.
- [ ] Commit: `feat(ios): send analytics to PostHog on iOS`

### Task 6: Verify Android events
**Serves:** R2, R4, R6, NF2
**Files:** `androidApp/src/MainActivity.kt` (temporary only)

- [ ] With the user's go-ahead and `POSTHOG_API_KEY` exported (Task 0), run `scripts/posthog-key.sh`, add a TEMP `analytics.track("posthog_test", mapOf("source" to "setup"))` at startup and run `./kotlin run -m androidApp -p android -d <serial>`. Switch between two tabs on the phone.
- [ ] The user confirms in PostHog Activity: `posthog_test` and `$screen` events with `environment: development`.
- [ ] Remove the TEMP call.
- [ ] Check: the user's confirmation, recorded in the walkthrough.
- [ ] Commit: none, unless a fix was needed: `fix: <what was fixed>`

### Task 7: Verify iOS events
**Serves:** R3, R4, NF2
**Files:** `iosApp/src/ViewController.kt` (temporary only)

- [ ] With the user's go-ahead for the simulator, repeat Task 6 on iOS with `./kotlin run -m iosApp`.
- [ ] The user confirms in PostHog Activity, then remove the TEMP call.
- [ ] Check: the user's confirmation, recorded in the walkthrough.
- [ ] Commit: none, unless a fix was needed: `fix: <what was fixed>`

### Task 8: PostHog key at build time
**Serves:** R6
**Files:** `scripts/posthog-key.sh` (new), `.gitignore` (edit), `shared/src/analytics/PostHogKey.kt` (new), `shared/test/analytics/PostHogKeyTest.kt` (new), `.github/workflows/release.yml` (edit), `CONTRIBUTING.md` (edit)
**Pattern:** `scripts/sentry-release-android.sh`

- [ ] Add `scripts/posthog-key.sh`: when `POSTHOG_API_KEY` is set and non-empty, it writes `androidApp/assets/posthog.properties` containing `posthog.apiKey=<key>` (creating `androidApp/assets/` if needed); when it's unset or empty, it deletes that file. It never prints the key. Make it executable.
- [ ] Add `androidApp/assets/posthog.properties` to `.gitignore`, next to the Sentry asset entry.
- [ ] Add `fun posthogApiKey(properties: String?): String?` in package `ke.kotlinke.android254.analytics`. It returns the trimmed value of the `posthog.apiKey` line, or `null` when the input is null or the line is missing or blank.
- [ ] Test in `PostHogKeyTest`: `"posthog.apiKey=phc_abc"` → `"phc_abc"`; a value with surrounding spaces → trimmed; `null`, `""`, `"other=x"` and `"posthog.apiKey="` → `null`.
- [ ] In `.github/workflows/release.yml`, before "Build release bundle (to produce the R8 mapping)", add a step with `POSTHOG_API_KEY: ${{ secrets.POSTHOG_API_KEY }}` that fails if it's empty and otherwise runs `scripts/posthog-key.sh`.
- [ ] Add a "Secrets" section to `CONTRIBUTING.md`, after "Setup", for maintainers. For each secret (`POSTHOG_API_KEY`, and `SENTRY_AUTH_TOKEN` as described in `docs/architecture.md` "Crash reporting"), say what it is, where it lives (GitHub repo Settings → Secrets and variables → Actions), which workflow step uses it, and how to rotate it (PostHog: Project settings → Project API key → rotate, then update the secret; Sentry: create a new org auth token, update the secret, revoke the old one). Add the local steps: `export POSTHOG_API_KEY=…` then `scripts/posthog-key.sh` to send events from a local build, and run it again with the key unset to stop. Say that contributors need neither secret (builds without the key send no analytics), and that secrets never go in commits, issues, PRs, chat or logs.
- [ ] Check: `./kotlin test -p android`. Then `POSTHOG_API_KEY=phc_test scripts/posthog-key.sh && git status --porcelain` prints nothing, and `env -u POSTHOG_API_KEY scripts/posthog-key.sh` removes the file.
- [ ] Commit: `chore: supply the PostHog key at build time`
