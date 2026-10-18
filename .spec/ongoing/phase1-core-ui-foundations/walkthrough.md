# Phase 1: Walkthrough

## Current state

- Tasks 1–2 are done: the `core/ui` module exists, with a placeholder `Android254Theme` (Material defaults) plus the preview wrappers and grouped preview annotations.
- Next is Task 3 (colour tokens), then 4 (typography) and 5 (shape, spacing, elevation). Task 5 may stop if `Modifier.dropShadow` is missing.
- Open:
  - iOS targets haven't been compiled, because Xcode isn't installed on this machine. Run `./kotlin build` on a Mac with Xcode, or rely on CI, before the phase is done. That includes checking that the androidx `@Preview` import resolves for iOS (fallback: `org.jetbrains.compose.ui.tooling.preview.Preview`).
  - Preview rendering in Android Studio hasn't been checked by a person yet.
- The Toolchain names the module `ui`. Use `-m ui`.
- The phase stays on the `phase1-core-ui-foundations` branch and isn't merged until the whole phase is done.

## How to verify

- Task 1:
  - `./kotlin build -m ui -p android` and `./kotlin build -m shared -p android` pass.
  - `./kotlin build`, which covers the iOS targets, needs Xcode.
  - `./kotlin show modules` lists `ui`.
- Task 2:
  - `./kotlin build -m ui -p android` passes.
  - Open `core/ui/src/preview/PreviewWrappers.kt` in Android Studio. `ComponentPreviewSample` should show 4 configurations (light, dark, light 200%, dark 200%). `ScreenPreviewSample` should show those 4 at 360×800, plus light at 412×915 and light at 600×960.

## Changes by task

### Task 1: Scaffold the core/ui module
- `core/ui/module.yaml` is new: a `kmp/lib` on android, iosArm64 and iosSimulatorArm64, with Compose enabled and the resources package `ke.kotlinke.android254.core.ui.resources` (exposed accessors). It has the Compose dependencies from `shared`, but not hot reload or lifecycle, which the task didn't list.
- `core/ui/src/theme/Android254Theme.kt` is a placeholder with the package declaration.
- `project.yaml` now lists `core/ui`, with the module list sorted alphabetically to clear a Toolchain warning.
- `shared/module.yaml` depends on `//core/ui`. `//ui` doesn't resolve.
- The Toolchain names modules by their last path segment, so the module is `ui` for `-m`. The task and spec checks were updated from `-m core/ui` to `-m ui`.
- Reviewer note: the iOS build couldn't run here ("Xcode installation is not detected"), which is an environment limit.

### Task 2: Theme skeleton, preview wrappers and annotations
- `core/ui/src/theme/Android254Theme.kt`: `Android254Theme(darkTheme, content)` wraps `MaterialTheme` with Material's default `lightColorScheme()` and `darkColorScheme()` until tasks 3–5.
- `core/ui/src/preview/PreviewWrappers.kt` is new:
  - `ComponentPreviewWrapper` (theme, then `Surface`, then 16.dp padding; the literal is replaced by `spacing.space16` in task 5) and `ScreenPreviewWrapper` (theme, then a full-size `Surface`).
  - Sample previews at the bottom of the file.
- `core/ui/src/preview/PreviewAnnotations.kt` is new: `@Android254ComponentPreviews` and `@Android254ScreenPreviews`.
- Preview support: Compose 1.12.1's `androidx.compose.ui.tooling.preview.Preview` has fontScale, uiMode, widthDp and heightDp, can be used inside other annotations, and compiles from common `src/` on Android.
- The uiMode values 0x10 and 0x20 are private constants, because common code can't reference `android.content.res.Configuration`.
- Reviewer notes:
  - The Android build passes. The preview configurations were judged from the code; rendering wasn't checked.
  - The 412 and 600 screen sizes are light-only at font scale 1, as the task specifies.

## Deviations from spec

None.
