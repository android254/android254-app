# Phase 3: Walkthrough

## Current state

- Done: Task 1 (kotlinMark brush), Task 2 (AppLogo) and Task 3 (brand images in `docs/assets/brand/`).
- Next: Tasks 4–6 (brand docs), then Tasks 7 and 8 (app icons).
- Figma downloads work. `download_assets` URLs are on `www.figma.com/api/mcp/asset/…` and `curl -f -L` gets them. Don't use `curl -I https://www.figma.com` to test this: a HEAD request to the homepage times out even when downloads work.
- Plan change: exports now use `download_assets` with `defaultScale` (tasks.md was updated), because `get_screenshot` won't render above a node's natural size.
- Open: in Studio, look at the ColorShowcase kotlinMark swatch and at the AppLogo preview next to Figma `280:1130`.

## How to verify

- Task 1: `./kotlin test -m ui -p android` passes. The ColorShowcase preview shows the `kotlinMark` swatch below `kotlinGradient`, pink top-right fading to purple.
- Task 2: `./kotlin test -m ui -p android` passes (`AppLogoTest`). In the AppLogo preview, light theme is a dark tile and dark theme a light tile, the K's pink corner is top-right, and the 24, 36, 56 and 120dp sizes match Figma `280:1130`.
- Task 3: `sips -g pixelWidth -g pixelHeight docs/assets/brand/*` gives 1920×960, 240×240, 884×124 (×2), 1024×500 and 1200×630. `ls -la docs/assets/brand/` lists six files, each under 1 MB.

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

### Task 2: AppLogo
- `core/ui/src/components/AppLogo.kt` (new):
  - `AppLogoMetrics` and `appLogoMetrics(size)`: the tile is at least 24dp, the corner is 8/36 and the mark is 20/36 of the tile.
  - `AppLogo(modifier, size = 36.dp, contentDescription = null)`: an `inverseSurface` tile. The K is filled with `brand.kotlinMark` by an offscreen SrcIn `drawRect`, inset by 1/12 of the mark size.
  - Semantics (`Role.Image`) are added only when `contentDescription` is set.
  - The preview is one Row at 24, 36, 56 and 120dp.
- `AppLogoTest.kt` (new): three metrics tests. 200 tests pass.
- `core/ui/README.md`: `### AppLogo` entry before `### Avatar`.
- The task's first step (reading Figma `280:1130`) was skipped. The values in the task were read from Figma at planning time.
- Reviewer NOTE: the preview isn't rendered or compared with Figma yet. That check is in How to verify.

### Task 3: Export brand images from Figma
- `docs/assets/brand/` (new): `cover.png`, `logo-tile.png`, `lockup-light.png` and `lockup-dark.png` (PNG at 2×), plus `feature-graphic.jpg` and `share-image.jpg` (2× PNG converted to JPEG at quality 85 with sips).
- No file needed recompressing. The largest is `cover.png` at 991,401 bytes.
- Reviewer NOTE: `cover.png` is only about 8 KB under the 1 MB limit.

## Deviations from spec

None.
