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
- Images and QR codes come in as a `Painter` or a composable slot. `core/ui` doesn't load or generate them.
- **Check:** the previews, and `./kotlin test -m ui` for any pure helpers.

### R8. Celebrations
- `CelebrationMedallion` is a circular Kotlin-gradient medallion with an icon. It has optional confetti that bursts and then drifts, drawn from theme and brand colours.
- `CelebrationSection` shows the medallion, a title (e.g. "You're in!") and a body, centred, matching Figma (`07 — Feedback & overlays`).
- The Celebrate toast tone shows the medallion as its badge.
- **Check:** the previews (static frame), and the confetti seen in interactive preview.

### R9. Toast motion
- Toasts enter with a spring drop-in, and the badge pops in.
- Swiping a toast dismisses it.
- Each tone has its own default duration.
- The host's placement (top or bottom) is a parameter, defaulting to Figma's top anchor.
- **Check:** `./kotlin test -m ui` (durations per tone), and the toast previews in interactive mode.

### R10. Reduce motion
- `rememberReduceMotion(): Boolean` reports the platform's reduce-motion setting: Android's animator duration scale = 0, iOS `UIAccessibility.isReduceMotionEnabled`.
- Skeleton, the celebrations and toast motion use static or instant alternatives when it's on.
- **Check:** `./kotlin build`, and the previews with a `LocalReduceMotion` override.

## Non-Functional Requirements

- **NF1. Bind, never paste:** no raw hex or ad-hoc dp values outside `core/ui/src/theme/`. Check by grepping for `Color(0x` and `.dp` outside `theme/`.
- **NF2. 200% font:** no component clips or overlaps at font scale 2.0. Check the 200% previews.
- **NF3. Touch targets:** every interactive element has at least a 48dp touch target. Check the code (`sizes.touchMin`, `minimumInteractiveComponentSize`).
- **NF4. Multiplatform:** components are common code. Only the reduce-motion signal and preview tooling may be platform-specific. Check with `./kotlin build`.
- **NF5. Figma first:** each component's API covers its Figma variants. A mismatch between Figma and a task's signature is resolved with the user before building (design.md → Figma before code).
