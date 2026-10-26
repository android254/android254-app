# Phase 8: Tasks

```
1. Dependencies, core/navigation and saveable keys (gate)
   └─> 2. Navigator and navigation state logic (core/navigation)
         ├─> 3. Composable navigation state (rememberNavigationState)
         ├─> 12. LocalNavigator and Koin navigation seam
         │     └─> 13. Record the feature api/impl split in docs
         └─> 9. Deep link parser and Navigator.open
4. Android254NavigationBar (core/ui)          ─┐
   └─> 5. Android254NavigationRail (core/ui)   ├─> 6. Adaptive app shell
                                   2 ──────────┘      └─> 7. Placeholder screens and App() wiring (needs 3, 12)
                                                            └─> 10. Deep link inbox and Android entry (needs 9)
                                                                  └─> 11. iOS deep link entry
                                                                        └─> 8. Lint and full test run (needs 13)
```

Tasks 4–5 don't depend on 1–3 and can run first.

---

### Task 1: Navigation dependencies, core/navigation and saveable keys (gate)
**Serves:** R1, R2, R12
**Files:** `libs.versions.toml`, `project.yaml`, `core/navigation/module.yaml`, `core/navigation/src/TopLevelDestination.kt`, `core/navigation/src/NavKeyRegistration.kt`, `shared/module.yaml`, `shared/src/navigation/AppKeys.kt`, `shared/test/navigation/AppKeysTest.kt`, `shared/test@android/navigation/AppKeysSavedStateTest.kt`, `shared/test@ios/navigation/AppKeysSavedStateTest.kt`
**Skill:** navigation-3

