# Phase 8: Walkthrough

## Current state

Closed 2026-10-31, approved in Review 3. Shipped: a Navigation 3 shell with one back stack per tab (Home, Events, Community, Profile) and back exiting through Home; `core/navigation` with the Koin entry seam and the feature api/impl split; saveable keys; `android254://` deep links with synthetic stacks; scene scaffolding (bottom sheets, list-detail, supporting pane); slide/zoom transitions and Android predictive back; our own bar and rail with outlined/filled tab icons, an icon crossfade and a sliding bouncy indicator. Placeholder screens stand in for the features.
Deferred: every iOS check (Xcode uninstalled), namely the iOS builds/tests of Tasks 14 and 16–24, Task 17's iOS saved-state test and `simctl` links. Verified https links, dialog scenes, the rail's secondary items, a native iOS `TabView` and real feature links stay out of scope.
Manual checks never run (ask before using a device): R8 recreation, R11 `adb` links, R7/R17 panes and sheet, R18 transitions, R19 predictive back, the crossfade and sliding indicator (incl. RTL).
Open: bar, rail and AppShell previews not compared with Figma; rail footer not wired; no scene preview wrapper for sheets; `placeholder_sheet_close` duplicates `sheet_close`; no test covers the indicator's RTL placement or snap on resize.
Carried over: none.
Known issues: saved state can't be encoded in plain JVM unit tests. The serialization setting pins `version: 1.12.0` in both `module.yaml` files; keep it in sync with the catalog. Figma icon variants may exist only inside example frames (e.g. NavigationBar set 67:160), not as named components.

## How to verify

