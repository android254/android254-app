# Phase 31: Tasks

Use `-p android --include-module=<name>`, not `-m`, for tests. Don't boot an emulator, run `./kotlin run` or use adb without the maintainer's OK. Don't add comments or KDoc, except to keep an existing one true (see `.claude/rules/code-structure.md`). Never print a key, token or password.

Never run a command that writes to production (`tzrxirfqqifvoglskouh`). The repo's CLI link points there, so check the linked ref before any `supabase` command that isn't local.

```
PR 1   1. Debug builds use staging ─> 2. Release check ─> 3. App docs and phone check

PR 2   4. Keep sample events upcoming ─> 5. Deploy workflow ─> 6. Backend docs and first run
```

## Pull requests

- Each PR has its own branch. PR 2 starts from `main` after PR 1 is merged.
- Commit and push only with the maintainer's OK.
- Before opening PR 1, run `./kotlin test -p android`, `./kotlin build -m androidApp -p android` and `scripts/lint.sh`. Before PR 2, run `supabase test db` and the full `scripts/smoke.sh` on the local stack.

---

### Task 1: Debug builds use staging
**Serves:** R1, R2, NF1
**Files:** `shared/src/di/BackendConfig.kt` (edit), `shared/src/di/AppModule.kt` (edit), `shared/src@ios/di/IosModule.kt` (edit), `shared/test/AppModuleTest.kt` (edit), `shared/test@android/di/AndroidSupabaseConfigTest.kt` (edit)
**Pattern:** `BuildFlags` in `shared/src@android/di/AndroidContextModule.kt`; `AndroidBuildFlagsTest` for setting the debuggable flag; `Platform.isDebugBinary` in the iOS Sentry setup

- [x] Add `STAGING_SUPABASE_URL` and `STAGING_SUPABASE_PUBLISHABLE_KEY` to `BackendConfig`. The URL is `https://rwboreklayxvslsliztx.supabase.co`. The main session supplies the publishable key (`sb_publishable_…`).
- [x] Add `fun fallbackSupabaseConfig(isDebug: Boolean): SupabaseConfig`: staging when true, the existing placeholder when false. Update the KDoc on the placeholder so it stays true.
- [x] In `AppModule.kt`, fall back to `BackendConfig.fallbackSupabaseConfig(get<BuildFlags>().isDebug)`.
- [x] Give iOS `BuildFlags(isDebug = Platform.isDebugBinary)` through `defaultBuildFlags()`, which `appModule` binds. An override in the iOS module doesn't compile.
- [x] Import `popoverPresentationController` in `IosShareService` and `IosCalendarService`, which already failed to compile for iOS.
- [x] Tests: no file and debug gives staging; no file and release gives the placeholder; a config source with a value wins in both. The tests must pass whether or not the machine has a `supabase.properties`.
- [x] Check: `./kotlin test -p android --include-module=shared`, then compile `shared` for iOS.
- [x] Commit: `feat(shared): use the staging backend in debug builds`

### Task 2: Release check
**Serves:** R3, NF1
**Files:** `.github/workflows/release.yml` (edit), `scripts/check-release-backend.sh` (new)
**Pattern:** `scripts/supabase-key.sh` for style and messages

The step that writes the Supabase config is already in the maintainer's working copy, uncommitted. Keep it.

- [x] `scripts/check-release-backend.sh <aab>` reads `supabase.properties` from the bundle with `unzip -p` (under `base/assets/`) and fails unless `supabase.url` is `https://tzrxirfqqifvoglskouh.supabase.co`. It prints the URL it found, never the key, and fails clearly when the file is missing.
- [x] Run it in the workflow on the final bundle, after the last build and before any upload.
- [x] Check: run the script on a bundle holding the production URL (passes), one with the staging URL (fails) and one without the file (fails). Small zip files made in the scratchpad are enough.
- [x] Commit: `ci(release): add the Supabase config and check the bundle's backend`

### Task 3: App docs and phone check
**Serves:** R1, R6
**Files:** `README.md` (edit), `docs/architecture.md` (edit), `docs/requirements.md` (edit), `.claude/skills/run-on-device/SKILL.md` (edit), `scripts/supabase-key.sh` (edit, header comment only)

The branch `docs/supabase-setup` (commit `3cab09d`, not pushed) tells contributors to ask a maintainer for keys. This task replaces that text, so the branch isn't merged.

