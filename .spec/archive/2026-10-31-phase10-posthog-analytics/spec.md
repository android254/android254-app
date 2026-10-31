# Phase 10: Specification

## Requirements

### R1. Analytics interface
- `core/domain` exposes `Analytics` with `track(event, properties)` and `screen(name, properties)`. Properties are a `Map<String, Any>` that defaults to empty.
- `core/domain` stays free of PostHog and Koin.
- A recording fake keeps every call in order so tests can assert on it.
- **Check:** `./kotlin test -p android` runs tests that use the fake and assert on the calls it recorded.

### R2. PostHog on Android
- On Android, `Analytics` is backed by posthog-android and sends to the US cloud host (`https://us.i.posthog.com`) using the project API key supplied at build time (R6).
- PostHog is set up once at app start, before Koin resolves `Analytics`.
- Every event carries `environment`, which is `development` for debug builds and `production` for release builds.
- **Check:** `./kotlin build -m androidApp -p android` passes; a test event sent from the phone appears in PostHog Activity with `environment: development`.

### R3. PostHog on iOS
- On iOS, `Analytics` is backed by posthog-ios, linked through `swiftPackage`, with the same host, key and `environment` property.
- **Check:** `./kotlin build -m shared -p iosSimulatorArm64` passes with `DEVELOPER_DIR` set; a test event sent from the simulator appears in PostHog Activity.

### R4. Automatic screen views
- When the destination visible in the shell changes, `Analytics.screen` is called once with that destination's screen name.
- The same destination shown twice in a row (recomposition, rotation) isn't tracked twice.
- Screen names are stable strings, not class names that R8 obfuscates.
- **Check:** `./kotlin test -p android` runs a test that feeds a sequence of keys to the tracker and asserts on the screen names the fake recorded. `$screen` events appear in PostHog when switching tabs on the phone.

### R5. Analytics wired through Koin
- `appModule` provides one `Analytics`. Platform code supplies the PostHog implementation, and tests can swap in the fake.
- **Check:** a shared test starts Koin with a module that overrides `Analytics` with the fake, and resolves the fake.

### R6. Key supplied at build time
- The PostHog project key comes from the `POSTHOG_API_KEY` environment variable at build time (a GitHub Actions secret in CI, exported in the shell locally). It is never committed, printed, or written into the phase docs.
- `scripts/posthog-key.sh` writes it into a gitignored file that the app reads at startup.
- A build without the key doesn't set up PostHog: `Analytics` stays `NoOpAnalytics` and nothing is sent. Debug and release builds both send when the key is present, told apart by `environment`.
- The release workflow fails if the secret is missing, so a production build can't go out silently without analytics.
- **Check:** `./kotlin test -p android` runs a key-parser test (key present → the key; missing or blank → none). `git status --porcelain` stays empty after running the script with a key set. `./kotlin build -m androidApp -p android` passes with no key.

## Non-Functional Requirements

- **NF1. No personal data:** no names, emails or free-text user input go into event properties, and no person profiles are created before sign-in (PostHog `personProfiles` set to identified-only). Check: read the setup config and the event call sites.
- **NF2. Devices:** emulator, simulator and phone runs happen only with the user's go-ahead, and phone runs use `./kotlin run -d <serial>`.