Whole phase: `scripts/lint.sh` exits 0; `./kotlin test -p android` (NavigatorTest, DeepLinkTest, NavigationMotionTest, KoinNavigationTest, AppModuleTest, key round trips); `./kotlin build -m androidApp -p android`; bar, rail, AppShell and placeholder previews in Studio. iOS: `./kotlin test -p iosSimulatorArm64` and `./kotlin build -m shared -p iosSimulatorArm64` once Xcode is back. Device checks (with permission) are listed per task below.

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
- Task 14: `./kotlin test -m navigation -p android`; `./kotlin build -m navigation -p iosSimulatorArm64` deferred (iOS on hold).
- Task 15: `./kotlin test -m navigation -p android`; `./kotlin test -m shared -p android`.
- Task 16: `./kotlin build -m androidApp -p android` (iOS build deferred). Device: the sheet should draw over the screen beneath it; panes should split at rail width.
- Task 17: `./kotlin test -m shared -p android`; `./kotlin build -m androidApp -p android`. Device (ask first, `adb devices` first): at 600dp+ an Events item opens beside the list and the rail stays; Community's supporting pane opens beside it; "Open sheet" on each root draws a sheet over it that dismisses by swipe and "Close".
- Task 18: `./kotlin test -m shared -p android` (DeepLinkTest). Device (ask first): `adb shell am start -a android.intent.action.VIEW -d android254://events/item/3` opens item 3 on Events; `simctl openurl` deferred.
- Task 19: `scripts/lint.sh` exits 0; `./kotlin test -p android`; `./kotlin test -p iosSimulatorArm64` and `./kotlin build -m shared -p iosSimulatorArm64` deferred (iOS on hold).
- Task 20: `./kotlin test -m navigation -p android` (NavigationMotionTest); `./kotlin build -m navigation -p iosSimulatorArm64` deferred (iOS on hold).
- Task 21: `./kotlin build -m androidApp -p android`; `./kotlin test -m shared -p android`. Device (ask first, `adb devices` first): switching tabs slides by tab order (Home → Events moves left); push and pop within a tab zoom in and out; with reduce motion on, every change crossfades.
- Task 22: `./kotlin build -m androidApp -p android`. Device (ask first, `adb devices` first, Android 15): a back swipe on a pushed screen previews the pop zoom and cancels cleanly; at Home's root the system back-to-home preview runs.
- Task 23: `scripts/lint.sh` exits 0; `./kotlin test -p android`; `./kotlin test -p iosSimulatorArm64` and `./kotlin build -m shared -p iosSimulatorArm64` deferred (iOS on hold).
- Task 24: `./kotlin build -m ui -p android`; `./kotlin test -p android`; `scripts/lint.sh` exits 0. Previews: bar, rail and `IconCatalog` show the filled icon on the selected tab. Device (ask first): switching tabs crossfades outlined ↔ filled icons; the selection pill slides with a bounce from the old tab to the new one in bar and rail, also in RTL; resizing or first show snaps; with reduce motion on both snap. iOS deferred.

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
### Task 14: Scene roles and adaptive-navigation3
- `libs.versions.toml`, `core/navigation/module.yaml`: adaptive-navigation3 is `org.jetbrains.compose.material3.adaptive:adaptive-navigation3` 1.3.0 (package `androidx.compose.material3.adaptive.navigation3`), exported by `core/navigation`. It brings adaptive 1.3.0 in under the suite, which wanted 1.2.0.
- `SceneKeys.kt`: `ListPaneKey`, `DetailPaneKey`, `MainPaneKey`, `SupportingPaneKey`, `SheetKey`, plus `SheetMetadataKey` for Task 16. Pane metadata comes from the strategies' companion objects (`listPane`/`detailPane`/`mainPane`/`supportingPane`).
- `KoinNavigation.kt`: `navigation<K>` registers via `addEntryProvider(K::class, …, metadata = { sceneMetadataOf(it) })`. It checks the key's marker at runtime because bounded overloads clash on JVM signatures. `SceneMetadata` caches one instance per role, since the Material metadata classes have no `equals`.
- `KoinNavigationTest`: one key per marker plus a plain key.
- Reviewer NOTE: a key implementing two markers silently gets the first match in a fixed order.
- First attempt blocked: there's no adaptive-navigation3 on the suite's 1.12 line. The user chose 1.3.0. Second attempt blocked on the missing Xcode; the user deferred iOS, and the review was Android-only.
- Tokens: ~198k (implementer blocked 65k, implementer 115k, review 17k)
### Task 15: Detail clearing and scene-aware navigation visibility
- `Navigator.kt`: before pushing a `DetailPaneKey`, `AppNavigator.push` pops `DetailPaneKey` and `SheetKey` from the top of the stack, stopping at the root. Other pushes are unchanged.
- `NavigationState.kt`: `showsNavigation(multiPane)` replaces the property, using `drop(1).all { … }` over the keys above the root.
- `AppShell.kt`: works out the layout once and passes `showsNavigation(multiPane = layout == Rail)`.
- `NavigatorTest`: the test Events root is now a `ListPaneKey`, with test-only item and sheet keys. New tests cover replace, sheet over detail, the other tab's stack and `showsNavigation`.
- Tokens: ~83k (implementer 69k, review 14k)
### Task 16: Scene strategies in the shell
- `core/navigation/src/BottomSheetSceneStrategy.kt`: `BottomSheetScene` is an `OverlayScene` with `overlaidEntries = entries.dropLast(1)`, like Nav3's `DialogScene`. It returns null when there are fewer than 2 entries, because `OverlayScene` needs something beneath it; a sheet with nothing under it falls through and shows as a normal screen.
- `shared/src/navigation/AppSheet.kt`: wraps `Android254BottomSheet` with `title = null`, plus a new `sheet_close` string. It has no `paneTitle`, so TalkBack doesn't announce the sheet when it opens. `core/ui` is unchanged.
- `AppNavigation.kt`: `NavDisplay(sceneStrategies = listOf(sheet, listDetail, supportingPane))`, because navigation3 1.2.0 takes a list. The directive is `PaneScaffoldDirective.Default.copy(maxHorizontalPartitions = 2 on Rail, 1 otherwise)`, which carries no hinge bounds (foldable follow-up). `NavigationLayout.kt` gains `currentNavigationLayout()`, which `AppShell` now uses.
- `docs/architecture.md`: added a scene-roles paragraph under Navigation.
- Review 1 failed: the sheet was a plain `Scene` and replaced the screen beneath it. A fix round made it an `OverlayScene` (confirmed in common code). Not checked at runtime.
- Tokens: ~203k (implementer 106k, review 26k, fix round 58k, re-review 13k)

