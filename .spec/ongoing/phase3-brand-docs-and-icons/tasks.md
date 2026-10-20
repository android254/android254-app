# Phase 3: Tasks

```
1. kotlinMark brush (core/ui theme)
   ├─> 2. AppLogo (core/ui)
   │     └─> 4. docs/brand.md ──> 5. README brand pass ──> 6. Close the logo decision
   └─> 7. Android adaptive launcher icon
3. Export brand images from Figma
   ├─> 4.
   └─> 8. iOS app icon
```

All Figma nodes are in the file `DsYW3jrxkn1IyYGIQKwstT`. To export a node, load `mcp__claude_ai_Figma__download_assets` with ToolSearch and call it with `nodeId`, `defaultFormat: "png"` and `defaultScale` (2 for 2×; `get_screenshot` won't render above a node's natural size). Then run `curl -f -L -o <file> "<export.url>"` straight away, because the URL is short-lived. The sandbox allows `figma.com` and `www.figma.com` through `.claude/settings.local.json`. If curl still times out, stop and report it as blocked. Don't bypass the sandbox. To get SVG or exact values, load the `figma:figma-use` skill and run a **read-only** `use_figma` script (for example `await node.exportAsync({ format: 'SVG_STRING' })`). Never change the Figma file. Don't boot an emulator or run `./kotlin run` or `adb` (NF3).

---

### Task 1: kotlinMark brush
**Serves:** R1, NF4
**Files:** `core/ui/src/theme/ExtendedColors.kt`, `core/ui/src/theme/ColorShowcase.kt`, `core/ui/test/theme/ColorTest.kt`, `core/ui/README.md`

- [x] In `ExtendedColors.kt`, add `KotlinMarkBrush`, an internal `ShaderBrush` subclass. Its `createShader(size)` returns `RadialGradientShader(center = kotlinMarkCenter(size), radius = kotlinMarkRadius(size), colors = [#E44857, #C711E1, #7F52FF], colorStops = [0f, 0.504f, 1f])`. Add the internal pure helpers `kotlinMarkCenter(size: Size): Offset = Offset(size.width, 0f)` and `kotlinMarkRadius(size: Size): Float = size.width`. Add a KDoc comment that cites Figma ("Icon/brand/kotlin glyph fill, official Kotlin radial gradient; for the K mark only, not for accents").
- [x] Add `val kotlinMark: Brush` to `BrandColors`, and set it to `KotlinMarkBrush` in `BrandColorsDefault`. Leave `kotlinGradient` as it is.
- [x] In `ColorShowcase.kt`, add a `kotlinMark` swatch next to the existing `kotlinGradient` one, with the same shape and size.
- [x] Test in `ColorTest.kt` (kotlin.test): for `Size(100f, 40f)`, `kotlinMarkCenter` returns `Offset(100f, 0f)` and `kotlinMarkRadius` returns `100f`. Also test that `BrandColorsDefault.kotlinMark` is a `ShaderBrush`. Test names contain no commas.
- [x] In `core/ui/README.md` "Theme and tokens", add one line under the brand gradient: `kotlinMark` is the K's radial gradient, for `AppLogo` and launcher art only.
- [x] Check: `./kotlin test -m ui -p android` passes. The `ColorShowcase` preview shows the new swatch, pink in the top-right fading to purple.
- [x] Commit: `feat(core/ui): kotlinMark brand gradient`

### Task 2: AppLogo
**Serves:** R2, NF4
**Files:** `core/ui/src/components/AppLogo.kt` (new), `core/ui/test/components/AppLogoTest.kt` (new), `core/ui/README.md`
**Skill:** figma:figma-design-to-code

