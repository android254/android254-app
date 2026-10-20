# Phase 2: Design

### InlineNote icon centres on the first text line
**Decision:** The icon sits in a box as tall as the first line's line height, taken from the title's `labelLarge`, or from the body's `bodySmall` when there is no title. The icon is centred in that box.
**Why:** Aligning the icon to the top of the Row puts it against the top of the line box, and the line spacing then pushes it off the glyphs. Centring it on the first line keeps it aligned at every font scale and line count.
**Tradeoff:** The icon box's height comes from the text style. If the style changes, so does the alignment, which is what we want.

### Font-scaled icon size is a shared helper
**Decision:** A small helper in `core/ui` turns a base `Dp` into a font-scaled `Dp` (base × `LocalDensity.current.fontScale`). Only InlineNote uses it for now.
**Why:** Other text-adjacent icons will need the same thing later. A pure function can be unit tested.
**Tradeoff:** Toast and StateMessage keep fixed icon sizes, because their icons sit in fixed tiles.

### InlineNote action has no horizontal content padding
**Decision:** The TextButton's horizontal content padding is 0. A 48dp minimum height and width keeps the touch target.
**Why:** The 12dp padding moved the label in from the text column.
**Tradeoff:** The ripple hugs the label horizontally.

### Toast `maxLines` defaults to 2
**Decision:** `maxLines: Int = 2` with `TextOverflow.Ellipsis`, on both overloads.
**Why:** Toasts are for short messages. Two lines leaves room for a short sentence at large font sizes.
**Tradeoff:** Longer messages get cut off. Callers should use an InlineNote or a StateMessage for those.

### StateMessage icon is 40dp
**Decision:** A new `stateIcon = 40.dp` size token, in a 72dp tile.
**Why:** 24dp looked tiny in the tile. 40dp is about 55% of the tile. Figma doesn't give an icon size.
**Tradeoff:** It's our own choice, so it needs design confirmation.

### StateMessage icon change dropped (2026-10-20)
**Decision:** Drop R5. StateMessage keeps `iconLg` in its 72dp tile, and no `stateIcon` token is added.
**Why:** We're keeping StateMessage as it is. The 40dp size was our own guess and never had design confirmation.
**Tradeoff:** The icon stays small in its tile until a designer says otherwise.

### Comma-free test names (2026-10-20)
**Decision:** Add R8: test names under `core/ui/test` contain no commas. Task 7 renames the two from phase 1.
**Why:** Kotlin/Native rejects commas in backticked function names, so the iOS step of `./kotlin test -m ui` fails to compile and the phase's "tests pass" criterion can't be met.
**Tradeoff:** The names read slightly less naturally. The missing Xcode installation is a separate machine-level problem that this doesn't fix.
