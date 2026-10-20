# Phase 3: Design

### App logo is the Kotlin-gradient K on a dark tile
**Decision:** The app mark is the K in the official Kotlin gradient, on a `#2F3037` tile, used as a community mark under JetBrains' Kotlin brand guidelines. Candidates A–E are dropped. Figma records it as decided on 2026-10-19.
**Why:** The organisers agreed it. The Figma Brand guidelines and the AppLogo component description record it, along with the trademark notes.
**Tradeoff:** Use of the mark depends on JetBrains' community-use guidelines. Figma says to check with JetBrains before the mark goes on merchandise.

### The mark's gradient is its own token
**Decision:** Add `brand.kotlinMark`, the radial `#E44857 → #C711E1 → #7F52FF` centred on the glyph's top-right corner. Keep `brand.kotlinGradient` (horizontal `#7F52FF → #C757BC → #FF7597`) for accents.
**Why:** Figma fills the K glyph with the official Kotlin radial gradient, not the accent gradient. Reusing the accent brush would recolour the mark, which the misuse rules forbid.
**Tradeoff:** Two brand gradients to explain. `docs/brand.md` and the KDoc say which is for what.

### In-app tile follows inverseSurface; store art is fixed
**Decision:** `AppLogo`'s tile is `colorScheme.inverseSurface` (`#2F3037` in light, `#E3E1EB` in dark). Launcher, store and splash art always use `#2F3037`.
**Why:** The Figma AppLogo binds the tile to `Surface/inverseSurface`, and the guidelines' Colour section says so. This replaces the README's "fixed dark tile in both themes".
**Tradeoff:** In dark theme the in-app logo looks different from the launcher icon.

### Commit only the images the docs use
**Decision:** Only the cover, logo tile, lockups, feature graphic and share image go in the repo, under `docs/assets/brand/`. The store screenshots stay in Figma.
**Why:** The README and brand doc need these images to render on GitHub. The screenshots change with every screen change and are only needed at store submission.
**Tradeoff:** Figma says the store set "also lives in the repo at `assets/store/`". That's not true until a release phase adds it.

### Launcher layers are vectors written from Figma's SVG export
**Decision:** The adaptive foreground, background and monochrome layers are vector drawables, taken from the Figma SVG exports of `2033:1223`, `2033:1226` and `2033:1227`. The foreground keeps the radial gradient as an `aapt:attr` gradient. PNGs are used only for the legacy mipmaps and iOS.
**Why:** Vectors stay sharp at every density and mask, and the SVG gives the exact path and gradient.
**Tradeoff:** Legacy PNGs are rasterised from Figma screenshots with `sips`, the only image tool on this machine.
