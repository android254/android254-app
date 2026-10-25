# Phase 6: Specification

## Requirements

### R1. Koin builds on both targets
- A Koin module declared with the DSL (no annotations) with one binding compiles and resolves it on `android` and `iosSimulatorArm64`.
- The Koin compiler plugin is enabled through `settings.kotlin.compilerPlugins` plus the Koin core dependency, with versions in `libs.versions.toml`. If the plugin fails to build under the Toolchain but plain Koin works, the plugin is left out and the reason is recorded (see R3).
- **Check:** `./kotlin test -m spike -p android` and `./kotlin test -m spike -p iosSimulatorArm64` pass a test asserting the resolved value.

### R2. Room builds on both targets
- A Room database with one entity and one DAO compiles through KSP and the bundled SQLite driver on `android` and `iosSimulatorArm64`.
- An in-memory database test inserts a row and reads it back.
- Any workaround needed for KSP output that the common source set can't see is recorded.
- **Check:** the same two commands pass a test asserting the row read back equals the row inserted.

### R3. The gate result is recorded
- `docs/architecture.md` states pass or fail for Koin and Room, the versions used, whether the Koin compiler plugin was used, and the `module.yaml` settings that worked.
- The Koin/Room "don't build on either" warning is replaced by the result.
- If Room failed, or Koin failed even without the plugin, the phase stops here: the failure and the roadmap's options go back to the main session, and R4 is not started.
- **Check:** read `docs/architecture.md`; the result matches the test runs.

### R4. The app has Koin modules
- `shared` defines `appModule` and `initKoin()`, which starts Koin once per process on Android and on iOS.
- `App()` resolves its dependencies through Koin (`koinInject`), not from globals.
- At least one binding (e.g. the app name) is provided and resolved through `appModule`.
- `core/domain` and `core/ui` stay free of Koin.
- **Check:** a `shared` test resolves the binding after `initKoin()` and asserts its value; `./kotlin build -m androidApp -p android` succeeds; the iOS app launches.

### R5. The spike is removed
- The `spike` module and its `project.yaml` entry are deleted once R3 is recorded.
- Nothing outside `shared` and the catalog keeps Room or KSP configuration.
- **Check:** `git grep -n spike -- project.yaml '*.yaml'` finds nothing; `./kotlin build -m shared -p android` succeeds.

## Non-Functional Requirements

- **NF1. Environment:** set `DEVELOPER_DIR=/Applications/Xcode.app/Contents/Developer` for iOS targets. Builds modify `iosApp/.../iosApp.xcscheme`; keep it out of commits.
- **NF2. Versions:** use the latest stable Koin, Room and KSP that work together; record them in `libs.versions.toml` only, no inline versions.
