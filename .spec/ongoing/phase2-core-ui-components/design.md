# Phase 2: Design

### Figma before code
**Decision:** Every component task starts by reading the component in Figma (file key `DsYW3jrxkn1IyYGIQKwstT`; sections: Icons `72:234`, Actions `72:241`, Indicators & identity `72:248`, Lists & inputs `72:262`, Cards `72:269`, Feedback & overlays `72:276`). If Figma's variants, slots or states can't be expressed by the task's planned API, the implementer stops and reports a Figma-versus-task table before writing code. Purely visual details (colour, type, spacing, radius) follow Figma without asking.
**Why:** In phase 1, StateMessage, InlineNote and Toast all differed from the plan. Two were caught only after building.
**Tradeoff:** More stops for decisions, but less rework.

### Variants use the phase 1 overload pattern
**Decision:** When Figma defines variants, a component gets a typed overload (a style, tone or type enum) on top of a styled base overload. Style-to-colour mapping lives in pure functions that are unit-tested. See `docs/architecture.md` → Decisions.
**Why:** It matches StateMessage and Toast, so screens name a variant and get Figma's styling.
**Tradeoff:** More API surface per component.

### Images and QR codes come from the caller
**Decision:** Avatar, EventCard, SponsorRow, TicketCard and similar components take a `Painter?` or a `@Composable` slot for images and QR codes. `core/ui` doesn't depend on Coil or a QR library.
**Why:** The module rules put image loading and QR generation in `core/platform`, and features can't reach `core/platform` from `core/ui`.
**Tradeoff:** Callers wire up the painter. Previews use Figma's placeholder media (`09 — Placeholder media`) or the initials fallback.

### Icons come from Figma, not material-icons
**Decision:** Import the Figma icon set as vector resources in `core/ui` and expose it through `Android254Icons`. `material-icons-core` stays only where Figma uses Material Symbols that are already in it, and is removed if nothing uses it.
**Why:** icons-core lacks glyphs Figma uses (`event`, `error`, the brand icons). Phase 1 needed stand-ins for them.
**Tradeoff:** The icon set is maintained by hand when Figma adds icons.

### A reduce-motion signal in core/ui
**Decision:** `expect fun rememberReduceMotion(): Boolean`, provided as `LocalReduceMotion`, with the platform value by default and overridable in previews. Android reads `Settings.Global.ANIMATOR_DURATION_SCALE`; iOS reads `UIAccessibility.isReduceMotionEnabled`.
**Why:** Figma specifies reduce-motion alternatives for Skeleton, confetti and the sponsor marquee. Common Compose has no API for it.
**Tradeoff:** A small `expect`/`actual` in `core/ui`, which the NF4 exception covers.

### Phase 2 is stacked on phase 1
**Decision:** Work happens on the `phase2-core-ui-components` branch, created from `phase1-core-ui-foundations`. Its PR targets phase 1's branch until PR #152 merges, then `main`.
**Why:** This phase builds on phase 1's code, and phase 1 isn't merged yet. The user chose this on 2026-10-18.
**Tradeoff:** Changes to phase 1 during its review need rebasing into this branch.

### Celebrations move to a ramble (2026-10-20)
**Decision:** Defer Task 16 (CelebrationMedallion and confetti) and Task 17 (CelebrationSection and the Celebrate toast badge) to a ramble that explores `drawBehind` and Compose animations, and drop R8. Task 18 keeps the toast motion (spring drop-in, badge pop, swipe to dismiss, durations per tone) but doesn't play confetti on Celebrate. R10 now covers only Skeleton and toast motion.
**Why:** The user wants to explore drawing and animation freely before committing to a design for the celebration visuals.
**Tradeoff:** The Celebrate toast keeps phase 1's bare badge for now. The celebrations come back in a later phase, shaped by what the ramble finds.

### Our own spring tokens (2026-10-20)
**Decision:** State-change motion uses springs in `Android254MotionTokens` (spatial and effects, fast, default and slow), seeded from M3 Expressive's published values (expected: spatial 0.6/800, 0.8/380, 0.8/200; effects 1.0/3800, 1.0/1600, 1.0/800; damping/stiffness, to be checked against M3). It doesn't use `MotionScheme.expressive()`. Theme helpers return `snap()` when reduce motion is on. A motion catalog preview shows every token on a circle moving from point A to point B. Serves R12 and R10.
**Why:** Almost every control is custom-built, so M3's scheme would reach few components. The expressive API is experimental and depends on the Compose version. The celebrations ramble wants to reuse and tune the same springs. Review 1 asked for the bounce.
**Tradeoff:** If Google retunes its values, we don't inherit the change. A `MotionScheme` adapter can be added later if M3 components ever need the same feel.

### Control labels are single-line (2026-10-20)
**Decision:** Labels on controls and badges use `maxLines = 1` with an ellipsis (R11). This replaces Task 3's and Task 5's rule (and the README note) that Button and Chip labels wrap at 200%. Body and card text keeps wrapping.
**Why:** Review 1: controls such as SegmentedButton should hold their height and shape. Truncating with an ellipsis meets NF2, and screen readers still get the full label.
**Tradeoff:** At 200% a long label shows only part of its text. Copy has to stay short.

### Wide logo backdrop is measured against the theme (2026-10-20)
**Decision:** `SponsorWideTile` draws the wide logo once into a small offscreen `ImageBitmap`, averages its non-transparent luminance (cached per painter), and uses a pure function to choose between the theme's plate and `inverseSurface` by contrast, with a 3:1 threshold (R13). Logos come in as `SponsorLogo(icon, wide)`.
**Why:** Sponsors bring their own wide logos, which may be light or dark. Measuring against the theme's background respects both light and dark mode, without asking sponsor data for a tone (user decision).
**Tradeoff:** One offscreen draw per logo. A logo with mixed tones is judged by its average.

### Sponsor logos are Coil URLs (2026-10-20)
**Decision:** `SponsorLogo` holds image URLs (`iconUrl`, `wideUrl`), which SponsorRow, SponsorLogoRow and SponsorWideTile load with Coil, as Avatar does. This replaces the `Painter` fields in "Wide logo backdrop is measured against the theme". The backdrop is measured once the wide logo has loaded. Until then, and on error, the tile shows the monogram on the default plate. R7 and R13 are updated. Tasks 12–15 cite R7 and are ticked; no change is needed for them, because a `Painter` or slot is still allowed for every other image.
**Why:** Sponsor data comes from the backend as image URLs (user decision). Avatar already loads through Coil, so `core/ui` already depends on it, and this departs from "Images and QR codes come from the caller".
**Tradeoff:** Measuring has to wait for the load, and may need a platform-specific Coil option to read the pixels. Previews need Coil's preview handler.

