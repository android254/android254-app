# Phase 8: Navigation 3 shell

## Goal

Give the app its navigation shell: Navigation 3 with one back stack per root tab (Home · Events · Community · Profile), an adaptive bar or rail from `core/ui`, and placeholder tab screens. Feature phases can then add screens into a working shell, instead of each one inventing navigation.

No closed rambles postdate the last archive, so none feed this phase.

## What This Phase Delivers

- Navigation 3 (JetBrains multiplatform) and kotlinx.serialization working under the Kotlin Toolchain, on Android and iOS.
- `@Serializable` navigation keys whose back stacks survive configuration changes and process death.
- A `core/navigation` module with the navigation state and navigator (one back stack per tab, exit through Home, reselecting a tab pops it to its root) and `LocalNavigator`, so feature modules can navigate without depending on `shared`.
- A Koin seam for modules to register their own entries and saveable keys (`navigation<K>`, `navKeys`), used by the placeholders as a feature would use it.
- The feature `api`/`impl` module split recorded in `docs/architecture.md`, ready for the first feature phase.
- `Android254NavigationBar` and `Android254NavigationRail` in `core/ui`, built from Figma, documented in `core/ui/README.md`.
- An adaptive shell, using Material's `NavigationSuiteScaffoldLayout` with our own bar and rail: a bar below 600dp, a rail from 600dp, shown only on a tab's root screen.
- Placeholder root and detail screens for each tab, hosted by `App()` under the existing `ToastProvider`. The demo content goes.
- Custom-scheme deep links (`android254://…`) on Android and iOS. Each one opens a tab with a back stack leading to the linked screen, and back then walks up to the tab's root and on to Home.
- Scene scaffolding: scene roles on keys (list, detail, main, supporting, sheet), a bottom-sheet scene strategy, and Material's list-detail and supporting-pane strategies in the shell. A list shows one detail at a time, so opening another item replaces the detail instead of stacking it. Events shows list-detail, Community a supporting pane, and every tab a placeholder sheet.
- Transitions: a tab switch slides in the direction of tab order, inner screens zoom in and out, reduced motion crossfades, and Android has predictive back.

## Out of Scope

- Feature modules and their real screens (feature phases from Nov 23).
- Koin's experimental `koin-compose-navigation3`. Our own seam in `core/navigation` keeps the same call shape, so switching later is cheap.
- The rail's secondary items (Submit, Conduct, About, Sponsors, Settings). Those destinations don't exist yet (Profile + Settings phase).
- Verified https deep links (Android App Links and iOS Universal Links). They need `assetlinks.json` and `apple-app-site-association` on a domain the backend team owns.
- Dialog scenes. Only bottom sheets are scaffolded for modals.
- Real feature links. Feature phases add their patterns to `parseDeepLink`.
- A native iOS `TabView`. The Compose shell runs on both platforms, and a native one belongs to `core/platform` later.
- Conditional navigation (onboarding and sign-in), which comes with the Onboarding phase.

## Success Criteria

- `./kotlin test -m navigation` and `./kotlin test -m shared` pass on Android and on `iosSimulatorArm64`, including the navigation-state, Koin seam and key round-trip tests.
- On a phone-sized window the bar shows on each tab's root and hides on a pushed detail. At 600dp and wider a rail shows instead.
- Switching tabs keeps each tab's stack. Back at another tab's root goes to Home, and back on Home's root leaves the app.
- Rotating, and process death with "Don't keep activities" on, keep the current tab and its stack (manual check, with permission to use an emulator).
- `android254://profile/detail/2` opens Profile at Detail 2, and `android254://events/item/3` opens Events at Item 3, from a cold start and while running, on Android (`adb shell am start`) and iOS (`xcrun simctl openurl`). Back goes Detail 1 → Profile → Home, and Item 3 → Events → Home. These are manual checks, with permission.
- At 600dp and wider, an Events item opens beside the list with the rail still shown, and tapping another item replaces it. A sheet opens over any tab without hiding the bar, and dismissing it returns to the screen beneath (manual check, with permission).
- Switching to a later tab slides left and to an earlier one slides right (back at a tab's root slides right to Home). Opening an inner screen zooms in and back zooms out. On Android 15 the back gesture previews that motion (manual check, with permission).
- `scripts/lint.sh` passes, and `core/ui/README.md` documents the bar and rail.

## Related Docs

- `docs/architecture.md`: Key patterns → Navigation; Decisions on toasts (`ToastProvider` above the navigation display).
- `README.md`: Navigation & information architecture.
- `docs/roadmap.md`: Phase 1, Track C items 3–4.
- `docs/preferences.md` and `.claude/rules/android-ui.md`: Route + Content, previews and wrappers.
