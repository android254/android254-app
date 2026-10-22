# Phase 4: Walkthrough

## Current state

- Phase closed: all 7 tasks done, Review 2 approved. Build, 213 tests and lint pass on Android.
- Shipped: CelebrationSection/Medallion, timeline helpers, the Celebrate toast (retimed to `289:25594`), haptics, brand `onGradient`, celebration and sheet tokens in theme/, BottomSheetContent, Android254BottomSheet, CelebrationSheet, and the preset preview annotation on text previews.
- Deviation: the bottom sheet draws no upward Level 3 shadow.
- Still open for the maintainer: the iOS build on a Mac with Xcode; haptics and the TalkBack pane title on a device; Figma side-by-sides, the interactive previews and the 200% preview variants; whether the burst is clipped while the sheet slides in (if so, start playback once `sheetState` is Expanded).
- For the designer: the Celebration description (13 pieces, 0.6 → 1) vs the keyframes (12, 0.3 → 1); the medallion and badge fills use the K mark's stops instead of the accent gradient; the toast's "no confetti" under reduce motion (read as no movement).
- Deferred (out of scope): when achievements fire and remembering they were shown (feature state); a native iOS sheet (`core/platform`); screenshot tests (no Toolchain command yet).
- Carried over: none.

## How to verify

- Whole phase: `./kotlin build -m ui -p android`, `./kotlin test -m ui -p android` and `scripts/lint.sh` pass; `./kotlin build` on a Mac with Xcode compiles iOS. `grep -nE "\.dp\b|Color\." core/ui/src/components/Celebration.kt core/ui/src/components/BottomSheet.kt core/ui/src/components/CelebrationSheet.kt` matches only imports and preview-only code. The interactive previews (`CelebrationSectionPlaygroundPreview`, `ToastHostInteractivePreview` with a Celebrate toast, `CelebrationSheetPlaygroundPreview`) match Figma in light and dark. On a device, one haptic per celebration and per Success, Celebrate or Error toast.

- Task 1: `./kotlin test -m ui -p android` passes; `grep -n "Color.White" core/ui/src/components/Celebration.kt core/ui/src/components/Toast.kt` finds nothing.
- Task 2: `./kotlin build -m ui -p android` and `./kotlin test -m ui -p android` pass; `grep -nE "\.dp\b|Color\." core/ui/src/components/Celebration.kt` matches only the `dp` import and `PreviewWidth`; `CelebrationSectionFramePreview` should look unchanged (not yet checked by eye).
- Task 3: `./kotlin test -m ui -p android` passes (`CelebrationTest`: speck starts 300 and 460ms, timeline 910ms). In `ToastHostInteractivePreview`, a Celebrate toast's badge should pop first, then the specks drift out (not yet checked by eye).
- Task 4: `./kotlin test -m ui -p android` passes (`BottomSheetTest`). `BottomSheetContentPreview` next to Figma `70:279`, light and dark, 100% and 200% (not yet checked by eye).
- Task 5: `./kotlin build -m ui -p android` passes. In interactive mode, `Android254BottomSheetPlaygroundPreview` opens the sheet fully expanded; the ✕ and the scrim close it; the sheet hugs its content (not yet checked by hand).
- Task 6: `./kotlin build -m ui -p android` and `scripts/lint.sh` pass. `CelebrationSheetContentPreview` (with and without a primary action) and, in interactive mode, `CelebrationSheetPlaygroundPreview`: "Open sheet" replays the burst once per open; TalkBack announces the title as the sheet opens (device).
- Task 7: `./kotlin build -m ui -p android` and `scripts/lint.sh` pass; `grep -rn "PreviewLightDark" core/ui/src/components/Celebration.kt core/ui/src/components/BottomSheet.kt core/ui/src/components/CelebrationSheet.kt` finds nothing. The five previews each show Light, Dark, Light 200% and Dark 200% with nothing clipped at 200% (not yet checked by eye).

## Changes by task

### Task 1: White-on-gradient brand token
- `theme/ExtendedColors.kt`: `BrandColors.onGradient` (white in `BrandColorsDefault`, same in both themes).
- `Celebration.kt`: the medallion icon and `CelebrateToastBadge` icon tint read `Android254Theme.brand.onGradient`.
- `Toast.kt`: `ToastTone.badgeColors` takes `brandColors: BrandColors = BrandColorsDefault`; Celebrate returns `onGradient` content; callers pass `Android254Theme.brand`.
- Tests: `ColorTest` asserts `onGradient` is white; `ToastTest`'s Celebrate case asserts `BrandColorsDefault.onGradient`. README theme table row updated. 207 tests pass.
- NOTE (reviewer): the `badgeColors` KDoc line in `Toast.kt` is slightly long; wrap it only if ktlint complains.

### Task 2: Celebration tokens into theme/
- New `theme/Android254CelebrationTokens.kt` (internal): burst, halo, medallion and icon sizes, `textRise`, `sectionTopPadding` (reuses `space8`), and `ConfettiColor`, `ConfettiPiece` (Dp-typed), `Pieces`, `ToastPieces` with their Figma node comments.
- `Celebration.kt` binds to the tokens; timings (windows, `CELEBRATE_TOAST_TIMELINE_MILLIS`) stay in the component. README: a Tokens bullet.
- Beyond the task's list: `confettiColors()` (token to theme colour) moved into the token file too, so the component has no `ConfettiColor.*` references. The reviewer judged it fits R7.
- NOTE (reviewer): no per-frame allocation (Dp is an inline class). Several lines in the token tables and `Celebration.kt` exceed 120 characters; lint passes, so no rule enforces it. The frame preview wasn't compared by eye.

