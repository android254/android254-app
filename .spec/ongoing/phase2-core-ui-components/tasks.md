# Phase 2: Tasks

```
1. Icon set ──────────────┬─> 3. Button ──┬─> 4. IconButton
                          │               ├─> 5. Chip ─> 6. SegmentedButton
                          │               ├─> 7. TextField + SearchField
                          │               └─> 8. Switch
                          └─> 9. Avatar + StatusBadge
3, 9 ─> 10. SectionHeader + ListItem ─> 11. SettingsRow (needs 8)
3, 4, 5, 9 ─> 12. Card container + StatTile + ShortcutTile
              └─> 13. EventCard
              └─> 14. PromoCard + TicketCard
              └─> 15. JobCard + SponsorRow
2. Reduce-motion signal ─> 16. CelebrationMedallion + confetti
                           └─> 17. CelebrationSection + Celebrate toast badge
                                └─> 18. Toast motion
```

Tasks 2 and 16–18 don't depend on the controls (3–15). After task 1, both chains can run in either order.

## Conventions for every component task

Every task below follows these. They aren't repeated in each task.

- **Figma first (NF5):** start by reading the component with the Figma MCP. Load the `figma:figma-design-to-code` skill before `get_design_context`. The file key and section node IDs are in design.md → Figma before code. If Figma's variants, slots or states don't fit the planned API, **stop and report BLOCKED with a Figma-versus-task table**. Visual details follow Figma without asking.
- **Package and files:** `core/ui/src/components/<Component>.kt`, package `ke.kotlinke.android254.core.ui.components`. Use the existing theme tokens: `MaterialTheme.colorScheme` and `typography`, and the `Android254Theme` extras. Any missing size or shape goes in `core/ui/src/theme/` (NF1).
- **Variants:** use a typed overload on top of a styled base overload, with pure style mappers (design.md → Variants use the phase 1 overload pattern).
- **Previews:** at the bottom of the file, using `@Android254ComponentPreviews` and `ComponentPreviewWrapper`. Cover the variants and states through a `@PreviewParameter` provider.
- **Tests:** unit-test every pure mapper or helper in `core/ui/test/components/<Component>Test.kt` with kotlin.test, asserting the returned values.
- **Touch targets:** at least `Android254Theme.sizes.touchMin` (NF3).
- **Checks:** `./kotlin build -m ui -p android` and `./kotlin test -m ui -p android`.
- **Never** use an emulator or device (`./kotlin run`, `adb`) without the user's permission.
- **Known gotchas:** if the JDK download hangs, set `JAVA_HOME` to the cached JDK 25. If accessors are stale, clear `build/generated/ui` and `build/incremental.state`.

---

### Task 1: Icon set
**Serves:** R1, NF1
**Files:** `core/ui/composeResources/drawable/`, `core/ui/src/icons/Android254Icons.kt`, `core/ui/src/icons/IconCatalog.kt`, `core/ui/src/components/StateMessage.kt`, `core/ui/src/components/InlineNote.kt`, `core/ui/src/components/Toast.kt`, `core/ui/module.yaml`
**Skill:** figma:figma-design-to-code

- [ ] List the `Icon/*` symbols in Figma section `72:234` with `get_metadata`. Export each as SVG with `download_assets`, or read its vector data with `get_design_context`. Convert each to a Compose vector resource in `core/ui/composeResources/drawable/`, named in snake_case after the Figma name (e.g. `Icon/bookmark.filled` → `ic_bookmark_filled`).
- [ ] Add `object Android254Icons` in `core/ui/src/icons/` (package `ke.kotlinke.android254.core.ui.icons`), with one `DrawableResource` accessor per icon (e.g. `Android254Icons.Event`, `Android254Icons.Error`, `Android254Icons.BrandGithub`).
- [ ] Add `IconCatalog()`: a grid of every icon with its name, previewed with `@Android254ComponentPreviews`.
- [ ] Replace the phase 1 stand-ins with Figma icons. StateMessage Empty uses `Event` instead of `DateRange`. InlineNote and Toast Error use `Error` instead of `Clear`. Switch the other existing icon uses to `Android254Icons` where Figma has the glyph. If `material-icons-core` is then unused, remove it from `core/ui/module.yaml`.
- [ ] Test in `core/ui/test/icons/Android254IconsTest.kt`: each `StateMessageType`, `InlineNoteTone` and `ToastTone` maps to the expected `Android254Icons` resource.
- [ ] Check: build and test pass, and `IconCatalog` shows every icon.
- [ ] Commit: `feat: add Android254 icon set from Figma`

