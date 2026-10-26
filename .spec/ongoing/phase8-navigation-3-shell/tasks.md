# Phase 8: Tasks

```
1. Dependencies and saveable keys (gate)
   └─> 2. Navigator and navigation state logic
         ├─> 3. Composable navigation state (rememberNavigationState)
         └─> 9. Deep link parser and Navigator.open
4. Android254NavigationBar (core/ui)          ─┐
   └─> 5. Android254NavigationRail (core/ui)   ├─> 6. Adaptive app shell
                                   2 ──────────┘      └─> 7. Placeholder screens and App() wiring
                                                            └─> 10. Deep link inbox and Android entry (needs 9)
                                                                  └─> 11. iOS deep link entry
                                                                        └─> 8. Lint and full test run
```

Tasks 4–5 don't depend on 1–3 and can run first.

---

### Task 1: Navigation dependencies and saveable keys (gate)
**Serves:** R1, R2
**Files:** `libs.versions.toml`, `shared/module.yaml`, `shared/src/navigation/AppKeys.kt`, `shared/test/navigation/AppKeysTest.kt`
**Skill:** navigation-3

- [ ] In `libs.versions.toml`, add the newest **stable** versions of `org.jetbrains.androidx.navigation3:navigation3-ui`, `org.jetbrains.androidx.lifecycle:lifecycle-viewmodel-navigation3` (same version as `androidx-lifecycle` if that's compatible), `org.jetbrains.compose.material3:material3-adaptive-navigation-suite` (it must have `NavigationSuiteScaffoldLayout` with a `navigationSuiteType` parameter, 1.4 API) and `org.jetbrains.kotlinx:kotlinx-serialization-core`, all matching the project's Compose Multiplatform version. If only a prerelease exists for one of them, report it in NOTES instead of picking it.
- [ ] Add them to `shared/module.yaml` dependencies, and enable the kotlinx.serialization compiler plugin for `shared` the Toolchain way (check the Toolchain docs; record the exact setting in NOTES).
- [ ] In `shared/src/navigation/AppKeys.kt` (package `ke.kotlinke.android254.navigation`), add `@Serializable sealed interface AppKey : NavKey` with `data object HomeRoot`, `EventsRoot`, `CommunityRoot`, `ProfileRoot`, and `@Serializable data class PlaceholderDetail(val tab: TopLevelDestination, val depth: Int)`. Add `enum class TopLevelDestination(val rootKey: AppKey) { Home(HomeRoot), Events(EventsRoot), Community(CommunityRoot), Profile(ProfileRoot) }`, which is `@Serializable` too.
- [ ] Add `val appSavedStateConfiguration: SavedStateConfiguration` that registers every `AppKey` subclass under `polymorphic(NavKey::class)`.
- [ ] Test in `shared/test/navigation/AppKeysTest.kt` (kotlin.test, no commas in names): each of the five keys encodes with `encodeToSavedState(...)` and decodes with `decodeFromSavedState(...)` through `appSavedStateConfiguration` as `NavKey`, and equals the original.
- [ ] Check: `./kotlin test -m shared -p android` and `./kotlin test -m shared -p iosSimulatorArm64` (with `DEVELOPER_DIR` set as in the walkthrough) pass. **If the serialization plugin or Navigation 3 won't build under the Toolchain on either platform, stop and report BLOCKED. Don't work around it.**
- [ ] Commit: `build(shared): add navigation 3 and saveable app keys`

### Task 2: Navigator and navigation state logic
**Serves:** R3, R4, R5, R7
**Files:** `shared/src/navigation/NavigationState.kt`, `shared/src/navigation/Navigator.kt`, `shared/test/navigation/NavigatorTest.kt`
**Skill:** navigation-3

- [ ] `class NavigationState(currentTab: MutableState<TopLevelDestination>, val backStacks: Map<TopLevelDestination, NavBackStack<NavKey>>)` with `var currentTab`, `val visibleKeys: List<NavKey>` (Home's stack, then the current tab's stack when it isn't Home), and `val showsNavigation: Boolean` (true when the current stack holds only its root). The start tab is always `Home`.
- [ ] `class Navigator(private val state: NavigationState)` with `push(key: NavKey)` (adds to the current tab's stack), `selectTab(tab)` (switches; if `tab` is already current, removes everything above its root), and `goBack(): Boolean` (pops if the stack is above its root; at another tab's root switches to Home; at Home's root returns `false` and changes nothing).
- [ ] Tests in `NavigatorTest` (build `NavigationState` directly from `NavBackStack(tab.rootKey)` per tab and `mutableStateOf(Home)`, assert `visibleKeys`, `currentTab` and `showsNavigation`):
  - push on Events, switch to Profile, switch back: Events still shows its detail;
  - back from a detail pops it;
  - back at Events' root goes to Home with Home's pushed detail intact;
  - back at Home's root returns `false` and leaves the state unchanged;
  - reselecting Events with two details pops to `EventsRoot` and leaves Home's stack alone;
  - `showsNavigation` is false after a push and true after popping back.
- [ ] Check: `./kotlin test -m shared -p android`
- [ ] Commit: `feat(shared): add per-tab navigation state and navigator`

### Task 3: Composable navigation state
**Serves:** R8
**Files:** `shared/src/navigation/RememberNavigationState.kt`
**Skill:** navigation-3

- [ ] Add `@Composable fun rememberNavigationState(): NavigationState`. It saves `currentTab` with `rememberSerializable` (or `rememberSaveable` with the enum) and creates one `rememberNavBackStack(appSavedStateConfiguration, tab.rootKey)` per `TopLevelDestination`, following the multiple-back-stacks recipe.
- [ ] Add `@Composable fun NavigationState.toDecoratedEntries(entryProvider: (NavKey) -> NavEntry<NavKey>): List<NavEntry<NavKey>>`. It gives each tab's stack its own `rememberSaveableStateHolderNavEntryDecorator()` and `rememberViewModelStoreNavEntryDecorator()`, and returns the entries for `visibleKeys` in order.
- [ ] No new tests here: the logic is covered by task 2 and the key registration by task 1. Note in NOTES anything that differs from the recipe because of the multiplatform API.
- [ ] Check: `./kotlin build -m shared -p android` and `./kotlin build -m shared -p iosSimulatorArm64` pass.
- [ ] Commit: `feat(shared): remember navigation state across recreation`

### Task 4: Android254NavigationBar
**Serves:** R6, NF1
**Files:** `core/ui/src/components/NavigationBar.kt`, `core/ui/src/theme/` (tokens only if Figma needs new ones), `core/ui/README.md`

- [ ] Read `core/ui/README.md` first. In Figma, find the navigation bar component with `search_design_system` / `get_design_context` (load the `figma:figma-design-to-code` skill first). Record the node ID in NOTES. **If Figma's variants or slots don't fit the API below, stop and report BLOCKED with what differs.**
- [ ] Add `data class NavigationItem(val label: String, val icon: DrawableResource, val selectedIcon: DrawableResource = icon)` and `@Composable fun Android254NavigationBar(items: List<NavigationItem>, selectedIndex: Int, onItemClick: (Int) -> Unit, modifier: Modifier = Modifier)`, matching Figma's sizes, colours, indicator and type with theme tokens only. Items are a `selectableGroup` of `Role.Tab` with `selected` semantics, at least 48dp, with the shared focus ring and state layer, and the indicator colour change goes through `effectsSpec`. Labels are single-line with an ellipsis. It pads for the navigation-bar window insets.
- [ ] Previews at the bottom of the file with `@Android254ComponentPreviews` in `ComponentPreviewWrapper`, using a `@PreviewParameter` provider over the selected index (0–3) with the Home, Events (`Event`), Community (`Groups`) and Profile (`Person`/`PersonFilled`) icons, plus one interactive preview that switches selection.
- [ ] Add a "Navigation bar" section to `core/ui/README.md` (use when, signature, accessibility, Figma node).
- [ ] Check: the previews match Figma in light and dark at font scales 1.0 and 2.0; `./kotlin build -m ui -p android` passes.
- [ ] Commit: `feat(core/ui): add navigation bar`

### Task 5: Android254NavigationRail
**Serves:** R6, NF1
**Files:** `core/ui/src/components/NavigationRail.kt`, `core/ui/README.md`

- [ ] Find Figma's navigation rail component as in task 4, and record its node ID. Same rule: stop if it doesn't fit.
- [ ] Add `@Composable fun Android254NavigationRail(items: List<NavigationItem>, selectedIndex: Int, onItemClick: (Int) -> Unit, modifier: Modifier = Modifier, header: @Composable (ColumnScope.() -> Unit)? = null)`, reusing `NavigationItem` and any item composable shared with the bar (extract it into one internal composable rather than duplicating it). It has the same semantics, touch target, focus and motion rules as the bar, and pads for the system-bar and display-cutout insets on its side.
- [ ] Previews as in task 4 (selected-index provider, plus interactive), in a tall wrapper so the rail's height shows.
- [ ] Add a "Navigation rail" section to `core/ui/README.md`.
- [ ] Check: the previews match Figma; `./kotlin build -m ui -p android` passes.
- [ ] Commit: `feat(core/ui): add navigation rail`

### Task 6: Adaptive app shell
**Serves:** R6, R7
**Files:** `shared/src/navigation/AppShell.kt`, `shared/src/navigation/NavigationLayout.kt`, `shared/composeResources/values/strings.xml`, `shared/test/navigation/NavigationLayoutTest.kt`

- [ ] `enum class NavigationLayout { Bar, Rail }` and `fun navigationLayoutFor(widthDp: Int): NavigationLayout` (below 600 → `Bar`, otherwise `Rail`). Test in `NavigationLayoutTest`: 360 and 599 → Bar, 600 and 840 → Rail.
- [ ] Tab label strings `tab_home`, `tab_events`, `tab_community`, `tab_profile` ("Home", "Events", "Community", "Profile") in `shared/composeResources/values/strings.xml`.
- [ ] Stateless `@Composable fun AppShellContent(selectedTab: TopLevelDestination, onTabClick: (TopLevelDestination) -> Unit, showsNavigation: Boolean, layout: NavigationLayout, modifier: Modifier = Modifier, content: @Composable () -> Unit)`. It uses `NavigationSuiteScaffoldLayout` with `navigationSuiteType` `ShortNavigationBarCompact` for `Bar` and `WideNavigationRailCollapsed` for `Rail` (or the closest types in the resolved version; note them), and `Android254NavigationBar`/`Android254NavigationRail` as `navigationSuite`. A `rememberNavigationSuiteScaffoldState()` is driven by `showsNavigation` through `show()`/`hide()`, or `snapTo` under `LocalReduceMotion`.
- [ ] `@Composable fun AppShell(navigator: Navigator, state: NavigationState, content: @Composable () -> Unit)` reads the window width from `currentWindowAdaptiveInfo()` (or `LocalWindowInfo`), and passes `state.currentTab`, `navigator::selectTab` and `state.showsNavigation` to `AppShellContent`.
- [ ] Previews of `AppShellContent` at the bottom of the file with `@Android254ScreenPreviews` in `ScreenPreviewWrapper`. Use a `@PreviewParameter` over (layout × showsNavigation) and a plain placeholder `Box` as content.
- [ ] Check: `./kotlin test -m shared -p android` passes; previews show the bar at 360/412dp and the rail at 600dp.
- [ ] Commit: `feat(shared): add adaptive navigation shell`

### Task 7: Placeholder screens and App() wiring
**Serves:** R3, R8, R9
**Files:** `shared/src/navigation/PlaceholderScreens.kt`, `shared/src/navigation/AppNavigation.kt`, `shared/src/App.kt`, `shared/composeResources/values/strings.xml`, `shared/src/Greeting.kt`

- [ ] Strings: `placeholder_root_body` ("%1$s is coming soon."), `placeholder_open_detail` ("Open detail"), `placeholder_detail_title` ("Detail %1$d"), `placeholder_back` ("Back").
- [ ] `PlaceholderRootContent(title: String, onOpenDetail: () -> Unit, modifier)` and `PlaceholderDetailContent(depth: Int, onOpenDetail: () -> Unit, onBack: () -> Unit, modifier)`, built from `core/ui` components (`StateMessage` or `SectionHeader` plus `Button`, and an `IconButton` back with `contentDescription`). Read `core/ui/README.md` first. Each has `@Android254ScreenPreviews` in `ScreenPreviewWrapper`; the detail preview uses a depth provider (1, 3).
- [ ] `@Composable fun AppNavigation()` holds `rememberNavigationState()` and a remembered `Navigator`, and shows `AppShell { NavDisplay(entries = state.toDecoratedEntries(entryProvider), onBack = { if (!navigator.goBack()) <let the platform handle back> }) }`. Use the entry provider DSL: each `*Root` → `PlaceholderRootContent` with the tab's label, and `PlaceholderDetail` → `PlaceholderDetailContent` that pushes `PlaceholderDetail(tab, depth + 1)`. Make sure back at Home's root still leaves the app on Android: register the back handler only when `goBack` would handle it, e.g. `NavDisplay`'s own back is enabled only when `visibleKeys.size > 1`.
- [ ] Replace `App()`'s demo column with `AppNavigation()` inside `Android254Theme { ToastProvider { ... } }`. Remove the demo button, greeting and image, delete `Greeting.kt` if nothing else uses it, and keep `koinInject` of `appName` only if it's still used (otherwise drop it and keep `AppModuleTest` passing).
- [ ] Check: `./kotlin build -m androidApp -p android` and `./kotlin test -m shared -p android` pass. Ask the user before any emulator run for the R8 recreation check.
- [ ] Commit: `feat(shared): host placeholder tabs in the navigation shell`

### Task 8: Lint and full test run
**Serves:** R1, NF2

- [ ] `scripts/lint.sh --format`, then `scripts/lint.sh` once, fixing any violations without suppressions or baselines.
- [ ] `./kotlin test -m shared -p iosSimulatorArm64` and `./kotlin build -m shared -p iosSimulatorArm64` pass (with `DEVELOPER_DIR` set).
- [ ] Check: `scripts/lint.sh` exits 0; `./kotlin test -p android` passes.
- [ ] Commit: `chore: format and lint navigation shell`

### Task 9: Deep link parser and Navigator.open
**Serves:** R10
**Files:** `shared/src/navigation/DeepLinks.kt`, `shared/src/navigation/Navigator.kt`, `shared/test/navigation/DeepLinkTest.kt`, `shared/test/navigation/NavigatorTest.kt`
**Skill:** navigation-3

- [ ] In `DeepLinks.kt`, add `data class DeepLink(val tab: TopLevelDestination, val stack: List<NavKey>)` and `fun parseDeepLink(uri: String): DeepLink?` as R10 states. Use plain string parsing in common code; no platform URI classes. Tab hosts are `home`, `events`, `community` and `profile`, and the stack is `[tab.rootKey, PlaceholderDetail(tab, 1), …, PlaceholderDetail(tab, depth)]`.
- [ ] Add `fun open(link: DeepLink)` to `Navigator`: it sets `currentTab = link.tab` and replaces that tab's `NavBackStack` contents with `link.stack` (clear, then add all). Other stacks are untouched.
- [ ] `DeepLinkTest` (kotlin.test, no commas in names): `android254://events` → Events with `[EventsRoot]`; `android254://profile/detail/3` → Profile with root plus details 1–3; a trailing `/` is accepted; `https://events`, `android254://jobs`, `android254://events/detail/0`, `android254://events/detail/11`, `android254://events/detail/x` and `android254://events/detail/2/extra` → `null`.
- [ ] `NavigatorTest`: with a detail pushed on Home and on Events, `open(parseDeepLink("android254://events/detail/2")!!)` makes `visibleKeys` Home's stack followed by `[EventsRoot, Detail 1, Detail 2]`, and Home's stack is unchanged. Then three `goBack()` calls give Detail 1, then `EventsRoot`, then Home.
- [ ] Check: `./kotlin test -m shared -p android`
- [ ] Commit: `feat(shared): parse deep links into tab back stacks`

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
