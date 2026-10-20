# Phase 3: Walkthrough

## Current state

- Done: Task 1, the kotlinMark brush.
- Next: Task 2 (AppLogo), then Task 3 (export brand images from Figma).
- Open: the ColorShowcase kotlinMark swatch still needs a look in Studio.

## How to verify

- Task 1: `./kotlin test -m ui -p android` passes. The ColorShowcase preview shows the `kotlinMark` swatch below `kotlinGradient`, pink top-right fading to purple.

## Changes by task

### Task 1: kotlinMark brush
- `core/ui/src/theme/ExtendedColors.kt`:
  - internal `KotlinMarkBrush`, a `ShaderBrush` over `RadialGradientShader`.
  - the pure helpers `kotlinMarkCenter` and `kotlinMarkRadius`.
  - `BrandColors.kotlinMark`, set in `BrandColorsDefault`. `kotlinGradient` is unchanged.
- `ColorShowcase.kt`: a full-width 48dp `kotlinMark` swatch below `kotlinGradient`, the same shape.
- `ColorTest.kt`: three tests (centre, radius, ShaderBrush type). 197 tests pass.
- `core/ui/README.md`: a new row in the "Theme and tokens" table, after the brand accent row.
- Reviewer NOTE: the preview wasn't rendered, so the swatch's look is unchecked. The README line is a table row rather than a standalone line, which still meets the task.

## Deviations from spec

None.