### Task 17: Placeholder scenes
- `AppKeys.kt`: `EventsRoot` is a `ListPaneKey`, `CommunityRoot` a `MainPaneKey`; new `PlaceholderItem` (detail), `PlaceholderSupporting` and `PlaceholderSheet`, all registered. Round-trip tests (common, Android, iOS) cover them; `AppModuleTest` expects eight installers.
- `PlaceholderScreens.kt`: roots are a column of buttons (not `StateMessage`, which allows one action) with "Open sheet", plus "Open supporting pane" on Community. Events' root is a `LazyColumn` with "Open sheet" first, then ten `ListItem`s. `PlaceholderSheetContent` also takes `onClose`, so `placeholder_sheet_close` has a use (it duplicates `sheet_close`).
- `PlaceholderNavigation.kt`: new entries registered with `navigation<K>`.
- Sheet and supporting previews use `ScreenPreviewWrapper`; `core/ui/README` asks for a scene wrapper for bottom sheets that doesn't exist yet, so the sheet preview has no sheet container (follow-up). iOS test not compiled (deferred).
- NOTE (review): `PlaceholderRootContent` uses material3 `Text` directly; `core/ui` has no text component.
- Tokens: ~125k (implementer 100k, review 24k)

### Task 18: Events item deep links
- `shared/src/navigation/DeepLinks.kt`: `events/item/<id>` (1–10) gives `[EventsRoot, PlaceholderItem(Events, id)]`; `/detail/<depth>` is rejected for Events and `/item/` for every other tab.
- `DeepLinkTest`: Events depth cases moved to Home, Community and Profile; added `events/item/3`, items 1 and 10, `profile/detail/2`, and the rejected `events/detail/2`, `profile/item/1`, items 0, 11 and `x`.
- Tokens: ~73k (implementer 58k, review 15k)

### Task 19: Lint and full test run after scenes
- `scripts/lint.sh --format` then `scripts/lint.sh`: exit 0, with no suppressions or baselines. `./kotlin test -p android`: 34 tests pass.
- ktlint property-naming: `SheetMetadataKey` → `SHEET_METADATA_KEY` (`SceneKeys.kt`, `BottomSheetSceneStrategy.kt`). Detekt BracesOnIfStatements: 8 sites braced; single-line braces clashed with ktlint's if-else wrapping, so those are now multi-line.
- Formatter re-wrapped signatures and supertype lists in `AppKeys.kt`, `DeepLinks.kt`, `AppNavigation.kt`, `PlaceholderScreens.kt`. One preview hoists `val supporting: () -> Unit = {}` (review NOTE: preview-only).
- iOS: `./kotlin test -p iosSimulatorArm64` and `./kotlin build -m shared -p iosSimulatorArm64` deferred.
- Tokens: ~74k (implementer 59k, review 15k)