- [x] README: debug builds use staging with no setup. `scripts/supabase-key.sh` points a build at another backend, and running it with no values goes back to staging. Release builds need the production values.
- [x] README and skill: clear the app's data when switching backend, because the saved session and cache belong to the other project.
- [x] Skill: with no file, a debug build now reaches staging. `example.supabase.co` means a release build with no file.
- [x] Add the app decisions from `design.md` to `docs/architecture.md` → Decisions, dated, and the rule in R1 to `docs/requirements.md` → Dependency injection.
- [x] Maintainer: run `scripts/supabase-key.sh` with no values to remove the local production config, clear the app's data, install a debug build, and sign in with GitHub and as a guest. Both new users show in staging under Authentication → Users.
- [x] Check: PR 1's full test, build and lint commands.
- [x] Commit: `docs: debug builds use staging`

### Task 4: Keep sample events upcoming
**Serves:** R4
**Files:** `backend/supabase/staging/refresh_sample_events.sql` (new), `backend/supabase/staging/refresh_sample_events_test.sql` (new), `backend/scripts/test-staging-refresh.sh` (new), `backend/supabase/seed.sql` (edit, header comment only)
**Pattern:** `backend/supabase/tests/events_test.sql`

- [x] Write one SQL statement or `do` block that does nothing when `evt_nairobi_next` is missing or starts 7 or more days from now. Otherwise it moves the four seeded events and their sessions forward by the same number of whole days, so that `evt_nairobi_next` starts about 30 days from now. Name the seeded event ids explicitly.
- [x] Move `starts_at`, `ends_at` and `doors_open_at` together, so the table's checks hold.
- [x] Test: age the events by 40 days and add an unrelated event, then run the refresh. The next event is 7 or more days away, sessions still sit inside their event at the same time of day, the unrelated event and an RSVP are unchanged, and a second run changes nothing. If pgTAP can't include the file, say so and test it with a script against the local stack instead.
- [x] Correct the header of `seed.sql`: it now loads on staging too, and still never in production.
- [x] Check: `supabase test db` on the local stack.
- [x] Commit: `feat(backend): keep staging's sample events upcoming`

### Task 5: Deploy workflow
**Serves:** R5, NF1
**Files:** `.github/workflows/backend-staging.yml` (new)
**Pattern:** `.github/workflows/release.yml` for the missing-secret check and permissions

- [x] Triggers: push to `main` with paths `backend/supabase/**` and the workflow file, and `workflow_dispatch`. Permissions: `contents: read`. One concurrency group, with `cancel-in-progress: false`. Add a timeout.
- [x] Set the staging ref once, as an environment variable. Fail first if `STAGING_SUPABASE_ACCESS_TOKEN` is missing.
- [x] Install the Supabase CLI with `supabase/setup-cli`, pinned to 2.84.2, the version that did the first deploy.
- [x] From `backend/`: `supabase link --project-ref`, `supabase db push --include-seed --yes`, `supabase db query --linked -f supabase/staging/refresh_sample_events.sql`, then `supabase functions deploy --use-api`. With no names given, this deploys every function, so a new one needs no change here.
- [x] No database password is needed: the CLI logs in to the database with the access token.
- [x] Finish with `scripts/smoke.sh --public-only` against the staging URL.
- [x] Check: the YAML parses, and `supabase db push --include-seed --dry-run` against staging from a scratch copy lists only the seed file.
- [x] Commit: `ci(backend): deploy to staging on merge`

### Task 6: Backend docs and first run
**Serves:** R4, R5, R6
**Files:** `backend/README.md` (edit), `docs/architecture.md` (edit), `CLAUDE.md` (edit)

- [x] `backend/README.md`: add a staging project table next to production's, the secret the workflow needs and what to do when it expires, and the new order of a change. Say that production is deployed only after staging's run passes.
- [x] Document a manual staging deploy from a copy of `backend/supabase`, so the repo stays linked to production. Include `--dns-resolver https` for networks where the CLI fails with "no route to host".
- [x] Add the staging step to the Supabase rule in `CLAUDE.md`, and the backend decisions from `design.md` to `docs/architecture.md`.
- [x] Commit: `docs(backend): staging environment`
- [x] Maintainer: add the `STAGING_SUPABASE_ACCESS_TOKEN` secret before merging.
- [ ] After the merge: the workflow run passes, staging lists the sample events, and the Events tab of a debug build shows them.
