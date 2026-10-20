# Phase 1: Tasks

```
1. Scaffold core/ui module
   └─> 2. Theme skeleton, preview wrappers and annotations
         ├─> 3. Colour tokens ──┐
         ├─> 4. Typography ─────┼─> 6. Theme the app
         └─> 5. Shape, spacing, elevation ┘
               └─> 7. Skeleton
               └─> 8. StateMessage
               └─> 9. InlineNote
               └─> 10. Toast and toast host
```

Tasks 7–10 need tasks 3–5 done (they use colour, type and spacing tokens), but they don't depend on each other.

Package root: `ke.kotlinke.android254.core.ui` (see design.md → Package layout). Figma file: see design.md → Figma is the token source.

---

### Task 1: Scaffold the core/ui module
**Serves:** R1
**Files:** `core/ui/module.yaml`, `project.yaml`, `shared/module.yaml`, `core/ui/src/`

- [x] Create `core/ui/module.yaml` as `kmp/lib` on `android`, `iosArm64`, `iosSimulatorArm64`, with the same Compose dependencies as `shared/module.yaml` (runtime, foundation, material3, ui, components.resources, preview; `uiTooling` on android). Enable Compose, and set the resources `packageName: ke.kotlinke.android254.core.ui.resources` with `exposedAccessors: true`.
- [x] Add `core/ui` to `project.yaml` `modules`, and add `../core/ui` (or the Toolchain's syntax for a project-module dependency) to `shared/module.yaml` dependencies.
- [x] Add a placeholder `core/ui/src/theme/Android254Theme.kt` declaring `package ke.kotlinke.android254.core.ui.theme`, so the module has a source file.
- [x] Check: `./kotlin build` passes.
- [x] Commit: `chore: add core/ui module`

### Task 2: Theme skeleton, preview wrappers and annotations
**Serves:** R5, R6
**Files:** `core/ui/src/theme/Android254Theme.kt`, `core/ui/src/preview/`

- [x] Confirm that `@Preview` usable from common `src/` (androidx.compose.ui.tooling.preview or org.jetbrains.compose.ui.tooling.preview, whichever the Toolchain's Compose version provides) supports `uiMode`, `fontScale`, `widthDp` and `heightDp`, and can be used as a meta-annotation. **If it can't, stop and report blocked.** Where previews live is then a design decision.
- [x] In `Android254Theme.kt`, add `@Composable fun Android254Theme(darkTheme: Boolean = isSystemInDarkTheme(), content: @Composable () -> Unit)` wrapping `MaterialTheme`, using Material's default `lightColorScheme()` / `darkColorScheme()` for now (tasks 3–5 replace them).
- [x] In `preview/PreviewWrappers.kt`, add `ComponentPreviewWrapper(content)` (Android254Theme → `Surface` → `Modifier.padding(16.dp)`, which becomes a spacing token in task 5) and `ScreenPreviewWrapper(content)` (Android254Theme → `Surface(Modifier.fillMaxSize())`, no padding).
- [x] In `preview/PreviewAnnotations.kt`, add `@Android254ComponentPreviews` (four previews: light/dark × fontScale 1.0/2.0, named e.g. "Light", "Dark", "Light 200%", "Dark 200%") and `@Android254ScreenPreviews` (the same four at 360×800, plus light at 412×915 and light at 600×960).
- [x] At the bottom of `PreviewWrappers.kt`, add a sample preview using each annotation that renders a `Text` with `MaterialTheme.typography.bodyLarge`, to prove the setup works.
- [x] Check: `./kotlin build` passes, and the sample previews render every configuration in Android Studio.
- [x] Commit: `feat: add Android254Theme skeleton and preview tooling`

### Task 3: Colour tokens
**Serves:** R2, R5, NF1
**Files:** `core/ui/src/theme/Color.kt`, `core/ui/src/theme/ExtendedColors.kt`, `core/ui/src/theme/Android254Theme.kt`, `core/ui/src/theme/ColorShowcase.kt`, `core/ui/test/theme/ColorTest.kt`

- [x] Pull the colour variables with the Figma MCP `get_variable_defs`: light from node `55:10`, dark from node `55:95` (file key in design.md). For `inversePrimary` and `surfaceCard`, which aren't on those frames, use `get_variable_defs` on the Components page section `72:276` and on a dark-mode screen (e.g. `91:556` Home / Dark).
- [x] In `Color.kt`, define `internal val LightColorScheme` and `DarkColorScheme` (`ColorScheme`) with every role listed in spec R2. Use the derived values from R2 for the roles Figma doesn't define, with a one-line comment each.
- [x] In `ExtendedColors.kt`, add `@Immutable data class ExtendedColors(success, onSuccess, successContainer, onSuccessContainer, warning, onWarning, warningContainer, onWarningContainer, surfaceCard)`, `LightExtendedColors`, `DarkExtendedColors` and `LocalExtendedColors`. Add `@Immutable data class BrandColors(kotlinGradient: Brush)`, with the stops read via `get_design_context` on node `56:424` (load the `figma:figma-design-to-code` skill first), and `LocalBrandColors`.
- [x] Use both schemes in `Android254Theme` according to `darkTheme`, and add `object Android254Theme { val extendedColors: ExtendedColors @Composable get(); val brand: BrandColors @Composable get() }`.
- [x] Add `ColorShowcase()`: a scrollable grid of labelled swatches for every `MaterialTheme.colorScheme` role and every extended colour, plus a Kotlin gradient bar. Preview it at the bottom of the file with `@Android254ComponentPreviews` and `ComponentPreviewWrapper`.
- [x] Test in `ColorTest.kt` (kotlin.test): for every Figma role in both modes, assert that the scheme value equals the Figma hex, e.g. `LightColorScheme.primary == Color(0xFF6633E5)`, `DarkColorScheme.surfaceContainerHighest == Color(0xFF34343C)`, `DarkExtendedColors.warning == Color(0xFFFFB77D)`, `LightExtendedColors.surfaceCard == Color(0xFFFFFFFF)`. Also assert the derived roles (e.g. `LightColorScheme.onBackground == LightColorScheme.onSurface`).
- [x] Check: `./kotlin test -m ui` passes, and the `ColorShowcase` preview matches Figma Foundations in light and dark.
- [x] Commit: `feat: add Android254 colour tokens`

### Task 4: Typography
**Serves:** R3, R5
**Files:** `core/ui/composeResources/font/`, `core/ui/src/theme/Type.kt`, `core/ui/src/theme/MonoTypography.kt`, `core/ui/src/theme/Android254Theme.kt`, `core/ui/src/theme/TypographyShowcase.kt`, `core/ui/test/theme/TypeTest.kt`, `README.md`

- [x] Add the font files to `core/ui/composeResources/font/`: Space Grotesk Bold, Inter Regular and SemiBold, JetBrains Mono Medium and Bold (from Google Fonts, OFL). Keep each font's licence file next to it.
- [x] Read the type styles with `get_variable_defs` on node `56:263`. In `Type.kt`, add a pure function `android254Typography(display: FontFamily, text: FontFamily): Typography` that sets all 15 slots from those values: font (Display, Headline and Title L use `display`; the rest use `text`), weight, size, line height and letter spacing in sp, all exactly as in Figma. Add `@Composable internal fun rememberAndroid254Typography()` that loads the fonts with `Font(Res.font.…)` and calls it.
- [x] In `MonoTypography.kt`, add `@Immutable data class MonoTypography(meta, overline, code: TextStyle)`, built by a pure `monoTypography(mono: FontFamily)` from Figma: Meta Bold 12/16 ls 0, Overline Bold 12/16 ls 0.5, Code Medium 13/20 ls 0. Add `LocalMonoTypography`. Provide both through `Android254Theme`, and add `Android254Theme.monoTypography`.
- [x] Add `TypographyShowcase()` listing every Material and mono style by name with sample text, previewed at the bottom of the file with `@Android254ComponentPreviews`.
- [x] Test in `TypeTest.kt`: call `android254Typography(FontFamily.Default, FontFamily.Default)` and `monoTypography(FontFamily.Default)`, and for all 18 Figma styles assert `fontSize`, `lineHeight`, `fontWeight` and `letterSpacing` (e.g. `displayLarge` 48/56, W700, −1sp; `labelSmall` 12/16, W600, 0.3sp). Also assert that no style has `fontSize` < 11.sp.
- [x] Update the README typography table (README.md → Design system → Typography) to the Figma values, adding a letter-spacing column.
- [x] Check: `./kotlin test -m ui` passes, and the `TypographyShowcase` preview matches the Figma Foundations type specimen.
- [x] Commit: `feat: add Android254 typography`

### Task 5: Shape, spacing and elevation
**Serves:** R4, R5, NF1
**Files:** `core/ui/src/theme/Shape.kt`, `core/ui/src/theme/Spacing.kt`, `core/ui/src/theme/Sizes.kt`, `core/ui/src/theme/Elevation.kt`, `core/ui/src/theme/Android254Theme.kt`, `core/ui/src/theme/ShapeSpacingShowcase.kt`, `core/ui/src/preview/PreviewWrappers.kt`, `core/ui/test/theme/TokensTest.kt`

This task is big enough that the implementer may split it into two commits (shape, spacing and sizes; then elevation).

- [x] Read the values with `get_variable_defs` on nodes `56:340` (spacing), `56:378` (shape) and `56:407` (elevation).
- [x] `Shape.kt`: `internal val Android254Shapes = Shapes(extraSmall = 4dp, small = 8dp, medium = 12dp, large = 16dp, extraLarge = 24dp)` as `RoundedCornerShape`s, and `@Immutable object Android254ShapeTokens { pill = CircleShape; card = RoundedCornerShape(24.dp); sheet = RoundedCornerShape(24.dp); button = pill }`. The KDoc on `pill` says it's only for buttons, chips and badges. Pass `Android254Shapes` to `MaterialTheme`, and expose the tokens as `Android254Theme.shapes`.
- [x] `Spacing.kt`: `@Immutable object Android254Spacing` with the Figma scale `space2 = 2.dp, space4, space8, space12, space16, space20, space24, space32, space40, space48, space64`, and the aliases `screenMargin = 16.dp`, `cardPadding = 16.dp`, `stackGap = 12.dp`, `inlineGap = 8.dp`, `sectionGap = 32.dp`. No 6, 10 or 14. Expose it as `Android254Theme.spacing`.
- [x] `Sizes.kt`: `@Immutable object Android254Sizes` with `touchMin = 48.dp`, `iconContainer = 40.dp`, `iconSm = 16.dp`, `iconMd = 20.dp`, `iconLg = 24.dp`, exposed as `Android254Theme.sizes`.
- [x] `Elevation.kt`: confirm that `Modifier.dropShadow` and `Shadow(radius, spread, color, offset)` exist in the Toolchain's Compose version. **If they don't, stop and report blocked** (see design.md → Elevation is a shadow spec). Add `@Immutable data class Android254Elevation(level1, level2, level3, primaryGlow: List<Shadow>)` with the exact Figma layers:
  - L1: #0000000D (0,1) blur 2 spread 0, plus #0000000D (0,2) blur 6 spread −2
  - L2: #00000014 (0,2) blur 4 spread −2, plus #00000014 (0,4) blur 12 spread −2
  - L3: #00000014 (0,−4) blur 24 spread 0
  - Glow: #6633E540 (0,6) blur 14 spread −6

  Add a pure `elevationFor(darkTheme: Boolean)`, where dark returns empty lists for every level. Add `fun Modifier.elevation(shadows: List<Shadow>, shape: Shape): Modifier`, `LocalElevation` provided by the theme, and `Android254Theme.elevation`.
- [x] Replace the `16.dp` in `ComponentPreviewWrapper` with `Android254Theme.spacing.space16`.
- [x] Add `ShapeSpacingShowcase()` showing each shape, each spacing token as a labelled bar, and a card at each elevation level and Primary Glow, previewed with `@Android254ComponentPreviews`.
- [x] Test in `TokensTest.kt`:
  - the spacing scale and aliases equal the Figma values
  - `elevationFor(darkTheme = true)` has every list empty
  - `elevationFor(false).level3` is one shadow with offset (0, −4) and radius 24
  - `level1` and `level2` have two layers each
  - the `Android254Shapes` corner sizes are 4/8/12/16/24 dp
  - `Android254Sizes.touchMin == 48.dp`
- [x] Check: `./kotlin test -m ui` passes, and the `ShapeSpacingShowcase` preview matches Figma Foundations, with no shadows in dark.
- [x] Commit: `feat: add Android254 shape, spacing and elevation tokens`

### Task 6: Theme the app
**Serves:** R1, R5
**Files:** `shared/src/App.kt`

- [x] Wrap the content of `App()` in `Android254Theme { … }`, replacing any `MaterialTheme` call there.
- [x] Check: `./kotlin build` passes, and `./kotlin run -m androidApp` shows the app on the Android254 surface colour (`#FBF8FF` light, `#12131A` dark).
- [x] Commit: `feat: apply Android254Theme to the app`

### Task 7: Skeleton
**Serves:** R7, NF1
**Files:** `core/ui/src/components/Skeleton.kt`
**Skill:** figma:figma-design-to-code

- [x] Read the Skeleton component in Figma (`get_design_context`). Add `@Composable fun Skeleton(modifier: Modifier = Modifier, shape: Shape = MaterialTheme.shapes.small)`: a block sized by `modifier`, filled from theme colour roles, with an infinite shimmer or pulse animation as Figma specifies.
- [x] Add `SkeletonListItem(modifier)`: a ready-made row (a circle plus two text lines) for list loading states, built from `Skeleton`.
- [x] Previews at the bottom of the file use `@Android254ComponentPreviews` and `ComponentPreviewWrapper`: `Skeleton` at a few sizes and shapes, and three stacked `SkeletonListItem`s.
- [x] Check: `./kotlin build` passes, and the previews match Figma in light and dark.
- [x] Commit: `feat: add Skeleton component`

### Task 8: StateMessage
**Serves:** R7, NF1, NF2, NF3
**Files:** `core/ui/src/components/StateMessage.kt`
**Skill:** figma:figma-design-to-code

- [x] Read the StateMessage component in Figma (`get_design_context`). Add `@Composable fun StateMessage(title: String, body: String, modifier: Modifier = Modifier, icon: ImageVector? = null, actionLabel: String? = null, onAction: (() -> Unit)? = null)`: centred icon, title (`titleMedium`), body (`bodyMedium` in `onSurfaceVariant`), and at most one action. Show the action only when both `actionLabel` and `onAction` are set, and give it at least `Android254Theme.sizes.touchMin` (48dp) as its touch target.
- [x] Per design.md → StateMessage: a typed overload on top of a styled base, add `enum class StateMessageType { Empty, Error, Offline }`, `enum class StateMessageActionStyle { Tonal, Outlined }`, and a typed overload `StateMessage(type, title, body, modifier, icon, actionLabel, onAction)` that maps the type to Figma's tile colours and action style and calls the styled base overload.
- [x] Use only Material icons that are available in common code (`material-icons-core` or the Toolchain equivalent; add the dependency to `core/ui/module.yaml` if needed). No emoji.
- [x] Add `StateMessagePreviewProvider : PreviewParameterProvider<…>` with Empty (no action), Error (with "Try again") and Offline (with "Retry") samples whose copy follows the README voice guide: what failed, then what to do. Preview with `@Android254ComponentPreviews` and `@PreviewParameter`.
- [x] Check: `./kotlin build` passes, and the previews match Figma, including at 200% font with no clipping.
- [x] Commit: `feat: add StateMessage component`

### Task 9: InlineNote
**Serves:** R7, NF1, NF2, NF3
**Files:** `core/ui/src/components/InlineNote.kt`
**Skill:** figma:figma-design-to-code

- [x] Read the InlineNote component in Figma (`get_design_context`). Add `enum class InlineNoteTone { Neutral, Info, Success, Warning, Error }` and `@Composable fun InlineNote(text: String, modifier: Modifier = Modifier, title: String? = null, tone: InlineNoteTone = InlineNoteTone.Neutral, actionLabel: String? = null, onAction: (() -> Unit)? = null)`, laid out as in Figma `117:615` (see design.md → InlineNote).
- [x] Map tone to colours from tokens only. Info uses `secondaryContainer`/`onSecondaryContainer` (or Figma's choice). Success and Warning use `Android254Theme.extendedColors` container roles. Error uses `errorContainer`/`onErrorContainer`. Include a tone icon, and give the action at least a 48dp touch target.
- [x] Add `InlineNotePreviewProvider` covering all four tones, with and without an action, and one long-text case. Preview with `@Android254ComponentPreviews` and `@PreviewParameter`.
- [x] Check: `./kotlin build` passes, and the previews match Figma in light and dark, with text wrapping correctly at 200% font.
- [x] Commit: `feat: add InlineNote component`

### Task 10: Toast and toast host
**Serves:** R7, NF1, NF2, NF3
**Files:** `core/ui/src/components/Toast.kt`
**Skill:** figma:figma-design-to-code

- [x] Read the Toast component in Figma (`get_design_context`). Per design.md → Toast: add `enum class ToastTone { Success, Info, Warning, Error, Celebrate }`, a `ToastBadgeColors` class, a styled base overload `Toast(message, badgeColors, icon, modifier, actionLabel, onAction)`, and a typed overload `Toast(message, modifier, tone = ToastTone.Success, actionLabel, onAction)` that maps the tone to Figma's badge colour and icon through pure mappers and calls the base. Celebrate's badge background is left bare. Style everything from tokens per Figma (`289:1199`), with the action at least 48dp.
- [x] Add `@Composable fun Android254ToastHost(hostState: SnackbarHostState, modifier: Modifier = Modifier)`, which wraps `SnackbarHost` and renders a typed `Toast` for each snackbar, reading the tone from `Android254ToastVisuals` (with a default tone for plain visuals). Add the `suspend fun SnackbarHostState.showToast(message, tone, actionLabel, duration)` helper (see design.md → Toast).
- [x] Test in `core/ui/test/components/ToastTest.kt`: each tone maps to Figma's badge colour role and icon, and plain `SnackbarVisuals` resolve to the default tone.
- [x] Add `ToastPreviewProvider` with each tone, a message with an action, and a long two-line message. Preview `Toast` with `@Android254ComponentPreviews` and `@PreviewParameter`.
- [x] Check: `./kotlin build` passes, and the previews match Figma, including at 200% font.
- [x] Commit: `feat: add Toast component and toast host`
