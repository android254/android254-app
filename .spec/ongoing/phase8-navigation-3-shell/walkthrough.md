# Phase 8: Walkthrough

## Current state

Done: Tasks 1–3 (core/navigation deps and keys, Navigator and state, rememberNavigationState with caller-supplied entry decorators).
Next: Task 4 (Android254NavigationBar, Figma). Tasks 9 and 12 can also run now.
User request for Task 13 (2026-10-26): docs and a KDoc on `AppKey`/`appKeyRegistration` say `AppKey` holds only placeholder tab roots plus app-level non-feature keys. Every feature owns its keys and `NavKeyRegistration`, root included, and they always live in the feature's `:api`. Every feature is `:api` plus `:impl`, for uniformity, as Task 13 already states. Task 7 (or later) puts `navKeys("app", …)` in `appModule`, not the placeholder module.
Open: the R8 recreation check (rotation and process death) needs an emulator. Ask the user first; Task 7 is its natural point.
Open: Task 1's iOS test run (`./kotlin test -m shared -p iosSimulatorArm64`) was deferred to Task 8 by the user, because it boots a simulator. The iOS build of `shared` passes.
Known issues: iOS builds need `export DEVELOPER_DIR=/Applications/Xcode.app/Contents/Developer` (xcode-select doesn't point at Xcode).
Known: Saved state can't be encoded in plain JVM unit tests (`android.os.Bundle` is a stub). On iOS use `PolymorphicSerializer(NavKey::class)`, not a reified `NavKey`.
Known: the serialization plugin setting overrides kotlinx-serialization 1.11.0 to 1.12.0. This gives a warning only.

## How to verify

- Task 1: `./kotlin build -m navigation -p android`, `./kotlin test -m shared -p android`; `./kotlin test -m shared -p iosSimulatorArm64` with `DEVELOPER_DIR` set (deferred to Task 8).
- Task 2: `./kotlin test -m navigation -p android`.
- Task 3: `./kotlin build -m navigation -p android` and `./kotlin build -m navigation -p iosSimulatorArm64`.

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

## Deviations from spec

- material3-adaptive-navigation-suite is the prerelease 1.12.0-alpha03, not a stable version. The Toolchain pins it to the Compose version and overrides 1.9.0 anyway. The user accepted it on 2026-10-26.
- `toDecoratedEntries` takes an `entryDecorators` factory. The spec has the two default decorators built in. The user asked for this on 2026-10-26.
- `core/navigation` enables Compose and depends on `$compose.runtime`, which Task 1's module setup didn't include.