### Task 20: Navigation motion rule and tab metadata
- Files: `core/navigation/src/NavigationMotion.kt` (new), `core/navigation/src/RememberNavigationState.kt`, `core/navigation/test/NavigationMotionTest.kt` (new). `./kotlin test -m navigation -p android`: 24 tests pass (7 new); lint exit 0.
- Tab metadata: `toDecoratedEntries` wraps `entryProvider` in a private `withTab`, remembered per tab, which rebuilds each `NavEntry` with the same key and `contentKey` and `metadata + (TAB_METADATA_KEY to tab)`, keeping pane and sheet metadata. `TAB_METADATA_KEY` is internal like `SHEET_METADATA_KEY`; `Scene<NavKey>.tab()` is public in `RememberNavigationState.kt`.
- `navigationMotionFor` uses braced if/return blocks (detekt BracesOnIfStatements). The metadata wiring has no unit test (needs composition); Task 21 checks it on a device.
- Review NOTE: the rebuild copies only `key`, `contentKey` and `metadata`, so any other `NavEntry` field would be dropped.
- Review NOTE: `Scene<NavKey>.tab()` calls `entries.last()` unguarded; fine while scenes always hold an entry.
- iOS: `./kotlin build -m navigation -p iosSimulatorArm64` deferred.
- Tokens: ~87k (implementer 71k, review 17k)

### Task 21: Slide and zoom transitions in the shell
- Files: `shared/src/navigation/NavigationTransitions.kt` (new), `shared/src/navigation/AppNavigation.kt`. Android build, `./kotlin test -m shared -p android` and lint pass.
- `navigationTransition(motion, reduceMotion)`: full-width slides; zooms fade plus scale with private `SMALLER_SCALE` 0.92 and `LARGER_SCALE` 1.08; movement and scale on `spatialSpec(Default, false)`, fades on `effectsSpec(Default, false)`; reduce motion gives the `DURATION_SHORT_MILLIS` crossfade.
- `AppNavigation` reads `Android254Theme.reduceMotion` once and passes `transitionSpec` and `popTransitionSpec` using `Scene.tab()`. `predictivePopTransitionSpec` is left to Task 22. No `core/ui` change.
- Review NOTE: `slide` in `NavigationTransitions.kt` repeats the spatial spec four times in an if/else, and some lines run long; can be tidied in Task 23.
- No unit test (per task). Device check of R18 pending, ask the user first.
- Tokens: ~95k (implementer 79k, review 16k)

### Task 22: Predictive back on Android
- Files: `androidApp/src/AndroidManifest.xml` (`android:enableOnBackInvokedCallback="true"`), `shared/src/navigation/AppNavigation.kt`. Android build passes.
- One private `AnimatedContentTransitionScope<Scene<NavKey>>.popTransition(reduceMotion)` serves both `popTransitionSpec` and `predictivePopTransitionSpec = { _ -> popTransition(reduceMotion) }`. No other back handler (review grep for `BackHandler` in `shared/` and `core/` found none).
- Lint not run here; Task 23 covers it. Device check of R19 pending, ask the user first.
- Tokens: ~74k (implementer 60k, review 13k)

### Task 23: Lint and full test run after transitions
- Files: `shared/src/navigation/NavigationTransitions.kt` (tidied `slide`: one shared spatial spec and a `direction` Int, 1 = from the right and -1 = from the left, passed in from `navigationTransition`; needs an explicit `<IntOffset>` type argument), `shared/src/navigation/AppNavigation.kt` (formatter only).
- `scripts/lint.sh` exits 0; `./kotlin test -p android` passes (220 tests in shared, 0 failed). iOS test and build deferred.
- Review NOTE: the formatter puts `popTransition` in `AppNavigation.kt` on one line of more than 140 characters. Lint accepts it, and the formatter would undo a manual wrap.
- Review confirmed the slide behaviour hasn't changed (full-width slides, same specs, reduce-motion crossfade).
- Tokens: ~78k (implementer 64k, review 14k)

