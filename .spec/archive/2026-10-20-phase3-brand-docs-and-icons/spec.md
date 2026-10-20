# Phase 3: Specification

## Requirements

### R1. Kotlin mark gradient token
- `Android254Theme.brand` exposes `kotlinMark: Brush`: the official Kotlin radial gradient that the K glyph uses in Figma. The stops are `#E44857` at 0, `#C711E1` at 0.504 and `#7F52FF` at 1. It's centred on the top-right corner of whatever it fills, and its radius equals the filled width.
- It's the same in both themes. The existing `kotlinGradient` (horizontal, for accents) doesn't change.
- **Check:** `ColorShowcase` shows a `kotlinMark` swatch next to `kotlinGradient`, with the pink in the top-right and the purple toward the bottom-left.

### R2. AppLogo component
- `AppLogo` draws the Figma component `280:1130`:
  - a square tile filled with `colorScheme.inverseSurface`, with a corner radius of 8/36 of the size;
  - the K glyph (`Android254Icons` brand Kotlin) in an icon box 20/36 of the size, centred and filled with `kotlinMark`.
- The size defaults to 36dp (TopAppBar), and sizes below 24dp are drawn at 24dp.
- It's decorative by default (`contentDescription = null`). When it stands alone, the caller passes `"Android254"`.
- It follows `inverseSurface` in the app, so the tile turns `#E3E1EB` in dark theme. The fixed `#2F3037` is only for launcher and store art.
- `core/ui/README.md` documents it under Components.
- **Check:** `./kotlin test -m ui -p android` passes the AppLogo metrics tests. The AppLogo preview shows 24, 36, 56 and 120dp, in light and dark, matching Figma `280:1130`.

### R3. Brand images in the repo
- `docs/assets/brand/` holds images exported from the Figma Cover page at 2×:
  - `cover.png`: the frame `73:33`, 1920×960.
  - `logo-tile.png`: the AppLogo instance `2018:56`, 240×240.
  - `lockup-light.png` and `lockup-dark.png`: the frames `2017:149` and `2017:152`, 884×124.
  - `feature-graphic.jpg`: the frame `2033:1255`, 1024×500.
  - `share-image.jpg`: the frame `2033:1267`, 1200×630.
- Each file is under 1 MB, and no other binaries are added under `docs/`.
- **Check:** `sips -g pixelWidth -g pixelHeight docs/assets/brand/*` shows the sizes above, and opening each file shows the right frame.

### R4. Brand guidelines doc
- `docs/brand.md` covers the seven sections of the Figma frame `2017:105`, in order: the mark, lockup and sizes, colour, typography, name, misuse, and affiliation. It ends with an Assets section.
- It uses Figma's copy and values:
  - the anatomy: tile, mark, clear space, the 24dp minimum, and a11y.
  - the sizes: 120, 56, 36 and 24dp.
  - the logo background, `#2F3037`.
  - both gradients: the mark's radial Kotlin gradient (R1), and the accent gradient (Kotlin purple `#7F52FF`, Orchid `#C757BC`, Coral `#FF7597`).
  - the token table and the three type families.
  - the name do's and don'ts, the six misuse rules, and the trademark notes.
- It points engineers to the `AppLogo` composable, shows `logo-tile.png` and both lockups, and links each section to its Figma node.
- **Check:** in a Markdown preview, all the headings are there, the images render, and the hex values match the Figma frame.

### R5. README uses the brand
- `README.md` opens with `docs/assets/brand/cover.png`, with alt text, directly under the title.
- The Figma link label follows the name rules. It doesn't say "Kotlin Kenya app".
- A new "Brand" section sits in the table of contents, before "Design system". In a few lines it sums up the mark, the name rule and the gradient rule, shows the light lockup, and links to `docs/brand.md` and the feature graphic.
- "Open decisions" no longer lists the app logo or the candidates A–E.
- **Check:** in a Markdown preview, the cover shows first and the ToC "Brand" link works. `grep -n "candidates\|Kotlin Kenya app" README.md` finds nothing.

### R6. Logo decision closed across docs
- `docs/decisions.md` exists, with an entry dated 2026-10-19:
  - the decision: the app logo is the Kotlin-gradient K on a `#2F3037` tile, used as a community mark under JetBrains' Kotlin brand guidelines.
  - the candidates that weren't picked.
  - a link to `docs/brand.md`.
- `docs/architecture.md` drops the logo from "Open questions" and adds a Decisions bullet: in-app the tile follows `inverseSurface`, while store and launcher art is fixed at `#2F3037`.
- `docs/roadmap.md` marks the logo admin item done.
- `CONTRIBUTING.md`'s doc table lists `docs/brand.md` and `docs/decisions.md`.
- **Check:** `grep -rn "candidates A\|can't ship" README.md CONTRIBUTING.md docs/` finds nothing, and both new docs are linked from `CONTRIBUTING.md`.

### R7. Android launcher icon
- The adaptive icon has three layers, matching the Figma exports `2033:1226`, `2033:1223` and `2033:1227`:
  - background: solid `#2F3037`.
  - foreground: the K, 44dp at 32..76 on the 108dp canvas, filled with the radial gradient from R1. It stays inside the 66dp safe zone.
  - monochrome: the same K in a single colour.
- Both `ic_launcher` and `ic_launcher_round` use these layers. The legacy `mipmap-*dpi` PNGs show the same art, and no Android-robot template art is left.
- **Check:** `./kotlin build -m androidApp -p android` passes. `grep -rn "3DDC84\|a4c639" androidApp/res` finds nothing. The Android Studio preview of `mipmap-anydpi-v26/ic_launcher.xml` shows the gradient K on `#2F3037`.

### R8. iOS app icon
- `iosApp/src/Assets.xcassets/AppIcon.appiconset/app-icon-1024.png` is the Figma store icon `2033:1216` at 2×: 1024×1024, square, full-bleed `#2F3037`, with no rounded corners and no alpha.
- `Contents.json` doesn't change.
- **Check:** `sips -g pixelWidth -g pixelHeight -g hasAlpha` on the file prints 1024, 1024 and `no`.

## Non-Functional Requirements

- **NF1. Figma is the source:** every value, line of copy and image comes from the Figma file. Where Figma and the existing docs differ, Figma wins, and the walkthrough records the difference.
- **NF2. Docs style:** the docs match the README's voice: short sentences, tables for values, and no marketing copy beyond what Figma says.
- **NF3. No emulator:** nothing boots an emulator or runs `./kotlin run` or `adb`. The icons are checked by build, Studio preview and `sips`.
- **NF4. core/ui rules:** AppLogo follows `.claude/rules/android-ui.md` and `docs/preferences.md`. That means previews at the bottom of the file through `ComponentPreviewWrapper` and `@Android254ComponentPreviews`, `kotlin.test` tests that assert results, and a `core/ui/README.md` update in the same commit.
