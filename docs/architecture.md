# Architecture

- **Plan and module layout:** [docs/roadmap.md](roadmap.md) is the source of truth for phases, the module layout and its dependency rules, the data flow, risks and working agreements.
- **Product, navigation (IA), design system and copy rules:** [README.md](../README.md), with Figma as the design source.
- This doc holds the technical summary agents need while coding.

## What it is

Android254 is a Kotlin Multiplatform app (Android + iOS) for Kenya's Kotlin & Android community. The MVP targets the Sat 23 Jan 2027 meetup. The code is at template stage and is being built phase by phase.

## Stack

| Concern | Choice |
|---|---|
| UI | Compose Multiplatform (Material 3, resources, hot reload) |
| Build | **Kotlin Toolchain** (`project.yaml`, `module.yaml`), not Gradle. Wrapper `./kotlin`. Versions in `libs.versions.toml`, used as `$libs.<alias>` |
| DI | **Koin** (compiler plugin via `settings.kotlin.compilerPlugins`, DSL modules, no annotations) |
| Navigation | **Navigation 3** (JetBrains multiplatform) |
| State | **MVI** with multiplatform `ViewModel` (`org.jetbrains.androidx.lifecycle`) |
| Network | **Ktor** (OkHttp engine on Android, Darwin on iOS) + kotlinx.serialization |
| Local data | **Room (KMP)** with the bundled SQLite driver, via KSP (`settings.kotlin.ksp.processors`); DataStore for preferences; Keystore/Keychain for tokens |
| Platform services | CameraX + ML Kit / AVFoundation for QR, FCM/APNs for push tokens, Coil 3 for images |

- Targets: `android`, `iosArm64`, `iosSimulatorArm64`.
- Android namespace and applicationId: `ke.kotlinke.android254`.
- iOS: SwiftUI `iosApp.swift` hosts `ComposeUIViewController` from `iosApp/src/ViewController.kt`.

**Build-spike gate result (phase 6):**

| Library | Android | iOS (`iosSimulatorArm64`) |
|---|---|---|
| Koin 4.2.2 + Koin compiler plugin 1.2.1 | **Pass.** Plugin used; builds and the resolved-value test passes | **Pass.** Shared `AppModuleTest` (app name binding resolves after `initKoin`) runs on the simulator (`./kotlin test -m shared -p iosSimulatorArm64`) |
| Room 2.8.5 + `androidx.sqlite:sqlite-bundled` 2.6.2 (KSP) | **Pass.** In-memory insert and read-back passes; no KSP workaround needed | **Pass.** `SpikeDatabaseIosTest` (insert one entity, `getAll()` equals `listOf(entity)`) passed on `iosSimulatorArm64`, run later from the spike commit `cb5fef5` in a throwaway worktree |

