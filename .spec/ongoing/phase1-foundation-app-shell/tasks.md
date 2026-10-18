# Phase 1: Tasks

```
1. core/ui module
   ├─> 2. Colour tokens
   │     └─> 3. Type, shape and spacing tokens
   │           └─> 4. Theme, preview wrappers and annotations
   │                 └─> 7. Tab placeholder screens
   │                       └─> 8. Adaptive shell + entry points
   ├─> 5. Metro DI ──────────────┘ (7 uses the graph)
   └─> 6. Navigation 3 state ─────────> 8
```

---

### Task 1: Create the core/ui module
**Serves:** R1
**Files:** `project.yaml`, `core/ui/module.yaml`, `core/ui/src/`, `shared/module.yaml`

- [ ] Add `core/ui` to `modules` in `project.yaml`.
- [ ] Create `core/ui/module.yaml` as `kmp/lib` with platforms `[android, iosArm64, iosSimulatorArm64]`, compose enabled, and dependencies `$compose.runtime`, `$compose.foundation`, `$compose.material3`, `$compose.ui`, `$compose.components.resources`, `$compose.preview`. Add `$compose.uiTooling` under `dependencies@android`. Set compose resources `packageName: ke.kotlinke.android254.core.ui.resources` with `exposedAccessors: true`.
- [ ] Add `core/ui/src/CoreUi.kt` with package `ke.kotlinke.android254.core.ui` and an `internal const val CORE_UI = "core-ui"` so the module compiles.
- [ ] Add `- //core/ui` to `shared/module.yaml` dependencies (exported so app modules see it, if the Toolchain needs `exported: true`).
- [ ] Check: `./kotlin build` passes.
- [ ] Commit: `chore: add core/ui design-system module`

### Task 2: Colour tokens
**Serves:** R2
**Files:** `core/ui/src/theme/Color.kt`, `core/ui/src/theme/ExtendedColors.kt`, `core/ui/test/theme/ColorTokensTest.kt`

- [ ] In `Color.kt`, define `internal val LightColors: ColorScheme` and `internal val DarkColors: ColorScheme` with every role from README → Design system → Colour. Fill the rest from Figma's Foundations page (node `50:235`, Color collection): primary, secondary, tertiary and error families; surface and container roles; outline `#7A7487` (light); inverse roles.
- [ ] In `ExtendedColors.kt`, add `@Immutable data class ExtendedColors(success, onSuccess, successContainer, onSuccessContainer, warning, onWarning, warningContainer, onWarningContainer)`, with `LightExtendedColors` (success `#006C47`, warning `#904D03`, …) and `DarkExtendedColors` (success `#71DAA6`, warning `#FFB77D`, …) and `val LocalExtendedColors = staticCompositionLocalOf { LightExtendedColors }`.
- [ ] Test: in `ColorTokensTest`, assert `LightColors.primary == Color(0xFF6633E5)`, `DarkColors.primary == Color(0xFFCDBDFF)`, `LightColors.surface == Color(0xFFFBF8FF)`, `DarkColors.surface == Color(0xFF12131A)`, `LightExtendedColors.success == Color(0xFF006C47)` and `DarkExtendedColors.warning == Color(0xFFFFB77D)`.
- [ ] Check: `./kotlin test -m core/ui` passes.
- [ ] Commit: `feat: add Android254 colour tokens`

### Task 3: Typography, shape and spacing tokens
**Serves:** R3
**Files:** `core/ui/composeResources/font/`, `core/ui/src/theme/Type.kt`, `core/ui/src/theme/Shape.kt`, `core/ui/src/theme/Spacing.kt`, `core/ui/test/theme/TypeShapeSpacingTest.kt`

- [ ] Add OFL font files to `core/ui/composeResources/font/`, downloaded from the google/fonts GitHub repo: SpaceGrotesk Bold, Inter Regular and SemiBold, JetBrainsMono Bold and Medium. Use lowercase snake_case file names, e.g. `space_grotesk_bold.ttf`.
- [ ] In `Type.kt`, add `@Composable fun android254Typography(): Typography` matching README → Typography:
  - display, headline and titleLarge: Space Grotesk Bold
  - titleMedium/Small and labels: Inter SemiBold
  - body: Inter Regular
  - Use the exact sizes and line heights, e.g. displayLarge 48/56 and bodyMedium 14/22.
