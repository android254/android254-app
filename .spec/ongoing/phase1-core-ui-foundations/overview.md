# Phase 1: core/ui foundations

## Goal

Stand up the `core/ui` module with the Android254 theme, its design tokens, the preview tooling, and the state components. Every later screen and component builds on these. This is the first half of roadmap Phase 1, Track A, and the other two tracks and the features depend on it.

## What This Phase Delivers

- A `core/ui` KMP module (android, iosArm64, iosSimulatorArm64) that `shared` depends on.
- `Android254Theme`, mapping the Figma variables:
  - every colour role in the Figma Color collection, in light and dark, including the success and warning families and `surfaceCard`
  - typography with Space Grotesk, Inter and JetBrains Mono, including the mono styles
  - shape, spacing, size and elevation tokens (exact Figma shadows in light, none in dark)
  - the Kotlin gradient, for accents only
- Preview wrappers (component and screen) and grouped multipreview annotations, so every later preview uses them.
- Showcase previews of the colour roles, the type scale, and the shape and spacing tokens, so the tokens can be checked against Figma.
- The state components: `Skeleton`, `StateMessage`, `InlineNote`, `Toast` (plus a toast host).

## Out of Scope

- The other MVP components (controls, lists, cards, identity: Button, Chip, TextField, EventCard, Avatar, …). They go in the next Donatello phase, `core-ui-components`.
- Applying Primary Glow. Its token is defined here, but it's applied to the primary Button in the components phase.
- Scene preview wrappers (dialogs, sheets, panes). They come when the first scene exists.
- Navigation chrome (NavigationBar, NavigationRail, TopAppBar), which is roadmap Track C.
- The Celebrate toast's visuals (gradient medallion and confetti) and Figma's toast motion. Each is its own later `core/ui` scope.
- Screenshot tests. The Kotlin Toolchain has no screenshot-test command yet.
- Motion, Breakpoint and Poster variable collections, and the Size tokens this phase doesn't use. They're added when a component first needs them.

## Success Criteria

- `./kotlin build` passes, and `./kotlin test -m ui` passes on android and iOS.
- A theme showcase preview shows every colour role, type style, shape and spacing token in light and dark, and they match Figma.
- Each state component has previews through the grouped annotations: light and dark, font scale 1.0 and 2.0, and its states through a `@PreviewParameter` provider.
- `shared`'s `App()` renders inside `Android254Theme`.

## Related Docs

- Roadmap, Phase 1 Track A and module rules: `docs/roadmap.md`
- Stack, modules and commands: `docs/architecture.md`
- Design system values and screen rules: `README.md` → Design system, Screen-building rules
- Naming, testing and previews: `docs/preferences.md`, `.claude/rules/android-ui.md`
