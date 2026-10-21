# Phase 4: Walkthrough

## Current state

- Branch `phase4-celebrations`: the ramble code merged in `324d8cd`, plan in `171da50`.
- Done: Task 1 (brand `onGradient` token).
- Next: Task 2 (celebration tokens into theme/), then 3; Tasks 4–6 (bottom sheet) after.
- Open for the maintainer: iOS build on a Mac with Xcode, haptics on a device, Figma side-by-side checks.
- Follow-ups for the designer: Celebration description (13 pieces, 0.6 → 1) vs keyframes (12, 0.3 → 1); medallion and badge fills use the K mark's stops instead of the accent gradient; toast "no confetti" under reduce motion (read as no movement).

## How to verify

- Task 1: `./kotlin test -m ui -p android` passes; `grep -n "Color.White" core/ui/src/components/Celebration.kt core/ui/src/components/Toast.kt` finds nothing.

## Changes by task

### Task 1: White-on-gradient brand token
- `theme/ExtendedColors.kt`: `BrandColors.onGradient` (white in `BrandColorsDefault`, same in both themes).
- `Celebration.kt`: the medallion icon and `CelebrateToastBadge` icon tint read `Android254Theme.brand.onGradient`.
- `Toast.kt`: `ToastTone.badgeColors` takes `brandColors: BrandColors = BrandColorsDefault`; Celebrate returns `onGradient` content; callers pass `Android254Theme.brand`.
- Tests: `ColorTest` asserts `onGradient` is white; `ToastTest`'s Celebrate case asserts `BrandColorsDefault.onGradient`. README theme table row updated. 207 tests pass.
- NOTE (reviewer): the `badgeColors` KDoc line in `Toast.kt` is slightly long; wrap it only if ktlint complains.

## Deviations from spec

None.