### Task 24: Filled and outlined icons for every tab
- Files: `core/ui/composeResources/drawable/ic_event_filled.xml`, `ic_groups_filled.xml` (new); `core/ui/src/icons/Android254Icons.kt` (`EventFilled`, `GroupsFilled`); `IconCatalog.kt` (`Icon/event.filled`, `Icon/groups.filled`); `core/ui/src/components/NavigationBar.kt` (preview items, crossfade); `shared/src/navigation/AppShell.kt`; `core/ui/README.md`; `core/ui/test/icons/Android254IconsTest.kt` (count 76 → 78).
- Figma: filled event = `Icon/calendar_month.filled` (60:41), the icon on the selected item of NavigationBar "Active=Events" (67:73, inside set 67:160); filled groups = `Icon/groups.filled` (2159:4508); outlined `Icon/event` 60:71, `Icon/groups` 60:74. Two earlier attempts only searched by name, missed 60:41 and reported BLOCKED; the user pointed to 67:160.
- Paths came from use_figma vectorPaths (the Figma asset download failed in the sandbox), translated onto the 24dp grid.
- User request (2026-10-31): `NavigationItemContent` crossfades outlined ↔ filled icons (`Crossfade` on `Android254Theme.motion.effects`, snaps under reduce motion), so the bar and the rail both get it. Added in a fix round.
- Review NOTE: `ic_event_filled.xml` has the same geometry as `ic_calendar_month_filled.xml`; pointing `EventFilled` at the existing drawable would remove the duplicate (the task named a new file).
- Tokens: ~385k (implementers 87k + 85k blocked, 126k done, crossfade 62k; review 24k)
- Follow-up (user, 2026-10-31): `EventFilled` now uses `ic_calendar_month_filled`; `ic_event_filled.xml` deleted.
- Follow-up (user, 2026-10-31): sliding selection indicator. One pill drawn behind the items in a shared host (`NavigationBar.kt`, rail wraps it in `NavigationRail.kt`), placed at absolute x,y from measured item bounds (RTL-safe), animated by the new `spatialBouncy` token (damping 0.6, stiffness 400; `MotionCatalog` row added). Animates only on a selection change; first show and resizes snap; reduce motion snaps. The per-item pill is removed; README updated.
- Follow-up review: RTL misplacement, an invisible-until-effect first frame and a bounce on resize were fixed in one fix round. NOTE: no test covers RTL placement or snap-on-resize; a late target change mid-slide would snap (cosmetic).
- Follow-up tokens: ~233k (implementer 114k, fix 78k; reviews 23k + 18k)
- Follow-up (user, 2026-10-31): the Events tab now pairs `CalendarMonth` / `CalendarMonthFilled`, because outlined `event` swapped to the filled calendar glyph changed shape on selection. `EventFilled` and its catalog entry were removed (count 77); `Event` is kept. Supersedes the `EventFilled` lines above and Task 24's `Event`/`EventFilled` wording.
- Follow-up tokens: ~52k implementer, plus review

## Deviations from spec

- material3-adaptive-navigation-suite is the prerelease 1.12.0-alpha03, not a stable version. The Toolchain pins it to the Compose version and overrides 1.9.0 anyway. The user accepted it on 2026-10-26.
- `toDecoratedEntries` takes an `entryDecorators` factory. The spec has the two default decorators built in. The user asked for this on 2026-10-26.
- `core/navigation` enables Compose and depends on `$compose.runtime`, which Task 1's module setup didn't include.
- adaptive-navigation3 is 1.3.0 on the adaptive line, not the suite's 1.12 line (they're versioned separately), and it bumps adaptive 1.2.0 → 1.3.0. The user accepted this on 2026-10-30.
- The iOS checks for Tasks 14, 16, 17, 18, 19 and 20 weren't run (iOS deferred by the user on 2026-10-30).
- Task 24 adds a tab icon crossfade (outlined ↔ filled) that isn't in `spec.md`; the user asked for it on 2026-10-31.
- The iOS checks for Task 24 weren't run (iOS deferred).
- Task 24 follow-up adds a sliding bouncy selection indicator and a `spatialBouncy` motion token, not in `spec.md`; the user asked for it on 2026-10-31.
- The Events tab uses the calendar icon pair (`CalendarMonth` / `CalendarMonthFilled`) rather than `Event` / `EventFilled` as Task 24 says; the user asked for it on 2026-10-31.