### Task 2: Reduce-motion signal
**Serves:** R10, NF4
**Files:** `core/ui/src/motion/ReduceMotion.kt`, `core/ui/src@android/motion/ReduceMotion.android.kt`, `core/ui/src@ios/motion/ReduceMotion.ios.kt`, `core/ui/src/theme/Android254Theme.kt`, `core/ui/src/components/Skeleton.kt`

- [ ] Add `@Composable expect fun rememberReduceMotion(): Boolean` in common code (package `ke.kotlinke.android254.core.ui.motion`). The Android actual returns true when `Settings.Global.ANIMATOR_DURATION_SCALE` is 0. The iOS actual returns `UIAccessibilityIsReduceMotionEnabled()`.
- [ ] Add `val LocalReduceMotion = staticCompositionLocalOf { false }`. Have `Android254Theme` provide `rememberReduceMotion()`, and add `Android254Theme.reduceMotion`.
- [ ] Make `Skeleton` draw static bones (alpha 1, no animation) when `Android254Theme.reduceMotion` is true. Add a preview with `LocalReduceMotion provides true`.
- [ ] Check: `./kotlin build -m ui -p android` passes (iOS: `./kotlin build` where Xcode is available).
- [ ] Commit: `feat: add reduce-motion signal and static skeleton`

### Task 3: Button
**Serves:** R2, NF1, NF2, NF3
**Files:** `core/ui/src/components/Button.kt`, `core/ui/test/components/ButtonTest.kt`

- [ ] Read the Button variants in `72:241` (`Style=Filled|Tonal|Outlined|Text|Inverse`, `State=Enabled|Pressed|Focused|Disabled`).
- [ ] Add `enum class ButtonStyle { Filled, Tonal, Outlined, Text, Inverse }`, a pure `ButtonStyle.colors(colorScheme): ButtonColorsSpec` (container, content, border, and their disabled versions), and `Button(text, onClick, modifier, style = ButtonStyle.Filled, enabled = true, leadingIcon: DrawableResource? = null, glow = false)`. It's a pill (`shapes.button`), at least 48dp tall, and applies `Android254Theme.elevation.primaryGlow` only when `glow` is true and the style is Filled. Pressed and focused states use Material's interaction source.
- [ ] Test the colours for every style (Disabled included), and that `glow` has no effect on non-Filled styles. Use a pure `ButtonStyle.allowsGlow()` for that.
- [ ] Previews: every style × Enabled and Disabled, with and without an icon, and Filled with glow.
- [ ] Commit: `feat: add Button component`

### Task 4: IconButton
**Serves:** R2, NF1, NF3
**Files:** `core/ui/src/components/IconButton.kt`, `core/ui/test/components/IconButtonTest.kt`

- [ ] Read the IconButton variants in `72:241` (`Style=Standard|Tonal|Filled|Outlined`, `Selected`, `State`).
- [ ] Add `enum class IconButtonStyle`, a pure colour mapper for each style and selection, and `IconButton(icon: DrawableResource, contentDescription: String?, onClick, modifier, style = Standard, selected = false, enabled = true)` with a touch target of at least 48dp.
- [ ] Test the colours for every style × selected.
- [ ] Previews: every style × selected and unselected × Enabled and Disabled.
- [ ] Commit: `feat: add IconButton component`

