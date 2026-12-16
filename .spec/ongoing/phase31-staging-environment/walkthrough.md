# Phase 31: Walkthrough

## Current state

PR 1 is on the branch `feat/staging-debug-builds`. PR 2 starts from `main` once it merges.

- Task 1: code and tests written. All Android tests pass, and `shared` compiles for iOS. The full iOS app build hasn't finished: it ran out of disk while unpacking the Sentry package.
- Task 2: done. The check was tried on small test bundles, not on a real release bundle or in GitHub Actions.
- Task 3: docs written. PR 1's Android tests, Android build and lint pass, and the debug APK holds staging's URL and no `supabase.properties`. The phone check passed on 2026-12-15: GitHub and guest sign-in both work, and both users are in staging.
- Tasks 4 to 6: not started.

Known environment:

- Kotlin Toolchain 0.13.0 downloads on first use, which takes several minutes.
- The maintainer's `supabase.properties` was removed on 2026-12-15. A private copy is outside the repo.
- The branch `docs/supabase-setup` is replaced by task 3 and shouldn't be merged.

## How to verify

1. `./kotlin test -p android --include-module=shared`
2. `scripts/check-release-backend.sh <bundle.aab>` passes only for a bundle that points at production.
3. On a phone with the app's data cleared, a debug build with no `supabase.properties` signs in with GitHub and as a guest. Both users show in staging under Authentication → Users.

## Changes by task

- **Task 1:** `BackendConfig` holds staging's URL and publishable key, and `fallbackSupabaseConfig(isDebug)` picks staging or the placeholder. `appModule` binds `defaultBuildFlags()`: false on Android until its module overrides it, and `Platform.isDebugBinary` on iOS. `IosShareService` and `IosCalendarService` got a missing import, because `core/platform` didn't compile for iOS.
- **Task 2:** `scripts/check-release-backend.sh`, run by the release workflow on the final bundle before anything is uploaded.
- **Task 3:** README, architecture, requirements, the `run-on-device` skill and the header of `scripts/supabase-key.sh`.

## Deviations from spec

- The plan was for the iOS module to override `BuildFlags`. Koin's compiler plugin then generates two functions with the same signature and the native build fails, so the flag comes from an `expect` function instead.
- `core/platform` was fixed as well, because `shared` can't compile for iOS without it.
