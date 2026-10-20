# Phase 2: Walkthrough

## Current state

- Shipped: the Figma icon set (76 icons), the reduce-motion signal, every MVP control, identity, list and card component, toast motion, and the Review 1 revisions (Tasks 19–24): single-line labels, spring tokens with animated states, sponsor logos with an adaptive wide tile, and an interactive toast preview.
- Dropped: R8 (celebrations). Review 1 requested changes; Tasks 19–24 address them, but no second round was held before archiving.
- Open: Toast's TalkBack hold is only partly met, and its reduce-motion fade takes 150ms. EventCard's gradient stops differ from Figma, and its strip draw-in isn't built. Also open: the single-letter Avatar drift, the XS avatar at 200%, the 48dp minimum width for short Topic chips and narrow segments, and Toast's and InlineNote's raw `TextButton`.
- Unverified: the iOS build (no Xcode here; use `./kotlin build -m ui -p android`), TalkBack, the interactive previews (MotionCatalog, StateMotionCatalog, Task 21, toast), a real Android wide-logo load, and the 200% and IconCatalog previews by eye.
- Branch: `phase2-core-ui-components`, stacked on phase 1 (PR #152). The backup tag `backup/phase2-before-rebuild` remains.
- Carried over: none.
- Deferred: Task 16, CelebrationMedallion and confetti, and Task 17, CelebrationSection and the Celebrate toast badge. Both go to a ramble on `drawBehind` and animations, after this phase.

## How to verify

- `./kotlin build -m ui -p android` and `./kotlin test -m ui -p android` pass.
- Task 1: open the `IconCatalog` preview and check that all 76 icons render with their names. Check that StateMessage Empty shows the Event icon, and that InlineNote and Toast Error show the Error icon.
- Task 2: `./kotlin build -m ui -p android` passes. Where Xcode is available, run `./kotlin build` to compile the iOS actual. Check that `SkeletonReduceMotionPreview` shows static bones.
- Task 3: `ButtonTest` passes (6 tests). The Button previews show every style × Enabled and Disabled, with and without an icon, and Filled with glow.
- Task 4: `IconButtonTest` passes. The IconButton previews show 4 styles × selected null/false/true × Enabled and Disabled; Filled selected is visibly different from Filled unselected.
- Task 5: `ChipTest` passes (12 tests). The Chip previews cover every style × selected × Enabled and Disabled, Topic with and without a count, and long labels wrapping at 200%.
- Task 6: `SegmentedButtonTest` passes. The SegmentedButton previews show 2 and 3 segments with each one selected, at 100% and 200%.
- Task 7: `TextFieldTest` and `SearchFieldTest` pass. The previews show TextField single and multiline × Enabled, Focused, Error and Disabled, with a counter and placeholder, and SearchField empty, filled, focused, and with filters (0 and 1 applied). With TalkBack on a device, check that it reads the label then the value, the placeholder only while empty, and the error.
- Task 8: `SwitchTest` passes (4 tests). The Switch previews show checked and unchecked × Enabled and Disabled.
- Task 9: `AvatarTest` and `StatusBadgeTest` pass. The previews show every Avatar size × initials, photo and placeholder; every StatusBadge tone with and without its icon; and the dot and count indicators. Check the XS avatar at 200%.
- Task 10: `ListItemTest` passes. The previews show SectionHeader with and without the overline and action, and ListItem with one, two and three lines × `ListItemIcon` or `Avatar` leading × meta or chevron trailing, plus 200%.
- Task 11: `SettingsRowTest` passes (6 tests). The previews show every trailing variant, plus 200%. With TalkBack, the Switch row reads as one switch with its state, and the Action button is its own node.
- Task 12: `StatTileTest` passes (9 tests; 143 in all). The previews show `Android254Card` static and clickable, StatTile in every tone, and the four Home ShortcutTiles.
- Task 13: `EventCardTest` passes (6 tests; 149 in all). The previews show Featured with and without the RSVP badge and Compact with and without the spots badge, plus 200%. With TalkBack, Featured's info block and its Button are separate nodes.
- Task 14: build and tests pass (no new tests; no pure logic). The previews show PromoCard with and without the badge, TicketCardCompact and TicketCard with a placeholder QR, plus 200%.
- Task 15: `JobCardTest` (3) and `SponsorRowTest` (6) pass. The previews show JobCard saved, unsaved and with a logo, SponsorRow with and without a logo, and SponsorLogoRow with 3 and 4 sponsors, plus 200%.
- Task 18: `ToastTest` passes (170 tests in all). The host previews show each tone settled, plus the reduce-motion variant. On a device: the spring drop-in and badge pop, swipe up or sideways to dismiss, the TalkBack "Dismiss" action, and fade only with reduce motion on.
- Task 19: build and tests pass. In the 200% previews, long labels end in an ellipsis on one line: `ChipEllipsisLabelPreview`, `SegmentedButtonEllipsisLabelPreview`, the Button long-label sample, `StatusBadgeLongLabelPreview` and `ShortcutTileLongLabelPreview`.
- Task 20: `MotionTest` and `MotionSpecsTest` pass (178 tests in all). In interactive mode, `MotionCatalog` shows the six springs, `toastSpring()` and the two tweens. Tap a row or Play all; spatial rows bounce and effects rows don't. The reduce-motion toggle makes every row snap.
- Task 21: build and tests pass (178). In interactive mode, the Chip, SegmentedButton, IconButton, Switch and JobCard bookmark previews toggle on tap. Colours ease on effects, the checks scale and fade in with a bounce, the Switch thumb slides, and the bookmark icon pops. The reduce-motion previews snap.
- Task 22: build and tests pass (181). In interactive mode, `StateMotionCatalog` shows a Button, Chip, Card and ListItem with an Enabled toggle. The pressed overlay and focus ring fade in and out, and enabled colours ease. With reduce motion on, these snap.
- Task 23: `SponsorRowTest` passes (194 tests in all). The wide-tile previews show light, dark and mid-tone logos and the monogram fallback, in both themes, plus 200%. Each logo sits on a backdrop with at least 3:1 contrast. On an Android device, check that a real wide logo loads (as a software bitmap) and picks its backdrop.
- Task 24: build and tests pass (194). In Android Studio interactive mode, open `ToastHostInteractivePreview`. With reduce motion off: each tone drops in on the spring and pops its badge. Swiping up or sideways past 48dp dismisses, and a drag down snaps back. Timeouts are about 4s (Success, Info, Celebrate) and 6s (Warning, Error), and a second toast waits for the first. Undo dismisses. With reduce motion on: only the 150ms fade, with no travel or pop, and the drag still follows the finger. Not yet checked by a human.

## Changes by task

### Task 1: Icon set
- Added 76 `ic_*.xml` vector drawables in `core/ui/composeResources/drawable/`, converted from Figma section `72:234`. Fills are single-colour and tinted at use; the rating faces keep their strokes.
- Added `Android254Icons` (76 `DrawableResource` accessors) and `IconCatalog` in `core/ui/src/icons/`, plus `Android254IconsTest`. The ToastTone icon test moved there from `ToastTest`.
- Icon parameters are now `DrawableResource` instead of `ImageVector`. `TextLineIcon`'s parameter is renamed `imageVector` → `icon`. Toast's Celebrate default is now `star.filled`.
- StateMessage: added `StateMessageType.icon()` (Empty→Event, Error→Warning, Offline→Info). Error and Offline keep phase 1's sample glyphs, because Figma's feedback section wasn't checked for them.
- Added `Sizes.iconCatalogCell = 96.dp`. Removed `material-icons-core` from `core/ui/module.yaml`. Updated `core/ui/README.md`.
- In Figma, the descriptions of `Icon/dark_mode` and `Icon/light_mode` say "warning" (a copy error). The SVG glyphs were used.
- NOTE: the "catalog lists every icon once" test hard-codes 76, so it has to be updated whenever an icon is added.
- NOTE: no test checks the catalog's icon-to-name mapping; only the preview covers it.

### Task 2: Reduce-motion signal
- Added `rememberReduceMotion()` (expect) and `LocalReduceMotion` in `core/ui/src/motion/ReduceMotion.kt`. The Android actual reads `ANIMATOR_DURATION_SCALE` (defaults to 1 when unset); the iOS actual reads `UIAccessibilityIsReduceMotionEnabled()`.
- `Android254Theme` provides the value and exposes `Android254Theme.reduceMotion`.
- `Skeleton` is split into a static bone (alpha 1, no infinite transition) and a pulsing one. Added `SkeletonReduceMotionPreview`. Updated `core/ui/README.md`.
- No unit test, since the task lists none.
- NOTE: the Android actual reads the setting at composition and doesn't observe it, so a mid-session change shows up only on the theme's next recomposition.
- NOTE: the iOS actual is uncompiled (no Xcode here). Confirm it with `./kotlin build`.

### Task 3: Button
- Added `core/ui/src/components/Button.kt`: `ButtonStyle`, `ButtonColorsSpec`, the pure `ButtonStyle.colors()` and `allowsGlow()`, a typed `Button` overload, and a public styled overload that takes `colors` and `horizontalPadding`. Tested in `ButtonTest`.
- Added the internal `core/ui/src/theme/StateLayer.kt` (opacities 0.10, 0.12 and 0.38). Added `Sizes.outlineBorder` (1dp) and `Sizes.focusRing` (3dp). Updated `core/ui/README.md`.
- Figma's trailing icon isn't in the planned API, so it's left out; the README lists it as a follow-up.
- Pressed and focused states come from the interaction source and aren't previewed.
- The Outlined pressed overlay is drawn inside the border, not inset -1dp as in Figma (a 1dp visual difference).
- NOTE: the styled overload applies `glow` without checking `allowsGlow()`; only the typed overload limits glow to Filled. Consider saying so in the README.

### Task 4: IconButton
- Added `core/ui/src/components/IconButton.kt` and `IconButtonTest` (every style × null/false/true). It reuses `ButtonColorsSpec` and the Task 3 tokens; no new tokens. Updated `core/ui/README.md`.
- In Figma, only Standard has a Selected variant. The user chose to honour `selected` for every style. Toggles use M3 1.4.0 toggle colours: Filled is surfaceContainer/onSurfaceVariant when unselected and primary/onPrimary when selected; Tonal is secondaryContainer when unselected and secondary/onSecondary when selected; Outlined has an outlineVariant border when unselected and is inverseSurface when selected. Non-toggles keep Figma's colours.
- `selected` is now `Boolean? = null` instead of the task's `selected = false`, so a plain Filled button (Figma's primary) can be told apart from an unselected toggle. Toggles use `selectable` semantics.
- Figma's filled-glyph swap on selected Standard isn't in the API. The README tells callers to pass `BookmarkFilled`.
- The selected Outlined disabled container uses onSurface at 12% (M3 uses 10%), to match the other styles.
- Fix round: removed commas from two test names, which Kotlin/Native rejects.
- NOTE: the Tonal and Outlined selected colours weren't checked against the M3 token source by the reviewer.

