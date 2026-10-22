# Phase 4: Celebrations

## Goal

Land the celebration visuals that phase 2 deferred (Tasks 16–17), built on the code from the ramble `celebration-animations` (`.spec/rambles/2026-10-21-celebration-animations.md`), and give them a home: a `core/ui` BottomSheet that shows a celebration when an achievement happens.

## What This Phase Delivers

- `CelebrationSection` and `CelebrationMedallion`: Figma's Celebration (`151:652`), with a halo, a Kotlin-gradient medallion, an icon that lands with a twist, 12 confetti pieces, and a title and body that fade up. It plays once on a single timeline and crossfades under reduce motion. (Built in the ramble.)
- Shared timeline motion helpers in `core/ui/src/motion/Timeline.kt`: `TimelineWindow`, `springEasing`, `TimelinePlayback`, `rememberTimelinePlayback` and `Modifier.timelineFadeIn`. (Built in the ramble.)
- The Celebrate toast badge: the Kotlin gradient, a white star and five confetti specks, retimed to Figma's Celebrate motion storyboard (`289:25594`).
- Haptics: Confirm at the celebration's peak, and Confirm, Reject or none per toast tone. (Built in the ramble.)
- Every celebration size and colour moved into `theme/`, per the raw-values rule.
- `BottomSheetContent` and `Android254BottomSheet`: Figma's BottomSheet (`70:279`).
- `CelebrationSheet`: the celebration shown in the bottom sheet, with its title announced as the pane title when the sheet opens.

## Out of Scope

- Deciding when an achievement fires and remembering that it was already shown ("plays once per achievement, never on revisit"). That's feature state for the screens that use it.
- A native iOS sheet (`.sheet` with detents and the system grabber). Common code uses Material's `ModalBottomSheet` on both platforms for now. The native presentation belongs to `core/platform`.
- Screenshot tests. There's still no Toolchain command for them.
- Physics confetti, or any particle library. The ramble showed that keyframed confetti is enough.

## Success Criteria

- `./kotlin build -m ui -p android`, `./kotlin test -m ui -p android` and `scripts/lint.sh` pass on the phase branch.
- `./kotlin build` passes on a Mac with Xcode, so iOS compiles. The maintainer runs this.
- The interactive previews play correctly: `CelebrationSectionPlaygroundPreview`, `ToastHostInteractivePreview` with a Celebrate toast, and the new `CelebrationSheet` playground. Each looks like its Figma node side by side, in light and dark.
- On a device, a celebration gives one Confirm haptic, and Success, Celebrate and Error toasts give theirs. The maintainer checks this.
- Grepping `Celebration.kt`, `BottomSheet.kt` and `CelebrationSheet.kt` for `.dp` and `Color.` finds nothing outside imports and preview-only code.

## Related Docs

- Ramble notes and Learnings: `.spec/rambles/2026-10-21-celebration-animations.md`
- Raw values and package layout: `docs/architecture.md` ("`core/ui` packages are …")
- Brand gradients: `docs/brand.md` ("Gradients")
- Motion requirements and the Toast: `docs/requirements.md` ("Motion", Toast)
- Component catalogue and the Timelines section: `core/ui/README.md`
- Preview rules: `.claude/rules/android-ui.md`
