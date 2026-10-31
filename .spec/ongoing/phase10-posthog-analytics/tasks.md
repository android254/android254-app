# Phase 10: Tasks

```
0. PostHog project key from the user
1. Analytics interface and recording fake
   ├─> 2. Screen tracker in the shell
   └─> 3. Koin binding with a no-op default
         ├─> 4. PostHog on Android            (needs 0)
         │     └─> 6. Verify Android events     (needs the user's phone)
         └─> 5. PostHog on iOS                (needs 0 and Xcode)
               └─> 7. Verify iOS events         (needs the user's go-ahead for the simulator)
```

---

### Task 0: PostHog project key
**Serves:** R2, R3
**Files:** none

- [ ] Ask the user for the PostHog US project API key (`phc_…`; it's public, like a DSN) and record it in this phase's walkthrough for Tasks 4 and 5. Don't start Task 4 or 5 without it.
- [ ] Check: the walkthrough has the key and the host `https://us.i.posthog.com`.
- [ ] Commit: none (it goes in with Task 4's walkthrough update).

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

- [ ] Add `fun screenName(key: NavKey): String`, which returns a stable name per destination (for example the tab or key's route name), not `key::class.simpleName`, which R8 obfuscates. Put the names next to the keys in `AppKeys.kt` if that fits the existing structure.
- [ ] Add `class ScreenTracker(private val analytics: Analytics)` with `fun onVisible(key: NavKey)`, which calls `analytics.screen(screenName(key))` only when the name differs from the last one tracked.
- [ ] Call `ScreenTracker.onVisible` from the shell whenever the top visible key changes, using `LaunchedEffect` keyed on that key, and get `Analytics` with `koinInject()`.
- [ ] Test with `RecordingAnalytics`: feeding Home, Home, Events, Home records the screens `["Home", "Events", "Home"]` (use the real placeholder keys' names).
- [ ] Check: `./kotlin test -p android`.
- [ ] Commit: `feat: track screen views from the navigation shell`

### Task 3: Koin binding with a no-op default
**Serves:** R5
**Files:** `shared/src/di/AppModule.kt`, `shared/src/analytics/NoOpAnalytics.kt`, `shared/test/di/AnalyticsModuleTest.kt`

- [ ] Add `object NoOpAnalytics : Analytics` and bind `single<Analytics> { NoOpAnalytics }` in `appModule`, so the app runs before a platform implementation is supplied.
- [ ] Let platforms override it: `initKoin(platformModules: List<Module> = emptyList())` adds the given modules after `appModule`, so a later `single<Analytics>` wins (check that Koin override behaviour is allowed, or use `allowOverride`).
- [ ] Test: starting Koin with `appModule` plus a module binding `RecordingAnalytics` resolves `RecordingAnalytics`; with `appModule` alone, it resolves `NoOpAnalytics`. Stop Koin after each test.
- [ ] Check: `./kotlin test -p android`.
- [ ] Commit: `feat: bind Analytics in Koin`

### Task 4: PostHog on Android
**Serves:** R2, NF1
**Files:** `libs.versions.toml`, `shared/module.yaml`, `shared/src@android/analytics/PostHogAnalytics.kt`, `androidApp/src/MainActivity.kt`, `docs/architecture.md`

- [ ] Add the current `com.posthog:posthog-android` version to the catalog, and add it under `dependencies@android` in `shared/module.yaml`. Check the version on Maven Central and the setup on posthog.com/docs/libraries/android.
- [ ] Add `initPostHog(context, isDebug)`, which calls `PostHogAndroid.setup` with the Task 0 key, host `https://us.i.posthog.com`, `personProfiles = IDENTIFIED_ONLY`, and registers the super property `environment` (`development` or `production`). Add `class PostHogAnalytics : Analytics`, which forwards to `PostHog.capture` and `PostHog.screen`.
- [ ] In `MainActivity.onCreate`, call `initPostHog(applicationContext, isDebug)` after `initSentry` and before `initKoin`, and pass `module { single<Analytics> { PostHogAnalytics() } }` to `initKoin`.
- [ ] Add an "Analytics" section to `docs/architecture.md`: the interface, platform implementations, host, environment property, and no person profiles before sign-in.
- [ ] Check: `./kotlin build -m androidApp -p android`; `scripts/lint.sh`.
- [ ] Commit: `feat: send analytics to PostHog on Android`

### Task 5: PostHog on iOS
**Serves:** R3, NF1
**Files:** `shared/module.yaml`, `shared/src@ios/analytics/PostHogAnalytics.kt`, `iosApp/src/ViewController.kt`, `docs/architecture.md`

- [ ] Add posthog-ios under `dependencies@ios` as a `swiftPackage` (current version from github.com/PostHog/posthog-ios), the same way sentry-cocoa is declared.
- [ ] Add the iOS `initPostHog(isDebug)` and `PostHogAnalytics` with the same config as Android (key, host, identified-only profiles, `environment` super property). Wire it in `viewController()` the way Task 4 does on Android.
- [ ] Update the "Analytics" section's iOS line.
- [ ] Check: `export DEVELOPER_DIR=/Applications/Xcode.app/Contents/Developer`; `./kotlin build -m shared -p iosSimulatorArm64`. If Xcode is still missing, stop and report BLOCKED.
- [ ] Commit: `feat(ios): send analytics to PostHog on iOS`

### Task 6: Verify Android events
**Serves:** R2, R4, NF2
**Files:** `androidApp/src/MainActivity.kt` (temporary only)

- [ ] With the user's go-ahead, add a TEMP `analytics.track("posthog_test", mapOf("source" to "setup"))` at startup and run `./kotlin run -m androidApp -p android -d <serial>`. Switch between two tabs on the phone.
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
