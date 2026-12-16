# Phase 33: Walkthrough

## Current state

- **Task 5 (deletion backend)** is done and checked on the local stack on 2026-12-16: 99 database tests and 66 smoke checks pass. Staging has it since #230 merged. On staging, `delete_my_account()` was run for a made-up member in a transaction that was rolled back: the account, profile, RSVP and own topic went, and the waitlisted member got the spot. Production doesn't have it yet.
- **Task 1 (theme)** is written. On 2026-12-16 the `data`, `testing` and `shared` tests pass (709), and so do lint and the iOS compile of `shared`. On a device, the system bars match the choice and it survives a restart. Whether the wrong theme flashes at launch is still to check by eye.
- **Task 6 (deletion in the app):** done. On 2026-12-16 all 1,865 Android tests, lint, the Android build and the iOS compile of `shared` pass. The `settings` flow now covers cancelling and confirming deletion, and passes on the Samsung in light and dark, at 100% and 200% font. Shots are in `build/screenshots/deletion`.
- **Tasks 2, 3 and 4** (the Settings screen) are written. On 2026-12-16 all 1,861 Android tests, lint, the Android build and the iOS compile of `shared` pass. The `settings` Maestro flow passes on a Samsung SM-E236B in light and dark, at 100% and 200% font. It uses demo data, so changes to a real staging account haven't been tried. Shots are in `build/screenshots/settings`.
- The theme, developer network and chapter sheets were built without their designs, because Figma's call limit still applies. Compare them with PNG exports of the Theme sheet and Privacy designs when there are some.
- PR 1 (tasks 1 to 4) merged as #229 and PR 2 (tasks 5 to 7) as #230, both on 2026-12-16.
- Still open: deleting a throwaway GitHub account from the app on staging and signing in again, the theme flash at launch, and production.

Known:

- Android's launch window is always light (`Theme.Material.Light.NoActionBar` in the manifest), so a dark app still starts with a brief light window, as it did before this phase.

## How to verify

- Theme: `./kotlin test -p android -m data -m testing -m shared`.
- Settings: `./kotlin test -p android -m profile-impl`, then `scripts/screenshots.sh -d <serial> --flow settings`. The flow clears the app's data.
- Deletion backend: in `backend/`, `supabase start`, `supabase migration up --local`, `supabase test db`, then `supabase functions serve` and `scripts/smoke.sh`.

## Changes by task

1. **Theme:** `ThemeRepository` in `core/domain`, its implementation in `core/data` and a fake. `AppTheme` in `shared` replaces `Android254Theme` at the app root. `SystemAppearance` in `core/platform` matches the system bars.
2. **Settings screen:** `settings/` in `profile-impl`, `AppVersionReader` in `core/platform` with a fake, and `SettingsRowTrailing.None` in `core/ui` for the GitHub row.
3. **Developer network and chapter:** two sheets in `SettingsSheets.kt`. `Member.toProfileUpdate()` carries over the untouched profile fields for Settings and Edit profile.
4. **Docs and device test:** the roadmap, Track 1 doc and requirements, and the `settings` Maestro flow.
5. **Deletion backend:** `20261216120000_account_deletion.sql`, `DELETE /v1/me` in the `me` function, `account_deletion_test.sql`, and five smoke checks.
6. **Deletion in the app:** the row, confirmation, progress and error in `settings/`. `AccountRepository` in `core/domain`, its implementation in `core/data`, `MembersApi.deleteMe`, `MemberDao.deleteMember`, `AppPreferences.clearMember` and `FakeAccountRepository`, which demo mode uses.

## Deviations from spec

- **R3 and R4:** while a change saves, its row shows "Saving…" instead of the new value, so a failed save has nothing to put back.
- The Settings row on Profile says "Privacy, theme, chapter, account", because notification settings aren't in Settings yet.