- [x] Read Figma `280:1130` (Components page) with `get_design_context` to confirm: a 36×36 tile, radius 8, fill `Surface/inverseSurface`, and a 20×20 `Icon/brand/kotlin` instance at (8, 8). Use it as a reference only.
- [x] Add `internal data class AppLogoMetrics(val tile: Dp, val corner: Dp, val mark: Dp)` and `internal fun appLogoMetrics(size: Dp): AppLogoMetrics`. The tile is `max(size, 24.dp)`, the corner is `tile * 8 / 36`, and the mark is `tile * 20 / 36`.
- [x] Add `@Composable fun AppLogo(modifier: Modifier = Modifier, size: Dp = 36.dp, contentDescription: String? = null)`:
  - a `Box` of `metrics.tile` with `background(MaterialTheme.colorScheme.inverseSurface, RoundedCornerShape(metrics.corner))` and the content centred.
  - inside it, an `Image(painterResource(Android254Icons.BrandKotlin))` of `metrics.mark`, with `Modifier.graphicsLayer(compositingStrategy = CompositingStrategy.Offscreen).drawWithContent { drawContent(); inset(size.width / 12f) { drawRect(Android254Theme.brand.kotlinMark, blendMode = BlendMode.SrcIn) } }`. The glyph spans 2..22 of its 24 viewport, so the gradient is fitted to the glyph, as it is in Figma.
  - semantics: when `contentDescription` is null the logo is decorative and has no semantics node. Otherwise it gets `contentDescription` and `Role.Image`.
  - KDoc: 36dp in the TopAppBar, 120dp for hero art, 24dp minimum; decorative next to the "Android254" wordmark; pass `"Android254"` when it stands alone.
- [x] Test in `AppLogoTest.kt` (kotlin.test, results only):
  - `appLogoMetrics(36.dp)` is (36, 8, 20).
  - `appLogoMetrics(120.dp)` is (120, 26.67, 66.67) within 0.01.
  - `appLogoMetrics(12.dp)` and `appLogoMetrics(24.dp)` both give a 24dp tile.