- [x] In `libs.versions.toml`, add the newest **stable** versions of `org.jetbrains.androidx.navigation3:navigation3-ui`, `org.jetbrains.androidx.lifecycle:lifecycle-viewmodel-navigation3` (same version as `androidx-lifecycle` if that's compatible), `org.jetbrains.compose.material3:material3-adaptive-navigation-suite` (it must have `NavigationSuiteScaffoldLayout` with a `navigationSuiteType` parameter, 1.4 API; confirm this in the resolved version's sources and record it in NOTES), `org.jetbrains.kotlinx:kotlinx-serialization-core` and, for tests only, `kotlinx-serialization-json`, all matching the project's Compose Multiplatform version. If only a prerelease exists for one of them, report it in NOTES instead of picking it.
- [x] Add a `core/navigation` module (Kotlin Multiplatform library, package `ke.kotlinke.android254.core.navigation`, set up like `core/ui`'s `module.yaml`) to `project.yaml`. It exports Navigation 3, lifecycle-viewmodel-navigation3 and kotlinx-serialization-core, and depends on Koin as `shared` does. It must not depend on `shared` or `core/ui`. `shared` depends on it and on the navigation-suite artifact. Enable the kotlinx.serialization compiler plugin for both modules the Toolchain way (check the Toolchain docs; record the exact setting in NOTES).
- [x] In `core/navigation`, add `@Serializable enum class TopLevelDestination { Home, Events, Community, Profile }` (no keys: a tab's root is the first key in its stack). Add `class NavKeyRegistration(val register: PolymorphicModuleBuilder<NavKey>.() -> Unit)` and `fun savedStateConfigurationOf(registrations: List<NavKeyRegistration>): SavedStateConfiguration`, which puts every registration under one `polymorphic(NavKey::class)`.
- [x] In `shared/src/navigation/AppKeys.kt` (package `ke.kotlinke.android254.navigation`), add `@Serializable sealed interface AppKey : NavKey` with `data object HomeRoot`, `EventsRoot`, `CommunityRoot`, `ProfileRoot`, and `@Serializable data class PlaceholderDetail(val tab: TopLevelDestination, val depth: Int)`. Add `val appRootKeys: Map<TopLevelDestination, NavKey>` (each tab to its root), `val appKeyRegistration: NavKeyRegistration` registering every `AppKey` subclass, and `val appSavedStateConfiguration = savedStateConfigurationOf(listOf(appKeyRegistration))`.
- [x] Tests (kotlin.test, no commas in names), five keys each: `shared/test/navigation/AppKeysTest.kt` round-trips every key as `NavKey` through a `Json` built from `appSavedStateConfiguration`'s `serializersModule` with `PolymorphicSerializer(NavKey::class)`, and each equals its original. `shared/test@android/navigation/AppKeysSavedStateTest.kt` (Robolectric) and `shared/test@ios/navigation/AppKeysSavedStateTest.kt` round-trip through `encodeToSavedState`/`decodeFromSavedState` with `appSavedStateConfiguration`.
- [x] Check: `./kotlin build -m navigation -p android`, `./kotlin test -m shared -p android` and `./kotlin test -m shared -p iosSimulatorArm64` (with `DEVELOPER_DIR` set as in the walkthrough) pass. **If the serialization plugin, the new module or Navigation 3 won't build under the Toolchain on either platform, stop and report BLOCKED. Don't work around it.**
- [x] Commit: `build: add core/navigation, navigation 3 and saveable app keys`

### Task 2: Navigator and navigation state logic
**Serves:** R3, R4, R5, R7, R12
**Files:** `core/navigation/src/NavigationState.kt`, `core/navigation/src/Navigator.kt`, `core/navigation/test/NavigatorTest.kt`
**Skill:** navigation-3

- [x] In `core/navigation`, `class NavigationState(currentTab: MutableState<TopLevelDestination>, val backStacks: Map<TopLevelDestination, NavBackStack<NavKey>>)` with `var currentTab`, `val visibleKeys: List<NavKey>` (Home's stack, then the current tab's stack when it isn't Home), and `val showsNavigation: Boolean` (true when the current stack holds only its root, its first key). The start tab is always `Home`.
- [x] `interface Navigator` with `push(key: NavKey)` (adds to the current tab's stack), `selectTab(tab)` (switches; if `tab` is already current, removes everything above its root), and `goBack(): Boolean` (pops if the stack is above its root; at another tab's root switches to Home; at Home's root returns `false` and changes nothing). `class AppNavigator(private val state: NavigationState) : Navigator` implements it.
- [x] Tests in `NavigatorTest` (declare test-only root and detail keys in the test file; build `NavigationState` directly from `NavBackStack(root)` per tab and `mutableStateOf(Home)`, assert `visibleKeys`, `currentTab` and `showsNavigation`):
  - push on Events, switch to Profile, switch back: Events still shows its detail;
  - back from a detail pops it;
  - back at Events' root goes to Home with Home's pushed detail intact;
  - back at Home's root returns `false` and leaves the state unchanged;
  - reselecting Events with two details pops to Events' root and leaves Home's stack alone;
  - `showsNavigation` is false after a push and true after popping back.
- [x] Check: `./kotlin test -m navigation -p android`
- [x] Commit: `feat(core/navigation): add per-tab navigation state and navigator`

### Task 3: Composable navigation state
**Serves:** R8, R12
**Files:** `core/navigation/src/RememberNavigationState.kt`
**Skill:** navigation-3

- [x] In `core/navigation`, add `@Composable fun rememberNavigationState(rootKeys: Map<TopLevelDestination, NavKey>, configuration: SavedStateConfiguration): NavigationState`. It saves `currentTab` with `rememberSerializable` (or `rememberSaveable` with the enum) and creates one `rememberNavBackStack(configuration, rootKeys.getValue(tab))` per `TopLevelDestination`, following the multiple-back-stacks recipe.
- [x] Add `@Composable fun NavigationState.toDecoratedEntries(entryProvider: (NavKey) -> NavEntry<NavKey>): List<NavEntry<NavKey>>`. It gives each tab's stack its own `rememberSaveableStateHolderNavEntryDecorator()` and `rememberViewModelStoreNavEntryDecorator()`, and returns the entries for `visibleKeys` in order.
- [x] No new tests here: the logic is covered by task 2 and the key registration by task 1. Note in NOTES anything that differs from the recipe because of the multiplatform API.
- [x] Check: `./kotlin build -m navigation -p android` and `./kotlin build -m navigation -p iosSimulatorArm64` pass.
- [x] Commit: `feat(core/navigation): remember navigation state across recreation`

### Task 4: Android254NavigationBar
**Serves:** R6, NF1
**Files:** `core/ui/src/components/NavigationBar.kt`, `core/ui/src/theme/` (tokens only if Figma needs new ones), `core/ui/README.md`

- [x] Read `core/ui/README.md` first. In Figma, find the navigation bar component with `search_design_system` / `get_design_context` (load the `figma:figma-design-to-code` skill first). Record the node ID in NOTES. **If Figma's variants or slots don't fit the API below, stop and report BLOCKED with what differs.**
- [x] Add `data class NavigationItem(val label: String, val icon: DrawableResource, val selectedIcon: DrawableResource = icon)` and `@Composable fun Android254NavigationBar(items: List<NavigationItem>, selectedIndex: Int, onItemClick: (Int) -> Unit, modifier: Modifier = Modifier)`, matching Figma's sizes, colours, indicator and type with theme tokens only. Items are a `selectableGroup` of `Role.Tab` with `selected` semantics, at least 48dp, with the shared focus ring and state layer, and the indicator colour change goes through `effectsSpec`. Labels are single-line with an ellipsis. It pads for the navigation-bar window insets.
- [x] Previews at the bottom of the file with `@Android254ComponentPreviews` in `ComponentPreviewWrapper`, using a `@PreviewParameter` provider over the selected index (0–3) with the Home, Events (`Event`), Community (`Groups`) and Profile (`Person`/`PersonFilled`) icons, plus one interactive preview that switches selection.
- [x] Add a "Navigation bar" section to `core/ui/README.md` (use when, signature, accessibility, Figma node).
- [x] Check: the previews match Figma in light and dark at font scales 1.0 and 2.0; `./kotlin build -m ui -p android` passes.
- [x] Commit: `feat(core/ui): add navigation bar`

### Task 5: Android254NavigationRail
**Serves:** R6, NF1
**Files:** `core/ui/src/components/NavigationRail.kt`, `core/ui/README.md`

- [x] Find Figma's navigation rail component as in task 4, and record its node ID. Same rule: stop if it doesn't fit.
- [x] Add `@Composable fun Android254NavigationRail(items: List<NavigationItem>, selectedIndex: Int, onItemClick: (Int) -> Unit, modifier: Modifier = Modifier, header: @Composable (ColumnScope.() -> Unit)? = null)`, reusing `NavigationItem` and any item composable shared with the bar (extract it into one internal composable rather than duplicating it). It has the same semantics, touch target, focus and motion rules as the bar, and pads for the system-bar and display-cutout insets on its side.
- [x] Previews as in task 4 (selected-index provider, plus interactive), in a tall wrapper so the rail's height shows.
- [x] Add a "Navigation rail" section to `core/ui/README.md`.
- [x] Check: the previews match Figma; `./kotlin build -m ui -p android` passes.
- [x] Commit: `feat(core/ui): add navigation rail`

### Task 6: Adaptive app shell
**Serves:** R6, R7
**Files:** `shared/src/navigation/AppShell.kt`, `shared/src/navigation/NavigationLayout.kt`, `shared/composeResources/values/strings.xml`, `shared/test/navigation/NavigationLayoutTest.kt`

- [x] `enum class NavigationLayout { Bar, Rail }` and `fun navigationLayoutFor(widthDp: Int): NavigationLayout` (below 600 → `Bar`, otherwise `Rail`). Test in `NavigationLayoutTest`: 360 and 599 → Bar, 600 and 840 → Rail.
- [x] Tab label strings `tab_home`, `tab_events`, `tab_community`, `tab_profile` ("Home", "Events", "Community", "Profile") in `shared/composeResources/values/strings.xml`.
- [x] Stateless `@Composable fun AppShellContent(selectedTab: TopLevelDestination, onTabClick: (TopLevelDestination) -> Unit, showsNavigation: Boolean, layout: NavigationLayout, modifier: Modifier = Modifier, content: @Composable () -> Unit)`. It uses `NavigationSuiteScaffoldLayout` with `navigationSuiteType` `ShortNavigationBarCompact` for `Bar` and `WideNavigationRailCollapsed` for `Rail` (or the closest types in the resolved version; note them), and `Android254NavigationBar`/`Android254NavigationRail` as `navigationSuite`. A `rememberNavigationSuiteScaffoldState()` is driven by `showsNavigation` through `show()`/`hide()`, or `snapTo` under `LocalReduceMotion`.
- [x] `@Composable fun AppShell(navigator: Navigator, state: NavigationState, content: @Composable () -> Unit)` reads the window width from `currentWindowAdaptiveInfo()` (or `LocalWindowInfo`), and passes `state.currentTab`, `navigator::selectTab` and `state.showsNavigation` to `AppShellContent`.
- [x] Previews of `AppShellContent` at the bottom of the file with `@Android254ScreenPreviews` in `ScreenPreviewWrapper`. Use a `@PreviewParameter` over (layout × showsNavigation) and a plain placeholder `Box` as content.
- [x] Check: `./kotlin test -m shared -p android` passes; previews show the bar at 360/412dp and the rail at 600dp.
- [x] Commit: `feat(shared): add adaptive navigation shell`

### Task 7: Placeholder screens and App() wiring
**Serves:** R3, R8, R9, R13
**Files:** `shared/src/navigation/PlaceholderScreens.kt`, `shared/src/navigation/PlaceholderNavigation.kt`, `shared/src/navigation/AppNavigation.kt`, `shared/src/di/AppModule.kt`, `shared/test/AppModuleTest.kt`, `shared/src/App.kt`, `shared/composeResources/values/strings.xml`, `shared/src/Greeting.kt`

- [ ] Strings: `placeholder_root_body` ("%1$s is coming soon."), `placeholder_open_detail` ("Open detail"), `placeholder_detail_title` ("Detail %1$d"), `placeholder_back` ("Back").
- [ ] `PlaceholderRootContent(title: String, onOpenDetail: () -> Unit, modifier)` and `PlaceholderDetailContent(depth: Int, onOpenDetail: () -> Unit, onBack: () -> Unit, modifier)`, built from `core/ui` components (`StateMessage` or `SectionHeader` plus `Button`, and an `IconButton` back with `contentDescription`). Read `core/ui/README.md` first. Each has `@Android254ScreenPreviews` in `ScreenPreviewWrapper`; the detail preview uses a depth provider (1, 3). `PlaceholderRootRoute(tab)` and `PlaceholderDetailRoute(key)` read `LocalNavigator.current` and pass its `push`/`goBack` to the Content.
- [ ] In `PlaceholderNavigation.kt`, `val placeholderNavigationModule = module { ... }` registers the screens the way a feature would (R13): `navigation<HomeRoot> { PlaceholderRootRoute(Home) }` and the same for each root, `navigation<PlaceholderDetail> { PlaceholderDetailRoute(it) }` (pushing `PlaceholderDetail(tab, depth + 1)`), and `navKeys("app", appKeyRegistration)`. Include it in `appModule`'s modules. Extend `AppModuleTest`: the loaded modules give five entry installers, and the Koin-built configuration round-trips `PlaceholderDetail(Events, 2)` through `Json`.
- [ ] `@Composable fun AppNavigation()` builds the configuration and entry provider from Koin (task 12's helpers), holds `rememberNavigationState(appRootKeys, configuration)` and a remembered `AppNavigator`, and shows `CompositionLocalProvider(LocalNavigator provides navigator) { AppShell { NavDisplay(entries = state.toDecoratedEntries(entryProvider), onBack = { if (!navigator.goBack()) <let the platform handle back> }) } }`. Make sure back at Home's root still leaves the app on Android: register the back handler only when `goBack` would handle it, e.g. `NavDisplay`'s own back is enabled only when `visibleKeys.size > 1`.
- [ ] Replace `App()`'s demo column with `AppNavigation()` inside `Android254Theme { ToastProvider { ... } }`. Remove the demo button, greeting and image, delete `Greeting.kt` if nothing else uses it, and keep `koinInject` of `appName` only if it's still used (otherwise drop it and keep `AppModuleTest` passing).
- [ ] Check: `./kotlin build -m androidApp -p android` and `./kotlin test -m shared -p android` pass. Ask the user before any emulator run for the R8 recreation check.
- [ ] Commit: `feat(shared): host placeholder tabs in the navigation shell`

### Task 8: Lint and full test run
**Serves:** R1, NF2

- [ ] `scripts/lint.sh --format`, then `scripts/lint.sh` once, fixing any violations without suppressions or baselines.
- [ ] `./kotlin test -m navigation -p iosSimulatorArm64`, `./kotlin test -m shared -p iosSimulatorArm64` and `./kotlin build -m shared -p iosSimulatorArm64` pass (with `DEVELOPER_DIR` set).
- [ ] Check: `scripts/lint.sh` exits 0; `./kotlin test -p android` passes.
- [ ] Commit: `chore: format and lint navigation shell`

### Task 9: Deep link parser and Navigator.open
**Serves:** R10, R12
**Files:** `core/navigation/src/DeepLink.kt`, `core/navigation/src/Navigator.kt`, `core/navigation/test/NavigatorTest.kt`, `shared/src/navigation/DeepLinks.kt`, `shared/test/navigation/DeepLinkTest.kt`
**Skill:** navigation-3

- [x] In `core/navigation`, add `data class DeepLink(val tab: TopLevelDestination, val stack: List<NavKey>)`. In `shared/src/navigation/DeepLinks.kt`, add `fun parseDeepLink(uri: String): DeepLink?` as R10 states. Use plain string parsing in common code; no platform URI classes. Tab hosts are `home`, `events`, `community` and `profile`, and the stack is `[appRootKeys.getValue(tab), PlaceholderDetail(tab, 1), …, PlaceholderDetail(tab, depth)]`.
- [x] Add `fun open(link: DeepLink)` to `Navigator` and `AppNavigator`: it sets `currentTab = link.tab` and replaces that tab's `NavBackStack` contents with `link.stack` (clear, then add all). Other stacks are untouched.
- [x] `DeepLinkTest` in `shared` (kotlin.test, no commas in names): `android254://events` → Events with `[EventsRoot]`; `android254://profile/detail/3` → Profile with root plus details 1–3; a trailing `/` is accepted; `https://events`, `android254://jobs`, `android254://events/detail/0`, `android254://events/detail/11`, `android254://events/detail/x` and `android254://events/detail/2/extra` → `null`.
- [x] `NavigatorTest` in `core/navigation` (test-only keys): with a detail pushed on Home and on Events, `open(DeepLink(Events, listOf(eventsRoot, detail1, detail2)))` makes `visibleKeys` Home's stack followed by `[eventsRoot, detail1, detail2]`, and Home's stack is unchanged. Then three `goBack()` calls give `detail1`, then `eventsRoot`, then Home.
- [x] Check: `./kotlin test -m navigation -p android` and `./kotlin test -m shared -p android`
- [x] Commit: `feat: parse deep links into tab back stacks`

### Task 10: Deep link inbox and Android entry
**Serves:** R11
**Files:** `shared/src/navigation/DeepLinkInbox.kt`, `shared/src/navigation/AppNavigation.kt`, `shared/src/di/AppModule.kt`, `shared/test/AppModuleTest.kt`, `androidApp/` (manifest and `MainActivity`)

- [ ] Add `class DeepLinkInbox { val events = Events<String>(); fun send(uri: String) = events.send(uri) }` (reuse `core/ui`'s `Events`; read its README section first). Bind it as a Koin `single` in `appModule`. Add a top-level `fun handleDeepLink(uri: String)` in `shared` that resolves the inbox from Koin and sends to it.
- [ ] In `AppNavigation()`, `koinInject<DeepLinkInbox>()` and `CollectEvents(inbox.events) { uri -> parseDeepLink(uri)?.let(navigator::open) }`.
- [ ] Android: add the intent filter from R11 to `MainActivity` in the manifest, and set `android:launchMode="singleTop"`. In `MainActivity`, call `handleDeepLink(it)` with `intent.data?.toString()` in `onCreate` only when `savedInstanceState == null`, and in `onNewIntent`. Do this after `initKoin()`.
- [ ] Test: extend `AppModuleTest` to assert that `DeepLinkInbox` resolves and that two `get<DeepLinkInbox>()` calls return the same instance.
- [ ] Check: `./kotlin test -m shared -p android` and `./kotlin build -m androidApp -p android` pass. Ask the user before running the `adb` check in R11.
- [ ] Commit: `feat: route android254 deep links on Android`

### Task 11: iOS deep link entry
**Serves:** R11
**Files:** `iosApp/` (`iosApp.swift`, `src/ViewController.kt`, Info.plist or the Toolchain's iOS app settings)

- [ ] Register the `android254` URL scheme for the iOS app (`CFBundleURLTypes`), wherever the Toolchain's `iosApp` module keeps Info.plist entries. Record the exact place in NOTES.
- [ ] In `iosApp/src/ViewController.kt`, add `fun handleDeepLink(url: String)` that calls `shared`'s `handleDeepLink`. It must be safe before `viewController()` runs: call `initKoin()` first, which is idempotent.
- [ ] In `iosApp.swift`, add `.onOpenURL { url in ViewControllerKt.handleDeepLink(url: url.absoluteString) }` (adjust the Kotlin export name to what the framework generates) to the view that hosts the Compose controller.
- [ ] Check: `./kotlin build -m iosApp -p iosSimulatorArm64` passes (with `DEVELOPER_DIR` set). Ask the user before booting a simulator for the `xcrun simctl openurl` check in R11.
- [ ] Commit: `feat(ios): route android254 deep links on iOS`

### Task 12: LocalNavigator and Koin navigation seam
**Serves:** R12, R13
**Files:** `core/navigation/src/LocalNavigator.kt`, `core/navigation/src/KoinNavigation.kt`, `core/navigation/test/KoinNavigationTest.kt`
**Skill:** navigation-3

- [ ] `val LocalNavigator = staticCompositionLocalOf<Navigator> { error("No Navigator provided; wrap the content in AppNavigation") }`.
- [ ] In `KoinNavigation.kt`: `typealias EntryInstaller = EntryProviderScope<NavKey>.() -> Unit`; `inline fun <reified K : NavKey> Module.navigation(noinline content: @Composable (K) -> Unit)`, which declares a `single<EntryInstaller>` qualified by `named(K::class.qualifiedName!!)` (or the multiplatform-safe class name) that installs `entry<K> { content(it) }`; and `fun Module.navKeys(name: String, registration: NavKeyRegistration)`, a `single` qualified by `named("navKeys:$name")`. Qualifiers keep two modules' declarations from overriding each other.
- [ ] Collectors for `shared`: `fun Koin.navigationEntryProvider(): (NavKey) -> NavEntry<NavKey>` (an `entryProvider { getAll<EntryInstaller>().forEach { it() } }`) and `fun Koin.navigationSavedStateConfiguration(): SavedStateConfiguration` (`savedStateConfigurationOf(getAll())`). A KDoc on `navigation<K>` says to always use it, never a bare `single<EntryInstaller>`.
- [ ] `KoinNavigationTest` (kotlin.test, test-only keys, a `koinApplication { modules(...) }` per test, no global Koin): two modules each declaring one `navigation<K>` give two installers, and the entry provider returns an entry for each key; two `navKeys` registrations in different modules give a configuration whose `serializersModule` round-trips a key from each through `Json`.
- [ ] Check: `./kotlin test -m navigation -p android` and `./kotlin build -m navigation -p iosSimulatorArm64` pass.
- [ ] Commit: `feat(core/navigation): add LocalNavigator and Koin navigation entries`

### Task 13: Record the feature api/impl split in docs
**Serves:** R14
**Files:** `docs/architecture.md`

- [ ] In `docs/architecture.md`, add `core/navigation` to "Modules", update "Key patterns → Navigation", and add a "Decisions" entry (dated 2026-10-26) on feature navigation modules: a feature is `:feature:<name>:api` (its `@Serializable` keys and their `NavKeyRegistration`) plus `:feature:<name>:impl` (screens, ViewModels, and a Koin module with `navigation<K> { … }` and `navKeys(…)`); an impl depends only on `core/*` and other features' `api`, never another `impl`; `:shared` loads every impl's Koin module and builds `NavDisplay` from `navigationEntryProvider()`; Routes navigate through `LocalNavigator`, and Content stays callback-only; a tab's root key moves from `shared`'s `AppKeys.kt` to its feature's `api` when that feature arrives. Note why the seam is ours and not Koin's experimental `koin-compose-navigation3`, and that a bare `single<EntryInstaller>` silently overrides another.
- [ ] Check: the entry names R12 and R13's helpers as they exist in the code (`grep` each name in `core/navigation/src`).
- [ ] Commit: `docs: record feature api and impl navigation modules`