### Task 3: Retime the Celebrate toast burst
- `Celebration.kt`: `celebrateToastSpeckStartMillis(index)` = `DURATION_MEDIUM_MILLIS + index * STAGGER_STEP_MILLIS` builds `ToastPieceWindows`; `CELEBRATE_TOAST_TIMELINE_MILLIS` is now an `internal val` computed as the last speck's start + `TOAST_SPECK_SPIN_MILLIS` (450) = 910, since a function call can't be a `const`.
- New `test/components/CelebrationTest.kt` (3 tests). README Celebrate bullet and the section comment updated. 210 tests pass, lint clean.
- The `ToastPieces` KDoc lives in `theme/Android254CelebrationTokens.kt` since Task 2, so it was edited there (the task's file list predates the move). The reviewer agreed.

### Task 4: BottomSheetContent
- New `components/BottomSheet.kt`: `BottomSheetAction`, `bottomSheetActionCount` (0 without a primary, 1 or 2), and stateless `BottomSheetContent` per R5 (handle, header with optional heading title and close `IconButton`, content slot, equal-width Outlined secondary + Filled primary). Reuses `Button`, `IconButton`, `Android254Icons.Close` and spacing tokens.
- New `theme/Android254BottomSheetTokens.kt`: handle 32x4dp at 40% alpha, top-only 24dp `sheetShape`.
- `test/components/BottomSheetTest.kt` (all four action combinations). Previews: `@Android254ComponentPreviews` with a parameter provider (title + primary, both, no title/no actions, long title). README "BottomSheet" section.
- Read Figma `70:279` via design context; no assets needed.
- NOTE (implementer/reviewer): Figma's upward drop shadow (Elevation Level 3) isn't drawn; it belongs on the modal surface in Task 5 (`shadowElevation`), or goes under Deviations.
- NOTE (reviewer): `sheetShape` (top-only, raw 24dp) duplicates `Android254Theme.shapes.sheet` (all corners, 24dp). Task 5 should derive one from the other or document the split.

### Task 5: Android254BottomSheet
- `components/BottomSheet.kt`: `Android254BottomSheet` wraps `ModalBottomSheet` with `shapes.sheet`, surfaceContainerLow, the scrim at 32% (`Android254BottomSheetTokens.SCRIM_ALPHA`), no Material drag handle, and `BottomSheetContent`; ✕ hides the sheet, then calls `onDismissRequest`. `paneTitle` (defaults to `title`) is set on the content's root only when non-null. `Android254BottomSheetPlaygroundPreview` (interactive); a shared `BottomSheetPlaceholder` for previews.
- `theme/Shape.kt`: `shapes.sheet` is now top-only 24dp, the single source of truth for both the modal and the content; Task 4's duplicate `sheetShape` token is removed. Nothing else used `shapes.sheet`.
- Sheet state: `rememberBottomSheetState(initialValue = Hidden, enabledValues = setOf(Hidden, Expanded))`, the non-deprecated replacement for `rememberModalBottomSheetState(skipPartiallyExpanded = true)` named in the task (present in the resolved Material3 1.5.0-beta01). It opens fully expanded.
- Fix round: the first attempt put `elevation(level3)` on the modal's modifier, which the reviewer found lands at the sheet's un-offset bounds (above `draggableAnchors`), not on the sheet. Removed; see Deviations. KDoc and README updated.

### Task 6: CelebrationSheet
- New `components/CelebrationSheet.kt`: `CelebrationSheet` (`Android254BottomSheet(title = null, paneTitle = title)` with `CelebrationSection` in the slot, playback from `rememberCelebrationPlayback(key)` at the top of the composable) and the stateless `CelebrationSheetContent` (`BottomSheetContent(title = null)` + `CelebrationSection`) for previews. Previews: `CelebrationSheetContentPreview` and the interactive `CelebrationSheetPlaygroundPreview`. README "CelebrationSheet" section; the CelebrationSection pane-title bullet now points to it.
- Task text vs code: step 2 says `CelebrationSheet` uses `CelebrationSheetContent`. It doesn't, since the modal already draws `BottomSheetContent` and nesting would double the container and handle; the two render the same visuals (reviewer checked), and R6 is met. `@OptIn(ExperimentalMaterial3Api::class)` on `CelebrationSheet` and its playground, matching `Android254BottomSheet`.
- NOTE (reviewer): `ModalBottomSheet` composes its content while still Hidden, so the burst and its 390ms haptic run partly during the slide-in. Check on a device; if the burst looks clipped, start playback once `sheetState` reaches Expanded.

### Task 7: Preset preview annotation on text previews
- `@PreviewLightDark` → `@Android254ComponentPreviews` on `CelebrationSectionFramePreview`, `CelebrationSectionReduceMotionPreview`, `CelebrationSectionPlaygroundPreview` (`Celebration.kt`), `Android254BottomSheetPlaygroundPreview` (`BottomSheet.kt`) and `CelebrationSheetPlaygroundPreview` (`CelebrationSheet.kt`). All five were already inside `ComponentPreviewWrapper`, so their bodies didn't change. Unused `PreviewLightDark` imports removed.
- NOTE (reviewer): the reviewer didn't re-run build or lint, since the diff only swaps annotations and imports. The 200% clipping check wasn't run because the emulator wasn't allowed. Check Light/Dark 200% in Android Studio.

## Deviations from spec

- R5 / Figma `70:279`: the sheet draws no Elevation/Level 3 upward shadow. Material's `ModalBottomSheet` applies the caller's modifier outside the offset that places the sheet, so a shadow there doesn't follow it, and a shadow inside the content is clipped by the sheet shape. A custom overlay tracking the sheet offset would be needed. In dark theme elevation draws no shadow anyway.
