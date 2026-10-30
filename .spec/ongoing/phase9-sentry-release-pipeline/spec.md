# Phase 9: Specification

## Requirements

### R1. Environment, release and sampling per build
- Debug builds report environment `development` and release builds report `production`.
- The release string is `ke.kotlinke.android254@<versionName>+<versionCode>`.
- Traces are sampled at 1.0 in development and 0.2 in production.
- **Check:** `./kotlin test -p android` runs shared tests that assert the environment, release string and sample rate for both build types.

### R2. Split mapping script
- `scripts/sentry-release-android.sh prepare` writes a fresh UUID to the gitignored asset `androidApp/assets/sentry-debug-meta.properties` (key `io.sentry.ProguardUuids`). It doesn't build anything.
- `scripts/sentry-release-android.sh upload` uploads the release `mapping.txt` under the UUID in that asset. It fails with a clear message if the asset, the mapping file, `sentry-cli` or `SENTRY_AUTH_TOKEN` is missing, and it never prints the token.
- Running it with no argument does prepare, then the release build, then upload.
- **Check:** `bash -n` passes. `prepare` creates the asset with a UUID. `upload` with no token exits non-zero with a clear message.

### R3. Minified Play bundle with its mapping
- The release bundle (AAB) that would go to Play is built with R8, and its `mapping.txt` is the one `upload` sends.
- The bundle contains the UUID asset.
- **Check:** the documented bundle command produces `mapping.txt`, and `unzip -l` on the AAB lists `sentry-debug-meta.properties`.

### R4. Toast action errors reach Sentry
- `App()` passes an `onActionError` that sends the throwable to Sentry, so a throwing toast action is reported.
- **Check:** read the `App.kt` wiring; `./kotlin build -m androidApp -p android` passes.

### R5. Readable release stack traces
- After a real `upload`, an error from a release build on the phone shows deobfuscated class and method names in Sentry.
- **Check:** `sentry-cli` reports the upload succeeded, and the Sentry issue fetched over MCP shows app frames by their real names.

### R6. iOS reports to Sentry
- `shared` and `iosApp` build for the iOS simulator with sentry-cocoa linked.
- A test error from the iOS app arrives in `org-5n/android-254` with an environment and release set.
- **Check:** `./kotlin build -m shared -p iosSimulatorArm64` passes (with `DEVELOPER_DIR` set), and the iOS issue is fetched over MCP.

### R7. CI release workflow (optional)
- `.github/workflows/release.yml` runs on manual dispatch: `prepare`, then the bundle build, then `upload`. It reads `SENTRY_AUTH_TOKEN` from a repository secret.
- **Check:** the workflow file is valid YAML, follows the R2 order, and references the secret by name only.

## Non-Functional Requirements

- **NF1. Secrets:** no auth token is committed, logged or written to tracked files. Check: `git grep -iE 'sntrys_|SENTRY_AUTH_TOKEN='` finds no values.
- **NF2. Devices:** emulators, simulators and phone runs happen only with the user's go-ahead, and phone runs use `./kotlin run -d <serial>`.