### Task 5: Chip
**Serves:** R3, NF1, NF2, NF3
**Files:** `core/ui/src/components/Chip.kt`, `core/ui/test/components/ChipTest.kt`

- [ ] Read the Chip variants in `72:241` (`Style=Assist|Filter|Topic`, `Selected`, `State`).
- [ ] Add `enum class ChipStyle { Assist, Filter, Topic }`, a pure colour mapper for each style and selection, and `Chip(label, onClick, modifier, style = Assist, selected = false, enabled = true, leadingIcon: DrawableResource? = null)`. Filter shows a check when selected, if Figma does. It's a pill, and its touch target is at least 48dp even though it draws 32dp tall.
- [ ] Test the colours for every style × selected, and which styles show the selected check.
- [ ] Previews: every style × selected × Enabled and Disabled, plus a long label at 200%.
- [ ] Commit: `feat: add Chip component`

### Task 6: SegmentedButton
**Serves:** R3, NF1, NF3
**Files:** `core/ui/src/components/SegmentedButton.kt`, `core/ui/test/components/SegmentedButtonTest.kt`

- [ ] Read SegmentedButton (`134:656`, `Selected=First|Second`).
- [ ] Add `SegmentedButton(options: List<String>, selectedIndex: Int, onSelect: (Int) -> Unit, modifier)`, styled per Figma, with each segment's touch target at least 48dp. Add a pure `segmentShape(index, count)` for the outer-corner rounding.
- [ ] Test `segmentShape` for the first, middle and last segment, and for a single segment.
- [ ] Previews: 2 and 3 segments with each one selected, plus 200%.
- [ ] Commit: `feat: add SegmentedButton component`

### Task 7: TextField and SearchField
**Serves:** R4, NF1, NF2, NF3
**Files:** `core/ui/src/components/TextField.kt`, `core/ui/src/components/SearchField.kt`, `core/ui/test/components/TextFieldTest.kt`