- [ ] Also add `@Immutable data class MonoTypography(meta, overline, code)` (JetBrains Mono Bold 11/16, Bold 11/16, Medium 13/20) and `LocalMonoTypography`.
- [ ] In `Shape.kt`, add `val Android254Shapes = Shapes(extraSmall = RoundedCornerShape(4.dp), small = 8.dp, medium = 12.dp, large = 16.dp, extraLarge = 24.dp)`.
- [ ] In `Spacing.kt`, add `@Immutable data class Spacing(screenMargin = 16.dp, cardPadding = 16.dp, stackGap = 12.dp, inlineGap = 8.dp, sectionGap = 32.dp)` and `LocalSpacing`.
- [ ] Test: assert `Android254Shapes.extraLarge == RoundedCornerShape(24.dp)`, `Spacing().sectionGap == 32.dp`, and the font sizes and line heights of the type scale. Build the scale with a non-composable helper that takes the font families, so the test needs no compose runtime.
- [ ] Check: `./kotlin test -m core/ui` passes.
- [ ] Commit: `feat: add typography, shape and spacing tokens`

### Task 4: Theme, preview wrappers and grouped annotations
**Serves:** R4
**Files:** `core/ui/src/theme/Android254Theme.kt`, `core/ui/src/preview/PreviewWrappers.kt`, `core/ui/src/preview/PreviewAnnotations.kt`, `core/ui/src/theme/ThemePreviews.kt`

- [ ] Add `@Composable fun Android254Theme(darkTheme: Boolean = isSystemInDarkTheme(), content: @Composable () -> Unit)`. It wraps `MaterialTheme(colorScheme, typography = android254Typography(), shapes = Android254Shapes)` and provides `LocalExtendedColors`, `LocalMonoTypography` and `LocalSpacing`.
- [ ] Add `object Android254Theme { val extendedColors; val mono; val spacing }` accessors (`@Composable @ReadOnlyComposable` getters).
- [ ] In `PreviewWrappers.kt`, add:
  - `@Composable fun ComponentPreview(darkTheme: Boolean = isSystemInDarkTheme(), content)`: theme → `Surface` → `Box(Modifier.padding(16.dp))`.
  - `@Composable fun ScreenPreview(darkTheme, content)`: theme → `Surface(Modifier.fillMaxSize())`, no padding.
- [ ] In `PreviewAnnotations.kt`, add `@Android254ComponentPreviews` (light, dark, `fontScale = 2f`) and `@Android254ScreenPreviews` (adds widths 360×800, 412×915, 600×960 and 840×1024) as multipreview annotations. Use the `Preview` annotation available in common Compose Multiplatform. If common previews don't support `uiMode`/`fontScale`/size parameters, put these annotations and the theme previews in `src@android/` and note it in the walkthrough.
- [ ] In `ThemePreviews.kt` (previews at the bottom of the file), add `ColorRolesPreview` showing a swatch for every colour role and extended colour, and `TypographyPreview` showing each style name in its style. Both use `ComponentPreview` and `@Android254ComponentPreviews`.
- [ ] Check: `./kotlin build` passes; the previews render in the IDE in light, dark and at 200% font scale.
- [ ] Commit: `feat: add Android254Theme and preview tooling`

### Task 5: Metro dependency injection
**Serves:** R5
**Files:** `libs.versions.toml`, `shared/module.yaml`, `shared/src/di/AppGraph.kt`, `shared/test/di/AppGraphTest.kt`

- [ ] Add Metro (the `dev.zacsweers.metro` compiler plugin and runtime, latest stable) to `libs.versions.toml` and enable it for `shared` in `module.yaml` using the Kotlin Toolchain's compiler-plugin settings. If the Toolchain can't apply the Metro compiler plugin, stop and report blocked; don't switch DI libraries.
- [ ] Create `@DependencyGraph interface AppGraph` in `shared/src/di/` with a `@DependencyGraph.Factory` or `createGraph<AppGraph>()` entry point. Expose a `ViewModelFactory`-style provider that returns tab ViewModels (they are added in Task 7; for now, expose a trivial `@Provides fun appName(): String = "Android254"`).
- [ ] Test: in `AppGraphTest`, create the graph and assert `graph.appName == "Android254"`.
- [ ] Check: `./kotlin test -m shared` passes.
- [ ] Commit: `feat: set up Metro dependency graph`

### Task 6: Navigation 3 tab state
**Serves:** R6
**Files:** `libs.versions.toml`, `shared/module.yaml`, `shared/src/navigation/TopLevelDestination.kt`, `shared/src/navigation/AppNavigationState.kt`, `shared/test/navigation/AppNavigationStateTest.kt`
**Skill:** navigation-3

