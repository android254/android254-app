# Phase 2: Specification

## Requirements

### R1. Icon set
- `Android254Icons` exposes the Figma icon set (Components page `01 — Icons`, node `72:234`) as `ImageVector`s or vector resources usable from common code, including the filled variants and the brand glyphs (GitHub, Google Play, Kotlin).
- Phase 1's stand-ins are replaced: StateMessage Empty uses `event`, and InlineNote and Toast Error use `error`.
- **Check:** `./kotlin build -m ui -p android`, and an icon catalog preview lists every icon by name.

### R2. Buttons
- `Button` comes in Filled, Tonal, Outlined, Text and Inverse styles, with Enabled, Pressed, Focused and Disabled states, matching Figma (`02 — Actions`).
- It's a pill (`shapes.button`), at least 48dp tall, with an optional leading icon.
- Primary Glow is opt-in on Filled only: the single primary CTA on a screen.
- `IconButton` comes in Standard, Tonal, Filled and Outlined, with a selected state, and has at least a 48dp touch target.
- **Check:** `./kotlin test -m ui` (the style mapper tests), and the Button and IconButton previews.

### R3. Chips and segmented buttons
- `Chip` comes in Assist, Filter (selected or not) and Topic (selected or not) styles, with its states.
- `SegmentedButton` has two or more segments with exactly one selected.
- Both are pills, and their touch target is at least 48dp even when they draw smaller.
- **Check:** `./kotlin test -m ui`, and the previews.

### R4. Inputs
- `TextField` comes single-line and multiline, with Enabled, Focused, Error and Disabled states, a label, optional supporting text and error text.
- `SearchField` is a single-line field with a search icon and a clear action.
- `Switch` has checked and unchecked states, Enabled and Disabled.
- All match Figma (`05 — Lists & inputs`).
- **Check:** the previews, including at 200% font.

### R5. Identity
- `Avatar` comes in Figma's sizes and shows initials, an image (`Painter`) or a placeholder icon. A pure `initialsOf(name)` gives the initials, e.g. "Zawadi Ochieng" → "ZO".
- `StatusBadge` comes in Figma's tones (brand, success, warning, error, neutral) with an optional icon, plus the dot and count indicators.
- **Check:** `./kotlin test -m ui` (`initialsOf`, the tone mappers), and the previews.

### R6. Lists
- `SectionHeader` has an optional mono overline, a title, and at most one "See all" action.
- `ListItem` has one to three lines and a leading icon or avatar, with optional trailing content.
- `SettingsRow` has Switch, Chevron, Value, External, Destructive and Action trailing variants.
- The whole row is the tap target, and rows are at least 48dp tall.
- **Check:** the previews, including at 200% font.

### R7. Cards
- A shared card container follows the README card recipe: `surfaceCard` fill, 1dp `outlineVariant` stroke, `shapes.card` (24), 16dp padding, elevation level 1 in light theme, and the whole card as the tap target. Cards never stretch past 560dp.
- EventCard (Featured and Compact), PromoCard, TicketCard (compact row and full ticket), JobCard, SponsorRow, StatTile and ShortcutTile match Figma (`06 — Cards`, `03 — Indicators & identity`) and are built on the container where Figma uses it.
- Content order is mono overline → title → meta → tags → one action. Secondary actions are 48dp IconButtons.
- StatTile is neutral by default, and its tone (success, warning, error) is set by the caller.
- Images and QR codes come in as a `Painter` or a composable slot, except Avatar and sponsor logos, which take an image URL that `core/ui` loads with Coil. `core/ui` doesn't generate QR codes.
- **Check:** the previews, and `./kotlin test -m ui` for any pure helpers.

### R8. Celebrations (dropped 2026-10-20)

### R9. Toast motion
- Toasts enter with a spring drop-in, and the badge pops in.
- Swiping a toast dismisses it.
- Each tone has its own default duration.
- The host's placement (top or bottom) is a parameter, defaulting to Figma's top anchor.
- **Check:** `./kotlin test -m ui` (durations per tone), and the toast previews in interactive mode.

### R10. Reduce motion
- `rememberReduceMotion(): Boolean` reports the platform's reduce-motion setting: Android's animator duration scale = 0, iOS `UIAccessibility.isReduceMotionEnabled`.
- Skeleton and toast motion use static or instant alternatives when it's on.
- **Check:** `./kotlin build`, and the previews with a `LocalReduceMotion` override.

### R11. Single-line control labels
- Labels on controls and badges are one line, ending in an ellipsis when they don't fit: Button, Chip (label and count), SegmentedButton, StatusBadge (label and count), ShortcutTile (label and meta), and the SettingsRow Value text.
- At 200% font they truncate instead of wrapping, which satisfies NF2 (no clipping or overlap). Screen readers still read the full text.
- **Check:** the 200% previews with long labels.

### R12. State-change motion
- `Android254MotionTokens` defines the project's springs: spatial (fast, default, slow; bouncy, for size, offset and scale) and effects (fast, default, slow; no bounce, for colour and alpha), seeded from M3 Expressive's values.
- Selection controls animate their state changes: Chip, SegmentedButton, IconButton, Switch, and JobCard's bookmark through IconButton. Colours use effects springs. Check marks, the thumb and icon swaps use spatial springs, so they bounce.
- Pressed overlays, focus rings and enabled/disabled colours fade with effects springs, shared through the state layer and `focusRing`.
- With reduce motion on, every one of these snaps (R10). Toast keeps its own motion.
- Every motion token and every animated component has an interactive preview. A motion catalog moves a circle from point A to point B on each token, so each spring can be seen and compared.
- **Check:** `./kotlin test -m ui` (token and reduce-motion spec helpers), and the motion catalog and component previews in interactive mode.

### R13. Sponsor logos
- `SponsorLogo` holds a sponsor's icon logo URL and an optional wide logo URL (`String`s), loaded with Coil the way Avatar loads its image. SponsorRow and SponsorLogoRow take it instead of a bare `Painter?` or a name. While a logo loads, or if it fails, the tile shows the monogram (and, for the wide tile, the name) on the default plate.
- `SponsorWideTile` shows the wide logo when there is one, and otherwise falls back to today's monogram and name.
- Once the wide logo has loaded, the tile measures its average luminance (ignoring transparent pixels) and checks its contrast against the theme's default plate colour, in light and dark. Below 3:1, it uses the contrasting backdrop (`inverseSurface`). Otherwise it keeps the default plate.
- **Check:** `./kotlin test -m ui` (luminance averaging, contrast and backdrop choice for light and dark logos in both themes), and previews with light, dark and transparent wide logos in both themes.

## Non-Functional Requirements

- **NF1. Bind, never paste:** no raw hex or ad-hoc dp values outside `core/ui/src/theme/`. Check by grepping for `Color(0x` and `.dp` outside `theme/`.
- **NF2. 200% font:** no component clips or overlaps at font scale 2.0. Check the 200% previews.
- **NF3. Touch targets:** every interactive element has at least a 48dp touch target. Check the code (`sizes.touchMin`, `minimumInteractiveComponentSize`).
- **NF4. Multiplatform:** components are common code. Only the reduce-motion signal and preview tooling may be platform-specific. Check with `./kotlin build`.
- **NF5. Figma first:** each component's API covers its Figma variants. A mismatch between Figma and a task's signature is resolved with the user before building (design.md → Figma before code).
