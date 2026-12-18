# Phase 31: Walkthrough

## Current state

PR 1 merged as #223 and PR 2 (tasks 4 to 6) as #228, both on 2026-12-16. One check is open: the Events tab of a debug build showing the three upcoming sample events.

- Task 1: code and tests written. All Android tests pass, and `shared` compiles for iOS. The full iOS app build hasn't finished: it ran out of disk while unpacking the Sentry package.
- Task 2: done. The check was tried on small test bundles, not on a real release bundle or in GitHub Actions.
- Task 3: docs written. PR 1's Android tests, Android build and lint pass, and the debug APK holds staging's URL and no `supabase.properties`. The phone check passed on 2026-12-15: GitHub and guest sign-in both work, and both users are in staging.
- Tasks 4 to 6: written. The refresh's 11 checks, the 81 database tests and the full smoke test pass on the local stack, and a dry run on staging lists only `seed.sql`. The workflow has passed on `main` twice, for #228 and #230. On 2026-12-16 staging has four events, three of them upcoming.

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
- **Task 4:** `staging/refresh_sample_events.sql`, its test, and `scripts/test-staging-refresh.sh` to run it.
- **Task 5:** `.github/workflows/backend-staging.yml`. It deploys only from `main`, even when started by hand.
- **Task 6:** `backend/README.md`, `CLAUDE.md` and `docs/architecture.md`.

## Deviations from spec

- The plan was for the iOS module to override `BuildFlags`. Koin's compiler plugin then generates two functions with the same signature and the native build fails, so the flag comes from an `expect` function instead.
- `core/platform` was fixed as well, because `shared` can't compile for iOS without it.
- The refresh test isn't in `supabase/tests/`. `supabase test db` shares only that folder with its container, so the test couldn't load `seed.sql` or the refresh. It uses the same pgTAP checks through its own script.
- The staging token secret holds the token from the first setup, not a new one, by the maintainer's choice. It's limited to the staging project: production refuses it.