- [ ] Add JetBrains multiplatform Navigation 3 (`org.jetbrains.androidx.navigation3:navigation3-ui`, latest stable that resolves for `android`, `iosArm64` and `iosSimulatorArm64`) to `libs.versions.toml` and `shared/module.yaml`.
- [ ] Add `enum class TopLevelDestination(val label: String) { Home("Home"), Events("Events"), Community("Community"), Profile("Profile") }` and a `@Serializable sealed interface AppKey : NavKey` with one root key per tab (`HomeKey`, `EventsKey`, `CommunityKey`, `ProfileKey`). Add kotlinx-serialization if keys need it.
- [ ] Add `class AppNavigationState` holding `selected: TopLevelDestination` and one back stack (`SnapshotStateList<AppKey>`) per tab, with these functions:
  - `select(tab)`: switches tabs, keeping the other stacks. Re-selecting the current tab pops it to its root.
  - `push(key)`
  - `pop(): Boolean`: returns false at the tab root.
  - `currentStack`
- [ ] Test: in `AppNavigationStateTest`, push a key on Home, select Events, then select Home again. Assert Home's stack still contains the pushed key. Select Home again and assert it's back at root. Assert `pop()` at root returns false.
- [ ] Check: `./kotlin test -m shared` passes.
- [ ] Commit: `feat: add Navigation 3 tab back stacks`

### Task 7: Tab placeholder screens (Route + Content + MVI)
**Serves:** R5, R7
**Files:** `shared/src/feature/{home,events,community,profile}/`, `shared/src/di/AppGraph.kt`, `shared/test/feature/`

- [ ] For each tab X in Home, Events, Community and Profile:
  - Add `data class XUiState(val title: String, val message: String)`.
  - Add `class XViewModel : ViewModel()` exposing `val state: StateFlow<XUiState>`. Initial values: title = the tab label; message = "Coming soon. We're building this for the January meetup."
  - Add `@Composable fun XRoute(viewModel: XViewModel)`, which collects state and calls `XContent`.
  - Add `@Composable fun XContent(state: XUiState, modifier: Modifier = Modifier)`, which owns its `Scaffold` with a `TopAppBar(title = state.title)` and a centered body text in `onSurfaceVariant` with `Android254Theme.spacing.screenMargin` padding.
- [ ] Provide the four ViewModels from `AppGraph`.
- [ ] Test: for each ViewModel, assert `state.value.title` equals the tab label and the message matches. Use kotlin.test and `kotlinx-coroutines-test` if needed.
- [ ] Add `XContentPreview` at the bottom of each file, using `ScreenPreview` and `@Android254ScreenPreviews`.
- [ ] Check: `./kotlin test -m shared` passes; the previews render.
- [ ] Commit: `feat: add placeholder tab screens`

### Task 8: Adaptive app shell and platform entry points
**Serves:** R7, R8
**Files:** `shared/src/AppShell.kt`, `shared/src/App.kt`, `shared/src/Greeting.kt`, `shared/composeResources/drawable/`, `androidApp/src/MainActivity.kt`, `iosApp/src/ViewController.kt`
**Skill:** adaptive

- [ ] Add `@Composable fun AppShell(state: AppNavigationState, graph: AppGraph)`:
  - Below 600dp window width, a `Scaffold` with a `NavigationBar`.
  - From 600dp, a `Row` with a `NavigationRail` and the content.
  - Items in order Home · Events · Community · Profile, with Material Symbols icons: `home`, `event`/`calendar_month`, `groups`, `person`. Use the filled variant when selected.
  - The content is a `NavDisplay` over `state.currentStack` that maps each root key to its `XRoute`.
- [ ] Add `AppShellContent(selected, onSelect, wide: Boolean, content)` as the stateless part. Add previews at the bottom using `ScreenPreview` and `@Android254ScreenPreviews`, showing the bar at 360 and the rail at 840.
- [ ] Rewrite `App()` as `Android254Theme { AppShell(rememberAppNavigationState(), graph) }`, with the graph created once. Delete `Greeting.kt` and the `compose_multiplatform` drawable, and remove the template button.
- [ ] Update `MainActivity` (handle back with `pop()`, finishing at the tab root) and `iosApp/src/ViewController.kt` to call `App()`. Remove `AppAndroidPreview` or point it at `AppShellContent`.
- [ ] Check: `./kotlin build` and `./kotlin test` pass; `./kotlin run -m androidApp` opens on Home and switching tabs works.
- [ ] Commit: `feat: add adaptive app shell and wire entry points`
