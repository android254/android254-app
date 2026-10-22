# Phase 4: Design

### Build on the ramble branch
**Decision:** `phase4-celebrations` is cut from main and merges `ramble/celebration-animations` in its first commit. Tasks close the gaps; they don't rebuild the ramble code.
**Why:** The ramble code already builds, passes the tests (206) and lint, and was checked against Figma by eye. Rebuilding it would repeat working code. (Ramble `celebration-animations`.)
**Tradeoff:** The ramble code wasn't reviewed task by task. The phase review covers R1, R2 and R4 as a whole instead.

### One timeline per celebration, read in the draw phase
**Decision:** Each celebration runs one constant-speed clock (`rememberTimelinePlayback`), and every layer reads its own `TimelineWindow` of it, only inside drawing (`drawWithCache`/`onDrawBehind`, or the lambda form of `graphicsLayer`). Springs become easing curves with `springEasing`.
**Why:** It mirrors Figma's keyframe tracks one to one, any frame can be shown in a preview, and a running burst never recomposes. (Ramble `celebration-animations`.)
**Tradeoff:** Springs on the timeline don't respond to interruption the way a live `spring()` would. A celebration plays once and isn't interrupted, so this doesn't matter.

### Keyframes win over descriptions
**Decision:** Where Figma's component description contradicts its keyframes (the Celebration says 13 confetti pieces and a 0.6 → 1 scale; the keyframes have 12 and 0.3 → 1), the code follows the keyframes.
**Why:** The keyframes are what the prototype plays and what the designer sees. (Ramble `celebration-animations`.)
**Tradeoff:** The description stays wrong until the designer updates it. This is listed in the walkthrough's follow-ups for the designer.

### The accent gradient stays `kotlinGradient`
**Decision:** The medallion and the Celebrate badge use `brand.kotlinGradient` (`#7F52FF → #C757BC → #FF7597`), not the `#7F52FF / #C711E1 / #E44857` stops Figma's fills use.
**Why:** `docs/brand.md` reserves those stops for the K mark and forbids them for accents. Figma's fills break that rule. (Ramble `celebration-animations`.)
**Tradeoff:** The medallion's colours differ slightly from Figma's render until the designer switches the fills to the accent style.

### The toast's confetti drifts out after the badge rests
**Decision:** The Celebrate toast follows Figma's motion storyboard (`289:25594`): the toast enters at 0ms, the badge overshoots at 180ms and rests at 300ms, and then the confetti drifts out. The specks start at 300ms, one stagger step apart.
**Why:** The storyboard is the only Figma motion source for the toast. The ramble's 80ms start predated finding it.
**Tradeoff:** The burst ends about 900ms in. That's still well inside the 4s timeout.

### Toast confetti under reduce motion is drawn at rest
**Decision:** With reduce motion on, the Celebrate toast fades in with its specks already at rest. Nothing moves.
**Why:** Figma's "fade only, no confetti" is read as no confetti movement, which matches the Celebration's "no confetti movement". (Ramble `celebration-animations`.)
**Tradeoff:** If the designer means no specks at all, it's a one-line change: pass no playback under reduce motion.

### Haptics are timed side effects and ignore reduce motion
**Decision:** Haptics go through `LocalHapticFeedback` from a `LaunchedEffect`. They never run in draw code, and they still play under reduce motion.
**Why:** Haptics aren't motion, and the platform's own haptics setting already governs them. (Ramble `celebration-animations`.)
**Tradeoff:** None known.

### White on the brand gradient is a brand token
**Decision:** Add `BrandColors.onGradient` (white, Figma neutral-100, the same in both themes) for content on `kotlinGradient`. Celebration sizes and confetti geometry move to `theme/Android254CelebrationTokens.kt`.
**Why:** `docs/architecture.md` keeps raw values in `theme/` so "bind, never paste" can be checked with a grep. The ramble left them inline.
**Tradeoff:** The confetti tables are Figma layout data rather than reusable tokens, so the new token object is large. It's internal to `core/ui`.

### The celebration sheet has no header title
**Decision:** `BottomSheetContent` takes `title: String?`. `CelebrationSheet` passes `null`, so its header shows only the close button, and the CelebrationSection's own title is the heading and the sheet's pane title.
**Why:** Figma's Celebration is the sheet's content and brings its own title. Showing both would repeat the title.
**Tradeoff:** Other sheets must always pass a title. The KDoc says so.
