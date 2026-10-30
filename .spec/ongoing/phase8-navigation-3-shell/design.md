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

### `core/navigation`, a Koin entry seam and feature api/impl modules (2026-10-26)
**Decision:** Navigation code that features need moves to a new `core/navigation` module (R12): `TopLevelDestination` (with no keys), `NavigationState`, a `Navigator` interface with `AppNavigator`, `DeepLink`, the composable state helpers and `LocalNavigator`. Modules register entries with our own `Module.navigation<K> { }` and saveable keys with `Module.navKeys(...)`, both Koin `single`s qualified per key or name. `shared` collects them with `getAll` (R13). Feature phases split each feature into `api` (keys) and `impl` (screens and entries), and that is recorded in `docs/architecture.md` (R14). The shell keys stay in `shared` until their features exist.
**Why:** The user asked how `:feature:a` navigates to `:feature:b` if the keys live in `shared`, which no module depends on. Keys in an `api` module and entries in an `impl` module avoid a cycle and keep impls from seeing each other. The user picked our own seam over Koin's `koin-compose-navigation3` because Koin's is alpha and `@KoinExperimentalAPI`. Our helper keeps the same call shape, so switching later is mostly an import change. The user asked for a composition local for the navigator, so Routes don't thread it through parameters.
**Tradeoff:** One more module now, and two per feature later. We own about 15 lines of seam code and their tests. A bare `single<EntryInstaller>` would silently override another, so the docs say to always use the helper. A Route's navigator dependency is hidden in `LocalNavigator` rather than in its signature.

### Key round trip through `Json` in common tests (2026-10-26)
**Decision:** R2's common test round-trips keys through `Json` built from the saved-state configuration's serializers module. The real `encodeToSavedState` path is tested in `test@android/` with Robolectric and in `test@ios/`.
**Why:** Task 1 found that saved state encodes into `android.os.Bundle`, which is a stub in plain JVM unit tests ("Method putString in android.os.BaseBundle not mocked"). Robolectric stays out of common `test/` (docs/preferences.md).
**Tradeoff:** The common test checks the serializer registration rather than the saved-state encoder itself, and `kotlinx-serialization-json` becomes a test dependency.

### Scene scaffolding with roles on keys (2026-10-30)
**Decision:** Scenes come into this phase as scaffolding (R15–R17), and R7, R9, R10 and R11 are revised to match. A key states its scene role with a marker interface from `core/navigation` (`ListPaneKey`, `DetailPaneKey`, `MainPaneKey`, `SupportingPaneKey`, `SheetKey`). `navigation<K>` turns the marker into entry metadata, and the navigator reads the same marker. Pushing a detail pops any detail or sheet on top first, so a list shows one detail at a time. Modals are bottom sheets only, through our own `BottomSheetSceneStrategy` that takes the sheet container from `shared` (`Android254BottomSheet`). List-detail and supporting pane use Material's strategies from `adaptive-navigation3`, on the suite's alpha line, with a pane directive that gives two panes from 600dp. The bar or rail stays under sheets and beside panes at 600dp and wider. Events demonstrates list-detail, Community a supporting pane, and every tab a sheet. Events deep links become `events/item/<id>`.
**Why:** The user asked for scaffolding for modal, supporting-pane and detail-pane scene strategies, and for a detail to clear when another item is tapped instead of stacking. The role sits on the key so that the scene metadata and the navigator's clearing rule can't disagree, and so a feature's `api` module carries it. The user chose bottom sheets for modals, Material's strategies with the matching alpha, and item links for Events, because depth-stacked Events details would break the one-detail rule. Material's default directive gives two panes only from 840dp; ours matches the rail's 600dp so the rail and panes switch together.
**Tradeoff:** `core/navigation` takes on the alpha `adaptive-navigation3`, and `showsNavigation` now depends on window width. If the artifact doesn't build on iOS, Task 14 stops and we discuss writing our own strategies from the Nav3 recipes. Ticked tasks: Task 2 and Task 6 (R7) are revisited by Task 15; Task 7 (R9) by Task 17; Task 9 (R10) by Task 18. Tasks 10 and 11 (R11) need no change, because only the URIs in the manual check changed.
