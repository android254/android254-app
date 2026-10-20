# Phase 3: Brand docs, logo and icons

## Goal

The organisers agreed the brand identity on 2026-10-19: the Kotlin-gradient K on a `#2F3037` tile, the Android254 name rules, and the colour, type and affiliation notes. It lives in Figma (Cover page: "Brand guidelines — Android254" and "Store & brand assets — Android254"). This phase brings it into the repo:
- the `AppLogo` component in `core/ui`;
- the guidelines and featured covers in the README and docs, with the "app logo" open decision closed;
- the real launcher icon on both apps, in place of the template icons.

## What This Phase Delivers

- `core/ui`:
  - a `kotlinMark` brush: the official Kotlin radial gradient the K uses.
  - an `AppLogo` composable that matches the Figma component `280:1130`, with previews, tests and a README entry.
- Brand images under `docs/assets/brand/`: the README cover, the logo tile, the light and dark lockups, the Play feature graphic and the link-preview share image, all exported from Figma.
- `docs/brand.md`: the brand guidelines (mark, lockups and sizes, colour, type, name, misuse, affiliation) with images.
- `README.md`: the cover as a hero, the Figma link label renamed to follow the name rules, a Brand section linking `docs/brand.md`, and the app logo removed from "Open decisions".
- `docs/decisions.md` (new) records the logo decision. `CONTRIBUTING.md`, `docs/architecture.md` and `docs/roadmap.md` stop treating it as open.
- Android launcher icon: an adaptive icon (`#2F3037` background, gradient K foreground, monochrome layer) and new legacy PNGs.
- iOS app icon: the 1024×1024 App Store icon from Figma, flattened, with no alpha.

## Out of Scope

- The store screenshots (5 phone, 4 tablet, 1 foldable) and the full `assets/store/` set. These stay in Figma until store submission.
- Placing `AppLogo` in a TopAppBar or on any screen. That happens with the Home feature.
- Splash screen, the iOS dark and tinted icon variants, and the web companion's favicon.
- Meetup poster and sponsor logo rules.

## Success Criteria

- `./kotlin test -m ui -p android` passes, including the new AppLogo tests. The AppLogo preview matches Figma `280:1130` at 24, 36, 56 and 120dp, in light and dark.
- The README opens with the cover image, and the image loads on GitHub.
- `docs/brand.md` covers all seven sections of the Figma guidelines, and its images resolve.
- No doc calls the app logo an open decision, and none uses a name form the guidelines list under "Don't".
- `./kotlin build -m androidApp -p android` passes, and the launcher icon XML preview in Android Studio shows the K on `#2F3037`.
- The iOS `AppIcon` PNG is 1024×1024 with no alpha channel.

## Related Docs

- Figma: file `DsYW3jrxkn1IyYGIQKwstT`, Cover page `50:234` (cover `73:33`, guidelines `2017:105`, store assets `2033:1206`); Components page, AppLogo `280:1130`.
- `core/ui/README.md` (Previews, Icons, Components); `docs/requirements.md` (Design system › Colour, Identity); `docs/architecture.md` (Decisions, Open questions); `docs/roadmap.md` (Start now: admin with long lead times).
