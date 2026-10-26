# Phase 8: Walkthrough

## Current state

Done: all tasks 1–13 (Task 8 lint and full Android/iOS test runs passed).
Next: `/donatello:phase-review`, then `/donatello:phase-archive`.
Open: R11 `simctl openurl` check pending (ask the user first).
Open: R11 `adb` deep link check pending (ask the user first).
Open: the rail's secondary-link footer is built, but `AppShell` doesn't pass one yet. Wire the links in when their destinations exist. The footer (about 300dp) may crowd short windows such as landscape phones.
User request for Task 13 (2026-10-26): docs and a KDoc on `AppKey`/`appKeyRegistration` say `AppKey` holds only placeholder tab roots plus app-level non-feature keys. Every feature owns its keys and `NavKeyRegistration`, root included, in the feature's `:api`. Every feature is `:api` plus `:impl`. Task 7 (or later) puts `navKeys("app", …)` in `appModule`, not the placeholder module.
Open: the bar and rail previews aren't visually checked against Figma (light/dark, font scale 1.0/2.0). Their `surfaceContainer` background (and the rail's level-3 elevation) is assumed. The AppShell previews at 360/412/600dp aren't checked either, and on a device check that the shell's width (`LocalWindowInfo.containerSize`) updates on rotation and resize.
Open: the R8 recreation and back-at-Home-root check is still pending (Task 7 natural point). Ask the user first; run `adb devices` and use a connected device before launching any emulator.
Open (old): the R8 recreation check (rotation and process death) needs an emulator. Ask the user first; Task 7 is its natural point.
Known issues: `./kotlin test` doesn't accept `-m` in this toolchain (run `-p iosSimulatorArm64` unscoped). iOS builds need `export DEVELOPER_DIR=/Applications/Xcode.app/Contents/Developer`.
Known: saved state can't be encoded in plain JVM unit tests; on iOS use `PolymorphicSerializer(NavKey::class)`. The serialization setting pins `version: 1.12.0` in both `module.yaml` files. Keep it in sync with the catalog, because the Toolchain's default is 1.11.0.

## How to verify

- Task 8: `scripts/lint.sh` exits 0; `./kotlin test -p android`; `./kotlin test -p iosSimulatorArm64` and `./kotlin build -m shared -p iosSimulatorArm64` with `DEVELOPER_DIR` set.
- Task 1: `./kotlin build -m navigation -p android`, `./kotlin test -m shared -p android`; `./kotlin test -m shared -p iosSimulatorArm64` with `DEVELOPER_DIR` set (deferred to Task 8).
- Task 2: `./kotlin test -m navigation -p android`.
- Task 3: `./kotlin build -m navigation -p android` and `./kotlin build -m navigation -p iosSimulatorArm64`.
- Task 4: `./kotlin build -m ui -p android`; open `NavigationBar.kt` previews in Android Studio and compare with Figma 67:160 in light and dark at font scales 1.0 and 2.0.
- Task 5: `./kotlin build -m ui -p android`; compare `NavigationRail.kt` previews with Figma 312:1451.
- Task 6: `./kotlin test -m shared -p android`; `AppShell.kt` previews show the bar at 360/412dp and the rail at 600dp.
- Task 9: `./kotlin test -m navigation -p android`; `./kotlin test -m shared -p android` (DeepLinkTest).
- Task 7: `./kotlin build -m androidApp -p android`; `./kotlin test -m shared -p android`. Device: rotate and kill the process on a pushed detail (R8); back at Home's root leaves the app.
- Task 12: `./kotlin test -m navigation -p android`; `./kotlin build -m navigation -p iosSimulatorArm64`.

## Changes by task

