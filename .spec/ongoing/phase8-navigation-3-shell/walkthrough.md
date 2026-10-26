# Phase 8: Walkthrough

## Current state

Done: Task 1 (core/navigation, Navigation 3 deps, saveable app keys).
Next: Task 2 (Navigator and navigation state logic). Tasks 4–5 can also run.
Open: Task 1's iOS test run (`./kotlin test -m shared -p iosSimulatorArm64`) was deferred to Task 8 by the user, because it boots a simulator. The iOS build of `shared` passes.
Known issues: iOS builds need `export DEVELOPER_DIR=/Applications/Xcode.app/Contents/Developer` (xcode-select doesn't point at Xcode).
Known: Saved state can't be encoded in plain JVM unit tests (`android.os.Bundle` is a stub). On iOS use `PolymorphicSerializer(NavKey::class)`, not a reified `NavKey`.
Known: the serialization plugin setting overrides kotlinx-serialization 1.11.0 to 1.12.0. This gives a warning only.

## How to verify

- Task 1: `./kotlin build -m navigation -p android`, `./kotlin test -m shared -p android`; `./kotlin test -m shared -p iosSimulatorArm64` with `DEVELOPER_DIR` set (deferred to Task 8).

## Changes by task

### Task 1: Navigation dependencies, core/navigation and saveable keys
- Files: `libs.versions.toml`, `project.yaml`, `shared/module.yaml`, `core/navigation/module.yaml`, `core/navigation/src/{TopLevelDestination,NavKeyRegistration}.kt`, `shared/src/navigation/AppKeys.kt`, `shared/test/navigation/AppKeysTest.kt`, `shared/test@{android,ios}/navigation/AppKeysSavedStateTest.kt`.
- Versions: navigation3-ui 1.2.0, lifecycle-viewmodel-navigation3 2.11.0 (the `androidx-lifecycle` ref), kotlinx-serialization-core 1.12.0, material3-adaptive-navigation-suite 1.12.0-alpha03 (see Deviations). The resolved alpha has `NavigationSuiteScaffoldLayout(navigationSuiteType)`.
- Serialization plugin: `settings.kotlin.serialization: json` in both `module.yaml` files. It builds on Android and iOS but isn't confirmed in the Toolchain docs.
- Added junit 4.13.2 (`shared` `test-dependencies@android`, with Robolectric). The Robolectric test uses `org.junit.Test`, because kotlin.test's `@Test` ran under Jupiter without Robolectric.
- Fix round: the catalog's navigation-suite version went from 1.9.0 to 1.12.0-alpha03.
- Reviewer NOTE: the junit/robolectric test deps are justified. Re-confirm `navigationSuiteType` before the shell task uses it.
- Tokens: implementer ~99.5k, fix round ~41.9k, reviewer ~20.9k.

## Deviations from spec

- material3-adaptive-navigation-suite is the prerelease 1.12.0-alpha03, not a stable version. The Toolchain pins it to the Compose version and overrides 1.9.0 anyway. The user accepted it on 2026-10-26.
