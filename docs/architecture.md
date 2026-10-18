# Architecture

Product, navigation (IA), design system, copy and screen rules live in [README.md](../README.md); Figma is the design source of truth. This doc covers the technical side only.

## What it is

Android254: a Kotlin Multiplatform app (Android + iOS) for Kenya's Kotlin & Android community. Code is at template stage; the product described in README is being built phase by phase (see `.spec/`).

## Stack

- Kotlin Multiplatform + Compose Multiplatform (runtime, foundation, Material 3, resources, hot reload).
- Build: **Kotlin Toolchain** (`project.yaml`, `module.yaml`), not Gradle. Wrapper `./kotlin` (CLI pinned in the script). Versions in `libs.versions.toml`, referenced as `$libs.<alias>`.
- Targets: `android`, `iosArm64`, `iosSimulatorArm64`. Android namespace and applicationId: `ke.kotlinke.android254`.
- iOS: SwiftUI `iosApp.swift` hosts `ComposeUIViewController` from `iosApp/src/ViewController.kt`.

## Modules

| Module | Type | Role |
|---|---|---|
| `androidApp/` | android/app | `MainActivity`, manifest, launcher resources |
| `iosApp/` | ios/app | SwiftUI entry, Xcode project |
| `shared/` | kmp/lib | Features: screens, ViewModels, navigation, DI graph |
| `core/ui/` | kmp/lib | Design system: theme, tokens, shared components, preview wrappers and multipreview annotations (added in phase 1) |

Source sets follow the Toolchain convention: `src/` (common), `src@android/`, `src@ios/`, `test/`, `test@android/`, `test@ios/`, `composeResources/`. Platform code uses `expect`/`actual`.

## Key patterns

- **State: MVI.** One immutable `UiState` per screen, exposed as `StateFlow` from a multiplatform `ViewModel` (`org.jetbrains.androidx.lifecycle`). The UI sends intents through a single `onIntent(...)` (or explicit callbacks). One-off effects go through a separate flow.
- **Screens: Route + Content.** `XRoute` gets the ViewModel, collects state, handles navigation and effects. `XContent` is stateless and is what previews render (see `docs/preferences.md`).
- **DI: Metro** (compile-time compiler plugin). A single app graph in `shared`, with ViewModels provided through the graph.
- **Navigation: Navigation 3 (multiplatform).** The app owns the back stacks: one per root tab (Home · Events · Community · Profile), with `NavDisplay`. Use scenes for list-detail (M2) and bottom sheets. NavigationBar below 600dp, NavigationRail from 600dp.
- **Theme:** `Android254Theme` in `core/ui` maps the Figma variables to `MaterialTheme`:
  - colours: 47 roles, light/dark; success/warning are extended colours
  - type: Space Grotesk / Inter / JetBrains Mono
  - shape and spacing tokens
  - Screens bind to semantic roles, never raw hex.
- **Testing:** kotlin.test in `test/` with hand-written fakes, Robolectric only for Android-only UI. Previews are part of testing (`docs/preferences.md`).

## Build and test commands

```bash
./kotlin build                 # build everything
./kotlin test                  # all tests
./kotlin test -m shared        # one module (also: core/ui)
./kotlin run -m androidApp     # run Android
./kotlin run -m iosApp         # run iOS (macOS + Xcode)
```

Windows: `kotlin.bat`. No screenshot-test command yet.

## Decisions

- MVI with multiplatform ViewModel; Metro for DI; Navigation 3 (multiplatform). (Oct 2026, onboarding)
- Design system lives in a separate `core/ui` module that `shared` depends on.
- Four root tabs; Community holds Content · Jobs · People. MVP has no drawer. (README → Navigation)
- Tests are KMP-adapted: kotlin.test and fakes, not Mockito.

## Open questions

- Backend and networking (events, RSVP, jobs), GitHub sign-in SDK, analytics SDK.
- Persistence/offline (the ticket and venue info must work offline).
- QR scan/generate, camera, image loading, maps, `sw-KE` resource strategy.
- Whether the web companion lives in this repo.