### Task 1: Navigation dependencies, core/navigation and saveable keys
- Files: `libs.versions.toml`, `project.yaml`, `shared/module.yaml`, `core/navigation/module.yaml`, `core/navigation/src/{TopLevelDestination,NavKeyRegistration}.kt`, `shared/src/navigation/AppKeys.kt`, `shared/test/navigation/AppKeysTest.kt`, `shared/test@{android,ios}/navigation/AppKeysSavedStateTest.kt`.
- Versions: navigation3-ui 1.2.0, lifecycle-viewmodel-navigation3 2.11.0 (the `androidx-lifecycle` ref), kotlinx-serialization-core 1.12.0, material3-adaptive-navigation-suite 1.12.0-alpha03 (see Deviations). The resolved alpha has `NavigationSuiteScaffoldLayout(navigationSuiteType)`.
- Serialization plugin: `settings.kotlin.serialization: json` in both `module.yaml` files. It builds on Android and iOS but isn't confirmed in the Toolchain docs.
- Added junit 4.13.2 (`shared` `test-dependencies@android`, with Robolectric). The Robolectric test uses `org.junit.Test`, because kotlin.test's `@Test` ran under Jupiter without Robolectric.
- Fix round: the catalog's navigation-suite version went from 1.9.0 to 1.12.0-alpha03.
- Reviewer NOTE: the junit/robolectric test deps are justified. Re-confirm `navigationSuiteType` before the shell task uses it.
- Tokens: implementer ~99.5k, fix round ~41.9k, reviewer ~20.9k.

### Task 2: Navigator and navigation state logic
- Files: `core/navigation/src/NavigationState.kt`, `core/navigation/src/Navigator.kt`, `core/navigation/test/NavigatorTest.kt` (all six scenarios).
- `NavigationState`'s constructor parameter is `currentTabState`, since it can't share the name of the `var currentTab` property. `showsNavigation` is `stack.size == 1`.
- `removeAt(lastIndex)` instead of `removeLast()`, to avoid the JDK 21 clash. `open()` waits for Task 9.
- `NavBackStack` was checked against navigation3 1.1.6 sources, the only ones in the cache. Compilation is against the resolved 1.2.0.
- Tokens: implementer ~77.5k, reviewer ~14.6k.

### Task 3: Composable navigation state
- Files: `core/navigation/src/RememberNavigationState.kt` (added), `core/navigation/src/NavigationState.kt` (KDoc points to `rememberNavigationState`), `core/navigation/module.yaml` (Compose enabled, `$compose.runtime`).
- `currentTab` is saved with `rememberSerializable(TopLevelDestination.serializer())`. Each tab's stack comes from `rememberNavBackStack(configuration, root)`. `NavigationState` is wrapped in `remember(currentTabState)`, because `remember(k1, k2)` failed to inline on Android. The reviewer confirmed it stays stable.
- User request: `toDecoratedEntries(entryDecorators: @Composable () -> List<NavEntryDecorator<NavKey>> = { saveable + ViewModel-store }, entryProvider)`. The factory runs once per tab inside an inline `mapValues`, so each tab gets its own decorator slots.
- Escalation: none. The implementer hit its 40-turn limit while a build ran, and was resumed to finish.
- Tokens: implementer ~107.6k, reviewer ~18.8k.

### Task 4: Android254NavigationBar
- Files: `core/ui/src/components/NavigationBar.kt` (added), `core/ui/src/theme/Android254Sizes.kt` (`navigationIndicatorWidth` 64dp, `navigationIndicatorHeight` 32dp), `core/ui/README.md` ("Navigation bar" section).
- Figma: bar 67:160, item 67:42 (64x32 pill, 24dp icon, Inter SemiBold 12/16, padding 12 top, 4 gap, 16 bottom). Found with `get_metadata`, since `search_design_system` returned nothing.
- Focus ring uses the shared ring outside the pill. Figma draws it inside the pill. The README records this.
- Bar background `surfaceContainer` is assumed from M3, not read from Figma. Events and Community have no filled glyph, so `selectedIcon` defaults to `icon`. Preview labels are hardcoded; real strings arrive in Task 6.
- Previews aren't visually compared with Figma, because no render or emulator was run.
- Reviewer NOTE: `require` on empty `items` or an out-of-range `selectedIndex` crashes. Task 6 must always pass a valid index.
- Tokens: implementer ~119.6k, reviewer ~19.3k.

