# Phase 8: Walkthrough

## Current state

No tasks done. The plan was revised on 2026-10-26 (`core/navigation`, Koin entry seam, api/impl split). Next: Task 1 under the revised text.
Known issues: iOS builds need `export DEVELOPER_DIR=/Applications/Xcode.app/Contents/Developer` (xcode-select doesn't point at Xcode).
Findings from the first Task 1 attempt (its code was discarded):
- Stable versions found: navigation3-ui 1.2.0, lifecycle-viewmodel-navigation3 2.11.0 (the `androidx-lifecycle` ref), material3-adaptive-navigation-suite 1.9.0 (1.13.0-beta01 is the only newer one), kotlinx-serialization-core 1.12.0. The `NavigationSuiteScaffoldLayout` API in 1.9.0 is still unchecked.
- `settings.kotlin.serialization: json` in `module.yaml` compiled on Android and iOS, but it isn't confirmed in the Toolchain docs.
- Saved state can't be encoded in plain JVM unit tests (`android.os.Bundle` is a stub), so the test approach was changed (see design.md).
- `encodeToSavedState` with a reified `NavKey` fails on iOS; use `PolymorphicSerializer(NavKey::class)`.
- First attempt's tokens: ~75k (implementer, blocked).

## How to verify

## Changes by task

## Deviations from spec

None
