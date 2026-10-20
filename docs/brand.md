# Android254 brand guidelines

How the Android254 name, logo, colour and type are used across the app, the web and meetup posters. Logo decision, 19 Oct 2026: we keep the current mark, the Kotlin-gradient K on a rounded tile. `AppLogo` on the Components page of the Figma file is the only source. Use an instance and never redraw it.

## The mark

<img src="assets/brand/logo-tile.png" alt="The Android254 logo tile: the Kotlin K on a dark rounded square" width="120">

The official Kotlin K on a rounded tile. Android254 is a Kotlin User Group, so the K is ours to use.

| Part | Specification |
| --- | --- |
| Component | `AppLogo` (Components page). Always an instance; scale it proportionally, never resize one side. |
| Tile | `Surface/inverseSurface`, 8dp corner radius at 36dp (22% of the tile). |
| Mark | 20dp at 36dp (56% of the tile). Official Kotlin gradient, radial from the top-right corner: `#E44857` → `#C711E1` → `#7F52FF`. |
| Clear space | At least ¼ of the tile width on every side: 9dp at 36dp, 30dp at 120dp. |
| Minimum | 24dp visible in UI. When it's tappable, pad the hit area to 48dp (the visible tile stays 36dp). |
| Accessibility | Decorative next to the wordmark: merge the lockup into one node, `contentDescription = null` on the tile. On its own, label it "Android254". When tappable, describe the action ("Android254, home"). |

In code: `AppLogo` in `core/ui`.

