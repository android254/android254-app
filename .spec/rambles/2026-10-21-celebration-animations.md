---
status: closed
mode: in-place
branch: ramble/celebration-animations
worktree:
started: 2026-10-21
closed: 2026-10-21
---

# Ramble: How to animate celebrations in the app

## Question

How should celebrations be animated in Android254 in general? That covers which Compose animation and drawing tools to use (drawBehind/Canvas, the animate* APIs, Animatable, transitions, particles), how to keep them performant and accessible, and how they fit the design system.

## Log

- 11:15 — Figma 72:276 medallion read via motion context: halo + medallion + icon + 12 confetti + title/body on one 2s timeline; confetti burst out and freeze (no fall), 40ms stagger; medallion spring ≈ damping 0.6, icon ≈ 0.5
- 11:22 — Sketched single-timeline CelebrationMedallion: one linear Animatable 0→1 over 2s, per-layer Track windows + easings, springs turned into easings (step response), all drawn in one drawWithCache (brush built per size, progress read only in onDrawBehind); not compiled yet
- 11:41 — Figma Celebration 151:652 gives the real specs: Burst 240x136, halo 120 primaryContainer, medallion 96 Kotlin gradient, Event icon 44 white, 12 confetti in primary/inversePrimary/success/warning/error with exact rest positions (start ≈ centre, not exactly)
- 11:41 — Brand kotlinGradient is size-relative (horizontalGradient, no bounds): drawing it in the whole canvas smears it; inset() the draw scope to the circle's bounds instead
- 11:41 — Figma's medallion fill stops (#7F52FF→#C711E1→#E44857) differ from code's kotlinGradient (#C757BC, #FF7597); component description also says 13 confetti and different reduce-motion than the 12 drawn
- 11:41 — Compiled (./kotlin build -m ui -p android), checkpoint b842027
- 11:47 — Reduce motion: CelebrationPlayback (progress + alpha lambdas) snaps the timeline to rest and crossfades it in over 150ms via lambda graphicsLayer; still draw-phase only
- 11:47 — Previews moved to @PreviewLightDark (in CMP common, 1.12.1): frames, achievements (Event/Mic/Groups/RocketLaunch), crossfade steps, playground with reduce-motion switch; Android compiles, iOS blocked by Xcode env
- 12:08 — Compose already ships Figma's CSS curves (EaseOut, EaseInOut) and ui.util.lerp; only emphasizedDecelerate (token), TimelineWindow, springEasing, TimelinePlayback/rememberTimelinePlayback and Modifier.timelineFadeIn moved to core/ui motion/Timeline.kt
- 12:08 — Added CelebrationSection (title heading + body fade up 12dp at 700/780ms on the same clock, via lambda graphicsLayer); confetti windows precomputed once so drawing allocates nothing per frame; checkpoint 08e75d5
- 12:14 — Celebrate toast (Figma 289:1182): BadgeWrap is a static SVG (gradient badge, white star, 5 specks outside the 40dp box), no keyframes; confetti drawing shared with the medallion (drawConfetti + ConfettiWindows), burst timing ours (700ms, specks from 80ms, 40ms apart); drawn in drawBehind before the badge-pop graphicsLayer so the pop scales the badge, not the specks
- 12:25 — Gradient: code is right. docs/brand.md keeps the accent gradient (#7F52FF→#C757BC→#FF7597, kotlinGradient) apart from the K mark's (#E44857/#C711E1/#7F52FF); Figma's medallion and toast badge use the mark's colours, which breaks the brand rule — a Figma fix, not a code one
- 12:25 — Haptics via LocalHapticFeedback (Confirm/Reject are in common): celebration Confirm at the medallion's peak (390ms), ToastTone.haptic() on appear; both kept under reduce motion
- 12:25 — Added TimelineTest (window bounds, spring easing lands on 1 and overshoots exp(-ζπ/√(1-ζ²))); achievement preview on Android254ComponentPreviews for 200%; tests 206/206, ktlint + detekt clean; checkpoint b0b519c
- 12:25 — For the designer: medallion/badge gradient uses mark colours; Celebration description says 13 confetti and 0.6→1, keyframes have 12 and 0.3→1; toast 'no confetti' under reduce motion (we draw specks at rest); toast burst timing is ours

## Learnings

1. Figma keyframes map one-to-one onto one constant-speed clock plus a `TimelineWindow` per layer. Springs become easing curves, so any frame can be reproduced exactly in a preview.
2. Read animated values only while drawing (`drawWithCache`/`onDrawBehind`, or the lambda form of `graphicsLayer`), and the 2s burst never recomposes. Build brushes and dp-to-px conversions in the cache block.
3. Gradient brushes stretch across whatever area they're drawn into. Shrink the drawing area to the shape with `inset()`.
4. This confetti is a scripted burst that freezes in place, not physics. Keyframed offsets are enough, with no frame loop or particle library.
5. Reuse first: Compose ships `EaseOut`/`EaseInOut` and `lerp`, `spatialFast` matches the medallion spring, and `STAGGER_STEP_MILLIS` is Figma's 40ms.
6. Draw decorations behind an element and before its pop's `graphicsLayer`, so they stay out of both the scale and the layout (the toast specks).
7. Haptics are side effects timed on the clock (`LaunchedEffect`), not in drawing code, and they stay on under reduce motion.
8. Didn't work: guessing geometry from motion data (the pieces don't start exactly at the centre). When Figma's descriptions contradict its keyframes, trust the keyframes.
9. The code's accent gradient is right per `docs/brand.md`. Figma's medallion and badge use the K mark's colours, which is for the designer to fix.
10. Open: designer answers (gradient, 13 vs 12 pieces, the toast under reduce motion, toast timing), the iOS build, a haptics check on a device, and announcing the title when the sheet opens.

## Outcome

- skill added: figma-keyframes-to-compose-timeline
- branch kept: ramble/celebration-animations (b0b519c)
- promoted: phase4-celebrations
