# Phase 8: Specification

## Requirements

### R1. Navigation 3 builds on both platforms
- `core/navigation` exports JetBrains multiplatform Navigation 3 (`navigation3-ui`), `lifecycle-viewmodel-navigation3` and kotlinx-serialization-core. `shared` depends on `core/navigation` and material3-adaptive-navigation-suite. The versions are the newest stable ones that match the project's Compose Multiplatform version, pinned in `libs.versions.toml`.
- The kotlinx.serialization compiler plugin is enabled for `core/navigation` and `shared` under the Kotlin Toolchain.
- **Check:** `./kotlin build -m navigation` and `./kotlin build -m shared` pass with `-p android` and `-p iosSimulatorArm64`.

### R2. Navigation keys are saveable
- Every navigation key is a `@Serializable` type implementing `NavKey`. The shell's keys live in `shared` under `ke.kotlinke.android254.navigation`.
- Each module that owns keys provides a `NavKeyRegistration`. `appSavedStateConfiguration` registers the shell's keys polymorphically, and at runtime the configuration combines every registration found in Koin (R13).
- **Check:** a common test round-trips every key through `Json` built from `appSavedStateConfiguration`'s serializers module, and each one equals its original (`./kotlin test -m shared` on Android and `iosSimulatorArm64`). The real saved-state path (`encodeToSavedState`/`decodeFromSavedState`) is round-tripped by a Robolectric test in `test@android/` and a test in `test@ios/`, because a plain JVM unit test has no `Bundle`.

### R3. One back stack per top-level destination
- There are four top-level destinations, in this order: Home, Events, Community and Profile. Each has a root key and its own back stack. The app starts on Home.
- Selecting another tab shows that tab's stack as it was left. Pushing a key adds it to the current tab's stack only.
- The keys shown are Home's stack, followed by the current tab's stack when it isn't Home.
- **Check:** `NavigatorTest` asserts the shown keys and current tab after push and tab-switch sequences, including returning to a tab that still has its pushed detail.

### R4. Back exits through Home
- Back pops the current tab's top key when the stack has more than its root.
- At the root of Events, Community or Profile, back switches to Home and leaves Home's stack unchanged.
- At Home's root, back isn't handled by the navigator (`goBack()` returns `false`), so the platform leaves the app.
- **Check:** `NavigatorTest` covers all three cases.

### R5. Reselecting a tab pops it to its root
- Selecting the tab that is already current removes every key above its root. Other tabs' stacks are unchanged.
- **Check:** `NavigatorTest`.

### R6. Adaptive bar and rail from `core/ui`
- `Android254NavigationBar` and `Android254NavigationRail` follow Figma's components: sizes, colours, the selected indicator, and icon and label styles, using theme tokens only.
- Each item shows an icon and a single-line label that ends in an ellipsis. A selected item shows its selected icon. Items are a `selectableGroup` with `Role.Tab`, report their selected state, and have at least a 48dp touch target and the shared focus ring.
- The shell shows the bar when the window is narrower than 600dp and the rail from 600dp.
- `core/ui/README.md` documents both components in the same commit as each one.
- **Check:** `@Android254ComponentPreviews` of each component (light, dark, font scale 1.0 and 2.0) against Figma; a common test of `navigationLayoutFor(widthDp)` (599 → Bar, 600 → Rail); `@Android254ScreenPreviews` of the shell at 360, 412 and 600dp.

### R7. Navigation shows on a tab's root, beside panes and under sheets
- The bar or rail is shown when every key above the current tab's root is a `SheetKey`, or when the window is 600dp or wider and every key above the root is a `DetailPaneKey`, `SupportingPaneKey` or `SheetKey` (R15). Otherwise, including a single-pane detail on a phone, it's hidden (animated, through `NavigationSuiteScaffoldState`).
- **Check:** `NavigatorTest` asserts `showsNavigation(multiPane)` after push and pop of a plain, detail, supporting and sheet key, with `multiPane` false and true; on a device, the bar hides when a detail opens on a phone, and the rail stays beside an Events item at 600dp.

### R8. Navigation state survives recreation
- The current tab and every tab's stack survive configuration changes and process death on Android. Each entry keeps its own saveable state and `ViewModelStore`.
- **Check:** R2's round-trip test; on an Android emulator (only with the user's permission), rotate, and then background the app with "Don't keep activities" on. The tab and stacks are kept.