### Task 5: Android254NavigationRail
- Files: `core/ui/src/components/NavigationRail.kt` (added), `core/ui/src/components/NavigationBar.kt` (`NavigationItemContent` and `previewNavigationItems` made internal and shared), `core/ui/src/theme/Android254Sizes.kt` (`navigationRailWidth` 80dp), `core/ui/README.md` ("Navigation rail" section).
- Figma: rail 312:1451 (file DsYW3jrxkn1IyYGIQKwstT). Its items are the 80x80 NavigationBarItem, on surfaceContainer at elevation level 3, 80dp wide, with 16dp top and bottom padding.
- The rail fills the height it's given and pads for systemBars plus displayCutout on the start side, top and bottom. Previews use a private 640dp-tall wrapper and reuse the bar's selection provider.
- Not built: Figma's secondary group (node 384:1541). The API has no slot for it, and the README records the gap.
- Reviewer NOTE: the previews aren't compared with Figma, and the surface and elevation are assumed. The secondary group is an accepted scope gap.
- Tokens: implementer ~130.4k, reviewer ~20.5k.

### Task 6: Adaptive app shell
- Files: `shared/src/navigation/AppShell.kt`, `shared/src/navigation/NavigationLayout.kt`, `shared/test/navigation/NavigationLayoutTest.kt` (360 and 599 give Bar, 600 and 840 give Rail), `shared/composeResources/values/strings.xml` (tab labels).
- `navigationSuiteType`: `ShortNavigationBarCompact` (Bar) and `WideNavigationRailCollapsed` (Rail), both in the resolved 1.12.0-alpha03, checked with javap. The `NavigationSuiteScaffoldLayout` signature was checked against 1.5.0-beta01 sources, because the alpha's sources aren't cached.
- Width comes from `LocalWindowInfo` with `LocalDensity`, not `currentWindowAdaptiveInfo`. Visibility uses `show()`/`hide()`, or `snapTo` under `LocalReduceMotion`.
- Previews: 24 (layout x showsNavigation across the screen-preview devices), so the bar also renders at 600dp. `selectedIndex` comes from `TopLevelDestination` order, so it's always valid.
- Reviewer NOTE: the previews aren't visually checked. Confirm the width updates on rotation or resize on a device.
- Tokens: implementer ~98.5k, reviewer ~19.2k.

### Follow-up to Task 5: rail footer (user request, 2026-10-26)
- Files: `core/ui/src/components/NavigationRail.kt`, `core/ui/src/theme/Android254Sizes.kt` (secondary item 56dp minimum height, 48x28 indicator, 48x1dp divider), `core/ui/README.md`.
- API: `footer: List<NavigationRailSecondaryItem>? = null`, `onFooterItemClick: (Int) -> Unit = {}`, and `NavigationRailSecondaryItem(label, icon)`. Null or empty renders no spacer or divider. The main items stay in their own `selectableGroup`.
- Figma 384:1541: footer items are `Role.Button` with no selected state, a 20dp icon, `labelSmall` in onSurfaceVariant, and the shared focus ring and state layer. Icons Mic, Article, Info, Business and Settings follow Figma's order; the mapping isn't checked per item.
- Previews: with footer, empty footer and none. Not visually compared with Figma.
- Reviewer NOTE: the footer sits outside any scroll and needs about 300dp, so it may crowd short windows.
- Tokens: implementer ~133.7k, reviewer ~23.4k.

### Task 9: Deep link parser and Navigator.open
- Files: `core/navigation/src/DeepLink.kt`, `core/navigation/src/Navigator.kt` (`open`), `core/navigation/test/NavigatorTest.kt`, `shared/src/navigation/DeepLinks.kt`, `shared/test/navigation/DeepLinkTest.kt`.
- `open` sets `currentTab`, clears that tab's stack and adds `link.stack`; other stacks are untouched. `parseDeepLink` strips one trailing `/`, splits on `/`, and accepts ASCII-digit depth 1..10.
- Extra tests beyond the task: depth 1 and 10 accepted, uppercase host rejected (R10 matches lowercase).
- Reviewer NOTE: `AppNavigator` is the only `Navigator`, so the new method breaks nothing. Lint not run; left for Task 8.

### Task 12: LocalNavigator and Koin navigation seam
- Files: `core/navigation/src/LocalNavigator.kt`, `core/navigation/src/KoinNavigation.kt`, `core/navigation/test/KoinNavigationTest.kt`, `core/navigation/module.yaml` (test dependency kotlinx-serialization-json).
- `navigation<K>` qualifies by `K::class.qualifiedName!!`, `navKeys` by `navKeys:<name>`; collectors use `getAll`.
- Deviation from task text: `NavEntry.key` is private in navigation3 1.2.0, so the entry-provider test asserts on the public `contentKey`.
- Fix round: renamed a Task 9 test in `NavigatorTest.kt` (comma in the name broke the iOS native test compile).
- Reviewer NOTE: `qualifiedName!!` would throw at module setup for local or anonymous key classes. Fine for top-level keys.
- Reviewer NOTE: iOS tests not run for navigation yet (Task 8). Lint failures (BracesOnIfStatements, MatchingDeclarationName) exist in earlier tasks' files; Task 8 handles them.

