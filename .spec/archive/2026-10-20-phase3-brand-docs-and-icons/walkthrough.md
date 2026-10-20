# Phase 3: Walkthrough

## Current state

- Shipped (PR #156, CI green), all 8 tasks:
  - `brand.kotlinMark` and `AppLogo` in `core/ui`.
  - brand images in `docs/assets/brand/`, `docs/brand.md`, the README brand pass, and `docs/decisions.md` (logo decision closed).
  - the Android adaptive launcher icon and the iOS app icon.
- Archived without a phase review.
- Deferred: store screenshots and `assets/store/`, `AppLogo` on a screen (Home feature), the splash screen, iOS dark and tinted icons, the web favicon, and meetup poster and sponsor logo rules.
- Open: in Studio, look at the `kotlinMark` swatch, the `AppLogo` preview next to Figma `280:1130`, and the `ic_launcher.xml` preview.
- Figma exports: use `download_assets` and `curl -f -L` the `www.figma.com/api/mcp/asset/…` URL. A HEAD request to the figma.com homepage times out even when downloads work.

## How to verify

- Whole phase: `scripts/lint.sh`, `./kotlin test -m ui -p android` and `./kotlin build -m androidApp -p android` pass (CI on PR #156). The checks for each task follow.

- Task 1: `./kotlin test -m ui -p android` passes. The ColorShowcase preview shows the `kotlinMark` swatch below `kotlinGradient`, pink top-right fading to purple.
- Task 2: `./kotlin test -m ui -p android` passes (`AppLogoTest`). In the AppLogo preview, light theme is a dark tile and dark theme a light tile, the K's pink corner is top-right, and the 24, 36, 56 and 120dp sizes match Figma `280:1130`.
- Task 3: `sips -g pixelWidth -g pixelHeight docs/assets/brand/*` gives 1920×960, 240×240, 884×124 (×2), 1024×500 and 1200×630. `ls -la docs/assets/brand/` lists six files, each under 1 MB.
- Task 4: `grep -c '^## ' docs/brand.md` prints 8. The mark gradient (`#E44857`, `#C711E1`, `#7F52FF`) and the accent gradient (`#7F52FF`, `#C757BC`, `#FF7597`) match `ExtendedColors.kt`, and every section ends with a Figma link.
- Task 5: `grep -n "candidates\|Kotlin Kenya app\|254 monogram" README.md` finds nothing. In a Markdown preview the cover renders first and the ToC "Brand" link jumps to the section.
- Task 6: `grep -rn "candidates A\|can't ship" README.md CONTRIBUTING.md docs/` finds nothing. The links to `docs/brand.md` and `docs/decisions.md` in CONTRIBUTING.md and the roadmap resolve.
- Task 7: `./kotlin build -m androidApp -p android` passes and `grep -rn "3DDC84\|a4c639" androidApp/res` finds nothing. `mipmap-xxxhdpi/ic_launcher.png` shows the gradient K on `#2F3037`. In Android Studio, the `mipmap-anydpi-v26/ic_launcher.xml` preview shows the gradient K on the dark tile, and the monochrome layer shows the K in white.
- Task 8: `sips -g pixelWidth -g pixelHeight -g hasAlpha iosApp/src/Assets.xcassets/AppIcon.appiconset/app-icon-1024.png` prints 1024, 1024 and `hasAlpha: no`. The image is the square gradient K on `#2F3037`, with no rounded corners.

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
- After the PR: CI Lint (detekt `MatchingDeclarationName`) failed on `AppLogo.kt`. `AppLogoMetrics` and `appLogoMetrics()` moved unchanged to `core/ui/src/components/AppLogoMetrics.kt`.

### Task 3: Export brand images from Figma
- `docs/assets/brand/` (new): `cover.png`, `logo-tile.png`, `lockup-light.png` and `lockup-dark.png` (PNG at 2×), plus `feature-graphic.jpg` and `share-image.jpg` (2× PNG converted to JPEG at quality 85 with sips).
- No file needed recompressing. The largest is `cover.png` at 991,401 bytes.
- Reviewer NOTE: `cover.png` is only about 8 KB under the 1 MB limit.

### Task 4: Write docs/brand.md
- `docs/brand.md` (new): an intro and eight sections, from The mark to Assets. Each section ends with its Figma link, and Assets also links the store frame `2033:1206`.
- The copy was read from Figma with read-only `use_figma` scripts. The intro keeps Figma's line about the 19 Oct 2026 logo decision.
- Figma's colour swatches (Purple `#7F52FF`, Magenta `#C711E1`, Coral `#E44857`) are the mark gradient. The accent stops (`#C757BC`, `#FF7597`) aren't in the Figma text, so they come from the task and `ExtendedColors.kt`.
- The 56dp launcher size comes from the task and R4. Figma lists the launcher with no size.
- Reviewer NOTE: the reviewer didn't check the hex values against Figma. The implementer did, and the values match the code.

### Task 5: Brand pass on README.md
- `README.md`:
  - the cover image is under the title.
  - the Figma link label now reads "Android254 on Figma".
  - a `Brand` ToC entry, and a 7-line `## Brand` section before `## Design system`.
- From Open decisions, removed the App logo bullet, its A–E list and the "The chosen mark replaces `AppLogo`…" paragraph that followed them.
- The gradient bullet ("never behind the mark or text") follows the task. It is consistent with brand.md, whose Display wordmark exception is gradient text, not a gradient behind text.
- Reviewer NOTE: the Brand section doesn't say the K uses the Kotlin gradient. That's fine for a summary.

### Task 6: Close the logo decision across docs
- `docs/decisions.md` (new): the `2026-10-19 · App logo` entry, as Decision / Why / Tradeoff, with the five candidates not picked and a link to `brand.md`.
  - Why: Android254 is a Kotlin User Group, and `AppLogo` already exists.
  - Tradeoff: the K stays the official shape and gradient and follows the Kotlin brand guidelines.
  - The task gave no Why or Tradeoff text, so both are drawn only from brand.md's Affiliation section.
- `docs/architecture.md`: removed the App logo open question and added the `AppLogo` tile Decisions bullet.
- `docs/roadmap.md`: the App logo row is marked decided 2026-10-19, with "Needed by: Done", and the Dec 15 timeline line no longer lists the logo.
- `CONTRIBUTING.md`: rows for `docs/brand.md` and `docs/decisions.md`, and the Figma row now points to the Cover page (`50-234`).
- The first review failed because the first draft's Why and Tradeoff included claims that aren't in brand.md (a "strongest mark" review, and a JetBrains-objection fallback). The fix round removed them and passed.
- Reviewer NOTE: the Candidates line is taken from the task and can't be checked against the old README list, which is gone.

### Task 7: Android adaptive launcher icon
- `ic_launcher_background.xml`: a 108dp vector filled `#FF2F3037`.
- `drawable-v24/ic_launcher_foreground.xml`: the K path from the task, filled with an `aapt:attr` radial gradient (`#E44857`, `#C711E1`, `#7F52FF`).
- `drawable/ic_launcher_monochrome.xml` (new): the same path in white, referenced as `<monochrome>` in both `mipmap-anydpi-v26` files.
- Legacy `ic_launcher.png` and `ic_launcher_round.png`, mdpi to xxxhdpi (48–192px): resized with sips from the store icon `2033:1216`, exported at 1×. The round files use the same square art.
- The foreground path and gradient come from the task text and weren't re-exported from `2033:1223`.
- The legacy PNGs keep the store export's alpha channel. Only Task 8 asks for it to be stripped.
- Reviewer NOTE: the user still needs to look at the `ic_launcher.xml` preview in Android Studio.

### Task 8: iOS app icon
- `app-icon-1024.png`: the store icon `2033:1216` exported at 2× (1024×1024). The alpha channel was stripped by converting to JPEG at quality 100 and back to PNG. `Contents.json` is unchanged.
- No iOS build was run, because there's no Xcode on this machine.
- Reviewer NOTE: the background was checked by eye, not by sampling pixels for `#2F3037`.

## Deviations from spec

None.
