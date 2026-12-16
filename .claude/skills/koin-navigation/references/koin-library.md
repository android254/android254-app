# Koin's own koin-compose-navigation3, and why we don't use it yet

Koin ships its own Navigation 3 module, `io.insert-koin:koin-compose-navigation3`. It works the same way as ours. This file compares the two and records why we wrote our own.

## Status, checked 2026-12-16

Checked against Maven Central and the published source jars.

| | |
|---|---|
| First release | `4.2.0-alpha1`, 2025-11-04 |
| First stable-numbered release | `4.2.0`, 2026-03-17 |
| Latest stable | `4.2.2`, 2026-06-15. This is the Koin version the repo uses (`libs.versions.toml`). |
| Latest overall | `4.3.0-Beta1`, 2026-11-04 |
| API status | In both 4.2.2 and 4.3.0-Beta1, every public declaration (`navigation<T>`, `koinEntryProvider`, `EntryProviderInstaller`, `EntryProvider`) is marked `@KoinExperimentalAPI`. Koin's docs also call the integration experimental. |
| Navigation 3 it's built on | 4.2.2 depends on `androidx.navigation3:navigation3-runtime` 1.0.1. We use `org.jetbrains.androidx.navigation3` 1.2.0. |

**Why we don't use it.** We don't take dependencies whose API is still alpha or experimental. The artifact's version number (4.2.2) looks stable, but Koin itself marks the API experimental, so it can change in any release without notice. It is also still experimental in the 4.3 beta.

**When to look again.** When a Koin release drops `@KoinExperimentalAPI` from this module. Then update the date and table above, and weigh the gaps below.

## How it compares

The core idea is the same. Its `Module.navigation<T>` stores an `EntryProviderInstaller` named after `T` (`named<T>()`), and `koinEntryProvider()` runs every installer from `getAll` inside one `entryProvider { }`. Ours does exactly this.

| | Ours (`core/navigation`) | Koin's `koin-compose-navigation3` 4.2.2 |
|---|---|---|
| Declare an entry | `navigation<K> { key -> Route(key) }` | `navigation<T> { key -> Route(key) }`, where the lambda also gets the Koin `Scope` as its receiver |
| Key type | `K : NavKey` | `T : Any` |
| Layout metadata | Per key, from marker interfaces (`DetailPaneKey` and the others) | One fixed `metadata` map per declaration |
| Detail placeholder | `detailPlaceholder = { … }` | None; build it into the metadata map yourself |
| Saved-state keys | `navKeys(name, registration)` plus `navigationSavedStateConfiguration()` | None; build the `SavedStateConfiguration` yourself |
| Build the provider | `koin.navigationEntryProvider()`, a plain function you `remember` | `koinEntryProvider<T>()`, a `@Composable` that reads the current Koin scope |
| Scoped entries | No | Yes: `ScopeDSL.navigation<T>` declares an entry inside a Koin scope |
| Installer type | `EntryProviderScope<NavKey>.() -> Unit`, a bare function type | `EntryProviderScope<Any>.() -> Unit`, also a bare function type, cast from `Any` |

## Switching later

If the API becomes stable and we decide to switch:

1. Replace each `navigation<K>(detailPlaceholder = …) { … }` with Koin's `navigation<K>(metadata = …) { … }`. Each key's metadata has to be passed explicitly, or wrapped in a small helper that calls `sceneMetadataOf`.
2. Keep `NavKeyRegistration`, `navKeys` and `navigationSavedStateConfiguration`. Koin has nothing that replaces them.
3. Replace `koin.navigationEntryProvider()` in `AppNavigation` with `koinEntryProvider<NavKey>()`.
4. Delete our `Module.navigation` and `navigationEntryProvider`, then update `KoinNavigationTest`.
5. Check that Koin's module is built on a Navigation 3 version at least as new as ours.