- [x] Add the preview at the bottom of the file: `@Android254ComponentPreviews` with `ComponentPreviewWrapper`, and a `Row` of `AppLogo` at 24, 36, 56 and 120dp. Then add a `### AppLogo` entry to the Components section of `core/ui/README.md`, before `### Avatar`, in the same format as `### StatusBadge` (use when, don't use when, signature, notes, example). Note that the tile follows `inverseSurface` in the app, and that launcher and store art is fixed at `#2F3037`.
- [x] Check: `./kotlin test -m ui -p android` passes. In the AppLogo preview, light theme is a dark tile and dark theme a light tile, the K's pink corner is top-right, and the logo matches `get_screenshot` of `280:1130`.
- [x] Commit: `feat(core/ui): AppLogo`

### Task 3: Export brand images from Figma
**Serves:** R3
**Files:** `docs/assets/brand/`

- [x] Export these PNGs to `docs/assets/brand/` with `download_assets` at `defaultScale: 2`:
  - `cover.png` from `73:33` (1920×960).
  - `logo-tile.png` from `2018:56` (240×240).
  - `lockup-light.png` from `2017:149` (884×124).
  - `lockup-dark.png` from `2017:152` (884×124).
- [x] Export `2033:1255` (1024×500) and `2033:1267` (1200×630) as PNG at `defaultScale: 2` to the scratchpad. Convert them with `sips -s format jpeg -s formatOptions 85 <in> --out docs/assets/brand/feature-graphic.jpg` and `.../share-image.jpg`.
- [x] Run `sips -g pixelWidth -g pixelHeight docs/assets/brand/*` and confirm the sizes in R3. Any PNG over 1 MB gets compressed with `sips -s formatOptions 80` and stays a PNG.
- [x] Check: `ls -la docs/assets/brand/` lists six files, each under 1 MB. Open each with the Read tool and confirm it shows the right frame.
- [x] Commit: `docs: add brand images exported from Figma`

### Task 4: Write docs/brand.md
**Serves:** R4
**Files:** `docs/brand.md`
**Skill:** figma:figma-use

- [ ] Read the guidelines copy from `2017:105` with a read-only `use_figma` script that returns every TEXT node's `characters` in order, one call per section if needed: `2017:106`, `2017:110`, `2017:142`, `2017:175`, `2017:223`, `2017:247`, `2017:267` and `2017:325`.
- [ ] Create `docs/brand.md`. Start with an intro paragraph (from `2017:109`), then these headings in order: `## The mark`, `## Lockup and sizes`, `## Colour`, `## Typography`, `## Name`, `## Misuse`, `## Affiliation`, `## Assets`.
- [ ] Fill each section:
  - **The mark:** `logo-tile.png` at 120px wide, the anatomy rows (component, tile, mark, clear space, minimum, a11y) as a two-column table, and the line "In code: `AppLogo` in `core/ui`".
  - **Lockup and sizes:** both lockup images, and a table of 120dp, launcher 56dp, 36dp and 24dp with their uses.
  - **Colour:** the logo background `#2F3037` text. Then the two gradients, kept apart: the mark's radial Kotlin gradient (`#E44857`, `#C711E1`, `#7F52FF`; K only, `brand.kotlinMark`), and the accent gradient (Kotlin purple `#7F52FF`, Orchid `#C757BC`, Coral `#FF7597`; `brand.kotlinGradient`). Then the six-token table (role, token, light, dark, use) and the gradient-text rule.
  - **Typography:** a table of the three families and their jobs.
  - **Name:** Do and Don't lists.
  - **Misuse:** the six rules.
  - **Affiliation:** the five trademark notes.
  - **Assets:** list `docs/assets/brand/` and the Figma "Store & brand assets" frame `2033:1206` for the store set.
- [ ] End each section with its Figma link: `https://www.figma.com/design/DsYW3jrxkn1IyYGIQKwstT/Android254?node-id=<id, with - for :>`.
- [ ] Check: `grep -c '^## ' docs/brand.md` prints 8, and every hex value matches the Figma text you read.
- [ ] Commit: `docs: add brand guidelines`

### Task 5: Brand pass on README.md
**Serves:** R5
**Files:** `README.md`

- [ ] Directly under `# Android254`, insert `![Android254: events, talks, jobs and people for Kenya's Android and Kotlin developers](docs/assets/brand/cover.png)`.
- [ ] Change the Figma link label on line 9 from "Kotlin Kenya app on Figma" to "Android254 on Figma". Keep the URL.
- [ ] Add `## Brand` before `## Design system`, and add it to the table of contents. In 6–10 lines, cover:
  - the mark: the K on a `#2F3037` tile, 24dp minimum, `AppLogo` in code, with `docs/assets/brand/lockup-light.png`.
  - the name rule: "Android254", one word, capital A.
  - the tagline `ANDROID · KOTLIN · KENYA`.
  - the gradient rule: accents only, never behind the mark or text.
  - links to `docs/brand.md` and `docs/assets/brand/feature-graphic.jpg`.

  Take the facts only from `docs/brand.md`.
- [ ] In `## Open decisions`, delete the "App logo" bullet and its A–E sub-list. Keep the other bullets.
- [ ] Check: `grep -n "candidates\|Kotlin Kenya app\|254 monogram" README.md` finds nothing. In a Markdown preview the cover renders first and the ToC "Brand" link jumps to the section.
- [ ] Commit: `docs: add the cover and a brand section to the README`

### Task 6: Close the logo decision across docs
**Serves:** R6
**Files:** `docs/decisions.md`, `docs/architecture.md`, `docs/roadmap.md`, `CONTRIBUTING.md`

- [ ] Create `docs/decisions.md` with the intro "Product and brand decisions, newest first." and the entry `## 2026-10-19 · App logo`, written as Decision / Why / Tradeoff:
  - Decision: the Kotlin-gradient K on a `#2F3037` tile, as a community mark under JetBrains' Kotlin brand guidelines.
  - The candidates not picked: 254 monogram, +254 dial code, Antenna, Peak and Meetup pin.
  - Link to `brand.md`.
- [ ] In `docs/architecture.md`:
  - delete the "App logo" line from "Open questions".
  - add a Decisions bullet in the file's style: "**`AppLogo`'s tile follows `inverseSurface`; launcher and store art is fixed at `#2F3037`.** Why: Figma binds the in-app tile to the theme, while store art can't follow it."
- [ ] In `docs/roadmap.md`:
  - mark the "App logo decision" row in "Start now: admin with long lead times" as done (decided 2026-10-19, see `docs/decisions.md`).
  - on the timeline line `~Dec 15  App logo, crash and analytics vendors decided`, drop "App logo, ".
- [ ] In `CONTRIBUTING.md`'s doc table:
  - add rows for `docs/brand.md` ("Logo, name, colour and type rules") and `docs/decisions.md` ("Product and brand decisions").
  - point the Figma row's link at the Cover page, `?node-id=50-234`.
- [ ] Check: `grep -rn "candidates A\|can't ship" README.md CONTRIBUTING.md docs/` finds nothing, and every link this task adds resolves to an existing file.
- [ ] Commit: `docs: record the app logo decision`

### Task 7: Android adaptive launcher icon
**Serves:** R7
**Files:** `androidApp/res/drawable/ic_launcher_background.xml`, `androidApp/res/drawable-v24/ic_launcher_foreground.xml`, `androidApp/res/drawable/ic_launcher_monochrome.xml` (new), `androidApp/res/mipmap-anydpi-v26/`, `androidApp/res/mipmap-*dpi/`

- [ ] Replace `ic_launcher_background.xml` with a 108dp vector (viewport 108) containing one path, `M0,0h108v108h-108z`, filled `#FF2F3037`.
- [ ] Replace `ic_launcher_foreground.xml` with a 108dp vector (viewport 108) containing one path, `M76.0008,76.0009H31.999V31.9991H76.0008L53.9999,54L76.0008,76.0009Z`. This path is from the Figma SVG export of `2033:1223`. Fill it through `aapt:attr` with `<gradient android:type="radial" android:centerX="76.0008" android:centerY="31.9991" android:gradientRadius="44.0018">` and the items `#FFE44857` at 0, `#FFC711E1` at 0.504494 and `#FF7F52FF` at 1.
- [ ] Add `drawable/ic_launcher_monochrome.xml`, with the same vector and path filled `#FFFFFFFF`. Add `<monochrome android:drawable="@drawable/ic_launcher_monochrome" />` to `mipmap-anydpi-v26/ic_launcher.xml` and `ic_launcher_round.xml`.
- [ ] Regenerate the legacy PNGs:
  - Export the store icon `2033:1216` with `download_assets` (PNG, `defaultScale: 1`, 512×512) to the scratchpad.
  - Write `ic_launcher.png` and `ic_launcher_round.png` with `sips -z <px> <px>` into `mipmap-mdpi` (48), `hdpi` (72), `xhdpi` (96), `xxhdpi` (144) and `xxxhdpi` (192).

  Legacy icons only show below API 26, so the round file uses the same square art.
- [ ] Check: `./kotlin build -m androidApp -p android` passes, and `grep -rn "3DDC84\|a4c639" androidApp/res` finds nothing. Open `mipmap-xxxhdpi/ic_launcher.png` with the Read tool and confirm the gradient K is on `#2F3037`. Ask the user to look at the `ic_launcher.xml` preview in Android Studio.
- [ ] Commit: `feat(androidApp): Android254 launcher icon`

### Task 8: iOS app icon
**Serves:** R8
**Files:** `iosApp/src/Assets.xcassets/AppIcon.appiconset/app-icon-1024.png`

- [ ] Export the store icon `2033:1216` with `download_assets` (PNG, `defaultScale: 2`, 1024×1024) to the scratchpad.
- [ ] Strip the alpha channel by converting through JPEG: `sips -s format jpeg -s formatOptions 100 icon.png --out icon.jpg`, then `sips -s format png icon.jpg --out iosApp/src/Assets.xcassets/AppIcon.appiconset/app-icon-1024.png`. Leave `Contents.json` as it is.
- [ ] Check: `sips -g pixelWidth -g pixelHeight -g hasAlpha iosApp/src/Assets.xcassets/AppIcon.appiconset/app-icon-1024.png` prints 1024, 1024 and `hasAlpha: no`. Open the file with the Read tool and confirm it's the square K on `#2F3037` with no rounded corners. Don't build iOS (there's no Xcode on this machine).
- [ ] Commit: `feat(iosApp): Android254 app icon`