- iOS (`DEVELOPER_DIR=/Applications/Xcode.app/Contents/Developer`, `iosSimulatorArm64`): `./kotlin test -m shared -p iosSimulatorArm64` passes, and `./kotlin build -m shared -p iosSimulatorArm64` passes. `./kotlin run -m iosApp` built and launched the app on an iPhone 18 Pro simulator; the process stayed alive, so `initKoin()` did not crash at launch. The screen showed the `App()` content when checked manually.
- Room's `expect object` database constructor with `@ConstructedBy` resolves the KSP-generated code from `commonMain`; no per-platform source-set workaround was needed.
- The Android Room test uses Robolectric (Room's Android in-memory builder needs a `Context`) and the framework SQLite driver, because `BundledSQLiteDriver` fails to load `sqliteJni` on the host JVM. The bundled driver is therefore unverified on Android.
- `module.yaml` settings that worked (from the spike, deleted in phase 6; its Room entries were removed from the catalog with it):
  - `settings.kotlin.compilerPlugins`: `io.insert-koin.compiler.plugin` with dependency `$libs.koin.compiler.plugin`.
  - `settings.kotlin.ksp.processors`: `$libs.room.compiler`.
  - Dependencies: `$libs.koin.core`, `$libs.room.runtime`, `$libs.sqlite.bundled`.
  - `test-dependencies@android`: `$libs.robolectric`, `$libs.androidx.test.core`, `$libs.androidx.test.ext.junit`.

## Dependency injection

- **`shared/src/di/AppModule.kt`** holds `appModule` (Koin DSL, no annotations) and `initKoin()`. `initKoin()` starts Koin with `appModule` only if Koin isn't running yet, so it's safe to call more than once.
- **Android** calls `initKoinWithContext(applicationContext)` in `Android254Application.onCreate`, before any activity starts. `androidContextModule` (`shared/src@android/di/AndroidContextModule.kt`) binds the application `Context` that `core/data` and `core/local` need, so `core/*` never depends on koin-android.
- **iOS** calls `initKoin()` in `viewController()` (`iosApp/src/ViewController.kt`), before `ComposeUIViewController`.
- **`App()`** assumes Koin is already started and resolves dependencies with `koinInject`, not globals. Only `AppPreview` wraps `KoinApplication`.
- **Features** get their bindings through Koin modules that `shared` adds to `appModule`. Features don't start Koin themselves.
- Any module that uses the Koin compiler plugin must set its own unique `moduleId` option in its `module.yaml`, because Amper doesn't set it and the app build otherwise fails on a duplicate hints class.
- **`appModule` includes `networkModule`, `localModule` and `dataModule`**, and binds `NetworkConfig(baseUrl = BackendConfig.BASE_URL)` from `shared/src/di/BackendConfig.kt`. `BackendConfig.BASE_URL` is a placeholder (`https://api.example.com`), because `docs/api/contract.md` names no host.
- **`dataModule` binds each real repository by its concrete class**, so no interface is bound twice.
- **`shared/src/di/RepositoryModule.kt`** holds `repositoryModule`, with one binding per repository, all fakes from `core/testing` for now. To switch one to real, replace its line with the class `dataModule` already binds, e.g. `single<EventRepository> { get<OfflineFirstEventRepository>() }`. A second `singleOf` on the class would build a second instance. `FakeSession` is bound once and shared.
- `core/domain` and `core/ui` stay free of Koin.

## Crash reporting

- **`shared/src/monitoring/Sentry.kt`** holds `initSentry(isDebug, release)`, which starts the Sentry KMP SDK (`io.sentry:sentry-kotlin-multiplatform`, version in `libs.versions.toml`) with tracing on: `tracesSampleRate` is 1.0 in development and 0.2 in production (`sentryTracesSampleRate(isDebug)`). It only initialises while the SDK is disabled, so it's safe to call more than once. `sentryRelease(versionName, versionCode)` builds the release string.
- **Environment:** `isDebug = true` sets `options.environment` to `development`; `false` sets `production`. Each entry point passes it: Android reads `ApplicationInfo.FLAG_DEBUGGABLE`, iOS reads `kotlin.native.Platform.isDebugBinary`.
- **Release:** `options.release` is `ke.kotlinke.android254@<versionName>+<versionCode>`. The Android app version is set in `androidApp/module.yaml` (`versionName: "0.1.0"`, `versionCode: 1`) and read with `PackageInfoCompat`. iOS reads `CFBundleShortVersionString` and `CFBundleVersion` from `NSBundle.mainBundle`. The release is set explicitly on Android too: the KMP SDK copies `options.release` over the release the Android SDK derives, so an unset value would clear it.
- **Android** calls `initSentry` first in `Android254Application.onCreate`. No Context is passed: the SDK's own content provider supplies it.
- **iOS** calls `initSentry` first in `viewController()`, before `initKoin()`. The Sentry Cocoa framework comes in through a `swiftPackage` entry under `dependencies@ios` in `shared/module.yaml`, so the Kotlin Toolchain links it. **Status: not yet compiled for iOS**, because the build needs Xcode at `/Applications/Xcode.app` and the last attempt on this machine failed at `xcodeEnvironment`. The iOS code is checked by inspection only.
- **Project:** the DSN points at Sentry org `org-5n`, project `android-254`.
- **R8 mapping upload (Android):** `scripts/sentry-release-android.sh` has two steps and a default flow. `sentry-cli upload-proguard` cannot take a chosen UUID: it derives one from the mapping's contents. So `prepare` runs `sentry-cli upload-proguard --no-upload --write-properties androidApp/assets/sentry-debug-meta.properties <mapping>` (key `io.sentry.ProguardUuids`, gitignored, no token needed). `upload` checks the asset's UUID equals the one derived from the mapping, then runs `sentry-cli upload-proguard --org org-5n --project android-254 <mapping>`. The mapping comes from the Play bundle (`build/tasks/_androidApp_bundleAndroid/gradle-project/build/_androidApp/outputs/mapping/release/mapping.txt`). With no argument the script builds the bundle (`./kotlin package -m androidApp -p android -v release -f aab`), runs `prepare`, rebuilds so the AAB carries the asset, then `upload`. The asset is not part of R8's input, so the mapping, and its UUID, stay the same across the two builds. R8 runs for the bundle (`minifyReleaseWithR8`). The release APK build writes a separate `mapping.txt`, which `upload` does not use. CI (`.github/workflows/release.yml`) runs the same steps separately and in this order: build bundle, `prepare`, rebuild bundle, `upload` (the token is set on that step only), then the AAB artifact upload. Verified on 2026-10-30: upload succeeded and a release APK trace on a phone showed real class and method names.
- **`SENTRY_AUTH_TOKEN`** must be an org auth token, stored as a CI secret and never committed or printed. The script fails early if the token or `sentry-cli` is missing.

## Analytics

- **Interface:** `core/domain/.../analytics/Analytics.kt` declares `track(event, properties)` and `screen(name, properties)`. Features depend on it only. Properties must not hold personal data.
- **Default binding:** `shared/src/analytics/NoOpAnalytics.kt`, bound in `appModule`. It records nothing until a platform module overrides it.
- **Android:** `shared/src@android/analytics/PostHogAnalytics.kt` holds `initPostHog(context, isDebug): Boolean`, `PostHogAnalytics` and `initKoinWithPostHog(context)`. `Android254Application.onCreate` calls `initPostHog` after `initSentry`, then `initKoinWithPostHog(applicationContext)` when it returned `true` or `initKoinWithContext(applicationContext)` otherwise; both bind the context through `androidContextModule`, so `NoOpAnalytics` stays bound without a key. The Koin module is built in `shared` because androidApp sees neither Koin nor `core/domain`. **iOS:** not yet wired (carried over from phase 10 to a later iOS phase); until then iOS keeps `NoOpAnalytics`.
- **Host:** `https://us.i.posthog.com`.
- **Environment:** every event carries the super property `environment`: `development` for debug builds, `production` for release.
- **Person profiles:** `IDENTIFIED_ONLY`, so no person profile is created before sign-in.
- **Screens:** `$screen` events come only from `ScreenTracker`, which calls `Analytics.screen`. The SDK's automatic Activity screen views are off (`captureScreenViews = false`), so there are no duplicate `MainActivity` screens. Lifecycle events stay on.
- **Key:** read from `posthog.properties` in the app's assets, which `scripts/posthog-key.sh` writes from `POSTHOG_API_KEY` at build time. The file is gitignored. With no key, `initPostHog` returns `false` and nothing is sent. The release workflow requires the `POSTHOG_API_KEY` secret. The key is never logged.

## Background work

- **Android only.** The workers, their schedule and `WorkManagerSyncManager` live in `shared/src@android/work/`, and `workModule` (`shared/src@android/di/WorkModule.kt`) binds them. iOS has no background work, so `SyncManager` stays the common `NoOpSyncManager`: `isSyncing` emits false and `requestSync` does nothing.
- **Workers.** `SyncWorker` runs each `Syncable` in its explicit list in parallel, under a `SyncLock` so only one sync runs at a time, and asks for a retry when one fails. `ResendWorker` calls `ResendRunner.resendAll()`. `AppWorkerFactory` builds both from Koin for KmpWorkManager.
- **Schedule.** `Sync.initialize(context)` runs last in `Android254Application.onCreate`, after Koin starts. It enqueues a one-time sync on start, a sync every 6 hours and the resend at WorkManager's minimum periodic interval. Each needs a network and keeps any schedule already in place.
- **The switch.** `BackendConfig.BACKGROUND_WORK_ENABLED` is `false`, so nothing is enqueued and `requestSync` does nothing. Turning it on needs a real `BackendConfig.BASE_URL`, and it must change together with `EventRepository`'s switch from fake to real, or sync would report success against fake data.
- **Departures from Now in Android.** Now in Android gathers every bound `Syncable` with `getAll()`. Here each repository is listed in `workModule` as it goes real, because the switch is one flag for all of them. Sync also snapshots each chapter's full event list instead of reading change lists, since the contract has no change-list endpoints. The new repositories aren't `Syncable` yet, so `SyncWorker`'s list doesn't change and their reads refresh on collect; each joins the list when it goes real.

## Network (`core/network`)

- **Client.** `createHttpClient(config, tokenStore, engine)` builds the Ktor client. `NetworkConfig(baseUrl)` is the backend origin without `/v1`; every path is under `/v1/`. The engine defaults to OkHttp on Android and Darwin on iOS, and tests pass a `MockEngine`.
- **Tokens.** `TokenStore` holds the signed-in `AuthTokensDto` (`tokens`, `save`, `clear`, `awaitLoaded`). `SecureTokenStore` in `core/data` persists them in `SecureStorage`; `InMemoryTokenStore` keeps the no-op `awaitLoaded` for tests. The client awaits `awaitLoaded()`, then reads the store on every request. A bearer header is sent on every request except the auth flow, which is `auth/*` and carries no header.
- **Refresh.** On a 401 the client calls `auth/refresh` once, with the stored refresh token, then retries. Two concurrent 401s share one refresh. A 400 or 401 from the refresh clears the store, and the caller gets `Unauthorized`. A timeout, lost connection or 5xx keeps the tokens, and the caller gets `Unreachable` or `Server`, so the next 401 tries again.
- **Results.** Services return `NetworkResult<T>`: `Success(value)` (`Unit` for 204) or `Failure(NetworkError)`. `NetworkError` has one case per contract error row (`Unauthorized`, `Forbidden`, `NotFound`, `Validation`, `Conflict`, `Server`, `Unknown`, `Unreachable`). Status codes 401, 403 and 404 map by status even when the body is empty or unreadable. `core/data` maps these to `DomainError`; the client never throws an HTTP error to its callers.
- **Idempotency.** Writes that the contract marks with `Idempotency-Key` (check-in and undo, RSVP and cancel, connect by code, submit and invite panelist) take a key from the caller. The caller creates it once per user action and reuses it on retries, and the client sets the header.
- **Contract tests.** Each area has a `*ContractTest` in `test/` that feeds raw JSON strings through `MockEngine` (fixtures in `test/fixtures/`) and asserts on the decoded results, so the DTOs are checked against the wire shape in `docs/api/contract.md`. Every endpoint row in the contract has at least one test.
- **Public surface.** Only the DTOs, the `*Api` interfaces, `NetworkConfig`, `createHttpClient`, `networkModule`, `TokenStore` and the result types are public. `NetworkJson` and the `Ktor*Api` implementations are internal, and `networkModule` (Koin, `koin-core` only) is the one public factory. It binds one `HttpClient` and each `*Api` interface, and the app must bind `NetworkConfig` and `TokenStore` itself. The module's public API is listed in `core/network/README.md`.

## Modules

| Module | Role |
|---|---|
| `androidApp/`, `iosApp/` | Platform entry points only |
| `shared/` | App assembly: Koin modules, Navigation 3 shell, `App()`, choice of fake or real repository per repository |
| `feature/<x>/api/` | The feature's navigation keys and their `NavKeyRegistration`. Depends on `core/navigation` and kotlinx.serialization |
| `feature/<x>/impl/` | The feature's screens, ViewModels and Koin module. Depends on `core/*` and other features' `api`, never another `impl` |
| `core/domain/` | Models, repository interfaces, `DomainError`, domain rules. Pure Kotlin |
| `core/navigation/` | Navigation core: `TopLevelDestination`, `NavigationState`, `Navigator`, `DeepLink`, `NavKeyRegistration`, `LocalNavigator` and the Koin seam (`navigation<K>`, `navKeys`). No dependency on `shared`, `core/ui` or a feature |
| `core/ui/` | Theme, tokens, components, preview wrappers and annotations |
| `core/testing/` | Fakes and fixture data |
| `core/network/` | Ktor client, DTOs, API services, `NetworkError` |
| `core/local/` | Room entities and DAOs, DataStore, secure storage |
| `core/data/` | Repositories, all mappers, error mapping |
| `core/platform/` | QR, push token registration, image loading |

The dependency rules and the data flow (offline-first, Room as the single source of truth) are in roadmap → Module layout. Two rules matter most:
- Features depend only on `core/domain`, `core/ui` and `core/platform`, never on each other.
- Only `core/data` sees DTOs, entities and domain models together.

Source sets follow the Toolchain convention: `src/` (common), `src@android/`, `src@ios/`, `test/`, `test@android/`, `test@ios/`, `composeResources/`.

KSP-generated code is per platform and can't be reached from `src/`. Room's `expect object` database constructor relies on this split.

## Key patterns

- **Screens use Route + Content** (see `docs/preferences.md`).
  - `XRoute` gets the ViewModel and handles navigation and effects.
  - `XContent` is stateless and is what previews render.
- **MVI.** A screen with state or logic has `XViewModel : Android254ViewModel<XUiState, XEvent, XEffect>` (`core/ui/src/mvi/`).
  - `XUiState` is an immutable data class exposed as `state: StateFlow`. `XEvent` and `XEffect` are sealed interfaces.
  - Events go in through `onEvent(event)`. Effects come out through `effects`, a one-off channel in the order sent.
  - The ViewModel never receives a navigator, a toast controller, a callback, a `ToastMessage` or a `StringResource`. Navigation and toasts are effects.
  - `XRoute` gets the ViewModel with `viewModel { }` and collects `state` with `collectAsStateWithLifecycle`. It handles every effect in `CollectEffects`: pushing through `LocalNavigator`, or showing a toast from `rememberToastController()`. Only the Route does this.
  - `XContent` is stateless. It takes the state fields it needs and `onEvent`, and it is what previews render.
  - Use `viewModel { }` until a ViewModel needs Koin. A screen with no state or logic skips the ViewModel, and its Route calls the navigator directly.
  - Example: `PlaceholderRootViewModel(tab)` (`shared/src/navigation/PlaceholderRootViewModel.kt`) takes `OpenDetailClicked` and emits `Navigate(PlaceholderDetail(...))`. `PlaceholderRootRoute` in `PlaceholderScreens.kt` pushes that key. `PlaceholderRootContent` renders the buttons and calls `onEvent`.
- **Resources.** Strings and drawables are read only through `core/ui`'s `Android254Strings`, `Android254Images` and `Android254Icons`, never through `Res.string` or `Res.drawable` outside `core/ui/src/resources/`. Preview sample text stays literal. See [core/ui/README.md](../core/ui/README.md) → Resources.
- **Navigation.**
  - One back stack per root tab: Home · Events · Community · Profile.
  - NavigationBar below 600dp, NavigationRail from 600dp.
  - Each feature is two modules. `:feature:<name>:api` holds its `@Serializable` keys and their `NavKeyRegistration`. `:feature:<name>:impl` declares its entries with `navigation<K> { … }` and its saved-state keys with `navKeys(…)`, in its Koin module.
  - `shared` loads every impl's Koin module and builds `NavDisplay` from `navigationEntryProvider()`. The saved-state configuration comes from `navigationSavedStateConfiguration()`.
  - Routes navigate through `LocalNavigator`. Content composables take callbacks only.
  - **Scene roles.** A feature's key implements one scene marker from `core/navigation`: `ListPaneKey` or `DetailPaneKey` for list-detail, `MainPaneKey` or `SupportingPaneKey` for supporting panes, or `SheetKey` for a bottom sheet. `navigation<K>` attaches that scene's metadata, so the shell picks the scene from the key alone. A tab keeps one open detail, so pushing a `DetailPaneKey` replaces the open detail and any sheet above it.
  - `AppKey` holds only the placeholder tab roots and app-level non-feature keys. A tab's root key moves to its feature's `api` when that feature arrives.
- **Contract-first data.**
  - Code targets `docs/api/contract.md` (our draft, shared with the backend team).
  - Fakes are the default until each endpoint lands.
- **Errors.** `NetworkError` → `DomainError` (in `core/data`) → UiState error → `StateMessage` or `InlineNote`. Cached data stays visible when a refresh fails.
- **Theme.**
  - `Android254Theme` maps the Figma variables.
  - Screens use semantic roles and spacing tokens, never raw hex or ad-hoc dp values.
- **Testing.**
  - kotlin.test with fakes from `core/testing`; Robolectric only for Android-only UI.
  - Fakes and `Fixtures` come from `core/testing`. Seed a fake through its constructor. Pass `FakeSession(AuthState.Guest)` to test guest behaviour.
  - What each layer tests is in roadmap → Working agreements.

## Build and test commands

```bash
./kotlin build                 # build everything
./kotlin test                  # all tests
./kotlin test -m <module>      # one module, e.g. shared, core/ui
scripts/lint.sh                # ktlint + detekt (Java 17+)
./kotlin run -m androidApp     # run Android
./kotlin run -m iosApp         # run iOS (macOS + Xcode)
```

- Windows: use `kotlin.bat`.
- `-m` takes the module's last path segment: `core/ui` is `-m ui`. Project dependencies use the full path, e.g. `//core/ui`.
- If the Toolchain's JDK download hangs, point `JAVA_HOME` at the cached JDK. If generated `Res.*` accessors are stale, clear `build/generated/<module>` and `build/incremental.state`.
- CI: GitHub Actions builds, tests and lints every PR (set up in phase 1).
- There's no screenshot-test command yet.

## Decisions

- **Lint runs standalone ktlint and detekt CLIs through `scripts/lint.sh`.** The Kotlin Toolchain has no lint integration, and one script gives developers and CI the same check. Tool versions are pinned and SHA-256-verified.
- **No lint baseline.** Violations are fixed, not suppressed or baselined, so the baseline can't only ever grow.
- **Branch rules live in `scripts/github/branch-rules.sh`, not the GitHub UI.** The script is reviewable in PRs, re-runnable, and only prints its changes unless run with `--apply`. Re-running it restores the scripted state after any manual edit.
- **Required checks are pinned to GitHub Actions (app 15368).** No other app can report a check with the same name and satisfy it.
- **`main` uses classic branch protection, and `releases/*` uses a repository ruleset.** Rulesets can target a branch pattern before any such branch exists. Moving `main` to a ruleset is deferred until a merge queue is switched on.
- **One code owner for now (`* @donald-okara`).** Every outside PR waits on that reviewer, and adding owners is a one-line CODEOWNERS change.
- **Figma Foundations is the token source, and Figma wins over the README.** The README tables are a cross-check and are updated to match. Why: Figma is what designers maintain, and the two drifted.
- **Material roles come from `MaterialTheme.*`, and Android254 extras come from the `Android254Theme` object.** The extras are `extendedColors`, `brand`, `monoTypography`, `spacing`, `sizes`, `shapes` and `elevation`, provided through CompositionLocals. Why: one discoverable entry point for project tokens, without hiding Material's.
- **`core/ui` packages are `theme`, `preview`, `components`, `resources`, `motion`, `effects` and `mvi`, under `ke.kotlinke.android254.core.ui`.** Raw values (hex, dp) live only in `theme/`. Why: it keeps "bind, never paste" checkable with a grep.
- **Tertiary and success are separate roles, even where their values match.** Why: status colour means status, while tertiary is a brand accent.
- **Elevation is a list of exact Figma drop shadows, drawn with `Modifier.dropShadow`.** Dark theme has no shadows. Why: a single `elevation: Dp` can't reproduce Figma's layered and upward shadows.
- **Previews live in common `src/` and use `androidx.compose.ui.tooling.preview.Preview` through the grouped annotations.** Why: Compose 1.12 supports `uiMode`, `fontScale` and size parameters in common code.
- **Fonts are the Google Fonts variable builds (OFL), with weights set through `FontVariation.weight`.** Why: these families ship only as variable fonts.
- **When Figma defines component variants, the component has a typed overload (a type or tone enum) on top of a styled base overload.** StateMessage and Toast follow this; InlineNote has a `tone` parameter that defaults to Neutral. Why: screens get Figma's styling by naming a state, and new states don't fork the component.
- **Toasts go through `SnackbarHostState`.** `showToast(...)` sends an `Android254ToastVisuals` carrying the tone, and `Android254ToastHost` renders it with its own motion and swipe, not `SnackbarHost`. Why: it reuses Material's queueing, and `SnackbarHost` can't do the top anchor, the spring drop-in or a vertical swipe.
- **Icons next to text sit on the first line and scale with font size.** `TextLineIcon` gives the icon a box as tall as the first line and sizes it with `fontScaledSize(base, fontScale)`. Icons inside fixed-size tiles (Toast, StateMessage) keep fixed sizes. Why: aligning to the top of the Row drifts with line spacing, and text-adjacent icons should grow with the text.
- **`core/ui/README.md` is the component catalogue, and reuse comes first.** Before building UI, check it and reuse or extend a component (a new tone or type, or the styled overload). Any component or token change updates the README in the same commit. Root `CLAUDE.md` makes this binding for every agent. Why: it stops duplicate components, and keeps the catalogue trustworthy.
- **Icons come from Figma as vector resources, exposed through `Android254Icons`; `core/ui` doesn't use `material-icons`.** Why: icons-core lacks glyphs Figma uses (event, error, the brand icons). The set is maintained by hand when Figma adds icons.
- **Component work starts from Figma.** If Figma's variants, slots or states don't fit a planned API, stop and settle the API with the user before building. Visual details follow Figma without asking. Why: in phase 1, several components were found to differ from the plan only after they were built.
- **Reduce motion is a common `expect fun rememberReduceMotion()`, provided as `LocalReduceMotion`.** Every animation goes through helpers that snap when it's on. Why: common Compose has no API for it, and one signal keeps every component consistent.
- **State-change motion uses our own springs in `Android254MotionTokens` (spatial and effects × fast, default, slow), seeded from M3 Expressive, not `MotionScheme.expressive()`.** Why: almost every control is custom-built, the expressive API is experimental, and later work (celebrations) can reuse and tune the same springs.
- **Pressed overlays and focus rings live in shared helpers (`StateLayer`, `Modifier.focusRing`), not in each component.** The focus ring is drawn outside the shape, with a surface gap. Why: one place to animate and fix them, and the outset ring keeps 3:1 contrast on primary fills. Parents mustn't clip flush to a focusable control.
- **Labels on controls and badges are single-line with an ellipsis; body and card text wraps.** Why: controls keep their height and shape at 200%, which still meets "no clipping", and screen readers get the full label.
- **`core/ui` loads URL images with Coil only for Avatar and sponsor logos; other images and QR codes come in as a `Painter` or slot.** Why: backend data gives those as URLs, while QR generation and other image loading stay in `core/platform`.
- **`AppLogo`'s tile follows `inverseSurface`; launcher and store art is fixed at `#2F3037`.** Why: Figma binds the in-app tile to the theme, while store art can't follow it.
- **The K mark has its own gradient token, `brand.kotlinMark` (radial), separate from the accent `brand.kotlinGradient`.** Why: Figma fills the K with the official Kotlin radial gradient, and reusing the accent brush would recolour the mark, which the brand misuse rules forbid.
- **Launcher icon layers are vector drawables written from Figma's SVG export. PNGs are used only for the legacy mipmaps and the iOS icon, exported with Figma `download_assets`.** Why: vectors stay sharp at every density and mask, and the SVG gives the exact path and gradient.
- **The repo holds only the brand images the docs use, under `docs/assets/brand/`. Store screenshots stay in Figma until a release phase.** Why: the README and `docs/brand.md` need images that render on GitHub, while screenshots change with every screen.
- **Keyframed animations (celebrations) run one constant-speed clock (`rememberTimelinePlayback`), and each layer reads its own `TimelineWindow` only in the draw phase; springs become easing curves with `springEasing`.** Why: it mirrors Figma's keyframe tracks one to one, any frame can be previewed, and a running burst never recomposes. The cost is that these springs don't react to interruption, which one-shot celebrations don't need.
- **Where a Figma component's description contradicts its keyframes, the code follows the keyframes.** Why: the keyframes are what the prototype plays and what the designer sees.
- **Accent fills use `brand.kotlinGradient`, even where a Figma fill uses the K mark's stops.** Content on the gradient uses `brand.onGradient`. Why: `docs/brand.md` reserves the K mark's stops for the mark.
- **Haptics run through `LocalHapticFeedback` from a `LaunchedEffect`, never in draw code, and they still play under reduce motion.** Why: haptics aren't motion, and the platform's own haptics setting already governs them.
- **Bottom sheets use Material's `ModalBottomSheet` from common code on both platforms.** A native iOS sheet (`.sheet` with detents) belongs to `core/platform` later. Why: one implementation for now, and the content (`BottomSheetContent`) stays stateless and reusable either way.
- **Test function names contain no commas.** Why: Kotlin/Native rejects commas in backticked names, which breaks the iOS test compile.
- **`core/domain` depends only on kotlinx-datetime, kotlinx-coroutines-core and androidx paging-common, with no serialization annotations.** Why: serialization shapes belong to DTOs in `core/network`, so the contract can change without touching the domain.
- **Each entity has its own typed ID, a `@JvmInline value class` over `String`.** Why: an `EventId` can't be passed as a `MemberId`, at no runtime cost.
- **`Money` is integer cents, always KES, with one `toDisplayString()`.** Why: no floating-point drift, and every screen formats amounts the same way. A second currency would be a breaking change.
- **Models store `kotlin.time.Instant`; EAT (`Africa/Nairobi`) is applied by helpers, and rules take `now` as a parameter.** Why: instants are unambiguous for the backend, and pure rules make boundary tests trivial. ViewModels supply `now` from an injected `Clock`.
- **Repository reads return `Flow`, a read of one item returns `Flow<DomainResult<T>>`, and writes and `refresh()` are `suspend` and return `DomainResult`.** Why: offline-first reads are observed from Room, and `kotlin.Result` carries a `Throwable`, not a `DomainError`.
- **Unbounded list reads return `Flow<PagingData<T>>` (Paging 3); bounded lists stay `Flow<List<T>>`.** Paged failures are `LoadState.Error(DomainException(error))`. Why: lists come from Room, and `PagingData` in the interfaces spares `core/data` and features an adapter layer.
- **States with more than "present or absent" are sealed types or enums; a nullable field only means "not provided".** Why: UI code can `when` over every state.
- **Time-based state (event and session phase, seat status, event day, job closing) is a rule computed from the model and `now`, never a stored field.** Why: a stored phase goes stale offline.
- **Domain models nest the related objects a screen shows, using `CappedList` for capped relations and `MemberSummary` in lists; contract payloads carry IDs.** `core/data` joins them from Room, and `totalCount` is always read from Room. Links back to a parent stay IDs. Why: Room is the single source of truth, so nesting serves display; nesting in the API would assume the UI reads from the network.
- **Edit flows read complete lists and write input types (`ProfileUpdate`), never capped display models.** Why: saving a capped model would drop items.
- **Contract replies that introduce a member the app may not have stored (`Connection`, `PanelInvite`) nest the full `Member`; requests stay ID-only.** Why: those profiles must work offline, often at a venue with poor network.
- **403 maps to `Forbidden` and 409 to `Conflict`, and writes that change server state send an `Idempotency-Key`.** Why: a retry over a bad venue network must never apply twice.
- **Every list read fixes its order, and every repository function states guest access, in KDoc and the contract.** Why: cursor pagination and Room paging need one agreed order; changing it later is a contract change.
- **The contract is versioned, and a model change updates `docs/api/contract.md` in the same commit with a changelog line.** Why: it keeps the doc the backend builds from in step with the code.
- **`core/domain/README.md` is the model catalogue, updated in the same commit as any public change.** Why: contributors check it before adding a model, as with `core/ui/README.md`.
- **Dependency injection is Koin with the compiler plugin and DSL modules, no annotations; Metro is not used.** The team prefers Koin, and plain-DSL Koin still works if the plugin breaks, whereas Metro's graph is its compiler plugin. Mitigation for runtime-only resolution errors: tests that resolve the `appModule` bindings.
- **One `ToastProvider` above the navigation display owns the toast host, and `show` queues into an unlimited channel that it drains.** `rememberToastController()` returns a `ScreenToastController`: `show` toasts are dismissed when the screen leaves composition, and `showAppScoped` toasts outlive it. Why: a toast must survive the navigation that follows it, and senders never suspend or get cancelled with their screen. The risky call has a name you can grep for. Tradeoff: a toast on screen when the app stops isn't re-queued, and a `show` toast on a screen below a pushed one is dismissed.
- **"Event" means ViewModel input and "effect" means output (2026-10-31).** ViewModels take `XEvent` through `onEvent` and send `XEffect` through `Effects<E>`; the Route collects them with `CollectEffects`, which runs only while `STARTED` on `Dispatchers.Main.immediate`. Why: one word shouldn't have two opposite meanings. A ViewModel outlives the composition, so a callback handed to it goes stale, and the Route can resolve strings. An effect is delivered once and is lost if the ViewModel is cleared first.
- **Screen ViewModels extend `Android254ViewModel<S, E, F>`, which owns only the state flow and the effects (2026-10-31).** Why: every screen gets the same shape with almost no boilerplate. Anything beyond state and effects stays out of the base.
- **ViewModels are created with lifecycle's `viewModel { }` until one needs an injected dependency, then Koin's `koinViewModel` (2026-10-31). The debug menu is the one exception: `DebugMenuRoute` gets `FakeConditions` with `koinInject` and passes it to `viewModel { }` (2026-11-11).** Why: the catalog has no `koin-compose-viewmodel`, and one debug screen doesn't justify adding it. The first feature ViewModel with dependencies settles the rule.
- **All strings and drawables live in `core/ui/composeResources` and are read through `Android254Strings`, `Android254Images` and `Android254Icons` (2026-10-31).** `app_name` stays in `androidApp/res` for the manifest. Why: one place to translate and one accessor style.
- **No `values-sw/` until the translation lands (#139) (2026-10-31).** Being "ready for sw" means one strings file with stable keys and labels that wrap. Why: a partial locale folder ships untranslated fallbacks unnoticed.
- **A toast action may throw, and `ToastProvider(onActionError)` reports it without stopping the queue.** An app-scoped action may capture only ids and app-scoped functions. The root creates the controller with `remember`; nothing is added to Koin and `core/ui` stays Koin-free. The app must wire `onActionError` to crash reporting, since the default does nothing.

- **Feature navigation modules (2026-10-26): every feature is `:feature:<name>:api` plus `:feature:<name>:impl`.** `api` holds the feature's `@Serializable` keys (its root included) and its `NavKeyRegistration`. `impl` holds the screens, ViewModels and a Koin module with `navigation<K> { … }` and `navKeys("<name>", …)`. An impl depends only on `core/*` and other features' `api`, never another `impl`. `shared` loads every impl's Koin module and builds `NavDisplay` from `navigationEntryProvider()`. Routes navigate through `LocalNavigator`, and Content stays callback-only. `navKeys("app", appKeyRegistration)` sits in `appModule`, not in the placeholder module. `AppKey` keeps only the placeholder tab roots and app-level non-feature keys, so a tab's root key moves to its feature's `api` when that feature arrives. Why: a key in `api` lets one feature open another without depending on its `impl`, and keeping `shared` as the only module that sees every impl avoids a cycle.
  - The seam is `core/navigation`'s own `Module.navigation<K>` and `Module.navKeys`, not Koin's `koin-compose-navigation3`. Koin's is alpha and `@KoinExperimentalAPI`. Our helper keeps the same call shape, so switching later is mostly an import change.
  - Never declare a bare `single<EntryInstaller>`. Koin keeps one binding per type, so an unqualified installer silently overrides another module's. `navigation<K>` qualifies each entry by its key's class name.

- **The bar and rail are our own `core/ui` components, placed by Material's `NavigationSuiteScaffoldLayout` (2026-10-26).** Why: it takes any composable as the navigation component and animates hiding and showing it through `NavigationSuiteScaffoldState`, so we get Material's placement while the visuals follow Figma. Tradeoff: our components handle insets and sizing, and the suite is a prerelease (1.12.0-alpha03), pinned to the Compose version. iOS uses the same Compose bar and rail; a native `TabView` would belong to `core/platform`.
- **One back stack per tab, and back exits through Home.** Back pops the current tab; at the root of Events, Community or Profile it goes to Home with Home's stack intact; at Home's root the platform leaves the app. Reselecting a tab pops it to its root. Why: Material's guidance and the Navigation 3 multiple-back-stacks recipe. Tradeoff: back doesn't retrace the order tabs were visited.
- **Navigation keys are `@Serializable` `NavKey`s, registered polymorphically through each module's `NavKeyRegistration`.** Why: stacks survive process death, and non-JVM targets can't reflect on serializers. Every new key must be registered. Common tests round-trip keys through `Json` built from the configuration's serializers module, because saved state encodes into `android.os.Bundle`, which plain JVM tests can't use; the real saved-state path is tested in `test@android/` (Robolectric) and `test@ios/`.
- **Deep links use the custom `android254://` scheme and open a synthetic back stack.** `parseDeepLink(uri)` gives a tab plus the stack leading to the screen. `Navigator.open(link)` replaces only that tab's stack, so back follows the normal rules. Platforms hand raw URIs to one `DeepLinkInbox` in Koin, which `AppNavigation` collects once composed, so a cold-start link wins over restored state. Why: it needs no server. Tradeoff: any app can claim the scheme. Verified https links wait for a backend-owned domain, and feature phases add their own patterns.
- **Scene roles live on keys (2026-10-30).** A key implements one marker from `core/navigation` (`ListPaneKey`, `DetailPaneKey`, `MainPaneKey`, `SupportingPaneKey`, `SheetKey`). `navigation<K>` turns the marker into scene metadata, and the navigator reads the same marker, so pushing a detail replaces the open detail and any sheet above it. Modals are bottom sheets only, through our own `BottomSheetSceneStrategy` (the container comes from `shared`, so `core/navigation` stays free of `core/ui`). List-detail and supporting panes use Material's `adaptive-navigation3` strategies (alpha, 1.3.0 on the adaptive line) with two panes from 600dp, the rail's breakpoint. The bar or rail stays under sheets and beside panes from 600dp. Why: the scene metadata and the clearing rule can't disagree, and a feature's `api` module carries the role.
- **Scene changes slide by tab order between tabs and zoom within a tab, with predictive back on Android (2026-10-30).** `core/navigation` picks the motion (`navigationMotionFor`) from the tab recorded in each entry's metadata, so a predictive-back preview knows its target; `shared` maps it to a `ContentTransform` with `core/ui` motion tokens for `NavDisplay`'s transition, pop and predictive-pop specs. Reduced motion crossfades. Why: Navigation 3 decides push or pop from the key list, not tab order, so direction needs our own rule, and as a plain function it's tested in common code. Tradeoff: panes and sheets keep their library animations, and iOS swipe-back isn't covered yet.

- **Crash reporting is the Sentry KMP SDK, started from `shared` through `initSentry()`, with Android and iOS reporting to one project (`org-5n/android-254`), told apart by OS.** Why: one shared setup covers both platforms, and one project is named for the app. Tradeoff: iOS links sentry-cocoa through the Toolchain's `swiftPackage`, which is still unverified.
- **R8 mappings are uploaded by `scripts/sentry-release-android.sh` with `sentry-cli`, not the Sentry Gradle plugin.** Why: the project builds with the Kotlin Toolchain, so the plugin can't run. sentry-cli 3 derives the ProGuard UUID from the mapping, so the order is build, `prepare`, rebuild, `upload`, and `upload` fails if the asset and mapping UUIDs differ.
- **Sentry sends no default PII (`sendDefaultPii = false`).** Why: kept off until the privacy policy (due for store submission) says otherwise. Sentry still derives a coarse location from the IP unless "Prevent Storing of IP Addresses" is on.
- **Product analytics go to PostHog's US cloud (`https://us.i.posthog.com`) (2026-10-31).** Why: the team chose PostHog and already had a US project. Tradeoff: analytics data sits in the US and Sentry's in the EU, so the privacy policy must name both.
- **`Analytics` lives in `core/domain`; PostHog implementations live in `shared`'s platform source sets and are bound through Koin, over a `NoOpAnalytics` default.** Why: PostHog has no official KMP SDK, and features must not see an SDK. Tradeoff: two implementations to keep in step.
- **Analytics are on by default with no consent prompt; person profiles are identified-only and properties carry no personal data.** Why: collection is disclosed in the privacy policy due for store submission. If a store or legal review asks for consent, an opt-out goes behind `Analytics`.
- **The PostHog key comes from the `POSTHOG_API_KEY` build-time secret, written by `scripts/posthog-key.sh` into a gitignored asset; no key means no analytics.** Why: the repo is open to contributors, and a committed key would send their builds' events to the project. Tradeoff: the key still ships inside release builds and can be extracted.
- **`$screen` events come only from `ScreenTracker` in the shell, using stable names from `screenName(key)`; the SDK's automatic screen views are off.** Why: R8 obfuscates class names, and the SDK would add an Activity-level `MainActivity` screen beside ours.
- **The `RecordingAnalytics` fake lives in `shared/test` until a shared testing module exists.** Move it when the first feature phase needs it.
- **Every repository has an in-memory fake in `core/testing`, until its real implementation lands (2026-10-31).** Each fake holds its state in a `MutableStateFlow`, is seeded through constructor parameters that default to `Fixtures`, and follows its interface's KDoc for results, errors and guest access. Where task text and KDoc disagree, the KDoc wins. Why: feature phases need working data before the API exists, and no feature should wait on another's fakes. Tradeoff: no latency, failure injection or multi-page loading until the Phase 2 data layer.
- **Switching a repository from fake to real is one line in `shared/src/di/RepositoryModule.kt`; there's no flag or enum (2026-10-31).** Why: no real implementation exists yet, so a switch would be speculative. A release check that no fake is bound waits for hardening.
- **One `FakeSession` decides who the viewer is, shared by every fake that has guest rules (2026-10-31).** Only `FakeAuthRepository` changes it. The app starts as `SignedIn(Fixtures.me.id)`; tests and previews pass the state they need. Why: guest behaviour must be consistent across repositories, and signing out must affect them all.
- **`shared` depends on `core/testing` in main code; features use it only in `test-dependencies:` or to build fixtures for previews (2026-10-31).** Why: the app binds fakes at runtime. Tradeoff: fixture data ships in builds until hardening.
- **Fixtures are hand-written in the README's voice with fixed instants, never the system clock (2026-10-31).** Why: deterministic tests and previews. Feature phases align the fixtures their screens show with Figma.
- **Paged fakes emit `PagingData.from(list)`, and tests read them with `asSnapshot()` from `androidx.paging:paging-testing` (2026-10-31).** Why: real paging behaviour belongs to `core/data`; fakes only need the right items in the right order.
- **`core/network` has its own `@Serializable` DTOs (suffix `Dto`) that mirror the contract's JSON, and it never imports `core/domain`; `core/data` owns all mapping (2026-11-01).** Why: contract drift shows up in the network module's tests, not in the domain. Tradeoff: models are written twice.
- **DTO fields carry no `@SerialName` (camelCase keys); only sealed `type` values and enums do (2026-11-01).** Why: the contract's keys are camelCase, so field names already match.
- **Each API area is a public interface (`EventsApi`) with an internal `Ktor…Api`, and every call returns `NetworkResult<T>` through one `safeRequest` that maps statuses and exceptions to `NetworkError` (2026-11-01).** Why: error mapping is written and tested once, and `core/data` can fake a service by hand.
- **The client reads tokens from a `TokenStore` interface, and only a 400 or 401 from `auth/refresh` clears it; a timeout, lost connection or 5xx keeps the tokens (2026-11-01, revised 2026-11-04).** Why: `core/network` can't see `core/local`, clearing the store is the sign-out signal `core/data` can watch, and one failed refresh on a poor venue network mustn't sign the user out. Tradeoff: a server answering 5xx forever leaves the user signed in with failing calls, the same as being offline.
- **Bearer auth and refresh use Ktor's `Auth` plugin, with its token cache dropped when the store changes (2026-11-01).** Why: the plugin already shares one refresh across concurrent 401s and retries once.
- **Contract fixtures are Kotlin raw strings in `core/network/test/fixtures/`, not resource files (2026-11-01).** Why: common tests run on Android and iOS, and reading resources from common tests differs per platform.
- **`core/network` ships a public Koin `networkModule` (`koin-core` only) that binds the `HttpClient` and every `*Api`; the app binds `NetworkConfig` and `TokenStore` (2026-11-01).** Why: the `Ktor…Api` classes stay internal. Tradeoff: consumers of `core/network` are tied to Koin.
- **`core/local` uses the bundled SQLite driver in production and the framework driver in Android tests (2026-11-01).** Why: `BundledSQLiteDriver` can't load `sqliteJni` on the host JVM, so Robolectric tests need `AndroidSQLiteDriver` through `inMemoryDatabase()`. Tradeoff: the bundled driver isn't verified on either platform yet: Android needs a device run, and iOS is deferred.
- **DAO tests extend the `RobolectricTests` harness and open `inMemoryDatabase()` (2026-11-01).** On Android the base class runs the test under Robolectric; on iOS it is empty. Why: Room's Android in-memory builder needs a `Context`, and one helper keeps both platforms on the same setup.
- **`SecureStorage` keeps secrets encrypted at rest: AES/GCM under an AndroidKeyStore key on DataStore on Android, and the Keychain on iOS; `core/data` adapts it to `TokenStore` (2026-11-01).** Why: the keys never leave the platform, and `core/network` still sees only the `TokenStore` interface.
- **`core/local` depends on no `//core/...` module: entities use plain columns (`String` IDs and enum names, nullable optional fields, `Instant` as epoch millis), and `core/data` owns every DTO ↔ entity ↔ domain mapping (2026-11-01).** Why: the same separation as `core/network`. Tradeoff: SQL doesn't enforce the domain's enums and sealed types, so `core/data`'s mappers validate them.
- **Ordered relations (sponsors, attendee previews, speakers) store a `position` on the cross-ref row, and relation classes sort by it (2026-11-01).** Why: Room's `@Relation` doesn't guarantee order, and these lists are shown in display order.
- **The Room database stays at version 1 with schema export off until the first release (2026-11-01).** Why: nothing has shipped, so no migrations are needed yet. Before the first release, turn export on and write migrations from then on.
- **When Koin needs two bindings of one type (like two `DataStore<Preferences>`), wrap each in its own small type rather than using qualifiers (2026-11-01).** Why: typed wrappers keep `singleOf(::Ctor)` resolvable, so declarations follow the `[scope]Of` preference.
- **`TokenStore.awaitLoaded()` runs before the client reads tokens, and `SecureTokenStore` loads once on first use (2026-11-04).** Why: the client reads `tokens.value` synchronously, so a request made before loading would go out unauthenticated, and loading on first use needs no start-up hook in `shared`.
- **`NetworkError.Server` and `Unknown` map to `DomainError.Unknown`, with `"HTTP <status>"` when there's no message (2026-11-04).** Why: `DomainError` has no server case, and `Network` means only "can't reach the server". Tradeoff: features can't tell a 5xx from other unknown errors.
- **`ConnectivityMonitor` is a `core/domain` interface, with real implementations in `core/data` and a fake in `core/testing` (2026-11-04).** Why: features show the Offline note and may depend only on `core/domain`, `core/ui` and `core/platform`.
- **Chapter lists page through `chapter_event_list` and `event_remote_keys`, and clearing a chapter removes only its membership and cursor (2026-11-04).** Why: deleting an event cascades to its sessions, so clear-then-insert would wipe the offline schedule. Tradeoff: events no list refers to stay in the database until a later sweep.
- **The event schema is shaped for a Now in Android-style sync, without building the sync: `lastSyncedAt`, `deleteEventsByIds`, `chapterEventIds` and `DatabaseTransactionRunner` (2026-11-04).** Why: the WorkManager phase adds `Syncable` / `Synchronizer` on these, so the schema shouldn't need reshaping then.
- **Repository names state their strategy (`OfflineFirst…`, `Network…`), and `dataModule` binds each by concrete class only (2026-11-04).** Why: the name says whether Room is the source of truth, and `repositoryModule` stays the one place that picks fake or real.
- **Check-in is online-only: the summary is cached in memory and recent check-ins page from the network, with no Room tables (2026-11-04).** Why: offline check-in is a Planned area in the contract. Tradeoff: the `observeRecentCheckIns` KDoc still says the local cache; change it or add tables when offline check-in is planned.
- **Repository tests use hand-written `*Api` fakes and a real in-memory database (2026-11-04).** Why: the preferences ask for fakes and result assertions, and DAOs are abstract Room classes.
- **Reusable writes share one `write` call, overloaded on `WriteStrategy` and returning `WriteResult` (2026-11-04).** Why: call sites stay interchangeable and the intent stays visible. Tradeoff: `Pending` can't occur under Persistent, but its branch still has to exist.
- **Persistent writes retry `Unreachable` and 5xx inside the call, with one `Idempotency-Key` per call, and store nothing (2026-11-04).** Why: RSVP and check-in need a live answer, and a re-tap with a new key could show a false `AlreadyCheckedIn` at the door. Tradeoff: a failing write takes about 3 s longer to report, and a 429 isn't retried.
- **OfflineFirst keeps a `synced` flag and `Idempotency-Key` on each feature's own row, with no shared outbox table (2026-11-04).** Why: no new table or handler plumbing, and simple one-row writes stay simple. Tradeoff: no order across writes, so save-then-submit needs handling per feature.
- **Background work uses `dev.brewkits:kmpworkmanager`, and the Android minimum is API 26 (2026-11-04).** Why: it reuses the intellisoft abstraction and leaves a route to iOS `BGTask`. Tradeoff: Android 7 phones can't install the app.
- **The manifest removes the library's `SCHEDULE_EXACT_ALARM` (2026-11-04).** Why: nothing needs an exact alarm, and Play restricts that permission.
- **`Android254Application` owns app-wide startup (2026-11-04).** Why: a worker can start the process with no activity, and its crashes must reach Sentry.
- **`AppWorkerFactory` resolves a worker's dependencies when it runs (2026-11-04).** Why: building them in `onCreate` would create the HTTP client on the main thread on every cold start. Tradeoff: a broken binding shows at run time, so a Robolectric test builds each worker.
- **Sync follows Now in Android by default, and each departure needs a recorded reason (2026-11-04).** Why: reviewers can compare against a known pattern, and one source stops the design drifting.
- **`snapshotSync` replaces `changeListSync` (2026-11-04).** Why: the contract has no change lists. Tradeoff: each sync re-reads the whole list.
- **A snapshot fetches every page before writing, and deletes an event only if no other chapter lists it (2026-11-04).** Why: a partial list would look like deletions, and deleting cascades to sessions. Tradeoff: a chapter whose events were all removed keeps them until a sync returns at least one event.
- **A sync that finds one already running returns `Success` without syncing (2026-11-04).** Why: the running sync is doing the same work. Tradeoff: a sync starting just as another ends is skipped.
- **Sync runs on start and every 6 hours, and retries on failure; re-send runs every 15 minutes and doesn't retry (2026-11-04).** Why: event lists change rarely and sync costs mobile data, while a stuck write is something the user is waiting on.
- **`SyncManager` lives in `core/domain`, with `NoOpSyncManager` bound by default (2026-11-04).** Why: features may not depend on `core/data`. Tradeoff: on iOS `isSyncing` is always false until iOS background work exists.
- **One switch, `BACKGROUND_WORK_ENABLED`, keeps background work off in fake mode (2026-11-04).** Why: sync would call a placeholder host and fill a database nothing reads. Tradeoff: the workers don't run in production until it flips.
- **`Syncable` lives in `core/domain`, and `SyncWorker` takes an explicit list (2026-11-04).** Why: the switch is global, but repositories go real one at a time. Tradeoff: each repository is added by hand, and the swap to real must happen with the switch.
- **Coverage uses a pinned JaCoCo agent and a self-hosted badge (2026-11-04).** Why: the toolchain has no coverage option, Kover needs Gradle, and the repo is private. Tradeoff: no per-PR report, and each push to `main` runs the tests twice.
- **Each module using the Koin compiler plugin sets a unique `moduleId` (2026-11-04).** Why: the plugin verifies modules across core modules, and Amper doesn't set the ID, so the app build otherwise fails on a duplicate hints class.
- **Fakes share one `FakeConditions`, as they share `FakeSession`. Reads and writes fail separately, and an injected failure comes before a fake's own rules and changes no state (2026-11-11).** Why: it reproduces a failed write over data still on screen, and offline with a cache, and matches a network failure arriving before any server answer. Tradeoff: the debug menu can't fail one repository alone; a test can, by giving one fake its own instance.
- **Fake conditions are switched from a debug menu in `shared/src/debug/`, reachable only from Profile when `BuildFlags.isDebug` is true (2026-11-11).** Why: Loading, Error and Offline states change without a rebuild, and fakes must never be switchable in a release build. Tradeoff: Play internal builds aren't debuggable, so beta testers don't get it; the Profile feature must keep the entry; no menu on iOS until iOS checks return.
- **`BuildFlags.isDebug` defaults to false, and only Android overrides it, from `FLAG_DEBUGGABLE` (2026-11-11).** Why: a missed binding must leave the menu off.
- **`ConnectivityMonitor` is bound to `DebugConnectivityMonitor`, which wraps the platform monitor and reports offline while the `offline` condition is on (2026-11-11).** Why: offline UI reads `ConnectivityMonitor`, which is real even on fakes. Tradeoff: the wrapper runs in release builds too, passing the real value through; it goes when fakes leave the app.
- **Compose UI tests are on hold, because the Kotlin Toolchain doesn't put library R classes on the unit-test classpath, so Compose can't run under Robolectric (2026-11-11).** Why: a JVM desktop target is medium-sized (jvm on all 8 modules in `shared`'s closure, about 12 actuals, Room's bundled SQLite driver unproven on the host JVM), and moving to Gradle costs too much before the MVP. Tradeoff: shell and navigation UI are untested on CI and checked by hand. The Gradle-or-desktop choice is made right after the MVP ships, and it also decides screenshot testing, which needs a Gradle plugin.
- **`AesGcmCipher`'s AndroidKeyStore path isn't tested on the host; it goes to real-device QA (2026-11-11).** Why: a fake JCA provider would test the fake, not a phone failing to create a key.
- **Search reads from the network and keeps no Room list (2026-11-12).** `MemberRepository.searchMembers` and `JobRepository.observeJobs` page through `NetworkPagingSource`. Each loaded member or job is still stored, so its detail screen opens from the cache. Why: a cache keyed by every query and filter set needs membership rows per query, and stale queries pile up until a sweep. Tradeoff: searching offline shows the Offline state. Both interface KDocs still say "pages come from the local cache"; change them when those interfaces are next edited.
- **Talk drafts, submits and panel invites queue offline (2026-11-12).** Each stores its change on the submission's own row with a `synced` flag, its pending operation and its `Idempotency-Key`, and a pending submit re-sends an unsynced draft first. Why: a speaker on a flaky venue network shouldn't lose a proposal. Tradeoff: a queued submit can come back rejected, and the submission then shows `Failed` with the reason, so Call for Speakers must design that state.
- **A queued write returns `Success` with the stored value (2026-11-12).** Why: the draft is safe and visible, so an error message would contradict the screen. Tradeoff: callers read `TalkSubmission.sync` to tell sent from queued, and `Failure` is kept for writes never stored and for permanent server answers.
- **`TalkSubmission` carries a `SyncStatus` (`Synced`, `Pending`, `Failed(error)`) (2026-11-12).** Why: a speaker must see that a queued submit was rejected, and why. Tradeoff: a domain change, with a default value so fakes, fixtures and previews stay the same.
- **`Member.homeChapter` is nullable (2026-11-12).** Why: a new member has no home chapter until onboarding's chapter step, and `observeMe()` must still work for them. Tradeoff: every reader of `homeChapter` handles null.
- **Featured jobs embed their sponsor, as the event `Sponsor` shape (2026-11-12).** Why: a sponsor that sponsors no cached event would have no name or logo for the Featured label. Tradeoff: a contract change the backend team must accept. The contract changelog records it, and the network fixtures follow our draft until they do.
- **Connect by code and profile, chapter and topic writes are Persistent (2026-11-12).** They store the server's reply, and the viewer's profile where one comes back, once the server confirms. Why: the connect reply carries the member that "member found" shows, and the KDoc promises server-confirmed results. Tradeoff: these writes fail offline with `Network`. Queueing connect by code waits for Quick connect to decide what that screen shows first.
- **Repeated read and paging shapes are written once in `core/data` (2026-11-12).** `cacheThenFetch` serves single reads, `NetworkPagingSource` serves the two searches, and `CursorRemoteMediator` serves the three cursor-paged lists over one `remote_keys` table. Why: seven repositories repeat the same shapes, and phase 15 wrote the event versions by hand. Tradeoff: a small generic API to learn, and `EventRemoteMediator` stays as it is until it moves onto these helpers.
- **One rejected panel invite fails only that invite (2026-11-16).** Why: a speaker who invites two panelists offline shouldn't lose the draft edit and the other invite because the server rejected one, and the UI can name the invite that failed. Tradeoff: three nullable failure columns on `talk_panelists` and a domain change on `PanelInvite`. A rejected invite stays in the panel as `PanelInvite.sync = Failed(error)` and doesn't touch the talk's own status; the talk is `Failed` only when its own save or submit is rejected. Removing a failed invite waits for the Call for Speakers phase.
- **Server writes never overwrite an unsynced row (2026-11-12).** A refresh, a paged load or a single-submission fetch skips any talk row still waiting to be sent. Why: it follows Now in Android's rule that local changes win until they're pushed, otherwise a refresh during a queued submit would revert the speaker's edit. Tradeoff: a row stuck pending keeps its local values until it's pushed or fails.

## Open questions

- The backend API has only our draft contract (`docs/api/contract.md`, v0.1); its **Open:** items need the backend team. GitHub OAuth is assumed to go through the backend.
- Analytics vendor (decision due around 15 Dec). Crash reporting is Sentry.
