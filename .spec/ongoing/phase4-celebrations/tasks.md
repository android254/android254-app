# Phase 4: Tasks

The ramble code (R1, R2 and R4, and R3 before its retiming) is already on this branch, merged in `324d8cd`. These tasks close the gaps.

```
1. White-on-gradient brand token
   └─> 2. Celebration tokens into theme/
         └─> 3. Retime the Celebrate toast burst
4. BottomSheetContent
   └─> 5. Android254BottomSheet
         └─> 6. CelebrationSheet  (also needs 2)
               └─> 7. Preset preview annotation on text previews
```

---

### Task 1: White-on-gradient brand token
**Serves:** R7, R1, R3
**Files:** `core/ui/src/theme/ExtendedColors.kt`, `core/ui/src/components/Celebration.kt`, `core/ui/src/components/Toast.kt`, `core/ui/test/theme/ColorTest.kt`, `core/ui/test/components/ToastTest.kt`, `core/ui/README.md`

- [x] Add `val onGradient: Color` to `BrandColors`, with the KDoc "Content on `kotlinGradient` (Figma neutral-100). The same in both themes." Set it to `Color(0xFFFFFFFF)` in `BrandColorsDefault`.
- [x] Replace every `Color.White` in `Celebration.kt` (the medallion icon tint and `CelebrateToastBadge`'s icon tint) with `Android254Theme.brand.onGradient`.
- [x] Change `ToastTone.badgeColors` so Celebrate returns `ToastBadgeColors(Color.Transparent, brandColors.onGradient)`: add a `brandColors: BrandColors` parameter with the default `BrandColorsDefault`, and update the callers in `Toast.kt` to pass `Android254Theme.brand`.
- [x] Test in `ColorTest`: `BrandColorsDefault.onGradient` equals `Color(0xFFFFFFFF)`. In `ToastTest`, the Celebrate badge test asserts content equals `BrandColorsDefault.onGradient`.
- [x] README: add `onGradient` to the Brand accent row of the theme table.
- [x] Check: `./kotlin test -m ui -p android` passes. `grep -n "Color.White" core/ui/src/components/Celebration.kt core/ui/src/components/Toast.kt` finds nothing.
- [x] Commit: `feat(core/ui): add brand onGradient token for content on the Kotlin gradient`

### Task 2: Celebration tokens into theme/
**Serves:** R7, R1, R3
**Files:** `core/ui/src/theme/Android254CelebrationTokens.kt` (new), `core/ui/src/components/Celebration.kt`, `core/ui/README.md`

- [x] Create `internal object Android254CelebrationTokens` in `theme/`, holding Figma's values with their node IDs in KDoc:
  - `burstWidth` 240dp and `burstHeight` 136dp, `haloRadius` 60dp, `medallionRadius` 48dp, `iconSize` 44dp, `textRise` 12dp (Celebration `151:652`).
  - `sectionTopPadding` is `Android254Spacing`'s 8dp. Reuse the existing spacing token rather than adding a new one.
- [x] Move `ConfettiColor`, `ConfettiPiece` and the two piece tables (`Pieces` for the burst, `ToastPieces` for the toast badge) from `Celebration.kt` into the same file, all `internal`. Store sizes and offsets as `Dp` (for example `restX: Dp`) instead of bare floats, and keep the per-piece comments with their Figma node IDs.
- [x] Update `Celebration.kt` to read every size from `Android254CelebrationTokens`, and use `piece.restX.toPx()` and similar in the draw code. Keep the timing windows (milliseconds) in `Celebration.kt`.
- [x] Leave the preview-only `PreviewWidth` (312dp) and the sample strings in `Celebration.kt`.
- [x] Check: `./kotlin build -m ui -p android` and `./kotlin test -m ui -p android` pass. `grep -nE "\.dp\b|Color\." core/ui/src/components/Celebration.kt` matches only imports and `PreviewWidth`. `CelebrationSectionFramePreview` looks the same as before the move.
- [x] Commit: `refactor(core/ui): move celebration sizes and confetti geometry into theme`

### Task 3: Retime the Celebrate toast burst
**Serves:** R3
**Files:** `core/ui/src/components/Celebration.kt`, `core/ui/test/components/CelebrationTest.kt` (new), `core/ui/README.md`

- [x] Add `internal fun celebrateToastSpeckStartMillis(index: Int): Int`, returning `Android254MotionTokens.DURATION_MEDIUM_MILLIS + index * Android254MotionTokens.STAGGER_STEP_MILLIS`. That's 300ms, when the badge rests in Figma's storyboard `289:25594`, then 40ms apart. Use it to build `ToastPieceWindows`.
- [x] Set `CELEBRATE_TOAST_TIMELINE_MILLIS` to the end of the last speck's spin window: `celebrateToastSpeckStartMillis(4) + 450` = 910. Compute it from the function so the two can't drift apart.
- [x] Update the KDoc above `ToastPieces`: the timing now follows Figma's storyboard, not the ramble's 80ms start.
- [x] Test in the new `CelebrationTest`: `celebrateToastSpeckStartMillis(0)` is 300, `celebrateToastSpeckStartMillis(4)` is 460, and `CELEBRATE_TOAST_TIMELINE_MILLIS` is 910.
- [x] README: update the Toast "Celebrate" bullet (the specks start at 300ms, after the badge rests, per `289:25594`).
- [x] Check: `./kotlin test -m ui -p android` passes. In `ToastHostInteractivePreview` (interactive mode), a Celebrate toast's badge pops first, then the specks drift out.
- [x] Commit: `fix(core/ui): start Celebrate toast confetti after the badge rests`

### Task 4: BottomSheetContent
**Serves:** R5
**Files:** `core/ui/src/components/BottomSheet.kt` (new), `core/ui/test/components/BottomSheetTest.kt` (new), `core/ui/README.md`
**Skill:** figma:figma-design-to-code

- [x] Read Figma BottomSheet `70:279` (file `DsYW3jrxkn1IyYGIQKwstT`) with `get_design_context`. Read `core/ui/README.md` and reuse `Button`, `IconButton`, `Android254Icons.Close` and the spacing and shape tokens.
- [x] Add `data class BottomSheetAction(val label: String, val onClick: () -> Unit)`.
- [x] Add `internal fun bottomSheetActionCount(primary: BottomSheetAction?, secondary: BottomSheetAction?): Int`. It returns 0 without a primary (a secondary alone is ignored), 1 with only a primary, and 2 with both. The actions row uses it.
- [x] Add a stateless `BottomSheetContent(title: String?, onClose: () -> Unit, closeContentDescription: String, modifier: Modifier = Modifier, primaryAction: BottomSheetAction? = null, secondaryAction: BottomSheetAction? = null, content: @Composable ColumnScope.() -> Unit)`, laid out as R5 lists. Buttons are `Button(style = Filled)` for the primary and `Outlined` for the secondary, each with `Modifier.weight(1f)`. The secondary sits to the left. The title is single-line text in `titleLarge`, onSurface, and is a heading. Put any new dp values (the handle's 32x4dp and its 40% alpha) in `theme/` (`Android254Sizes` or a new token), not in the component.
- [x] Test `bottomSheetActionCount` for all four combinations of primary and secondary.
- [x] Previews at the bottom, with `@Android254ComponentPreviews` and a `@PreviewParameter` provider: title with a primary action; title with both actions; no title with no actions; and a long title. Use a placeholder content box.
- [x] README: a "BottomSheet" section under Components.
- [x] Check: `./kotlin test -m ui -p android` passes. `BottomSheetContentPreview` matches Figma `70:279` side by side, in light and dark, at 100% and 200%.
- [x] Commit: `feat(core/ui): add BottomSheetContent from Figma`

### Task 5: Android254BottomSheet
**Serves:** R5
**Files:** `core/ui/src/components/BottomSheet.kt`, `core/ui/README.md`

- [x] Add `Android254BottomSheet(onDismissRequest: () -> Unit, title: String?, closeContentDescription: String, modifier: Modifier = Modifier, sheetState: SheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true), primaryAction: BottomSheetAction? = null, secondaryAction: BottomSheetAction? = null, paneTitle: String? = title, content: @Composable ColumnScope.() -> Unit)`. Opt in to `ExperimentalMaterial3Api` locally.
- [x] Inside, call `ModalBottomSheet(onDismissRequest, sheetState = sheetState, shape = Android254Theme.shapes.sheet, containerColor = surfaceContainerLow, scrimColor = colorScheme.scrim.copy(alpha = …), dragHandle = null)`. Put the 32% scrim alpha in `theme/`. Pass `BottomSheetContent` as the content, with `onClose` hiding the sheet (`sheetState.hide()`, then `onDismissRequest()`).
- [x] When `paneTitle` isn't null, set `Modifier.semantics { paneTitle = it }` on the sheet content, so TalkBack announces it when the sheet opens.
- [x] Interactive preview `Android254BottomSheetPlaygroundPreview` (`@PreviewLightDark`): a Button "Open sheet" shows the sheet with a title, a primary action and placeholder content. Closing or dismissing hides it.
- [x] README: the modal wrapper, its scrim, and paneTitle, in the BottomSheet section.
- [x] Check: `./kotlin build -m ui -p android` passes. In interactive mode the sheet opens, the ✕ and the scrim close it, and the sheet hugs its content.
- [x] Commit: `feat(core/ui): add Android254BottomSheet modal wrapper`

### Task 6: CelebrationSheet
**Serves:** R6, R1, R4
**Files:** `core/ui/src/components/CelebrationSheet.kt` (new), `core/ui/README.md`

- [x] Add `CelebrationSheet(title: String, body: String, onDismissRequest: () -> Unit, closeContentDescription: String, modifier: Modifier = Modifier, icon: DrawableResource = Android254Icons.Event, primaryAction: BottomSheetAction? = null, key: Any? = Unit)`. It shows `Android254BottomSheet(title = null, paneTitle = title, …)` with `CelebrationSection(title, body, rememberCelebrationPlayback(key), icon = icon, modifier = Modifier.fillMaxWidth())` as its content.
- [x] Add a stateless `CelebrationSheetContent(title, body, playback: TimelinePlayback, onClose, closeContentDescription, modifier, icon, primaryAction)` that composes `BottomSheetContent(title = null, …)` and `CelebrationSection`, so previews can render the sheet without the modal. `CelebrationSheet` uses it.
- [x] Previews: `CelebrationSheetContentPreview` (`@Android254ComponentPreviews`, the settled frame, with and without a primary action such as "View ticket"), and `CelebrationSheetPlaygroundPreview` (`@PreviewLightDark`, interactive): "Open sheet" opens `CelebrationSheet` with a new key each time, so the burst replays.
- [x] README: a "CelebrationSheet" entry. The caller decides when an achievement fires and makes sure it plays once per achievement.
- [x] Check: `./kotlin build -m ui -p android`, `./kotlin test -m ui -p android` and `scripts/lint.sh` pass. In interactive mode, opening the sheet plays the burst once, and TalkBack (on a device, for the maintainer) announces the title when the sheet opens.
- [x] Commit: `feat(core/ui): add CelebrationSheet`

### Task 7: Preset preview annotation on text previews (revises Tasks 5, 6)
**Serves:** R1, R5, R6
**Files:** `core/ui/src/components/Celebration.kt`, `core/ui/src/components/BottomSheet.kt`, `core/ui/src/components/CelebrationSheet.kt`

Maintainer review 1: previews that render text use the preset `@Android254ComponentPreviews` (light, dark, and 200% font scale, from `core/ui/src/preview/PreviewAnnotations.kt`), not `@PreviewLightDark`. Keep `@PreviewLightDark` only for previews that render no text.

- [x] Replace `@PreviewLightDark` with `@Android254ComponentPreviews` on these previews, all of which render text: `CelebrationSectionFramePreview`, `CelebrationSectionReduceMotionPreview` and `CelebrationSectionPlaygroundPreview` (`Celebration.kt`), `Android254BottomSheetPlaygroundPreview` (`BottomSheet.kt`), and `CelebrationSheetPlaygroundPreview` (`CelebrationSheet.kt`).
- [x] Wrap each preview's body the way the file's existing `@Android254ComponentPreviews` previews do (with `ComponentPreviewWrapper`, if they use it). Don't change what the previews render.
- [x] Remove the `PreviewLightDark` imports that are no longer used.
- [x] Check: `./kotlin build -m ui -p android` and `scripts/lint.sh` pass. `grep -rn "PreviewLightDark" core/ui/src/components/Celebration.kt core/ui/src/components/BottomSheet.kt core/ui/src/components/CelebrationSheet.kt` finds nothing. Each of the five previews shows Light, Dark, Light 200% and Dark 200%, and nothing at 200% is clipped or overflows.
- [x] Commit: `fix(core/ui): use the preset preview annotation on text previews`