- [ ] Read TextField (`68:262`: Single and Multiline × Enabled, Focused, Error, Disabled) and SearchField (`123:662`).
- [ ] Add `TextField(value, onValueChange, label, modifier, supportingText: String? = null, errorText: String? = null, singleLine = true, minLines = 1, enabled = true)`. It's in the error state when `errorText != null`, and the error text replaces the supporting text. Shape is `shapes.medium` (the 12dp input radius).
- [ ] Add `SearchField(query, onQueryChange, placeholder, modifier, onSearch: () -> Unit = {})` with a search icon and a clear `IconButton` (shown only when the query isn't empty) that sets the query to "".
- [ ] Test the pure helpers: `textFieldMessage(supportingText, errorText)` returns the error when one is present, and `showClear(query)`.
- [ ] Previews: single and multiline in every state, a SearchField that's empty and one that's filled, plus 200%.
- [ ] Commit: `feat: add TextField and SearchField components`

### Task 8: Switch
**Serves:** R4, NF1, NF3
**Files:** `core/ui/src/components/Switch.kt`, `core/ui/test/components/SwitchTest.kt`

- [ ] Read Switch (`188:16427`: `Checked` × `State`).
- [ ] Add `Switch(checked, onCheckedChange: ((Boolean) -> Unit)?, modifier, enabled = true)`, styled per Figma through a pure colour mapper, with a touch target of at least 48dp.
- [ ] Test the colours for checked × enabled.
- [ ] Previews: checked and unchecked × Enabled and Disabled.
- [ ] Commit: `feat: add Switch component`

### Task 9: Avatar and StatusBadge
**Serves:** R5, NF1, NF2
**Files:** `core/ui/src/components/Avatar.kt`, `core/ui/src/components/StatusBadge.kt`, `core/ui/test/components/AvatarTest.kt`, `core/ui/test/components/StatusBadgeTest.kt`

- [ ] Read Avatar and StatusBadge in `72:248` (Avatar sizes; initials, image and placeholder; badge tones; the dot and count indicators).
- [ ] Add `enum class AvatarSize` with Figma's sizes, a pure `initialsOf(name: String): String` (first letters of the first and last words, uppercased, at most 2; "" gives ""), and `Avatar(name, modifier, size = Medium, image: Painter? = null)`. It shows the image, otherwise the initials, otherwise the placeholder icon.
- [ ] Add `enum class StatusBadgeTone`, following Figma's tones (expected: Brand, Success, Warning, Error, Neutral), with a pure colour mapper, and `StatusBadge(label, modifier, tone = Neutral, icon: DrawableResource? = null)` as a pill. Also add `DotIndicator(modifier)` and `CountIndicator(count: Int, modifier)`. Counts above 99 show "99+" through a pure `countLabel(count)`.
- [ ] Tests:
  - `initialsOf`: "Zawadi Ochieng" → "ZO", "amani" → "A", "  " → "", "Mary Wanjiku Kamau" → "MK"
  - the tone colours
  - `countLabel`: 3 → "3", 120 → "99+"
- [ ] Previews: every Avatar size × initials, image (Figma placeholder portrait) and placeholder; every StatusBadge tone with and without an icon; the indicators.
- [ ] Commit: `feat: add Avatar and StatusBadge components`

### Task 10: SectionHeader and ListItem
**Serves:** R6, NF1, NF2, NF3
**Files:** `core/ui/src/components/SectionHeader.kt`, `core/ui/src/components/ListItem.kt`

- [ ] Read SectionHeader (`68:263`) and ListItem (`68:201`: one, two or three lines × icon or avatar leading).
- [ ] Add `SectionHeader(title, modifier, overline: String? = null, actionLabel: String? = null, onAction: (() -> Unit)? = null)`. The overline uses `monoTypography.overline`. The action is a Text `Button`, shown only when both the label and the callback are set.
- [ ] Add `ListItem(headline, modifier, supporting: String? = null, tertiary: String? = null, leading: @Composable (() -> Unit)? = null, trailing: @Composable (() -> Unit)? = null, onClick: (() -> Unit)? = null)`. The whole row is clickable when `onClick` is set, and is at least 48dp tall.
- [ ] Previews: SectionHeader with and without the overline and action; ListItem with one, two and three lines × an icon or an `Avatar` leading, plus 200%.
- [ ] Commit: `feat: add SectionHeader and ListItem components`

### Task 11: SettingsRow
**Serves:** R6, NF1, NF2, NF3
**Files:** `core/ui/src/components/SettingsRow.kt`, `core/ui/test/components/SettingsRowTest.kt`

- [ ] Read SettingsRow (`188:16476`: `Trailing=Switch|Chevron|Value|External|Destructive|Action`).
- [ ] Add `sealed interface SettingsRowTrailing` with `Switch(checked, onCheckedChange)`, `Chevron`, `Value(text)`, `External`, `Destructive` and `Action(label, onClick)`, plus `SettingsRow(title, modifier, subtitle: String? = null, icon: DrawableResource? = null, trailing: SettingsRowTrailing = Chevron, onClick: (() -> Unit)? = null)` built on `ListItem`. Destructive colours the title `error`. The Switch row toggles when the row is tapped.
- [ ] Test a pure `SettingsRowTrailing.titleColor(colorScheme)` (Destructive gives `error`, everything else `onSurface`).
- [ ] Previews: every trailing variant, plus 200%.
- [ ] Commit: `feat: add SettingsRow component`

### Task 12: Card container, StatTile and ShortcutTile
**Serves:** R7, NF1, NF2, NF3
**Files:** `core/ui/src/components/Card.kt`, `core/ui/src/components/StatTile.kt`, `core/ui/src/components/ShortcutTile.kt`, `core/ui/test/components/StatTileTest.kt`

- [ ] Add `Android254Card(modifier, onClick: (() -> Unit)? = null, content: @Composable ColumnScope.() -> Unit)`, following the README card recipe: `extendedColors.surfaceCard`, a 1dp `outlineVariant` border, `shapes.card`, `spacing.cardPadding`, `elevation.level1`, `widthIn(max = 560.dp)` (add the 560 to `Sizes`), and the whole card clickable when `onClick` is set.
- [ ] Read StatTile (in `72:248`: neutral, primary, success, warning and error values) and ShortcutTile (`198:22891`).
- [ ] Add `enum class StatTileTone`, a pure value-colour mapper, `StatTile(value: String, label: String, modifier, tone = Neutral)` (the tone icon follows Figma), and `ShortcutTile(label, icon: DrawableResource, onClick, modifier)`.
- [ ] Test the StatTile tone colours and icons.
- [ ] Previews: `Android254Card` with sample content, StatTile in every tone, and the four ShortcutTiles from Home (Jobs, People, Quick connect, Submit a talk).
- [ ] Commit: `feat: add card container, StatTile and ShortcutTile`

### Task 13: EventCard
**Serves:** R7, NF1, NF2, NF3
**Files:** `core/ui/src/components/EventCard.kt`

- [ ] Read EventCard Featured and Compact in `72:269`. Featured has a gradient top bar, overline, title, venue meta, an RSVP StatusBadge, an attendee avatar stack with a "+N going" count, a sessions count and a primary Button. Compact has a date block, title, meta, a spots-left badge and a chevron.
- [ ] Add `EventCardFeatured(overline, title, venueLine, modifier, rsvpBadge: (@Composable () -> Unit)? = null, attendees: List<String>, extraAttendees: Int, sessionsLabel: String?, actionLabel: String, onAction, onClick)` and `EventCardCompact(month, day, title, metaLine, modifier, spotsBadge: (@Composable () -> Unit)? = null, onClick)`, built on `Android254Card`, `Avatar`, `StatusBadge` and `Button`. Adjust the parameters to whatever Figma's content needs, and report the changes.
- [ ] Add a pure `avatarStack(names, max = 3)` that returns the names to show and the overflow count, and test it (e.g. 5 names, max 3 → 3 shown, +2).
- [ ] Previews: Featured with and without the RSVP badge, Compact with and without the spots badge, plus 200%.
- [ ] Commit: `feat: add EventCard component`

### Task 14: PromoCard and TicketCard
**Serves:** R7, NF1, NF2, NF3
**Files:** `core/ui/src/components/PromoCard.kt`, `core/ui/src/components/TicketCard.kt`

- [ ] Read PromoCard ("Call for Speakers is open") and TicketCard (the compact row with QR, and the full ticket) in `72:269`.
- [ ] Add `PromoCard(overline, title, body, actionLabel, onAction, modifier, icon: DrawableResource? = null, badge: (@Composable () -> Unit)? = null)`. It uses Figma's `primaryContainer` fill (not the standard card fill), with a single action.
- [ ] Add `TicketCardCompact(overline, name, detail, qr: @Composable () -> Unit, onClick, modifier)` and `TicketCard(overline, name, eventLine, dateLine, footer, qr: @Composable () -> Unit, modifier)`, both taking the QR as a slot. Previews use a placeholder QR box.
- [ ] Previews: each card, plus 200%.
- [ ] Commit: `feat: add PromoCard and TicketCard components`

### Task 15: JobCard and SponsorRow
**Serves:** R7, NF1, NF2, NF3
**Files:** `core/ui/src/components/JobCard.kt`, `core/ui/src/components/SponsorRow.kt`

- [ ] Read JobCard in `72:269` (logo tile, title, company line, tag chips including a highlighted "Remote OK", mono salary, posted age, and a bookmark `IconButton`) and SponsorRow in `72:248` ("Supported by", with a logo, name, role line and chevron; also the compact logo-chip row with "+N").
- [ ] Add `JobCard(title, companyLine, tags: List<String>, highlightedTag: String?, salary: String, postedAge: String, saved: Boolean, onToggleSave, onClick, modifier, logo: Painter? = null, logoInitials: String)` on `Android254Card`.
- [ ] Add `SponsorRow(label, name, roleLine, onClick, modifier, logo: Painter? = null)` and `SponsorLogoRow(label, sponsors: List<String>, maxVisible = 3, modifier)`. Reuse `avatarStack` from Task 13, or a shared helper, for the "+N" overflow.
- [ ] Test the overflow helper if it's new. Otherwise reuse Task 13's tests.
- [ ] Previews: JobCard saved and unsaved, SponsorRow, and SponsorLogoRow with and without overflow, plus 200%.
- [ ] Commit: `feat: add JobCard and SponsorRow components`

### Task 16: CelebrationMedallion and confetti
**Serves:** R8, R10, NF1
**Files:** `core/ui/src/components/CelebrationMedallion.kt`, `core/ui/src/components/Confetti.kt`, `core/ui/test/components/ConfettiTest.kt`

- [ ] Read the celebration hero ("You're in!") and "Toast · Motion (Celebrate)" in `72:276`: the medallion size, ring, gradient, icon, confetti colours, count and motion (burst, then drift).
- [ ] Add `CelebrationMedallion(icon: DrawableResource, modifier, size = Large)`: a circle filled with `Android254Theme.brand.kotlinGradient`, with Figma's ring and icon. Add a `Small` size for the toast badge.
- [ ] Add `Confetti(modifier, playing: Boolean, seed: Int = 0)`, which draws particles on a `Canvas`. A pure `confettiParticles(seed, count, palette)` returns deterministic start positions, colours and velocities. The animation runs when `playing` is true. With reduce motion on, it draws one static scatter and doesn't animate.
- [ ] Test `confettiParticles`: same seed gives the same list, `count` is respected, and colours come only from the palette.
- [ ] Previews: the medallion in both sizes, and the medallion with static confetti (seeded), light and dark.
- [ ] Commit: `feat: add CelebrationMedallion and confetti`

### Task 17: CelebrationSection and the Celebrate toast badge
**Serves:** R8, NF1, NF2
**Files:** `core/ui/src/components/CelebrationSection.kt`, `core/ui/src/components/Toast.kt`

- [ ] Add `CelebrationSection(title, body, modifier, icon: DrawableResource = Android254Icons.Event, celebrate: Boolean = true)`: a centred medallion with confetti behind it, the title in Figma's style, and the body in `onSurfaceVariant`, matching the "You're in!" frame.
- [ ] In `Toast.kt`, make the Celebrate tone's badge a `CelebrationMedallion(size = Small)` in place of the bare badge. Update `ToastTest` if the mapper output changes.
- [ ] Previews: CelebrationSection in light, dark and 200%, and the Celebrate toast.
- [ ] Commit: `feat: add CelebrationSection and Celebrate toast badge`

### Task 18: Toast motion
**Serves:** R9, R10, NF3
**Files:** `core/ui/src/components/Toast.kt`, `core/ui/test/components/ToastTest.kt`

- [ ] Read "Toast · Motion (Celebrate)" in `72:276`, and the toast motion notes on the Toast component (`289:1199`): the spring drop-in values, the badge pop, the confetti drift on Celebrate, swipe to dismiss, durations per tone and the top anchor.
- [ ] Add a pure `ToastTone.defaultDuration(hasAction: Boolean): SnackbarDuration` (or a millisecond value) per Figma, and use it in `showToast` when no duration is passed.
- [ ] In `Android254ToastHost`, add `placement: ToastPlacement = ToastPlacement.Top`. Animate each toast in with Figma's spring (offset and alpha) and pop the badge (scale). Wrap it in `SwipeToDismissBox`, or an equivalent drag, that calls `data.dismiss()`. Celebrate plays `Confetti` once. With reduce motion on, there's no spring, pop or confetti: the toast fades in and out instantly.
- [ ] Test `defaultDuration` for every tone, with and without an action.
- [ ] Previews: the host with a toast of each tone (static), and the reduce-motion variant.
- [ ] Commit: `feat: add toast motion`
