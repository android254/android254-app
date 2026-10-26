# Phase 8: Specification

## Requirements

### R1. Navigation 3 builds on both platforms
- `shared` depends on JetBrains multiplatform Navigation 3 (`navigation3-ui`), `lifecycle-viewmodel-navigation3`, material3-adaptive-navigation-suite and kotlinx-serialization-core. The versions are the newest stable ones that match the project's Compose Multiplatform version, pinned in `libs.versions.toml`.
- The kotlinx.serialization compiler plugin is enabled for `shared` under the Kotlin Toolchain.
- **Check:** `./kotlin build -m shared -p android` and `./kotlin build -m shared -p iosSimulatorArm64` both pass.

### R2. Navigation keys are saveable
- Every navigation key is a `@Serializable` type implementing `NavKey`, under `ke.kotlinke.android254.navigation`.
- One `appSavedStateConfiguration` registers every key polymorphically.
- **Check:** a common test encodes and decodes every key through `appSavedStateConfiguration`, and each one equals its original. It passes with `./kotlin test -m shared` on Android and `iosSimulatorArm64`.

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

### R7. Navigation shows only on a tab's root
- The bar or rail is shown when the current tab's stack holds only its root key, and hidden (animated, through `NavigationSuiteScaffoldState`) on any pushed screen.
- **Check:** `NavigatorTest` asserts `showsNavigation` after push and pop; on a device, the bar hides when a detail opens.

### R8. Navigation state survives recreation
- The current tab and every tab's stack survive configuration changes and process death on Android. Each entry keeps its own saveable state and `ViewModelStore`.
- **Check:** R2's round-trip test; on an Android emulator (only with the user's permission), rotate, and then background the app with "Don't keep activities" on. The tab and stacks are kept.

### R9. Placeholder screens in the app shell
- Each tab's root shows a placeholder screen with the tab's name and an "Open detail" action that pushes a placeholder detail onto that tab's stack. A detail shows its depth, an "Open detail" action, and a back button.
- `App()` shows the shell inside `Android254Theme` and `ToastProvider`. The old demo content (button, greeting, image) is removed.
- Tab labels and placeholder text are string resources in `shared/composeResources`.
- Placeholders follow Route + Content, and the Content is previewed with `@Android254ScreenPreviews`.
- **Check:** screen previews of each placeholder; `./kotlin build -m androidApp -p android` passes; the app on a device (with permission) opens on Home with the bar.

### R10. Deep links open a synthetic back stack
- `parseDeepLink(uri: String): DeepLink?` accepts `android254://home`, `android254://events`, `android254://community` and `android254://profile`, and `android254://<tab>/detail/<depth>` with a depth from 1 to 10. It returns `DeepLink(tab, stack)`, where the stack is the tab's root key and then `PlaceholderDetail(tab, 1)` through `PlaceholderDetail(tab, depth)`. Matching is exact and lowercase; an optional trailing `/` is allowed. Any other scheme, host or path, or a bad depth, returns `null`.
- `Navigator.open(link)` makes `link.tab` the current tab and replaces that tab's stack with `link.stack`. Other tabs' stacks are unchanged, and back then follows R4.
- A `null` link (an unknown URI) leaves the navigation state unchanged.
- **Check:** `DeepLinkTest` covers each accepted form and the rejected ones (wrong scheme, unknown tab, depth 0 and 11, non-numeric depth, extra segments). `NavigatorTest` covers `open` replacing only the target tab's stack, and back from a linked Detail 2 reaching Detail 1, then Events' root, then Home.

### R11. Deep links reach the app on both platforms
- Android registers a `VIEW` intent filter (`DEFAULT`, `BROWSABLE`) for the `android254` scheme on `MainActivity`, which is `singleTop`, so a link while running doesn't start a second activity. The link is handled in `onCreate` only on a fresh start (not after a rotation), and in `onNewIntent`.
- iOS registers the `android254` URL scheme, and the SwiftUI app passes URLs from `onOpenURL` to Kotlin.
- Both platforms hand the raw URI to the shared `DeepLinkInbox`. A link sent before the navigation UI is composed (a cold start) is applied once it is, and replaces any restored state for that tab.
- **Check:** with the user's permission, `adb shell am start -a android.intent.action.VIEW -d "android254://events/detail/2"` and `xcrun simctl openurl booted "android254://events/detail/2"` open Events at Detail 2, both from a cold start and while running. `AppModuleTest` asserts that `DeepLinkInbox` resolves to the same instance twice.

## Non-Functional Requirements

- **NF1. Accessibility:** tab labels stay readable at 360dp and 200% font size (single line with an ellipsis, full label in semantics), and TalkBack announces "tab, selected". Check with the font-scale 2.0 previews.
- **NF2. Common code:** navigation state, keys, the shell and the components are in common `src/`. Nothing is platform-specific except what the libraries provide.