### R9. Placeholder screens in the app shell
- Home, Community and Profile roots show a placeholder screen with the tab's name and an "Open detail" action that pushes a placeholder detail onto that tab's stack. A detail shows its depth, an "Open detail" action, and a back button.
- Events' root is a placeholder list of ten items (a `ListPaneKey`). Tapping one opens `PlaceholderItem(Events, id)` (a `DetailPaneKey`), which shows the item's number.
- Community's root (a `MainPaneKey`) also has an "Open supporting pane" action that pushes a placeholder supporting pane (a `SupportingPaneKey`).
- Every root has an "Open sheet" action that shows a placeholder bottom sheet (a `SheetKey`) with the tab's name.
- `App()` shows the shell inside `Android254Theme` and `ToastProvider`. The old demo content (button, greeting, image) is removed.
- Tab labels and placeholder text are string resources in `shared/composeResources`.
- Placeholders follow Route + Content, and the Content is previewed with `@Android254ScreenPreviews`.
- **Check:** screen previews of each placeholder; `./kotlin build -m androidApp -p android` passes; the app on a device (with permission) opens on Home with the bar.

### R10. Deep links open a synthetic back stack
- `parseDeepLink(uri: String): DeepLink?` accepts `android254://home`, `android254://events`, `android254://community` and `android254://profile`, which give the tab's root alone.
- For Home, Community and Profile it accepts `android254://<tab>/detail/<depth>` with a depth from 1 to 10. The stack is the tab's root key and then `PlaceholderDetail(tab, 1)` through `PlaceholderDetail(tab, depth)`.
- For Events it accepts `android254://events/item/<id>` with an id from 1 to 10. The stack is `[EventsRoot, PlaceholderItem(Events, id)]`, so a link never stacks details (R16).
- Matching is exact and lowercase; an optional trailing `/` is allowed. Any other scheme, host or path, `events/detail/…`, `<other tab>/item/…`, or a bad depth or id, returns `null`.
- `Navigator.open(link)` makes `link.tab` the current tab and replaces that tab's stack with `link.stack`. Other tabs' stacks are unchanged, and back then follows R4.
- A `null` link (an unknown URI) leaves the navigation state unchanged.
- **Check:** `DeepLinkTest` covers each accepted form and the rejected ones (wrong scheme, unknown tab, depth 0 and 11, non-numeric depth, extra segments, `events/detail/2`, `profile/item/1`, item 0 and 11). `NavigatorTest` covers `open` replacing only the target tab's stack, and back from a linked Detail 2 reaching Detail 1, then the tab's root, then Home.

### R11. Deep links reach the app on both platforms
- Android registers a `VIEW` intent filter (`DEFAULT`, `BROWSABLE`) for the `android254` scheme on `MainActivity`, which is `singleTop`, so a link while running doesn't start a second activity. The link is handled in `onCreate` only on a fresh start (not after a rotation), and in `onNewIntent`.
- iOS registers the `android254` URL scheme, and the SwiftUI app passes URLs from `onOpenURL` to Kotlin.
- Both platforms hand the raw URI to the shared `DeepLinkInbox`. A link sent before the navigation UI is composed (a cold start) is applied once it is, and replaces any restored state for that tab.
- **Check:** with the user's permission, `adb shell am start -a android.intent.action.VIEW -d <uri>` and `xcrun simctl openurl booted <uri>` with `android254://profile/detail/2` and `android254://events/item/3` open Profile at Detail 2 and Events at Item 3, both from a cold start and while running. `AppModuleTest` asserts that `DeepLinkInbox` resolves to the same instance twice.

### R12. Navigation core module
- A `core/navigation` module (package `ke.kotlinke.android254.core.navigation`) holds what features need to navigate: `TopLevelDestination`, `NavigationState`, the `Navigator` interface and its `AppNavigator` implementation, `DeepLink`, `rememberNavigationState`, `toDecoratedEntries`, `NavKeyRegistration` and `LocalNavigator`. It doesn't depend on `shared`, `core/ui` or any feature.
- `TopLevelDestination` holds no keys. A tab's root is the first key in its stack, and `shared` supplies the root keys.
- `LocalNavigator` is a `staticCompositionLocalOf<Navigator>` that fails with a clear message when nothing provides it. `AppNavigation` provides it. Routes read it, and Content composables take callbacks only.
- **Check:** `./kotlin test -m navigation` passes on Android and `iosSimulatorArm64`, and `core/navigation/module.yaml` lists no dependency on `shared`, `core/ui` or a feature.

### R13. Modules register their own entries through Koin
- `core/navigation` provides `Module.navigation<K> { key -> … }`, which declares one entry for key type `K`, and `Module.navKeys(name, registration)`, which contributes keys to saved state. Each declaration is qualified by its key type or name, so declarations in different modules never override each other.
- `shared` builds `NavDisplay`'s entry provider and the saved-state configuration from every declaration in Koin. The placeholder screens are registered this way, as a feature's impl module would register them.
- **Check:** `KoinNavigationTest` shows two modules' declarations both resolving; `AppModuleTest` shows the app modules give one installer per placeholder key and a configuration that round-trips a placeholder key.