[Figma: The mark](https://www.figma.com/design/DsYW3jrxkn1IyYGIQKwstT/Android254?node-id=2017-110)

## Lockup and sizes

The tile sits left of the wordmark with a 12dp gap at 36dp. The wordmark is "Android254" in Space Grotesk Bold (Title/Large), `onSurface`.

Light lockup:

<img src="assets/brand/lockup-light.png" alt="Android254 lockup for light backgrounds" width="442">

Dark lockup:

<img src="assets/brand/lockup-dark.png" alt="Android254 lockup for dark backgrounds" width="442">

| Size | Use |
| --- | --- |
| 120dp | Cover, onboarding, hero art |
| 56dp | Launcher. The system mask crops the tile (circle shown). |
| 36dp | TopAppBar |
| 24dp | Minimum |

[Figma: Lockup and sizes](https://www.figma.com/design/DsYW3jrxkn1IyYGIQKwstT/Android254?node-id=2017-142)

## Colour

The gradient belongs to the mark and to hero moments like the Cover and posters. Screens use the Material 3 colour tokens, never raw hex.

### Logo background

**`#2F3037`** (RGB 47 48 55 · neutral/neutral-20 · `Surface/inverseSurface` in Light theme)

The tile behind the K. Use it for the launcher and store icons, the adaptive icon background layer, the splash screen and print. Store and launcher art always uses `#2F3037`, never a theme colour. In the app, the TopAppBar logo follows `Surface/inverseSurface`, which turns `#E3E1EB` in Dark theme.

### Gradients

The two gradients are kept apart:

- **The mark's radial Kotlin gradient:** `#E44857`, `#C711E1`, `#7F52FF`. Only for the K itself, as `brand.kotlinMark` in code. Not for accents.
- **The accent gradient:** Kotlin purple `#7F52FF`, Orchid `#C757BC`, Coral `#FF7597`, left to right. In code: `brand.kotlinGradient`.

### Tokens

| Role | Token | Light | Dark | Use |
| --- | --- | --- | --- | --- |
| Primary | `Primary/primary` | `#6633E5` | `#CDBDFF` | Buttons, links, active states |
| Primary container | `Primary/primaryContainer` | `#E8DEFF` | `#54348A` | Chips, highlights |
| Tertiary | `Tertiary/tertiary` | `#006C47` | `#71DAA6` | Accents, badges |
| Inverse surface | `Surface/inverseSurface` | `#2F3037` | `#E3E1EB` | Logo tile |
| Background | `Surface/background` | `#FBF8FF` | `#12131A` | Screens |
| On surface | `Surface/onSurface` | `#1A1B22` | `#E3E1EB` | Text, wordmark |

### Gradient text

Only the Display-size wordmark may use gradient text, on a dark hero surface (Cover, posters). Never for body text, labels or buttons: the purple and coral stops reach 3:1 for large text but not 4.5:1 for small text.

[Figma: Colour](https://www.figma.com/design/DsYW3jrxkn1IyYGIQKwstT/Android254?node-id=2017-175)

## Typography

Three families, each with one job. Use the text styles; never set font sizes by hand.

| Family | Job | Sample |
| --- | --- | --- |
| Space Grotesk Bold | Display, Headline, Title. The wordmark, screen titles and section headings. | Events, talks, jobs and people for Kenya's Android developers. |
| Inter | Body and Label. Everything people read and tap. | Sat 14 Feb · 18:00 · iHub, Nairobi |
| JetBrains Mono | Mono/Overline, Meta and Code. Eyebrows, dates, times, code snippets. | ANDROID · KOTLIN · KENYA |

[Figma: Typography](https://www.figma.com/design/DsYW3jrxkn1IyYGIQKwstT/Android254?node-id=2017-223)

## Name

One word, capital A, no space. Kotlin Kenya is a co-host, not the app's name.

**Do**

- Write "Android254", for example "Android254 × Kotlin Kenya meetup" (co-host credit in meetup and Call for Speakers copy).
- Use the tagline ANDROID · KOTLIN · KENYA.
- Use names such as "Android254 Dispatch" (newsletter), "android254.dev" and "#Android254".

**Don't**

- Write "Android 254", "android254", "ANDROID254" or "A254".
- Call the app "The Kotlin Kenya app".
- Put Kotlin Kenya in identity spots: the Cover, the wordmark, the drawer or the footers.
- Imply that JetBrains or Google make or run the app. They support the community.

[Figma: Name](https://www.figma.com/design/DsYW3jrxkn1IyYGIQKwstT/Android254?node-id=2017-247)

## Misuse

The mark only works as drawn. Don't:

- Stretch or squash it.
- Rotate it.
- Recolour the tile or the mark.
- Drop the tile.
- Add shadows or outlines.
- Put it on busy backdrops.

Wherever it sits, the tile needs 3:1 contrast against the surrounding surface.

[Figma: Misuse](https://www.figma.com/design/DsYW3jrxkn1IyYGIQKwstT/Android254?node-id=2017-267)

## Affiliation

The K is the Kotlin logo (JetBrains). Android is a Google trademark. Both affiliations are real: use them, but credit them accurately.

- Android254 is a Kotlin User Group sponsored by JetBrains, and part of Google's developer community programmes. Say so plainly, for example "A Kotlin User Group, supported by JetBrains and Google".
- Use the K exactly as JetBrains ships it: official shape and gradient, no edits. Follow the Kotlin brand guidelines on kotlinlang.org.
- Name sponsors as supporters. Don't suggest that JetBrains or Google make or run the Android254 app.
- Use "Kotlin" and "Android" as plain descriptive words, as in the tagline. Don't merge them into a new logo.
- Export SVG and PNG from the `AppLogo` component. Don't keep separate copies.

[Figma: Affiliation](https://www.figma.com/design/DsYW3jrxkn1IyYGIQKwstT/Android254?node-id=2017-325)

## Assets

The brand images live in `docs/assets/brand/`:

- `cover.png`: the repository cover (1920×960).
- `logo-tile.png`: the logo tile (240×240).
- `lockup-light.png` and `lockup-dark.png`: the wordmark lockups (884×124).
- `feature-graphic.jpg`: the Play Store feature graphic (1024×500).
- `share-image.jpg`: the link-preview image for android254.dev (1200×630).

For the store set (app icons, adaptive icon layers, phone, tablet and foldable screenshots), see the Figma frame "Store & brand assets": https://www.figma.com/design/DsYW3jrxkn1IyYGIQKwstT/Android254?node-id=2033-1206

[Figma: Store and brand assets](https://www.figma.com/design/DsYW3jrxkn1IyYGIQKwstT/Android254?node-id=2033-1206)
