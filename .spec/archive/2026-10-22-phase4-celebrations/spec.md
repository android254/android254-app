# Phase 4: Specification

## Requirements

### R1. Celebration section and medallion
- `CelebrationSection(title, body, playback, modifier, icon)` shows `CelebrationMedallion`, then the title (a heading, `headlineSmall`, onSurface) and the body (`bodyMedium`, onSurfaceVariant), centred. This matches Figma's Celebration (`151:652`).
- The medallion draws a primaryContainer halo, a `brand.kotlinGradient` medallion, the icon in `brand.onGradient` with a 25° twist, and 12 confetti pieces in primary, inversePrimary, success, warning and error, at Figma's sizes and resting positions.
- One 2000ms timeline drives every layer, with Figma's keyframe windows. The title fades up 12dp from 700ms and the body from 780ms.
- Under reduce motion the resting frame crossfades in over 150ms.
- The burst is decorative and has no semantics.
- **Check:** `CelebrationSectionFramePreview`, `CelebrationSectionAchievementPreview` (including 200% text), `CelebrationSectionReduceMotionPreview` and `CelebrationSectionPlaygroundPreview` in light and dark, side by side with Figma `151:652`.

### R2. Timeline motion helpers
- `TimelineWindow.fractionAt(t)` is 0 before the window, 1 after it, and eased in between.
- `springEasing(spring, durationMillis)` starts at 0, ends exactly at 1, and overshoots by `exp(-ζπ/√(1-ζ²))`.
- `rememberTimelinePlayback(durationMillis, key)` plays once per key. Under reduce motion it jumps to the end and fades `alpha` from 0 to 1 over `DURATION_SHORT_MILLIS`.
- `Modifier.timelineFadeIn` fades and raises an element on its window.
- **Check:** `TimelineTest` passes (`./kotlin test -m ui -p android`). README "Timelines" section.

### R3. Celebrate toast
- The Celebrate toast's badge is `brand.kotlinGradient` with a `StarFilled` icon in `brand.onGradient`, and five specks just outside the 40dp badge, matching Figma's BadgeWrap (`289:1183`).
- In `Android254ToastHost`, the specks burst out of the badge after it rests, starting at 300ms and one stagger step (40ms) apart, per Figma's storyboard (`289:25594`). The badge pop scales the badge but not the specks.
- The static `Toast(tone = Celebrate)` and settled previews show the specks at rest. Under reduce motion the toast only fades, with the specks at rest.
- **Check:** `ToastTest` (the speck start times), `ToastHostInteractivePreview` sending a Celebrate toast, and the static Celebrate sample next to Figma `289:1182`.

### R4. Haptics
- `rememberCelebrationPlayback` plays one Confirm haptic at the burst's peak (390ms).
- `ToastTone.haptic()` is Confirm for Success and Celebrate, Reject for Error, and null for Info and Warning. The host plays it when the toast appears.
- Haptics also play under reduce motion.
- **Check:** `ToastTest` (`haptic()` per tone). On a device, the maintainer feels one haptic per celebration and per Success, Celebrate or Error toast.

### R5. Bottom sheet
- `BottomSheetContent(title, onClose, closeContentDescription, modifier, primaryAction, secondaryAction, content)` is stateless and matches Figma's BottomSheet (`70:279`):
  - The container is surfaceContainerLow with the sheet shape, and 24dp bottom padding.
  - The drag handle is 32x4dp, onSurfaceVariant at 40% opacity, in a handle area with 16dp top and 8dp bottom padding.
  - The header (24dp horizontal, 8dp vertical padding) has an optional title in `titleLarge` and a close `IconButton` (`Close` icon, with a content description).
  - The content slot has 24dp horizontal and 8dp vertical padding.
  - The optional actions row (16dp top padding, 24dp sides, 8dp gap) has a Filled primary button and an Outlined secondary button, which share the row equally.
- `Android254BottomSheet(onDismissRequest, sheetState, ...)` shows `BottomSheetContent` in Material's `ModalBottomSheet`, with the scrim at 32% and no Material drag handle (the content draws its own). It hugs its content.
- **Check:** `BottomSheetContentPreview` (with a title, without one, with one or two actions, and at 200% text) in light and dark, next to Figma `70:279`. `BottomSheetTest` covers the action layout rule.

### R6. Celebration sheet
- `CelebrationSheet(title, body, onDismissRequest, modifier, icon, primaryActionLabel, onPrimaryAction, key)` shows `CelebrationSection` in `Android254BottomSheet`, with no header title. The celebration plays once per `key` while the sheet is shown.
- TalkBack announces the celebration's title as the sheet's pane title when the sheet opens.
- **Check:** `CelebrationSheetContentPreview` (static) and `CelebrationSheetPlaygroundPreview` (interactive: Open sheet replays it), in light and dark.

### R7. Raw values in theme
- Celebration and Celebrate toast sizes, confetti geometry, and white-on-gradient live in `theme/` (`Android254CelebrationTokens`, `BrandColors.onGradient`). Components bind to them.
- **Check:** grep the R1, R3, R5 and R6 component files for `.dp` and `Color.`: there are no matches outside imports and preview-only code. `BrandColorsTest` (or the existing theme test) asserts `onGradient` is white.

## Non-Functional Requirements

- **NF1. No recomposition per frame:** running celebrations read their playback only in the draw phase, and draw code allocates nothing per frame (no per-frame windows, brushes or lookups). Checked by code review.
- **NF2. Accessibility:** decorative visuals have no semantics. The celebration title is a heading and the sheet's pane title. The close button has a content description and a 48dp target. Text previews cover 200%. Checked in previews and by review.
- **NF3. Common code:** everything is in common code. `./kotlin build` must compile iOS (maintainer, on a Mac with Xcode).