### R14. Feature module split is documented
- `docs/architecture.md` records the decision for feature modules: `:feature:<name>:api` holds keys and their registration, `:feature:<name>:impl` holds screens and `navigation<K>` entries and depends only on `core/*` and other features' `api`, and `shared` puts them together. It also says how a tab's root key moves to its feature.
- **Check:** the "Decisions" entry exists and names the helpers as they appear in `core/navigation`.

### R15. Scene roles live on keys
- `core/navigation` provides marker interfaces extending `NavKey`: `ListPaneKey`, `DetailPaneKey`, `MainPaneKey`, `SupportingPaneKey` and `SheetKey`. A key's marker is the only place its scene role is stated.
- `navigation<K>` attaches the scene metadata that matches K's marker to its entry. A key with no marker gets none and shows as a single pane.
- `core/navigation` exports JetBrains multiplatform `adaptive-navigation3` on the same version line as material3-adaptive-navigation-suite. An alpha is accepted, as it already is for the suite.
- **Check:** `KoinNavigationTest` asserts each marker's entry metadata and none for a plain key; `./kotlin build -m navigation` passes with `-p android` and `-p iosSimulatorArm64`.

### R16. A list shows one detail at a time
- Pushing a `DetailPaneKey` first pops every `DetailPaneKey` and `SheetKey` from the top of the current tab's stack, then adds the new key. Tapping another item replaces the open detail instead of stacking it. Other tabs are unchanged.
- **Check:** `NavigatorTest`: on a list root, pushing item 1 then item 2 gives `[root, item2]`, and back gives `[root]`; a sheet open over item 1 is removed by pushing item 2.

### R17. Scene strategies in the shell
- `NavDisplay` tries a bottom-sheet strategy, then Material's list-detail strategy, then Material's supporting-pane strategy, and falls back to a single pane.
- The bottom-sheet strategy lives in `core/navigation`. It shows a `SheetKey` entry over the scene beneath it and takes the sheet container as a parameter, so `core/navigation` doesn't depend on `core/ui`. `shared` passes `Android254BottomSheet`. Dismissing the sheet calls `goBack()`.
- List-detail and supporting panes sit side by side from 600dp, the same breakpoint as the rail (`navigationLayoutFor`), and show one at a time below it.
- **Check:** `./kotlin build -m androidApp -p android` and `./kotlin build -m shared -p iosSimulatorArm64` pass; with the user's permission, on a device at 600dp and wider an Events item shows beside the list and is replaced by the next tapped item, and a sheet dismissed by a swipe returns to the screen beneath.

### R18. Screen changes slide between tabs and zoom within a tab
- When the shown screen's tab changes, the new screen slides in horizontally: from the right when its tab comes after the old one in the order Home, Events, Community, Profile, and from the left when it comes before. This covers selecting a tab, back from a tab's root to Home (R4), and a deep link that opens another tab.
- Within a tab, a push zooms in: the new screen grows from slightly smaller as it fades in, and the old one grows slightly as it fades out. Back and reselecting the tab (R5) zoom out, the reverse.
- These apply only when `NavDisplay` changes scene. Panes inside a list-detail or supporting-pane scene and bottom sheets keep their own animations.
- Movement and scale use the spatial motion tokens and fades the effects tokens (`core/ui` Motion). When the platform asks for reduced motion, every scene change is a crossfade of `DURATION_SHORT_MILLIS` instead.
- **Check:** `NavigationMotionTest` asserts the motion for each pair of tabs and for push and back within a tab; with the user's permission, on a device, tab switches slide by tab order and inner screens zoom.

### R19. Predictive back on Android
- The Android app opts into predictive back (`android:enableOnBackInvokedCallback="true"`). The back gesture previews the motion R18 gives that back: zoom out within a tab, and a slide right from a tab's root to Home. Releasing commits the back, and cancelling returns to the screen.
- At Home's root the navigator doesn't handle back (R4), so the gesture shows the system's back-to-home preview.
- **Check:** with the user's permission, on an Android 15 device: a partial swipe on a pushed detail previews the zoom out and cancels cleanly; at a tab's root it previews the slide to Home; at Home's root it previews leaving the app.

## Non-Functional Requirements

- **NF1. Accessibility:** tab labels stay readable at 360dp and 200% font size (single line with an ellipsis, full label in semantics), and TalkBack announces "tab, selected". Check with the font-scale 2.0 previews.
- **NF2. Common code:** navigation state, keys, the shell and the components are in common `src/`. Nothing is platform-specific except what the libraries provide.
