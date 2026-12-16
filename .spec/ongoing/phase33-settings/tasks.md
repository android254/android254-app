# Phase 33: Tasks

Read `core/ui/README.md` before UI work and `backend/README.md` before `backend/`. Commit and push only with the maintainer's OK.

## PR 1: Settings

### Task 1: Theme
**Serves:** R2

- [x] Domain model, `ThemeRepository`, its implementation and a fake.
- [ ] The app root follows the choice, with no flash at launch. Android's system bars match. (On a device, the app and system bars follow the choice and it survives a restart. Still to check by eye: no flash at launch.)
- [x] Tests: the choice is kept, System follows the device, and signing out keeps it.
- [x] The iOS compile of `shared` passes.

**Check:** `./kotlin test -m data`, `./kotlin test -m shared`, `./kotlin build -m shared -p iosSimulatorArm64`

### Task 2: Settings screen and theme sheet (#82)
**Serves:** R1, R2, NF2
**Needs:** the Theme sheet export, to compare with what's built

- [x] `settings/` with Route, Content and ViewModel, replacing "Coming soon" for `SettingsKey`.
- [x] The installed version, on Android and iOS.
- [x] The theme sheet.
- [x] Previews and ViewModel tests, including offline with nothing cached.

**Check:** `./kotlin test -m profile-impl`

### Task 3: Developer network and chapter (#84, in part)
**Serves:** R3, R4
**Needs:** the Privacy export, to compare with what's built

- [x] The developer network control, sharing Edit profile's carry-over code.
- [x] The chapter sheet.
- [x] Tests: other fields are kept, and a failed save puts the old value back.

**Check:** `./kotlin test -m profile-impl`

### Task 4: Docs and device test
**Serves:** R1 to R4

- [x] The roadmap and Track 1 doc say #83 moved to Notifications, and which rows are hidden.
- [x] A `settings` Maestro flow: change the theme, restart, and it's still applied.
- [x] Lint, all Android tests and the Android build.

## PR 2: Account deletion (#85)

### Task 5: Backend
**Serves:** R6, NF1

- [x] `DELETE /v1/me` in the contract, moved out of Planned areas, with a changelog entry.
- [x] A migration with `delete_my_account()` and explicit grants, and the route in the `me` function.
- [x] Database tests: linked rows go, the waitlist moves up for upcoming events only, speaker entries stay, shared topics stay, and other members are untouched. Guests and signed-out callers are refused.
- [x] Smoke checks on the local stack.

**Check:** `supabase test db`, `scripts/smoke.sh`

### Task 6: App
**Serves:** R5

- [ ] API call, `AccountRepository`, device clearing and a fake.
- [ ] The row, confirmation, progress and failure message.
- [ ] Tests: success clears everything but the theme, failure clears nothing, and a second tap does nothing.

**Check:** `./kotlin test -m data`, `./kotlin test -m profile-impl`

### Task 7: Verify and roll out
**Serves:** R5, R6

- [ ] The `settings` flow covers cancelling and confirming deletion in demo mode.
- [ ] Lint, all Android tests, the Android build and the iOS compile of `shared`.
- [ ] After the merge, staging's deploy passes, and a throwaway GitHub account can be deleted and can sign in again as a new member.
- [ ] Production, with the team's OK.
