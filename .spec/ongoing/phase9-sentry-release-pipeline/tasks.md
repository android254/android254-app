# Phase 9: Tasks

```
1. Sentry options tests and production sampling
4. Report toast action errors
2. Split the mapping script
   └─> 3. Minified Play bundle and its mapping
         ├─> 5. Real mapping upload and readable release trace   (needs the user: token, sentry-cli, phone)
         └─> 7. CI release workflow (optional)
6. iOS build and test error   (needs Xcode reinstalled and the user's go-ahead for the simulator)
```

---

### Task 1: Sentry options tests and production sampling
**Serves:** R1
**Files:** `shared/src/monitoring/Sentry.kt`, `shared/test/monitoring/SentryOptionsTest.kt`

- [x] In `Sentry.kt`, add `sentryEnvironment(isDebug: Boolean): String`, which returns `"development"` or `"production"`, and `sentryTracesSampleRate(isDebug: Boolean): Double`, which returns `1.0` or `0.2`. Use both in `initSentry()` in place of the inline values.
- [x] Add `SentryOptionsTest` (kotlin.test) asserting: `sentryEnvironment(true) == "development"`, `sentryEnvironment(false) == "production"`, `sentryTracesSampleRate(true) == 1.0`, `sentryTracesSampleRate(false) == 0.2`, and `sentryRelease("0.1.0", 1) == "ke.kotlinke.android254@0.1.0+1"` (match `sentryRelease`'s actual parameter types).
- [x] Check: `./kotlin test -p android` passes.
- [x] Commit: `feat: sample fewer traces in production`

### Task 2: Split the mapping script
**Serves:** R2, NF1
**Files:** `scripts/sentry-release-android.sh`, `docs/architecture.md`

- [ ] Add subcommands. `prepare` writes a fresh lowercase UUID to `androidApp/assets/sentry-debug-meta.properties` as `io.sentry.ProguardUuids=<uuid>` and builds nothing. `upload` reads the UUID from that asset, finds the release `mapping.txt` under `build/`, and runs `sentry-cli debug-files upload --type proguard --uuid <uuid> --org org-5n --project android-254 <mapping>`. Running with no argument does `prepare`, then `./kotlin build -m androidApp -p android -v release`, then `upload`.
- [ ] `upload` exits non-zero with a one-line message when the asset, the mapping file, `sentry-cli` or `SENTRY_AUTH_TOKEN` is missing. The token is never echoed.
- [ ] Update the usage comment at the top of the script and the "Crash reporting" section of `docs/architecture.md`.
- [ ] Check: `bash -n scripts/sentry-release-android.sh`; `scripts/sentry-release-android.sh prepare` creates the asset with a UUID; `env -u SENTRY_AUTH_TOKEN scripts/sentry-release-android.sh upload` exits non-zero with the token message. Delete the asset afterwards.
- [ ] Commit: `feat: split Sentry mapping script into prepare and upload`

### Task 3: Minified Play bundle and its mapping
**Serves:** R3
**Files:** `scripts/sentry-release-android.sh`, `androidApp/module.yaml`, `docs/architecture.md`

- [ ] Find out whether `./kotlin package -m androidApp -p android -f aab` (release) runs R8, and where it writes `mapping.txt` (`build -v release` writes it under `build/tasks/_androidApp_buildAndroidRelease/.../outputs/mapping/release/`). Check the Toolchain docs and settings for minification.
- [ ] If the bundle is minified, make the no-argument flow and `upload` use the bundle build and its mapping. If it isn't minified and the Toolchain has no setting to turn it on, stop and report BLOCKED with what you found, because that needs a design decision. The user's likely way forward then is migrating the build to Gradle. That would also bring the Sentry Gradle plugin (automatic UUID and mapping upload, replacing most of this script) and the Sentry KMP plugin's cocoa setup for iOS. So in the report, say which modules and CI steps a migration would touch.
- [ ] Document the bundle command in the "Crash reporting" section.
- [ ] Check: after `prepare` and the bundle build, `mapping.txt` exists, and `unzip -l <aab> | grep sentry-debug-meta.properties` lists the asset. Delete the asset afterwards.
- [ ] Commit: `fix: upload the Play bundle's R8 mapping to Sentry`

### Task 4: Report toast action errors
**Serves:** R4
**Files:** `shared/src/App.kt`, `shared/src/monitoring/Sentry.kt`

- [ ] Add `reportError(throwable: Throwable)` in `Sentry.kt` that calls `Sentry.captureException(throwable)`.
- [ ] In `App.kt`, pass `onActionError = ::reportError` to the toast API that takes it (see `core/ui/src/effects/ToastController.kt`). Keep `core/ui` free of Sentry.
- [ ] Check: `./kotlin build -m androidApp -p android`; `scripts/lint.sh`.
- [ ] Commit: `feat: report toast action errors to Sentry`

### Task 5: Real mapping upload and readable release trace
**Serves:** R5, NF1, NF2
**Files:** none, unless a fix is needed

- [ ] The user creates an org auth token (org-5n settings → Auth Tokens), exports `SENTRY_AUTH_TOKEN` in their shell, and installs `sentry-cli`. Ask before starting.
- [ ] Add a TEMP handled error, as in the phase's setup verification, with message `Sentry release test <date>`. Run `prepare`, the release build, `upload`, and with the user's go-ahead `./kotlin run -m androidApp -p android -v release -d <serial>`.
- [ ] Confirm over MCP that the issue's app frames show real class and method names, then remove the TEMP trigger and resolve the issue.
- [ ] Check: `sentry-cli` upload output shows success; the MCP issue shows deobfuscated frames.
- [ ] Commit: only if a fix was needed: `fix: <what was fixed>`

### Task 6: iOS build and test error
**Serves:** R6, NF2
**Files:** `shared/module.yaml`, `iosApp/src/ViewController.kt`, `iosApp/module.xcodeproj` (only if linking needs it), `docs/architecture.md`

- [ ] With Xcode reinstalled and `export DEVELOPER_DIR=/Applications/Xcode.app/Contents/Developer`, run `./kotlin build -m shared -p iosSimulatorArm64` and fix any link errors with sentry-cocoa 9.29.2 (`swiftPackage`) or KMP 0.29.0.
- [ ] With the user's go-ahead, add a TEMP handled error to `viewController()`, run `./kotlin run -m iosApp`, confirm the issue over MCP with `environment: development` and a release set, then remove the trigger and resolve the issue.
- [ ] Update the iOS line in the "Crash reporting" section.
- [ ] Check: the iOS build passes; the MCP issue is found.
- [ ] Commit: `feat(ios): verify Sentry crash reporting on iOS`

### Task 7: CI release workflow (optional)
**Serves:** R7, NF1
**Files:** `.github/workflows/release.yml`

- [ ] Add a `workflow_dispatch` workflow with these steps: checkout; set up the toolchain the same way `ci.yml` does; install `sentry-cli`; `scripts/sentry-release-android.sh prepare`; the bundle build command from Task 3; `scripts/sentry-release-android.sh upload` with `SENTRY_AUTH_TOKEN: ${{ secrets.SENTRY_AUTH_TOKEN }}`; and an upload of the AAB as a build artifact. No signing yet.
- [ ] Check: the YAML parses (`python3 -c "import yaml,sys; yaml.safe_load(open(sys.argv[1]))" .github/workflows/release.yml`), and the steps run in the R2 order.
- [ ] Commit: `ci: add release workflow with Sentry mapping upload`
