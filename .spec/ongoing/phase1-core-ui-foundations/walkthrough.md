# Phase 1: Walkthrough

## Current state

- Task 1 is done: the `core/ui` module exists and `shared` depends on it. Android builds pass.
- Next is Task 2: theme skeleton, preview wrappers and annotations. Its first step checks preview support in common code and may stop for a decision.
- Open: iOS targets haven't been compiled, because Xcode isn't installed on this machine. Run `./kotlin build` on a Mac with Xcode, or rely on CI, before the phase is done.
- The Toolchain names the module `ui`. Use `-m ui`, not `-m core/ui`; the phase docs are updated.
- The phase stays on the `phase1-core-ui-foundations` branch and isn't merged until the whole phase is done.

## How to verify

- Task 1:
  - `./kotlin build -m ui -p android` and `./kotlin build -m shared -p android` pass.
  - `./kotlin build`, which covers the iOS targets, needs Xcode.
  - `./kotlin show modules` lists `ui`.

## Changes by task

### Task 1: Scaffold the core/ui module
- `core/ui/module.yaml` is new: a `kmp/lib` on android, iosArm64 and iosSimulatorArm64, with Compose enabled and the resources package `ke.kotlinke.android254.core.ui.resources` (exposed accessors). It has the Compose dependencies from `shared`, but not hot reload or lifecycle, which the task didn't list.
- `core/ui/src/theme/Android254Theme.kt` is a placeholder with the package declaration.
- `project.yaml` now lists `core/ui`, with the module list sorted alphabetically to clear a Toolchain warning.
- `shared/module.yaml` depends on `//core/ui`. `//ui` doesn't resolve.
- The Toolchain names modules by their last path segment, so the module is `ui` for `-m`. The task and spec checks were updated from `-m core/ui` to `-m ui`.
- Reviewer note: the iOS build couldn't run here ("Xcode installation is not detected"), which is an environment limit.

## Deviations from spec

None.
