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
2. Reduce-motion signal ─> 18. Toast motion
19. Single-line control labels
2 ─> 20. Spring tokens ─┬─> 21. Animate selection controls
                        └─> 22. Animate press, focus and enabled
15 ─> 23. Sponsor logos and adaptive wide tile
18 ─> 24. Interactive toast preview
```

Tasks 2 and 18 don't depend on the controls (3–15). After task 1, both chains can run in either order. Tasks 19–24 come from Review 1. 19, 23 and 24 are independent of each other; 21 and 22 need 20.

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

- [x] List the `Icon/*` symbols in Figma section `72:234` with `get_metadata`. Export each as SVG with `download_assets`, or read its vector data with `get_design_context`. Convert each to a Compose vector resource in `core/ui/composeResources/drawable/`, named in snake_case after the Figma name (e.g. `Icon/bookmark.filled` → `ic_bookmark_filled`).
- [x] Add `object Android254Icons` in `core/ui/src/icons/` (package `ke.kotlinke.android254.core.ui.icons`), with one `DrawableResource` accessor per icon (e.g. `Android254Icons.Event`, `Android254Icons.Error`, `Android254Icons.BrandGithub`).
- [x] Add `IconCatalog()`: a grid of every icon with its name, previewed with `@Android254ComponentPreviews`.
- [x] Replace the phase 1 stand-ins with Figma icons. StateMessage Empty uses `Event` instead of `DateRange`. InlineNote and Toast Error use `Error` instead of `Clear`. Switch the other existing icon uses to `Android254Icons` where Figma has the glyph. If `material-icons-core` is then unused, remove it from `core/ui/module.yaml`.
- [x] Test in `core/ui/test/icons/Android254IconsTest.kt`: each `StateMessageType`, `InlineNoteTone` and `ToastTone` maps to the expected `Android254Icons` resource.
- [x] Check: build and test pass, and `IconCatalog` shows every icon.
- [x] Commit: `feat: add Android254 icon set from Figma`

### Task 2: Reduce-motion signal
**Serves:** R10, NF4
**Files:** `core/ui/src/motion/ReduceMotion.kt`, `core/ui/src@android/motion/ReduceMotion.android.kt`, `core/ui/src@ios/motion/ReduceMotion.ios.kt`, `core/ui/src/theme/Android254Theme.kt`, `core/ui/src/components/Skeleton.kt`

- [x] Add `@Composable expect fun rememberReduceMotion(): Boolean` in common code (package `ke.kotlinke.android254.core.ui.motion`). The Android actual returns true when `Settings.Global.ANIMATOR_DURATION_SCALE` is 0. The iOS actual returns `UIAccessibilityIsReduceMotionEnabled()`.
- [x] Add `val LocalReduceMotion = staticCompositionLocalOf { false }`. Have `Android254Theme` provide `rememberReduceMotion()`, and add `Android254Theme.reduceMotion`.
- [x] Make `Skeleton` draw static bones (alpha 1, no animation) when `Android254Theme.reduceMotion` is true. Add a preview with `LocalReduceMotion provides true`.
- [x] Check: `./kotlin build -m ui -p android` passes (iOS: `./kotlin build` where Xcode is available).
- [x] Commit: `feat: add reduce-motion signal and static skeleton`

### Task 3: Button
**Serves:** R2, NF1, NF2, NF3
**Files:** `core/ui/src/components/Button.kt`, `core/ui/test/components/ButtonTest.kt`

- [x] Read the Button variants in `72:241` (`Style=Filled|Tonal|Outlined|Text|Inverse`, `State=Enabled|Pressed|Focused|Disabled`).
- [x] Add `enum class ButtonStyle { Filled, Tonal, Outlined, Text, Inverse }`, a pure `ButtonStyle.colors(colorScheme): ButtonColorsSpec` (container, content, border, and their disabled versions), and `Button(text, onClick, modifier, style = ButtonStyle.Filled, enabled = true, leadingIcon: DrawableResource? = null, glow = false)`. It's a pill (`shapes.button`), at least 48dp tall, and applies `Android254Theme.elevation.primaryGlow` only when `glow` is true and the style is Filled. Pressed and focused states use Material's interaction source.
- [x] Test the colours for every style (Disabled included), and that `glow` has no effect on non-Filled styles. Use a pure `ButtonStyle.allowsGlow()` for that.
- [x] Previews: every style × Enabled and Disabled, with and without an icon, and Filled with glow.
- [x] Commit: `feat: add Button component`

### Task 4: IconButton
**Serves:** R2, NF1, NF3
**Files:** `core/ui/src/components/IconButton.kt`, `core/ui/test/components/IconButtonTest.kt`

- [x] Read the IconButton variants in `72:241` (`Style=Standard|Tonal|Filled|Outlined`, `Selected`, `State`).
- [x] Add `enum class IconButtonStyle`, a pure colour mapper for each style and selection, and `IconButton(icon: DrawableResource, contentDescription: String?, onClick, modifier, style = Standard, selected = false, enabled = true)` with a touch target of at least 48dp.
- [x] Test the colours for every style × selected.
- [x] Previews: every style × selected and unselected × Enabled and Disabled.
- [x] Commit: `feat: add IconButton component`

### Task 5: Chip
**Serves:** R3, NF1, NF2, NF3
**Files:** `core/ui/src/components/Chip.kt`, `core/ui/test/components/ChipTest.kt`

- [x] Read the Chip variants in `72:241` (`Style=Assist|Filter|Topic`, `Selected`, `State`).
- [x] Add `enum class ChipStyle { Assist, Filter, Topic }`, a pure colour mapper for each style and selection, and `Chip(label, onClick, modifier, style = Assist, selected = false, enabled = true, leadingIcon: DrawableResource? = null)`. Filter shows a check when selected, if Figma does. It's a pill, and its touch target is at least 48dp even though it draws 32dp tall.
- [x] Test the colours for every style × selected, and which styles show the selected check.
- [x] Previews: every style × selected × Enabled and Disabled, plus a long label at 200%.
- [x] Commit: `feat: add Chip component`

### Task 6: SegmentedButton
**Serves:** R3, NF1, NF3
**Files:** `core/ui/src/components/SegmentedButton.kt`, `core/ui/test/components/SegmentedButtonTest.kt`

- [x] Read SegmentedButton (`134:656`, `Selected=First|Second`).
- [x] Add `SegmentedButton(options: List<String>, selectedIndex: Int, onSelect: (Int) -> Unit, modifier)`, styled per Figma, with each segment's touch target at least 48dp. Add a pure `segmentShape(index, count)` for the outer-corner rounding.
- [x] Test `segmentShape` for the first, middle and last segment, and for a single segment.
- [x] Previews: 2 and 3 segments with each one selected, plus 200%.
- [x] Commit: `feat: add SegmentedButton component`

### Task 7: TextField and SearchField
**Serves:** R4, NF1, NF2, NF3
**Files:** `core/ui/src/components/TextField.kt`, `core/ui/src/components/SearchField.kt`, `core/ui/test/components/TextFieldTest.kt`

- [x] Read TextField (`68:262`: Single and Multiline × Enabled, Focused, Error, Disabled) and SearchField (`123:662`).
- [x] Add `TextField(value, onValueChange, label, modifier, supportingText: String? = null, errorText: String? = null, singleLine = true, minLines = 1, enabled = true)`. It's in the error state when `errorText != null`, and the error text replaces the supporting text. Shape is `shapes.medium` (the 12dp input radius).
- [x] Add `SearchField(query, onQueryChange, placeholder, modifier, onSearch: () -> Unit = {})` with a search icon and a clear `IconButton` (shown only when the query isn't empty) that sets the query to "".
- [x] Test the pure helpers: `textFieldMessage(supportingText, errorText)` returns the error when one is present, and `showClear(query)`.
- [x] Previews: single and multiline in every state, a SearchField that's empty and one that's filled, plus 200%.
- [x] Commit: `feat: add TextField and SearchField components`

### Task 8: Switch
**Serves:** R4, NF1, NF3
**Files:** `core/ui/src/components/Switch.kt`, `core/ui/test/components/SwitchTest.kt`

- [x] Read Switch (`188:16427`: `Checked` × `State`).
- [x] Add `Switch(checked, onCheckedChange: ((Boolean) -> Unit)?, modifier, enabled = true)`, styled per Figma through a pure colour mapper, with a touch target of at least 48dp.
- [x] Test the colours for checked × enabled.
- [x] Previews: checked and unchecked × Enabled and Disabled.
- [x] Commit: `feat: add Switch component`

### Task 9: Avatar and StatusBadge
**Serves:** R5, NF1, NF2
**Files:** `core/ui/src/components/Avatar.kt`, `core/ui/src/components/StatusBadge.kt`, `core/ui/test/components/AvatarTest.kt`, `core/ui/test/components/StatusBadgeTest.kt`

- [x] Read Avatar and StatusBadge in `72:248` (Avatar sizes; initials, image and placeholder; badge tones; the dot and count indicators).
- [x] Add `enum class AvatarSize` with Figma's sizes, a pure `initialsOf(name: String): String` (first letters of the first and last words, uppercased, at most 2; "" gives ""), and `Avatar(name, modifier, size = Medium, image: Painter? = null)`. It shows the image, otherwise the initials, otherwise the placeholder icon.
- [x] Add `enum class StatusBadgeTone`, following Figma's tones (expected: Brand, Success, Warning, Error, Neutral), with a pure colour mapper, and `StatusBadge(label, modifier, tone = Neutral, icon: DrawableResource? = null)` as a pill. Also add `DotIndicator(modifier)` and `CountIndicator(count: Int, modifier)`. Counts above 99 show "99+" through a pure `countLabel(count)`.
- [x] Tests:
  - `initialsOf`: "Zawadi Ochieng" → "ZO", "amani" → "A", "  " → "", "Mary Wanjiku Kamau" → "MK"
  - the tone colours
  - `countLabel`: 3 → "3", 120 → "99+"
- [x] Previews: every Avatar size × initials, image (Figma placeholder portrait) and placeholder; every StatusBadge tone with and without an icon; the indicators.
- [x] Commit: `feat: add Avatar and StatusBadge components`

### Task 10: SectionHeader and ListItem
**Serves:** R6, NF1, NF2, NF3
**Files:** `core/ui/src/components/SectionHeader.kt`, `core/ui/src/components/ListItem.kt`

- [x] Read SectionHeader (`68:263`) and ListItem (`68:201`: one, two or three lines × icon or avatar leading).
- [x] Add `SectionHeader(title, modifier, overline: String? = null, actionLabel: String? = null, onAction: (() -> Unit)? = null)`. The overline uses `monoTypography.overline`. The action is a Text `Button`, shown only when both the label and the callback are set.
- [x] Add `ListItem(headline, modifier, supporting: String? = null, tertiary: String? = null, leading: @Composable (() -> Unit)? = null, trailing: @Composable (() -> Unit)? = null, onClick: (() -> Unit)? = null)`. The whole row is clickable when `onClick` is set, and is at least 48dp tall.
- [x] Previews: SectionHeader with and without the overline and action; ListItem with one, two and three lines × an icon or an `Avatar` leading, plus 200%.
- [x] Commit: `feat: add SectionHeader and ListItem components`

### Task 11: SettingsRow
**Serves:** R6, NF1, NF2, NF3
**Files:** `core/ui/src/components/SettingsRow.kt`, `core/ui/test/components/SettingsRowTest.kt`

- [x] Read SettingsRow (`188:16476`: `Trailing=Switch|Chevron|Value|External|Destructive|Action`).
- [x] Add `sealed interface SettingsRowTrailing` with `Switch(checked, onCheckedChange)`, `Chevron`, `Value(text)`, `External`, `Destructive` and `Action(label, onClick)`, plus `SettingsRow(title, modifier, subtitle: String? = null, icon: DrawableResource? = null, trailing: SettingsRowTrailing = Chevron, onClick: (() -> Unit)? = null)` built on `ListItem`. Destructive colours the title `error`. The Switch row toggles when the row is tapped.
- [x] Test a pure `SettingsRowTrailing.titleColor(colorScheme)` (Destructive gives `error`, everything else `onSurface`).
- [x] Previews: every trailing variant, plus 200%.
- [x] Commit: `feat: add SettingsRow component`

### Task 12: Card container, StatTile and ShortcutTile
**Serves:** R7, NF1, NF2, NF3
**Files:** `core/ui/src/components/Card.kt`, `core/ui/src/components/StatTile.kt`, `core/ui/src/components/ShortcutTile.kt`, `core/ui/test/components/StatTileTest.kt`

- [x] Add `Android254Card(modifier, onClick: (() -> Unit)? = null, content: @Composable ColumnScope.() -> Unit)`, following the README card recipe: `extendedColors.surfaceCard`, a 1dp `outlineVariant` border, `shapes.card`, `spacing.cardPadding`, `elevation.level1`, `widthIn(max = 560.dp)` (add the 560 to `Sizes`), and the whole card clickable when `onClick` is set.
- [x] Read StatTile (in `72:248`: neutral, primary, success, warning and error values) and ShortcutTile (`198:22891`).
- [x] Add `enum class StatTileTone`, a pure value-colour mapper, `StatTile(value: String, label: String, modifier, tone = Neutral)` (the tone icon follows Figma), and `ShortcutTile(label, icon: DrawableResource, onClick, modifier)`.
- [x] Test the StatTile tone colours and icons.
- [x] Previews: `Android254Card` with sample content, StatTile in every tone, and the four ShortcutTiles from Home (Jobs, People, Quick connect, Submit a talk).
- [x] Commit: `feat: add card container, StatTile and ShortcutTile`

### Task 13: EventCard
**Serves:** R7, NF1, NF2, NF3
**Files:** `core/ui/src/components/EventCard.kt`

- [x] Read EventCard Featured and Compact in `72:269`. Featured has a gradient top bar, overline, title, venue meta, an RSVP StatusBadge, an attendee avatar stack with a "+N going" count, a sessions count and a primary Button. Compact has a date block, title, meta, a spots-left badge and a chevron.
- [x] Add `EventCardFeatured(overline, title, venueLine, modifier, rsvpBadge: (@Composable () -> Unit)? = null, attendees: List<String>, extraAttendees: Int, sessionsLabel: String?, actionLabel: String, onAction, onClick)` and `EventCardCompact(month, day, title, metaLine, modifier, spotsBadge: (@Composable () -> Unit)? = null, onClick)`, built on `Android254Card`, `Avatar`, `StatusBadge` and `Button`. Adjust the parameters to whatever Figma's content needs, and report the changes.
- [x] Add a pure `avatarStack(names, max = 3)` that returns the names to show and the overflow count, and test it (e.g. 5 names, max 3 → 3 shown, +2).
- [x] Previews: Featured with and without the RSVP badge, Compact with and without the spots badge, plus 200%.
- [x] Commit: `feat: add EventCard component`

### Task 14: PromoCard and TicketCard
**Serves:** R7, NF1, NF2, NF3
**Files:** `core/ui/src/components/PromoCard.kt`, `core/ui/src/components/TicketCard.kt`

- [x] Read PromoCard ("Call for Speakers is open") and TicketCard (the compact row with QR, and the full ticket) in `72:269`.
- [x] Add `PromoCard(overline, title, body, actionLabel, onAction, modifier, icon: DrawableResource? = null, badge: (@Composable () -> Unit)? = null)`. It uses Figma's `primaryContainer` fill (not the standard card fill), with a single action.
- [x] Add `TicketCardCompact(overline, name, detail, qr: @Composable () -> Unit, onClick, modifier)` and `TicketCard(overline, name, eventLine, dateLine, footer, qr: @Composable () -> Unit, modifier)`, both taking the QR as a slot. Previews use a placeholder QR box.
- [x] Previews: each card, plus 200%.
- [x] Commit: `feat: add PromoCard and TicketCard components`

### Task 15: JobCard and SponsorRow
**Serves:** R7, NF1, NF2, NF3
**Files:** `core/ui/src/components/JobCard.kt`, `core/ui/src/components/SponsorRow.kt`

- [x] Read JobCard in `72:269` (logo tile, title, company line, tag chips including a highlighted "Remote OK", mono salary, posted age, and a bookmark `IconButton`) and SponsorRow in `72:248` ("Supported by", with a logo, name, role line and chevron; also the compact logo-chip row with "+N").
- [x] Add `JobCard(title, companyLine, tags: List<String>, highlightedTag: String?, salary: String, postedAge: String, saved: Boolean, onToggleSave, onClick, modifier, logo: Painter? = null, logoInitials: String)` on `Android254Card`.
- [x] Add `SponsorRow(label, name, roleLine, onClick, modifier, logo: Painter? = null)` and `SponsorLogoRow(label, sponsors: List<String>, maxVisible = 3, modifier)`. Reuse `avatarStack` from Task 13, or a shared helper, for the "+N" overflow.
- [x] Test the overflow helper if it's new. Otherwise reuse Task 13's tests.
- [x] Previews: JobCard saved and unsaved, SponsorRow, and SponsorLogoRow with and without overflow, plus 200%.
- [x] Commit: `feat: add JobCard and SponsorRow components`

### Task 16: CelebrationMedallion and confetti (deferred)

### Task 17: CelebrationSection and the Celebrate toast badge (deferred)

### Task 18: Toast motion
**Serves:** R9, R10, NF3
**Files:** `core/ui/src/components/Toast.kt`, `core/ui/test/components/ToastTest.kt`

- [x] Read "Toast · Motion (Celebrate)" in `72:276`, and the toast motion notes on the Toast component (`289:1199`): the spring drop-in values, the badge pop, swipe to dismiss, durations per tone and the top anchor.
- [x] Add a pure `ToastTone.defaultDuration(hasAction: Boolean): SnackbarDuration` (or a millisecond value) per Figma, and use it in `showToast` when no duration is passed.
- [x] In `Android254ToastHost`, add `placement: ToastPlacement = ToastPlacement.Top`. Animate each toast in with Figma's spring (offset and alpha) and pop the badge (scale). Wrap it in `SwipeToDismissBox`, or an equivalent drag, that calls `data.dismiss()`. With reduce motion on, there's no spring or pop: the toast fades in and out instantly.
- [x] Test `defaultDuration` for every tone, with and without an action.
- [x] Previews: the host with a toast of each tone (static), and the reduce-motion variant.
- [x] Commit: `feat: add toast motion`

### Task 19: Single-line control labels (revises Tasks 3, 5, 6, 9, 11, 12)
**Serves:** R11, NF2
**Files:** `core/ui/src/components/Button.kt`, `Chip.kt`, `SegmentedButton.kt`, `StatusBadge.kt`, `ShortcutTile.kt`, `SettingsRow.kt`, `core/ui/README.md`

- [ ] Set `maxLines = 1` and `overflow = TextOverflow.Ellipsis` on: the Button label, the Chip label and count, the SegmentedButton label, the StatusBadge label and count, the ShortcutTile label and meta, and the SettingsRow Value text. Keep labels centred where they're centred now. A label that can shrink must sit in a weighted or `fill = false` slot, so the ellipsis applies instead of overflow.
- [ ] Update the README: remove the "wraps at 200%" notes for Button and Chip, and state the single-line rule for each listed component.
- [ ] Previews: switch the existing long-label 200% samples to show the ellipsis, and add a long-label 200% sample to SegmentedButton, StatusBadge and ShortcutTile where they have none.
- [ ] Commit: `fix: keep control labels on one line`

### Task 20: Spring tokens
**Serves:** R12, R10, NF1
**Files:** `core/ui/src/theme/Motion.kt`, `core/ui/src/theme/MotionCatalog.kt`, `core/ui/src/theme/Android254Theme.kt`, `core/ui/test/theme/MotionTest.kt`, `core/ui/README.md`

- [ ] Check M3 Expressive's spatial and effects spring values (fast, default, slow) against the M3 docs or source, and report any that differ from design.md → Our own spring tokens.
- [ ] Add those springs to `Android254MotionTokens` as dampingRatio and stiffness pairs. Add pure helpers that return a `FiniteAnimationSpec<T>`: `spatialSpec(speed, reduceMotion)` and `effectsSpec(speed, reduceMotion)`, which return `snap()` when reduce motion is on. Add composable shorthands on `Android254Theme.motion` that read `Android254Theme.reduceMotion`. Leave `toastSpring()` as it is.
- [ ] Add `MotionCatalog()`, an interactive preview of every motion token: the six springs, `toastSpring()`, and the duration tokens as tweens. Each row has a labelled track, and tapping it (or a shared "Play" control) moves a circle from point A to point B and back with that token. Effects rows also animate the circle's colour and alpha, so the lack of bounce is visible. Add a reduce-motion toggle that shows the snap. Preview it with `@Android254ComponentPreviews`, for use in interactive mode.
- [ ] Test that each helper returns the expected `spring(...)` for each speed, and `snap()` with reduce motion on.
- [ ] Document the tokens, when to use spatial or effects, and the catalog, in the README.
- [ ] Commit: `feat: add spring motion tokens`

### Task 21: Animate selection controls (revises Tasks 4, 5, 6, 8, 15)
**Serves:** R12, R10
**Files:** `core/ui/src/components/Chip.kt`, `SegmentedButton.kt`, `IconButton.kt`, `Switch.kt`, `JobCard.kt`, `core/ui/README.md`

- [ ] Animate colour changes driven by selection or checked state (container, content, border, Chip count, Switch track and thumb) with `animateColorAsState` on the effects default spec.
- [ ] Make the Chip check and the SegmentedButton check scale and fade in and out with `AnimatedVisibility` on the spatial default spec, so they bounce. The label shifts with the same spec.
- [ ] Switch: slide the thumb and resize it on the spatial default spec, and pop the check in. IconButton: swap the icon (e.g. JobCard's Bookmark ↔ BookmarkFilled) with a scale bounce on the spatial fast spec. JobCard and SettingsRow inherit these and don't change.
- [ ] With reduce motion on, everything snaps (the Task 20 helpers do this). Add one reduce-motion preview per component next to the existing ones.
- [ ] Add an interactive preview per component (Chip, SegmentedButton, IconButton, Switch, JobCard bookmark) that holds its own state, so tapping toggles it and the animation plays. Pure mappers keep their tests unchanged.
- [ ] Update `core/ui/README.md` for Chip, SegmentedButton, IconButton, Switch and JobCard: what animates, which spec it uses, the reduce-motion snap, and the interactive previews.
- [ ] Commit: `feat: animate selection control state changes`

### Task 22: Animate press, focus and enabled (revises Tasks 3, 12 and the shared focus ring)
**Serves:** R12, R10
**Files:** `core/ui/src/theme/StateLayer.kt`, `core/ui/src/theme/FocusRing.kt`, `core/ui/src/components/Button.kt` and the other components that use the pressed overlay, `core/ui/README.md`

- [ ] Fade the pressed overlay and the focus ring with the effects fast spec, in one shared place (the state-layer helper and `Modifier.focusRing`), so Button, IconButton, Chip, SegmentedButton, Card, ListItem, EventCard and ShortcutTile all get it without code in each file. If a component draws its overlay inline, move it to the shared helper.
- [ ] Animate enabled and disabled colour changes with the effects default spec, wherever a component switches colours on `enabled`.
- [ ] With reduce motion on, these snap.
- [ ] Add an interactive preview that shows a Button, a Chip, a Card and a ListItem with an "Enabled" toggle, so pressing, focusing and enabling can be watched fading in and out. Existing tests stay green.
- [ ] Update `core/ui/README.md`: the shared state layer and `focusRing` now fade, which components inherit it, and the interactive preview.
- [ ] Commit: `feat: animate press, focus and enabled states`

### Task 23: Sponsor logos and adaptive wide tile (revises Task 15)
**Serves:** R13, R7, NF1, NF4
**Files:** `core/ui/src/components/SponsorRow.kt`, `core/ui/test/components/SponsorRowTest.kt`, `core/ui/README.md`

- [ ] Add `@Immutable data class SponsorLogo(val iconUrl: String? = null, val wideUrl: String? = null)`. Change `SponsorRow`'s `logo: Painter?` to `logo: SponsorLogo?`; it loads the icon URL with Coil, following Avatar's Coil setup (`Avatar.kt`). Change `SponsorLogoRow` to take `sponsors: List<Sponsor>`, where `Sponsor(name, logo: SponsorLogo? = null)`. The small tiles load the icon URL. The monogram shows while loading, on error, and when there's no URL.
- [ ] `SponsorWideTile` loads and draws the wide logo URL when there is one. While it loads, on error, or with no URL, it shows today's monogram and name on the default plate. It keeps the plate's shape and border.
- [ ] Add pure helpers: `averageLuminance(pixels: IntArray)` (skips pixels below an alpha threshold and returns null when every pixel is transparent), `contrastRatio(l1, l2)` and `wideLogoBackdrop(logoLuminance, plate, inverse)`, which returns the plate when contrast is at least 3:1, and otherwise whichever of the two contrasts more. Put the 3:1 threshold and the sample size in theme tokens.
- [ ] Measure in common code once the wide logo's Coil painter reaches its success state: draw it once into a small `ImageBitmap` through `CanvasDrawScope`, read it with `toPixelMap()`, and `remember` the result keyed on the URL. If the luminance is null (or the load hasn't succeeded), use the plate. If drawing a loaded Coil image into a software bitmap needs a platform-specific request option (e.g. Android hardware bitmaps), stop and report BLOCKED with the options.
- [ ] Test the helpers: a fully transparent image, a light logo and a dark logo on the light and dark plates, and the boundary at 3:1. Keep the existing overflow tests, adapted to `Sponsor`.
- [ ] Previews: wide tiles with a light, a dark and a mid-tone logo, in both themes, plus the monogram fallback and 200%. Feed the logos through Coil's preview hook (`LocalAsyncImagePreviewHandler`, or whatever Avatar's previews use), so no network is needed.
- [ ] Update `core/ui/README.md` for SponsorRow and SponsorLogoRow: the `SponsorLogo` and `Sponsor` types, the wide tile, and how the backdrop is chosen.
- [ ] Commit: `feat: add sponsor logos with an adaptive wide tile`

### Task 24: Interactive toast preview (revises Task 18)
**Serves:** R9, R10
**Files:** `core/ui/src/components/Toast.kt`, `core/ui/README.md`

- [ ] Add `ToastHostInteractivePreview`: a host state and an `Android254ToastHost` over a column of buttons (the core/ui `Button`), one per tone, plus one with an action, each calling `showToast`. A reduce-motion toggle switches `LocalReduceMotion` so both paths can be compared.
- [ ] Keep the existing static previews. Note in the README that this preview is meant for interactive mode.
- [ ] Check in interactive mode that the drop-in, badge pop, swipe to dismiss and per-tone timeouts play, and that reduce motion only fades.
- [ ] Commit: `feat: add interactive toast preview`
