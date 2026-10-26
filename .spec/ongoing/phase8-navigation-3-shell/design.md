# Phase 8: Design

### Our own bar and rail, placed by `NavigationSuiteScaffoldLayout`
**Decision:** Build `Android254NavigationBar` and `Android254NavigationRail` in `core/ui` from Figma. The shell places them with Material's `NavigationSuiteScaffoldLayout(navigationSuite, navigationSuiteType, state, content)` (material3-adaptive-navigation-suite 1.4+). That function takes any composable as the navigation component, and its `NavigationSuiteScaffoldState` animates hiding and showing it.
**Why:** The user asked whether `NavigationSuiteScaffold` accepts our own bar and rail. Its `navigationItems` overload still draws Material's containers, but `NavigationSuiteScaffoldLayout` is the documented entry point for custom components. So we get Material's placement and hide/show without writing a scene decorator, and the visuals still follow Figma.
**Tradeoff:** It adds the adaptive navigation-suite artifact. Our bar and rail must handle insets and sizing themselves. If the multiplatform artifact turns out to be prerelease-only or broken on iOS, the fallback is our own `Row`/`Column` layout with `AnimatedVisibility`, which is also what a scene decorator would need.

### One back stack per tab, exit through Home
**Decision:** Each top-level destination has its own back stack, kept when the user switches away. Back pops the current stack. At the root of Events, Community or Profile, back goes to Home with Home's stack intact. At Home's root, back leaves the app. Tapping the current tab pops it to its root.
**Why:** The user asked for multiple back stacks with back going to Home. This is Material's guidance and the Navigation 3 multiple-back-stacks recipe.
**Tradeoff:** Back doesn't retrace the order in which tabs were visited.

### Serializable keys with an explicit `SavedStateConfiguration`
**Decision:** Navigation keys are `@Serializable` types implementing `NavKey`, registered polymorphically in one `appSavedStateConfiguration`. Back stacks use `rememberNavBackStack(configuration, ...)`.
**Why:** The user wants stacks to survive process death. Non-JVM targets can't reflect on serializers, so every key has to be registered.
**Tradeoff:** It brings the kotlinx.serialization plugin into the Toolchain build, which is unverified, so task 1 is a gate. Any new key must be registered, and a round-trip test over every key catches a missing registration.

### Compose shell on both platforms
**Decision:** iOS gets the same Compose bar and rail as Android. A native `TabView` is deferred to `core/platform`.
**Why:** It's one implementation for the MVP, as with bottom sheets.
**Tradeoff:** iOS doesn't get a native tab bar's look or behaviour yet.

### Custom-scheme deep links with a synthetic back stack (2026-10-26)
**Decision:** Add deep links in this phase, using the `android254://` scheme only (R10, R11). One common `parseDeepLink(uri)` turns a link into a tab plus the stack that leads to the screen (root first). `Navigator.open(link)` switches to that tab and replaces its stack, leaving other tabs alone. Platforms hand raw URIs to one `DeepLinkInbox` in Koin, and `AppNavigation` collects it through `Events`/`CollectEvents`, so a cold-start link waits until the UI is composed. A link wins over restored state.
**Why:** The user wants deep links set up with the shell. A synthetic stack means back after a link follows R4 (up to the tab's root, then Home) instead of leaving the app. The custom scheme needs no server, so it can be tested fully now.
**Tradeoff:** Any app can claim the same custom scheme, and links don't open from a web page in a browser the way verified links do. Verified https links are deferred until the backend's domain is settled. For now the links only reach placeholders; features add real patterns.
