# Phase 1: Walkthrough

## Current state

- Tasks 1–3 are done: the `core/ui` module, the preview tooling, and the colour tokens (light and dark schemes, extended colours, Kotlin gradient) with a `ColorShowcase` preview.
- Next is Task 4 (typography), then 5 (shape, spacing, elevation). Task 5 may stop if `Modifier.dropShadow` is missing.
- Open:
  - iOS targets haven't been compiled, because there's no Xcode here. Run `./kotlin build` on a Mac with Xcode, or rely on CI, and check that the androidx `@Preview` import resolves for iOS.
  - Nobody has checked the preview rendering in Android Studio yet. Compare `ColorShowcase` against Figma Foundations.
  - Dark `inversePrimary` isn't in Figma. `#6633E5` is used for now; confirm it with the designer.
- The module is addressed as `-m ui`. The phase stays on its branch until the whole phase is done.

## How to verify

- Task 1:
  - `./kotlin build -m ui -p android` and `./kotlin build -m shared -p android` pass.
  - `./kotlin build`, which covers the iOS targets, needs Xcode.
  - `./kotlin show modules` lists `ui`.
- Task 2:
  - `./kotlin build -m ui -p android` passes.
  - Open `core/ui/src/preview/PreviewWrappers.kt` in Android Studio. `ComponentPreviewSample` should show 4 configurations (light, dark, light 200%, dark 200%). `ScreenPreviewSample` should show those 4 at 360×800, plus light at 412×915 and light at 600×960.
- Task 3:
  - `./kotlin test -m ui -p android` passes.
  - Open `core/ui/src/theme/ColorShowcase.kt` in Android Studio and compare the swatches with Figma Foundations (`55:10` light, `55:95` dark).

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

### Task 3: Colour tokens
- New files in `core/ui/src/theme/`:
  - `Color.kt`: `LightColorScheme` and `DarkColorScheme`.
  - `ExtendedColors.kt`: `ExtendedColors` (success and warning families, `surfaceCard`) and `BrandColors` (`kotlinGradient`).
  - `ColorShowcase.kt`.
- `Android254Theme.kt` now picks the scheme by `darkTheme`, provides the extended and brand locals, and has the `Android254Theme` object with `extendedColors` and `brand`.
- `core/ui/test/theme/ColorTest.kt`: 6 tests cover every Figma role in both modes, all 9 extended colours per mode, the derived roles and the `surfaceCard` recipe.
- Sources: Figma `get_variable_defs` on `55:10`, `55:95`, `72:276` and `91:556`.
- Kotlin gradient: `#7F52FF` → `#C757BC` (50%) → `#FF7597`, left to right, read from `56:424`. It's the same in both modes, so there's one `BrandColors` instance.
- Dark `inversePrimary` = `#6633E5`, derived (commented in code) because Figma doesn't define it. Light is Figma's `#CDBDFF`.
- `surfaceCard`: `#FFFFFF` light and `#1A1B22` dark, matching the card recipe.
- Reviewer notes:
  - The tests compare the code's values with hex values the implementer transcribed from Figma. Nobody independently re-checked those values against Figma, so a copying mistake wouldn't show up. Do a visual check of `ColorShowcase`.
  - NF1 holds: there's no `Color(0x` outside `theme/`.

## Deviations from spec

None.