### One-off: StateMessage uses Button (user request, not in tasks.md)
- `StateMessage.kt` draws its action with `Button`. `StateMessageActionStyle` is removed in favour of `ButtonStyle`: Empty is Tonal, Error and Offline are Outlined (as Figma `70:228`–`70:259` shows).
- `StateMessageTest`, the previews and `core/ui/README.md` are updated. The README's stale `ImageVector` and `Icons.Filled` examples are now `DrawableResource` and `Android254Icons`.
- NOTE: the action now looks like Button (primaryContainer for Tonal, with Button's own padding) instead of Material's `FilledTonalButton` and `OutlinedButton`. Worth a visual check.

### Task 5: Chip
- Added `core/ui/src/components/Chip.kt` and `ChipTest` (12 tests). Added `Sizes.chipHeight` (32dp) and `Sizes.chipCountHeight` (20dp). Updated `core/ui/README.md`.
- Figma's Topic has a count pill that the planned API didn't have. The user chose `count: String? = null`, honoured only for Topic (`showsCount()`), with colours from `countColors()` and Topic's mono label from `labelStyle()`.
- Assist ignores `selected` (`allowsSelected()`, user decision). Only chips that allow selection use `selectable` semantics. `showsCheck()` is true for a selected Filter or Topic.
- Topic Disabled and Topic selected-Pressed are derived from the shared state rules (user decision) and marked as derived in the KDoc and README.
- At 200%, labels wrap instead of following Figma's no-wrap (NF2).
- NOTE: the check mark on a selected Topic hasn't been confirmed against Figma `64:110`.
- NOTE: a Topic chip with a very short label and no count could be narrower than 48dp (`Chip.kt:178`). Adding `defaultMinSize(minWidth = touchMin)` to the outer Box would fix it.

### Task 6: SegmentedButton
- Added `core/ui/src/components/SegmentedButton.kt` and `SegmentedButtonTest`. Added `Sizes.segmentedHeight` (40dp) and `Sizes.segmentedCheck` (18dp). Updated `core/ui/README.md`.
- Figma `134:656` and `134:663` fit the planned API. The selected segment has a check and secondaryContainer, on a 40dp pill.
- Besides `segmentShape`, added a pure `segmentCorners(index, count)` that returns plain booleans, so the corner logic can be tested on values. Both are tested.
- Each segment has a 48dp touch target, with its 40dp visual inset 4dp. The row grows at 200% so labels don't clip. Segments are `selectable` with `Role.RadioButton`, inside a `selectableGroup`.
- Figma has no pressed or focus states, so they reuse the shared Button rules.
- NOTE: segment height is at least 48dp, but width comes from `weight(1f)` and isn't enforced. Many options in a narrow container could go under 48dp; `widthIn(min = touchMin)` would guarantee it.
- NOTE: the iOS compile wasn't verified for this task.

### Task 7: TextField and SearchField
- Added `TextField.kt`, `SearchField.kt`, `TextFieldTest` and `SearchFieldTest`. Added `Sizes.fieldMinHeight` (56), `fieldMultilineMinHeight` (136) and `fieldFocusBorder` (2), and `StateLayer.disabledFieldOpacity` (0.60). Updated `core/ui/README.md`.
- Both fields are built on `BasicTextField` with Figma's measurements (the 2dp error border and the 3dp search ring), not on M3's OutlinedTextField or SearchBar.
- User decisions beyond the task API: TextField `maxLength: Int?` (a counter through the pure `counterText`, with input capped) and `placeholder: String?` (pure `showPlaceholder`); SearchField `onFilters` and `appliedFilters` (the Filters IconButton is a selected toggle when filters are applied, with a "N applied" stateDescription through a pure helper).
- The counter stays visible in Error and Disabled (faded to 38% in Disabled), as Figma `68:224` and `68:231` draw it.
- Fix rounds (accessibility): the error semantics moved onto the field node. There's no `contentDescription` on either BasicTextField, because it can replace the typed value in the announcement. The label and field are merged (`mergeDescendants`), M3 style. The placeholder is composed only while the value is empty, so TalkBack reads it only then (user decision).
- NOTE: once a query is typed, SearchField has no accessible name. A fix is a `contentDescription` ("Search") on the search icon. Don't put one on the field itself.

### Task 8: Switch
- Added `core/ui/src/components/Switch.kt` and `SwitchTest` (4 tests). Added seven Switch size tokens to `Sizes`. Updated `core/ui/README.md`.
- Figma's Checked × State variants fit the planned API. The pure `switchColors(checked, colorScheme)` gives the colours; disabled is `switchAlpha(enabled)` = 0.38 over the whole control, as Figma's group opacity.
- `toggleable(role = Role.Switch)` applies only when `onCheckedChange` is non-null. When it's null, the Switch has no semantics, because the row (SettingsRow) is the touch target.
- The outer box is at least 48dp both ways, around the 52×32 track. The check reuses `Android254Icons.Check`.
- The unchecked thumb inset (10dp) comes from reading Figma's CSS and wasn't checked against the frame.
- NOTE: there's no focus ring or press feedback (`indication = null`), because Figma draws none. Keyboard and D-pad users can't see focus. A follow-up could reuse the shared `focusRing`.
- NOTE: with `onCheckedChange = null`, the disabled state isn't exposed to accessibility. That's consistent with the SettingsRow use.

### One-off: SearchField "Search" label (user request, not in tasks.md)
- `SearchField.kt`: the search icon has contentDescription "Search" and sits with the BasicTextField in an inner Row with `mergeDescendants`. TalkBack reads "Search, <placeholder or query>" as one stop. The clear and Filters buttons stay separate nodes. Updated `core/ui/README.md`.
- The label is hardcoded, like the clear and Filters labels.
- NOTE: the inner `semantics(mergeDescendants = true)` on the BasicTextField is now redundant, though harmless.

### One-off: Switch focus ring (user request, not in tasks.md)
- `Switch.kt`: while focused and focusable (`onCheckedChange != null && enabled`), the track draws `Sizes.focusRing` (3dp) in onSurface on its pill shape, the same as Button, IconButton, Chip and SegmentedButton. It's inside the track, so layout and the 48dp target don't change. `indication = null` stays.
- The body is split into an internal stateless `SwitchContent` with a `showFocus` flag. The previews add focused checked and unchecked samples. `core/ui/README.md` marks the ring as derived from the shared rule, not Figma.
- NOTE: the ring's contrast against the checked primary track is below 3:1 (2.59:1 light, 1.32:1 dark), the same as the other controls on primary fills. Against the surface it's over 14:1.

### Task 9: Avatar and StatusBadge
- Added `Avatar.kt`, `StatusBadge.kt` (with `DotIndicator` and `CountIndicator`), `AvatarTest` and `StatusBadgeTest`. Added `Sizes.avatarXs` to `avatarXl` (24, 32, 40, 48 and 64dp), `badgeDot` (6dp) and `badgeCountMin` (16dp). Updated `core/ui/README.md`.
- Avatar follows Figma `65:70` (Initials, Placeholder and Photo × XS–XL). Its initials use the existing typography roles. The name is the avatar's merged accessible label.
- StatusBadge (user decisions): the tones are Figma's `Primary`, `Success`, `Warning`, `Error` and `Neutral`, and the signature is `StatusBadge(label, modifier, tone, showIcon = false)`. The glyph is fixed per tone through a pure `StatusBadgeTone.icon()` (bolt, check_circle, schedule, error and info) and is decorative.
- The placeholder glyph colour (onSurfaceVariant) is inferred, not checked against Figma.
- NOTE: the Photo preview uses a flat `ColorPainter`, because there's no portrait asset.
- NOTE: the XS avatar is a fixed circle, so its initials may clip at 200%.
- NOTE: there's no decorative flag on Avatar, and the dot and count indicators have no accessibility label (the screen has to describe them).

### One-off: shared outset focus ring (user request, not in tasks.md)
- Added `core/ui/src/theme/FocusRing.kt` (`Modifier.focusRing`) and `Sizes.focusGap` (2dp). When focused, it paints only outside the shape: a 2dp `surface` gap, then the 3dp `onSurface` ring, about 5dp out in total. The fill, the control's own border and its content are untouched. Own borders no longer swap for the ring when focused.
- Moved onto it: Button, IconButton, Chip, SegmentedButton (the focused segment gets zIndex 1), Switch and SearchField. TextField keeps its 2dp focused border, which is a field state, not a ring.
- Contrast (light / dark): the ring is 16.32 / 14.32 against the surface and the gap; the gap is 6.30 / 10.87 against a primary fill. The ring never touches the fill.
- The first attempt (a halo outside an inside ring) didn't fix the contrast. The user chose the outset ring with a gap. There were two README fix rounds, the second escalated to Sonnet.
- NOTE: the ring spills up to 5dp past Button, the sides of Chip and Switch, SearchField, and SegmentedButton's ends. Parents mustn't clip flush; the README gives guidance (inner padding, contentPadding).
- NOTE: on SegmentedButton's inner sides, the group's 1dp outline crosses the ring band. This is cosmetic and was accepted.

### One-off: Avatar initials centring (user report, not in tasks.md)
- The user reported a single initial sitting left of centre. Cause found: Compose adds letter-spacing after the last glyph too, so the initials sit left by half a tracking (0.15dp at XS, 0.1dp at SM, 0 at MD and LG; XL's negative tracking shifts right).
- `Avatar.kt`: a pure internal `initialsCentreOffset(style, density)` (half the letter-spacing, sp or em, following font scale), applied with `absoluteOffset` so it's also right in RTL. Tested in `AvatarTest`. `AvatarPreviewProvider` adds a single-letter "amani" sample per size.
- Fix round: `offset` → `absoluteOffset` (RTL), plus an em test.
- Because of a commit mix-up, this fix sits in the Task 9 commit together with Avatar.
- NOTE: the correction is sub-pixel. The visible drift the user saw isn't explained by the code (layout centred, `initialsOf` returns "A", Inter's "A" has symmetric bearings). It's open until there's a screenshot.

### One-off: Avatar images through Coil (user request, not in tasks.md)
- `Avatar.kt`: the base is `Avatar(name, modifier, size, model: Any? = null)`, loaded with Coil's `SubcomposeAsyncImage`. Initials or the placeholder show while loading, on error and when `model` is null. Overloads: `imageUrl: String` (delegates to the base) and `image: Painter` (drawn directly, no Coil; replaces the old `image: Painter?`). Previews never reach Coil.
- Dependencies in `libs.versions.toml`: Coil 3.6.3, Ktor 3.6.0. `core/ui` adds `coil-compose` only. `androidApp` and `iosApp` add `coil-network-ktor3` plus their engine (OkHttp, Darwin) and set the singleton `ImageLoader` in `MainActivity` and `ViewController` (a three-line builder, duplicated per platform because the engine is platform-specific). README Avatar section updated.
- Checks: ui build, 121 tests and the `androidApp` Android build pass. iOS not built.
- NOTE: while loading, the container stays `primaryContainer` (when there are initials), so it shows through transparent parts of a loaded photo.

### Task 10: SectionHeader and ListItem
- Added `SectionHeader.kt`, `ListItem.kt` (with `ListItemIcon`), `ListItemTest` (pure `listItemLineCount` and `listItemMinHeight`). Added `Sizes.listItemOneLine`/`TwoLines`/`ThreeLines` (56, 72, 88dp). Updated `core/ui/README.md`.
- First attempt BLOCKED on a Figma mismatch (NF5). User decisions: `overline` above the headline replaces `tertiary`; add `ListItemIcon(icon)` for Figma's 40dp leading tile; keep the shared outset `focusRing`.
- A follow-up round checked against Figma (`68:263`, `68:201`) and fixed overline colours (primary), headline style (`titleSmall`), text-line gap (2dp), vertical padding (8/12dp), alignment (top for three lines) and chevron size (24dp). Re-reviewed: PASS.
- The SectionHeader title is a heading; the action shows only with both label and callback. The row is `Role.Button` when clickable, and every row merges its descendants.
- NOTE: because rows merge, an interactive control in `trailing` is folded into the row's node. The README doesn't yet say `trailing` is for display content. SectionHeader has no tests (no logic).

### Task 11: SettingsRow
- Added `SettingsRow.kt` (`SettingsRowTrailing`, pure `titleColor`, `SettingsRow`) and `SettingsRowTest` (6 tests). `ListItem.kt` now has an internal `ListItemBase` (headline style and colour, toggle, merge flag); public `ListItem` keeps its API and look. README: SettingsRow section, and `trailing` is for display content.
- First attempt BLOCKED on Figma (`188:16476`): a regular-weight headline and an `error` Destructive title, which ListItem's fixed headline couldn't express. User decision: an internal base, not public styling params. Leading icon is Figma's bare 24dp glyph, not `ListItemIcon`.
- Switch row: the whole row is `toggleable(Role.Switch)`, and the trailing Switch is display-only. Action row: `onClick` is ignored, so the Button keeps its own TalkBack node (fix round after review).
- NOTE: the leading icon colour (onSurfaceVariant) is assumed from the render, not a Figma variable. The class KDoc and README opening still say "the whole row is the touch target", which isn't true for Action rows.

### Task 12: Card container, StatTile and ShortcutTile
- Added `Card.kt` (`Android254Card`), `StatTile.kt` (`StatTileTone`, pure `valueColor` and `icon`), `ShortcutTile.kt` and `StatTileTest` (9 tests). Added `shapes.tile` (16dp) and `shapes.iconTile` (10dp), and `Sizes.cardMaxWidth` (560), `shortcutTileMinHeight` (56), `shortcutTilePaddingStart` (10) and `shortcutIconTile` (32). The showcase has the new shapes. README: the card recipe (it was missing) and the three component sections.
- First attempt BLOCKED on Figma. User decisions: radii follow Figma; the other content cards in `72:269` are 24dp, so `shapes.card` stays 24dp, and only the tiles use 16dp. ShortcutTile gains `meta: String? = null` and a built-in 32dp icon tile; its width is the caller's (Figma's 160dp isn't fixed). StatTile's component is frame `187:11430` and its siblings, not `72:248` (the section).
- Clickable card and tile: one merged `Role.Button` node, pressed overlay, shared `focusRing`. `Android254Card` caps at 560dp and hugs its content, so callers pass `fillMaxWidth()`.
- NOTE: StatTile's tone glyph is decorative, so TalkBack doesn't say the tone; the label has to carry it (documented). Accepted by review; a `stateDescription` could come later with localised strings. `Android254Card` has no minimum height. EventCard and TicketCard radii weren't checked.

### Task 13: EventCard
- Added `EventCard.kt` (`EventCardFeatured`, `EventCardCompact`, pure `avatarStack` returning an `AvatarStack` data class) and `EventCardTest` (6 tests). Added `Sizes.eventDateBlockWidth` (56), `eventDateBlockHeight` (64), `avatarStackOverlap` (8) and `avatarStackBorder` (2). README: EventCard section.
- Figma: component set `69:197` (Featured `69:152`, Compact `69:181`) inside `72:269`. `search_design_system` only finds published components, so on-canvas nodes were read via `72:270`.
- Featured: the info block above the button is one merged `Role.Button` node with the pressed overlay and focus ring; the primary Button (Filled, no glow) is its own node. Compact: the whole card is the target. Avatars are decorative; "+N going" carries the meaning. The date block uses `MaterialTheme.shapes.medium`.
- NOTE: the brand strip uses `brand.kotlinGradient`, whose stops differ from Figma's (open for the user). Featured's BrandAccent draw-in motion (700ms, once per session, off with reduce motion) isn't built. "+N going" is hard-coded English, like other components.

### One-off: centred Button labels (user report, not in tasks.md)
- `Button.kt`: the icon and label are centred as a group when the button is wider than its content (`Arrangement.spacedBy(space8, CenterHorizontally)`), and wrapped labels centre line by line (`TextAlign.Center`). EventCardFeatured's full-width Button, StateMessage, SectionHeader and SettingsRow pick it up. Previews add full-width and long-label samples. README Button section updated.
- No unit test for centring; the previews are the check.

### Task 14: PromoCard and TicketCard
- Added `PromoCard.kt` and `TicketCard.kt` (`TicketCardCompact`, `TicketCard`). Added `extendedColors.qrPlate` (white in both themes, so the QR scans in Dark) with a showcase swatch, and `Sizes.ticketQrCompact` (64), `ticketQrPlateCompact` (6), `ticketQrFull` (216) and `ticketQrPlateFull` (12). README: both sections and the token row.
- Figma: PromoCard `70:210`; TicketCard `199:5121` (Compact `199:5103`, Full `199:5113`); QR placeholder `134:671`.
- PromoCard isn't on `Android254Card` (Figma has no border or shadow): the card recipe on `primaryContainer`, `shapes.card`, no click target, and its Button is its own node. `icon = null` shows the Campaign glyph. TicketCardCompact is a clickable `Android254Card`; TicketCard pads `cardPadding` + 8dp (24dp, as Figma).
- NOTE: Figma's TalkBack label for the full ticket ("Your ticket for <event>, <name>, ticket number <no>") isn't met; the QR is the caller's own node and labelled by the caller (documented). A `contentDescription` or merge could come later. Figma's optional "Presented by" line is omitted. The ticket shadow is `elevation.level1` (near Figma, not exact).

### One-off: centred Chip and SegmentedButton labels (user request, not in tasks.md)
- `Chip.kt` and `SegmentedButton.kt`: same fix as Button (centred arrangement, `TextAlign.Center`). Wrapped labels now centre, and a segment's check and label stay a centred group. New previews: `ChipWrappedLabelPreview` and `SegmentedButtonWrappedLabelPreview`. README: one sentence each.
- NOTE: a Chip given `fillMaxWidth()` stays a wrap-content pill centred in the wider box (unchanged); it doesn't stretch. Stretching the pill would be a design decision. `ChipWrappedLabelPreview` isn't the last preview in `Chip.kt`.

### Task 15: JobCard and SponsorRow
- Added `JobCard.kt` (pure `jobTagTone`), `SponsorRow.kt` (`SponsorRow`, `SponsorLogoRow`, pure `sponsorMonogram` and `sponsorLogoStack`, which reuses `avatarStack`), `JobCardTest` (3) and `SponsorRowTest` (6). `ListItemBase` gained nullable `overlineColor` and `supportingStyle` (public ListItem unchanged). Added `Sizes.logoTile` (48), `sponsorMark` (28), `sponsorMarkWide` (20), `sponsorOverflowWidth` (64) and `shapes.mark` (6dp). README: both sections and the sizes row.
- Figma: JobCard `69:230`; SponsorRow set `193:780` (frame `72:249`); SponsorLogo `193:741`.
- JobCard's bookmark is an `IconButton` with `selected = saved`, a sibling of the merged clickable body, so it's its own node and TalkBack announces selected or not selected (README corrected in a fix round). SponsorLogoRow tiles are display-only (no onClick in the API); the overflow tile reads "N more sponsors". `SponsorLogoRow` requires `maxVisible >= 2`.
- NOTE: Figma's JobCard Featured label and Verified check aren't built (not in the task API). Logos are Painter only; add a Coil `model` overload when URLs arrive. The monogram uses `titleSmall` (no Space Grotesk 16 role).

### Task 18: Toast motion
- Added `theme/Motion.kt` (`Android254MotionTokens` from Figma's Motion variables: duration short 150 and medium 300, stagger 40, bounce 0.4 → `toastSpring()` with damping 0.6 and stiffness 438.6) and `Android254Theme.motion`. `Toast.kt`: pure `ToastTone.defaultDuration(hasAction)` (4000ms Success, Info and Celebrate; 6000ms Warning and Error), `ToastPlacement` (Top default), the 24dp spring drop-in, badge pop 0.6 → 1 after 40ms, exit 24dp up with a 150ms fade, a custom swipe up or sideways (48dp threshold), and the top anchor 8dp below the status bar. `ToastTest` covers every tone with and without an action. README: Toast host and motion, and the stale tones table fixed (Error, StarFilled, `DrawableResource`).
- Figma: Toast `289:1199` (motion notes in its description). The Celebrate medallion in `72:276` belongs to Tasks 16–17 and wasn't used; only the existing star badge pops.
- Fix round: Material3's `SnackbarHost` added its own scale and fade (a pop even with reduce motion on), so the host now renders `hostState.currentSnackbarData` directly, with a polite live region on the pill. Host previews render the settled state. The timer uses `calculateRecommendedTimeoutMillis`, so TalkBack users get extended timeouts again.
- NOTE: the "Dismiss" accessibility action label is hard-coded English. Haptics aren't built. If the host leaves composition mid-toast, the queue stays blocked (as with `SnackbarHost`).

### Task 19: Single-line control labels
- `maxLines = 1` and `TextOverflow.Ellipsis` are set on the labels of Button, Chip (label and count), SegmentedButton, StatusBadge (label, and `CountIndicator`'s count), ShortcutTile (label and meta) and the SettingsRow Value. Labels that can shrink sit in `weight(1f, fill = false)` slots.
- Button's KDoc now says the label is single-line (fix round). The README has a new "Single-line control labels" section; the wrap notes for Button, Chip and SegmentedButton are replaced.
- Previews: Chip's and SegmentedButton's long-label previews are renamed `...EllipsisLabelPreview`. `StatusBadgeLongLabelPreview` and `ShortcutTileLongLabelPreview` are new. SegmentedButton already had a long-label sample, so no new one was added.
- NOTE: `CountIndicator` was made single-line too, slightly beyond the task's list but within its intent.
- NOTE: the 200% previews were checked by reading the code, not by eye.

### Task 20: Spring tokens
- The M3 Expressive values were checked against the material3 1.4.0 source (`ExpressiveMotionTokens.kt`) and match design.md. Spatial: fast 0.6/800, default 0.8/380, slow 0.8/200. Effects: fast 1.0/3800, default 1.0/1600, slow 1.0/800.
- `Motion.kt` adds `SpringToken`, `MotionSpeed`, and the pure `spatialSpec` and `effectsSpec` (which snap under reduce motion). The composable `spatial()` and `effects()` shorthands are on `Android254MotionTokens`. `toastSpring()` is unchanged.
- `MotionCatalog.kt` is the interactive catalog, with Play all and a reduce-motion switch. Tests are in `core/ui/test/theme/MotionTest.kt`, and the README has a motion section.
- One-off (user request, not in tasks.md): Toast's reduce-motion handling moved to `core/ui/src/motion/MotionSpecs.kt` (`motionSpringsOn`, `toastFadeSpec`, `toastEnterSpec`), tested in `MotionSpecsTest`. `Android254ToastHost` uses it; it's a pure refactor, and Toast's results are unchanged.
- NOTE (reviewer): `toastFadeSpec` and `toastEnterSpec` have toast-specific names, but `motionSpringsOn` is generic. Rename the fade helper if another component ends up reusing it.

### Task 21: Animate selection controls
- Chip, SegmentedButton, IconButton and Switch animate their colours with `animateColorAsState` on `motion.effects()`. They use only the Task 20 helpers, with no new reduce-motion checks.
- The Chip and SegmentedButton checks use `AnimatedVisibility` (scale and fade on spatial default, plus expand and shrink horizontally, so the label shifts). The Switch thumb slides and resizes, and its check pops in. IconButton swaps its icon with `AnimatedContent` on spatial fast, with a 0.6 scale pop.
- Chip and IconButton always apply the border, with an animated colour that's transparent when unused. They animate their final colours, so enabled changes already animate there, which overlaps Task 22.
- JobCard gains only previews (bookmark-only), since it inherits IconButton's animation. All five have an interactive preview and a reduce-motion preview. The mappers and their tests are unchanged, and the README is updated.
- NOTE (reviewer): an `IntSize` import in SegmentedButton.kt is out of alphabetical order (cosmetic only).

### Task 22: Animate press, focus and enabled
- `StateLayer.kt` gains `Modifier.stateLayer(overlay, active, shape)` and a pure `Color.withStateProgress`. `FocusRing.kt` fades the ring on effects fast. Both use `motion.effects`, with no new reduce-motion checks.
- Button, Chip, IconButton, SegmentedButton, Card, ListItem, EventCard, JobCard and ShortcutTile now draw their pressed overlay through `stateLayer`. JobCard had its own inline overlay, so it moved too.
- Enabled colours animate on effects default in Button, plus the whole-control alpha in TextField and Switch. Chip and IconButton were already covered by Task 21.
- `StateMotionCatalog.kt` is the interactive preview. Card and ListItem have no enabled state, so the toggle there makes them non-clickable. `StateLayerTest` is added, and the README is updated. Unused `Color` imports were removed.
- NOTE (reviewer): `StateLayerTest` covers only `withStateProgress`. The fades of `stateLayer` and `focusRing` have no automated test, and the task doesn't require one.

### One-off: MotionCatalog as a LazyColumn (user request, not in tasks.md)
- `MotionCatalog` is now a `LazyColumn` with stable keys (`reduce-motion`, `play-all`, then each row's label). Each row's `Animatable` and job moved into a private `MotionCatalogPlayer` above the list, so Play all reaches rows that are scrolled off screen. The README notes this.
- `StateMotionCatalog` has the same scrolling-column shape, but it was left unchanged (not asked for).
- NOTE (reviewer): the list uses `fillMaxSize()` where the old column used `fillMaxWidth()`. The old column scrolled vertically, so it already needed a bounded height. The preview is unrendered.

### Task 23: Sponsor logos and adaptive wide tile
- `SponsorLogo(iconUrl, wideUrl)` and `Sponsor(name, logo)` are in `SponsorRow.kt`. `SponsorRow`'s 48dp tile loads `iconUrl` through Coil, and shows the monogram while loading, on error and without a URL.
- User decision (BLOCKED → option a): Coil returns hardware bitmaps by default on Android, so the expect/actual `measurableLogoOptions()` (`core/ui/src/components/SponsorLogoRequest.kt`, with actuals in `src@android` and `src@ios`) sets `allowHardware(false)` on Android for the wide-logo request only. The iOS actual is a no-op. There's a single load, and one painter both displays and is measured.
- User decision: `SponsorLogoRow` tiles use `sponsorRowLogoUrl(logo)` = `iconUrl ?: wideUrl`, with the monogram as the last fallback. `SponsorWideTile` draws whatever URL it's given.
- Backdrop: the logo is drawn into a 32px `ImageBitmap` and read with `toPixelMap()`. `averageLuminance` (skips alpha < 128), `contrastRatio` and `wideLogoBackdrop` (3:1, else the plate or `inverseSurface`, whichever contrasts more) pick the backdrop. The tokens are `Android254Theme.logoBackdrop` (`LogoBackdrop.kt`). The measurement is remembered per painter (and, since a later one-off, per URL).
- Loading moved into the public composables. The stateless `SponsorRowBody`, `SponsorWideTileBody` and `SponsorLogoRowLayout` take painters, so the previews inject flat-colour painters the way Avatar's do, rather than going through Coil's preview handler. README updated.
- Took a resume after the implementer hit its turn limit; no escalation.
- NOTE (reviewer): R13's Check mentions a transparent wide logo preview. There's no such preview, but the `averageLuminance` test covers the case.

### One-off: StateMotionCatalog as a LazyColumn (user request, not in tasks.md)
- `StateMotionCatalog` is now a `LazyColumn` that follows `MotionCatalog`'s pattern (`fillMaxSize`, horizontal `screenMargin` padding, `stackGap` spacing) with stable keys. The `enabled` toggle stays in `rememberSaveable` above the list. The README notes this.

### Task 24: Interactive toast preview
- `ToastHostInteractivePreview` (private, `@Android254ComponentPreviews`, at the bottom of `Toast.kt`) has one core/ui `Button` per `ToastTone`, plus "Show with action" (Undo), each calling `showToast`. A reduce-motion `Switch` starts from the platform value and switches `LocalReduceMotion`. The existing static previews are kept. The README notes that this preview is for interactive mode.
- The diff is additive only (new imports and the preview).
- Fix round: the first review found `Android254ToastHost` outside the `LocalReduceMotion` provider, so the switch did nothing. It now sits inside the provider.
- NOTE (reviewer): the provider around the buttons column is now redundant, since the buttons only call `showToast`. It's harmless.
- The interactive-mode check (the task's third step) was ticked but needs a human. See How to verify.

### One-off: logo backdrop keyed on the URL (user request, not in tasks.md)
- `rememberLogoBackdrop(logo, logoUrl)` now uses `remember(logo, logoUrl)`, so a reused Coil painter can't keep a stale luminance for a new URL. `SponsorWideTileBody` gains a trailing `logoUrl: String? = null`, which `SponsorWideTile` passes through, so the previews are unchanged.
- NOTE (reviewer): nothing tests the stale-painter case (not asked for).

### One-off: README Toast duration text (user request, not in tasks.md)
- The prose under the README's Toast sample now gives `showToast`'s parameter as `durationMillis: Long? = null` (it said `duration`). The code block was already correct.

## Deviations from spec

- NF5 (Figma first), Task 4: IconButton's selected colours for Tonal, Filled and Outlined, and the colours of every unselected toggle, come from M3, because Figma doesn't draw them. The user decided this. Update them when Figma adds those variants.
- NF5, Task 5: Topic chip's Disabled and selected-Pressed states are derived from the shared state rules because Figma doesn't draw them (user decision). Chip gained a `count` parameter that the task API didn't list.
- R4, Task 7: TextField gained `maxLength` and `placeholder`, and SearchField gained `onFilters` and `appliedFilters`, beyond the task's API (user decisions, to match Figma). SearchField's placeholder isn't kept as the label after typing, unlike Figma's note.
- R5 and NF5, Task 9: StatusBadge has no `icon` parameter. The glyph is fixed per tone, as Figma requires, and shown with `showIcon` (user decision). The brand tone is `Primary` (Figma), not `Brand`. The Avatar Photo preview uses a flat colour instead of Figma's placeholder portrait, because the asset isn't in the repo.
- R6 and NF5, Task 10: `ListItem` has `overline` instead of `tertiary` (Figma has no third line below the supporting text), and adds `ListItemIcon` (user decisions). Focus uses the shared outset ring, not Figma's 3dp inset border.
- R6, Task 11: `SettingsRow` ignores `onClick` for Switch rows (the row toggles) and Action rows (only the button acts).
- R7 and NF5, Task 12: ShortcutTile has an extra `meta` parameter and a built-in icon tile (user decisions, from Figma). StatTile and ShortcutTile use a 16dp tile shape, not the card's 24dp, as Figma does.
- R7, Task 13 (allowed by the task): `attendees`, `extraAttendees` and `sessionsLabel` have defaults, `onClick` is required on both cards, and `avatarStack` returns an `AvatarStack` data class.
- R7, Task 14: PromoCard isn't built on `Android254Card` (Figma has no border or shadow) and shows a default Campaign glyph when `icon` is null. TicketCard takes the event and date as two lines, where Figma draws one.
- NF5, Task 15: SponsorLogoRow's wide tile name is `labelLarge` (14sp) and its gap 4dp, where Figma has Space Grotesk 15 and 6dp; the type and spacing scales have no 15sp or 6dp step. SponsorRow is at least 88dp tall with a 16dp side inset (from ListItem), where Figma has 86dp and no inset.
- R9, Task 18: `defaultDuration` returns milliseconds (a `Long`), and `showToast` takes `durationMillis: Long? = null`, because `SnackbarDuration` can't express 6s. Swipe is a custom drag, since `SwipeToDismissBox` is horizontal only. The host no longer uses `SnackbarHost`. Figma's TalkBack hold for toasts with an action is only partly met. Reduce motion fades over 150ms rather than instantly.
- Task 23: `SponsorLogoRow` tiles load `iconUrl` first, then `wideUrl` (user decision). The task said the small tiles load the icon URL.
