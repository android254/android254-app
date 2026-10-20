# Phase 1: Walkthrough

## Current state

- **Shipped (PR #152, which closes #10–#14 and #22):**
  - the `core/ui` module
  - `Android254Theme` with every Figma Foundations token: colour, type, shape, spacing, sizes, elevation, and the Kotlin gradient
  - the preview wrappers and grouped preview annotations, plus token showcases
  - the components `Skeleton`, `StateMessage`, `InlineNote` and `Toast` (with its host)
  - 36 tests
- **Deferred, each its own later `core/ui` scope:**
  - the Celebrate toast's visuals (gradient medallion and confetti)
  - toast motion (spring, swipe, durations per tone, top placement)
  - Skeleton reduce-motion support and a `contentDescription`
  - the other MVP components, which go in the `core-ui-components` phase (epic #9)
- **Still open before merging PR #152:**
  - the iOS build (no Xcode on the authoring machine)
  - a visual check of the previews against Figma, including at 200% font
  - real-device screenshots
- **For design review:**
  - StateMessage Error and Offline tints, and the `DateRange` stand-in
  - InlineNote tones and action
  - Toast shadow (Level 3 blur 24, where Figma's is 12)
- **Gotchas:**
  - Address the module as `-m ui`.
  - If the Toolchain's JDK download hangs, set `JAVA_HOME` to the cached JDK 25.
  - If generated accessors are stale, clear `build/generated/ui` and `build/incremental.state`.
- Carried over: none.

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
- Task 4:
  - `./kotlin test -m ui -p android` passes: 11 tests (7 colour, 4 type).
  - Open `core/ui/src/theme/TypographyShowcase.kt` and compare it with the Figma Foundations type specimen (`56:263`).
- Task 5:
  - `./kotlin test -m ui -p android` passes: 18 tests.
  - Open `core/ui/src/theme/ShapeSpacingShowcase.kt` and compare it with Figma Foundations (`56:340`, `56:378`, `56:407`). The dark previews should show no shadows.
- Task 6:
  - `./kotlin build -p android` passes.
  - `./kotlin run -m androidApp` launches without crashing. The background should be `#FBF8FF` in light and `#12131A` in dark.
- Task 7:
  - Open `core/ui/src/components/Skeleton.kt` and compare its previews with Figma Skeleton (`70:278`). The pulse should be visible in interactive preview.
- Task 8:
  - `./kotlin test -m ui -p android` passes, including `StateMessageTest`.
  - Open `core/ui/src/components/StateMessage.kt` and compare the Empty, Error and Offline previews with Figma, including at 200% font.
- Task 9:
  - `./kotlin test -m ui -p android` passes: 28 tests, including `InlineNoteTest`.
  - Open `core/ui/src/components/InlineNote.kt` and compare the Neutral preview with Figma `117:615`. Check wrapping at 200% font.
- Task 10:
  - `./kotlin test -m ui -p android` passes: 36 tests, including `ToastTest`.
  - Open `core/ui/src/components/Toast.kt` and compare each tone's preview with Figma `289:1199`, including at 200% font.
- Whole phase:
  - `./kotlin build` (needs Xcode for iOS) and `./kotlin test -m ui` on all platforms.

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
- Dark `inversePrimary` = `#6633E5`, derived (commented in code) because Figma doesn't define it, and confirmed by the user (design.md → Dark inversePrimary). Light is Figma's `#CDBDFF`.
- `surfaceCard`: `#FFFFFF` light and `#1A1B22` dark, matching the card recipe.
- Reviewer notes:
  - The tests compare the code's values with hex values the implementer transcribed from Figma. Nobody independently re-checked those values against Figma, so a copying mistake wouldn't show up. Do a visual check of `ColorShowcase`.
  - NF1 holds: there's no `Color(0x` outside `theme/`.

### Task 4: Typography
- Fonts in `core/ui/composeResources/font/`: `space_grotesk.ttf`, `inter.ttf` and `jetbrains_mono.ttf`, each with an `*_OFL.txt` licence next to it. Google Fonts only ships these families as variable fonts, so each weight is chosen with `FontVariation.weight` in `variableFontFamily()` (`Type.kt`), not with static per-weight files.
- `Type.kt`: `android254Typography(display, text)` covers all 15 slots with size, line height, weight and letter spacing. A named-argument `textStyle()` helper is used because `TextStyle`'s first positional parameter is colour.
- `MonoTypography.kt`: `MonoTypography` (meta, overline, code), `monoTypography(mono)` and `LocalMonoTypography`.
- `Android254Theme.kt` provides the typography and the mono typography, and the `Android254Theme` object gains `monoTypography`.
- `TypographyShowcase.kt` has a preview with `@Android254ComponentPreviews`.
- `TypeTest.kt`: 4 tests cover all 18 styles (size, line height, weight, letter spacing) and that nothing is under 11sp.
- `README.md`: the typography table lists all 18 styles with letter spacing. Label S and the mono styles are now 12/16.
- **Escalated to Sonnet.** The Haiku implementer used its 40 turns twice without reporting. It was held up by `Res.font` accessors that only generated after clearing `build/generated/ui` and `build/incremental.state`, and by the Toolchain's JDK download hanging (fixed by setting `JAVA_HOME` to the cached JDK 25). Sonnet found the work complete and correct, and ran the checks.
- Reviewer notes:
  - The reviewer had no Figma tool. The coordinator cross-checked against values read from Figma node `56:263` during planning: titleLarge −0.3, labelMedium 0.2, labelSmall 12/16 0.3, and the mono styles at 12. They match.
  - The test run printed success, then the wrapper exited with code 144.
  - iOS is untested.

### Task 5: Shape, spacing and elevation
- New files in `core/ui/src/theme/`:
  - `Shape.kt`: `Android254Shapes` (4/8/12/16/24) and `Android254ShapeTokens` (pill, card, sheet, button).
  - `Spacing.kt`: the scale `space2`–`space64` and the layout aliases.
  - `Sizes.kt`: touchMin, iconContainer and icon sizes sm/md/lg.
  - `Elevation.kt`: `Android254Elevation`, `elevationFor(darkTheme)` and `Modifier.elevation(shadows, shape)`.
  - `ShapeSpacingShowcase.kt`.
- `Android254Theme.kt` provides all four token groups through locals and passes `Android254Shapes` to `MaterialTheme`. The `Android254Theme` object gains `shapes`, `spacing`, `sizes` and `elevation`.
- `PreviewWrappers.kt`: the padding literal is now `Android254Theme.spacing.space16`.
- `core/ui/test/theme/TokensTest.kt`: 7 tests.
- The elevation check passed: Compose 1.12.1 has `Modifier.dropShadow(shape, Shadow)`. The shadow layers match Figma exactly, and dark has none.
- `pill` is `RoundedCornerShape(percent = 50)`, not `CircleShape` as the task text says. The two are the same shape (`CircleShape` is defined as `RoundedCornerShape(50)`), so R4 is met.
- Reviewer notes:
  - NF1 holds: there's no `Color(0x` or `.dp` outside `theme/`.
  - `ShapeSpacingShowcase.kt` has an unused `dp` import, which is harmless.

### Task 6: Theme the app
- `shared/src/App.kt`: the content is wrapped in `Android254Theme` instead of `MaterialTheme`.
- The template `Column` background changed from `primaryContainer` to `surface`, so the themed surface is visible. That screen is the template and gets replaced by the feature screens.
- Reviewer notes:
  - On emulator-5554 the app stays up: there's a live PID after 6 seconds and the crash log is empty. Neither the variable fonts nor `dropShadow` crash at startup.
  - Nobody looked at the rendered colours on screen.

### Task 7: Skeleton
- `core/ui/src/components/Skeleton.kt` is new:
  - `Skeleton(modifier, shape)` pulses alpha from 0.4 to 1 over 1000ms, reversing, on `surfaceContainerHighest`, as Figma `70:278` specifies.
  - `SkeletonListItem(modifier)` is a 72dp row with an avatar bone and two line bones at 66% and 88% of the text column, matching Figma.
  - Previews use `@Android254ComponentPreviews`.
- `core/ui/src/theme/Sizes.kt` gains `skeletonListItemHeight` 72, `skeletonLineLarge` 14 and `skeletonLineSmall` 12, so the component has no raw dp values (NF1). This file isn't in the task's file list.
- The task text says the avatar bone is "a circle", but it uses Figma's 12dp corner (`MaterialTheme.shapes.medium`), because Figma wins (design.md). The spec doesn't specify the shape.
- Not done, as follow-ups:
  - Figma's reduce-motion variant (static bones): common code has no reduce-motion API.
  - A "Loading…" `contentDescription`: the component is generic. The reviewer suggests an optional `contentDescription: String? = null` as the minimum.
- `search_design_system` returned nothing. The Skeleton node was found through the Feedback & overlays section's content frame.

### Task 8: StateMessage
- `core/ui/src/components/StateMessage.kt` is new. Per design.md → StateMessage: a typed overload on top of a styled base:
  - A styled base overload: `title`, `body`, `iconTileColors`, `actionStyle`, `modifier`, `icon`, `actionLabel`, `onAction`. Its KDoc points to the typed overload.
  - A typed overload: `type: StateMessageType` (Empty, Error, Offline).
  - Pure mappers `StateMessageType.iconTileColors(colorScheme)` and `.actionStyle()`.
  - `StateMessageIconTileColors` and `StateMessageActionStyle` (Tonal, Outlined).
  - Previews through `@PreviewParameter`, plus one custom-colour preview of the base overload.
- Mapping:
  - Empty: `primaryContainer` / `onPrimaryContainer`, tonal.
  - Error: `errorContainer` / `onErrorContainer`, outlined.
  - Offline: `surfaceContainerHighest` / `onSurfaceVariant`, outlined.
  - The Error and Offline icon tints are the implementer's assumption.
- `core/ui/test/components/StateMessageTest.kt`: 5 tests on the mappers.
- `core/ui/src/theme/Sizes.kt` gains `stateIconTile` 72dp.
- `core/ui/module.yaml` adds `org.jetbrains.compose.material:material-icons-core:1.7.3` as an explicit coordinate, because the catalog has no alias. Whether that version works alongside Compose 1.12.1 on iOS isn't verified.
- Title uses `titleLarge` (Figma Title/Large), not the task text's `titleMedium`. Figma wins.
- The Empty icon is `Icons.Filled.DateRange`, because icons-core has no `Event`.
- The first pass had no type. The user chose the typed and styled overloads (design.md), and the implementer was sent back to add them.
- Reviewer notes:
  - The action has a minimum touch size of `sizes.touchMin` (NF3).
  - NF1 holds.
  - The tile renders only when `icon` is set.

### Task 9: InlineNote
- `core/ui/src/components/InlineNote.kt` is new. Per design.md → InlineNote: Figma's neutral note as the default, plus tones:
  - Signature: `InlineNote(text, modifier, title = null, tone = Neutral, actionLabel, onAction)`, with `InlineNoteTone { Neutral, Info, Success, Warning, Error }`.
  - `InlineNoteColors(container, icon, title, body)`.
  - Pure mappers `InlineNoteTone.colors(colorScheme, extendedColors)` and `.icon()`.
- Neutral follows Figma `117:615`: a `surfaceContainer` panel, `primary` icon, `onSurface` title and `onSurfaceVariant` body, with a 12dp radius (`shapes.medium`), a 20dp icon (`sizes.iconMd`), the title in `labelLarge` and the body in `bodySmall`. The other tones use their container roles.
- Icons: Neutral uses Info, because Figma's icon is an unnamed raster. Error uses Clear, because icons-core has no error glyph.
- Action: a TextButton below the text, at least 48dp, shown only when both the label and the callback are set.
- 8 previews through the provider.
- `core/ui/test/components/InlineNoteTest.kt` covers all 5 tones.
- The first pass followed the original R7 (four tones, no title). The implementer then found that Figma has only a neutral note, with a title and no action. The user chose "Figma + tones", spec R7 and the task were updated, and it was reworked.

### Task 10: Toast and toast host
- `core/ui/src/components/Toast.kt` is new. Per design.md → Toast: tones through overloads; Celebrate visuals and motion deferred:
  - `ToastTone` (Success, Info, Warning, Error, Celebrate) and `ToastBadgeColors`.
  - A styled base `Toast(message, badgeColors, icon, …)` and a typed `Toast(message, modifier, tone = Success, …)`, both with KDoc.
  - Pure mappers `ToastTone.badgeColors(colorScheme, extendedColors)` and `.icon()`.
  - `Android254ToastVisuals : SnackbarVisuals`, `SnackbarHostState.showToast(...)`, `SnackbarVisuals.toastTone()` (plain visuals get Success) and `Android254ToastHost`.
- Visuals per Figma `289:1199`:
  - An `inverseSurface` pill with a 28dp corner radius (new `Shape` toast token), at least 56dp tall (new `Sizes.toastMinHeight`), and a 40dp badge.
  - The action is `inversePrimary`, at least 48dp, and shown only when both the label and the callback are set.
  - Badges: Success uses extended success, Info primary, Warning extended warning, Error error (icon Clear). Celebrate has a transparent badge with an `inversePrimary` Star icon (bare on purpose).
- Shadow: elevation Level 3 (blur 24) is the closest token. Figma's toast shadow blur is 12. Dark has no shadow.
- Deferred with the motion work: every tone uses `SnackbarDuration.Short`, and placement is wherever the screen puts the host (bottom by default), not Figma's top anchor.
- `core/ui/test/components/ToastTest.kt` covers the tone mappers and `toastTone()`.
- The first attempt stopped before writing code: Figma has 5 tones and a badge, which the task signature didn't cover. The user chose tones through overloads, a bare Celebrate, and motion deferred.
- Reviewer notes:
  - NF1 and NF3 hold.
  - The `showToast` → host → `Toast` path has no automated test. `toastTone()` is tested on visuals constructed directly.
  - The reviewer took Figma's 12 to be the corner radius. It's the shadow blur, and the 28dp corner radius matches Figma.

## Deviations from spec

None.
