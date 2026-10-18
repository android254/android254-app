# Architecture

- **Plan and module layout:** [docs/roadmap.md](roadmap.md) is the source of truth for phases, the module layout and its dependency rules, the data flow, risks and working agreements.
- **Product, navigation (IA), design system and copy rules:** [README.md](../README.md), with Figma as the design source.
- This doc holds the technical summary agents need while coding.

## What it is

Android254 is a Kotlin Multiplatform app (Android + iOS) for Kenya's Kotlin & Android community. The MVP targets the Sat 23 Jan 2027 meetup. The code is at template stage and is being built phase by phase.

## Stack

| Concern | Choice |
|---|---|
| UI | Compose Multiplatform (Material 3, resources, hot reload) |
| Build | **Kotlin Toolchain** (`project.yaml`, `module.yaml`), not Gradle. Wrapper `./kotlin`. Versions in `libs.versions.toml`, used as `$libs.<alias>` |
| DI | **Metro** (compiler plugin via `settings.kotlin.compilerPlugins`, plus `dev.zacsweers.metro:runtime`) |
| Navigation | **Navigation 3** (JetBrains multiplatform) |
| State | **MVI** with multiplatform `ViewModel` (`org.jetbrains.androidx.lifecycle`) |
| Network | **Ktor** (OkHttp engine on Android, Darwin on iOS) + kotlinx.serialization |
| Local data | **Room (KMP)** with the bundled SQLite driver, via KSP (`settings.kotlin.ksp.processors`); DataStore for preferences; Keystore/Keychain for tokens |
| Platform services | CameraX + ML Kit / AVFoundation for QR, FCM/APNs for push tokens, Coil 3 for images |

- Targets: `android`, `iosArm64`, `iosSimulatorArm64`.
- Android namespace and applicationId: `ke.kotlinke.android254`.
- iOS: SwiftUI `iosApp.swift` hosts `ComposeUIViewController` from `iosApp/src/ViewController.kt`.

**Metro and Room are behind a build-spike gate** in phase 1, week 1 (see roadmap → Risks). Until it passes, don't build on either.

## Modules

| Module | Role |
|---|---|
| `androidApp/`, `iosApp/` | Platform entry points only |
| `shared/` | App assembly: Metro graph, Navigation 3 shell, `App()`, choice of fake or real repository per repository |
| `feature/<x>/` | One module per feature |
| `core/domain/` | Models, repository interfaces, `DomainError`, domain rules. Pure Kotlin |
| `core/ui/` | Theme, tokens, components, preview wrappers and annotations |
| `core/testing/` | Fakes and fixture data |
| `core/network/` | Ktor client, DTOs, API services, `NetworkError` |
| `core/local/` | Room entities and DAOs, DataStore, secure storage |
| `core/data/` | Repositories, all mappers, error mapping |
| `core/platform/` | QR, push token registration, image loading |

The dependency rules and the data flow (offline-first, Room as the single source of truth) are in roadmap → Module layout. Two rules matter most:
- Features depend only on `core/domain`, `core/ui` and `core/platform`, never on each other.
- Only `core/data` sees DTOs, entities and domain models together.

Source sets follow the Toolchain convention: `src/` (common), `src@android/`, `src@ios/`, `test/`, `test@android/`, `test@ios/`, `composeResources/`.

KSP-generated code is per platform and can't be reached from `src/`. Room's `expect object` database constructor relies on this split.

## Key patterns

- **Screens use Route + Content** (see `docs/preferences.md`).
  - `XRoute` gets the ViewModel and handles navigation and effects.
  - `XContent` is stateless and is what previews render.
- **MVI.** One immutable `UiState` per screen, exposed as `StateFlow`, with intents in and one-off effects in a separate flow.
- **Navigation.**
  - One back stack per root tab: Home · Events · Community · Profile.
  - NavigationBar below 600dp, NavigationRail from 600dp.
  - Features expose navigation keys and entry composables; `shared` wires navigation across features.
- **Contract-first data.**
  - Code targets `docs/api/contract.md` (our draft, shared with the backend team).
  - Fakes are the default until each endpoint lands.
- **Errors.** `NetworkError` → `DomainError` (in `core/data`) → UiState error → `StateMessage` or `InlineNote`. Cached data stays visible when a refresh fails.
- **Theme.**
  - `Android254Theme` maps the Figma variables.
  - Screens use semantic roles and spacing tokens, never raw hex or ad-hoc dp values.
- **Testing.**
  - kotlin.test with fakes from `core/testing`; Robolectric only for Android-only UI.
  - What each layer tests is in roadmap → Working agreements.

## Build and test commands

```bash
./kotlin build                 # build everything
./kotlin test                  # all tests
./kotlin test -m <module>      # one module, e.g. shared, core/ui
scripts/lint.sh                # ktlint + detekt (Java 17+)
./kotlin run -m androidApp     # run Android
./kotlin run -m iosApp         # run iOS (macOS + Xcode)
```

- Windows: use `kotlin.bat`.
- CI: GitHub Actions builds, tests and lints every PR (set up in phase 1).
- There's no screenshot-test command yet.

## Decisions

- **Lint runs standalone ktlint and detekt CLIs through `scripts/lint.sh`.** The Kotlin Toolchain has no lint integration, and one script gives developers and CI the same check. Tool versions are pinned and SHA-256-verified.
- **No lint baseline.** Violations are fixed, not suppressed or baselined, so the baseline can't only ever grow.
- **Branch rules live in `scripts/github/branch-rules.sh`, not the GitHub UI.** The script is reviewable in PRs, re-runnable, and only prints its changes unless run with `--apply`. Re-running it restores the scripted state after any manual edit.
- **Required checks are pinned to GitHub Actions (app 15368).** No other app can report a check with the same name and satisfy it.
- **`main` uses classic branch protection, and `releases/*` uses a repository ruleset.** Rulesets can target a branch pattern before any such branch exists. Moving `main` to a ruleset is deferred until a merge queue is switched on.
- **One code owner for now (`* @donald-okara`).** Every outside PR waits on that reviewer, and adding owners is a one-line CODEOWNERS change.

## Open questions

- The backend API is undocumented. GitHub OAuth is assumed to go through the backend.
- Crash reporting and analytics vendor (decision due around 15 Dec).
- App logo: candidates A–E are in Figma; the current "K" can't ship.