### Task 7: Placeholder screens and App() wiring
- Files: `shared/src/navigation/{PlaceholderScreens,PlaceholderNavigation,AppNavigation}.kt`, `shared/src/di/AppModule.kt`, `shared/src/App.kt`, `shared/src/navigation/AppKeys.kt` (KDoc only), `shared/composeResources/values/strings.xml`, `shared/test/AppModuleTest.kt`.
- `navKeys("app", appKeyRegistration)` is in `appModule` (which includes `placeholderNavigationModule`, holding five `navigation<K>` entries), per the user's Task 13 request. `AppKey` KDoc says it holds only placeholder tab roots and app-level non-feature keys.
- `Greeting.kt` kept (`PlatformTest` uses it). `App()` no longer injects `appName`.
- Back at Home's root relies on `NavDisplay`'s own back handling (enabled only with more than one scene entry); verified by reading only.
- Reviewer NOTE: confirm back at Home's root leaves the app in the device check. Lint failures in earlier tasks' files still deferred to Task 8.

### Task 10: Deep link inbox and Android entry
- Added `DeepLinkInbox` (`Events<String>`) with top-level `handleDeepLink(uri)` resolving it from Koin; bound as a `single` in `appModule`.
- `AppNavigation` collects the inbox and calls `parseDeepLink` then `navigator::open`.
- Manifest: VIEW intent filter for `android254` and `singleTop`; `MainActivity` calls `handleDeepLink` in `onCreate` (only when `savedInstanceState == null`) and `onNewIntent`.
- Reviewer NOTE: formatting-only changes in `AppShell.kt` and `DeepLinks.kt` from `lint.sh --format`.
- R11 `adb` check not run (needs the user's OK).

### Task 11: iOS deep link entry
- `android254` URL scheme registered via `CFBundleURLTypes` in `iosApp/src/Info.plist`.
- `iosApp/src/ViewController.kt`: `handleDeepLink(url)` calls `initKoin()` then shared's `handleDeepLink` (imported as `routeDeepLink` to avoid a name clash).
- `iosApp.swift`: `.onOpenURL` on the `ComposeView` calls `ViewControllerKt.handleDeepLink(url:)`; the name was confirmed against the generated `KotlinModules.h`.
- R11 `xcrun simctl openurl` check not run (needs the user's OK to boot a simulator).

### Task 13: Record the feature api/impl split in docs
- `docs/architecture.md`: added `core/navigation` and `feature/<x>/api` and `/impl` rows to Modules, rewrote Key patterns → Navigation, and added a 2026-10-26 Decisions entry.
- The entry covers the user's request: `AppKey` holds only placeholder roots and app-level keys, each feature's `:api` owns its keys and `NavKeyRegistration`, and `navKeys("app", …)` sits in `appModule`. The KDoc in `AppKeys.kt` already said this.
- Helper names were checked with grep against the code.

### Task 8: Lint and full test run
- Braces added to single-line ifs in core/navigation, core/ui NavigationBar/Rail, shared/navigation; `NavigationRailSecondaryItem` moved to its own file (MatchingDeclarationName); formatting-only change in `iosApp/src/ViewController.kt`. No suppressions or baselines.
- Reviewer: `-m` isn't accepted on `test`; iOS tests ran unscoped. README needs no change (API unchanged).

## Deviations from spec

- material3-adaptive-navigation-suite is the prerelease 1.12.0-alpha03, not a stable version. The Toolchain pins it to the Compose version and overrides 1.9.0 anyway. The user accepted it on 2026-10-26.
- `toDecoratedEntries` takes an `entryDecorators` factory. The spec has the two default decorators built in. The user asked for this on 2026-10-26.
- `core/navigation` enables Compose and depends on `$compose.runtime`, which Task 1's module setup didn't include.
