# Phase 1: Foundation and app shell

## Goal

Replace the Compose template with the Android254 foundation: a `core/ui` design-system module that matches the Figma tokens, preview tooling every later screen will use, DI and navigation wiring, and a themed four-tab shell that runs on Android and iOS.

## What This Phase Delivers

- A `core/ui` module with `Android254Theme` (colour, type, shape and spacing tokens from Figma, light and dark).
- Preview wrappers (component, screen) and grouped multipreview annotations in `core/ui`.
- Metro DI with an app graph that provides ViewModels.
- Navigation 3 (multiplatform) with one back stack per root tab.
- An adaptive app shell: Home, Events, Community and Profile, with a NavigationBar below 600dp and a NavigationRail from 600dp. Each tab is a placeholder screen built as Route + Content + MVI ViewModel.
- Android and iOS entry points show the shell. The template `App`/`Greeting` code is gone.

## Out of Scope

- Real screen content (Home with data comes in phase 2, then Events, Onboarding, Community, Profile, Call for Speakers, Event day).
- Data layer, backend, auth, persistence, analytics.
- Drawer, list-detail scenes (M2), Kiswahili strings, screenshot-test setup.
- The final app logo (the decision is open; keep the placeholder icon).

## Success Criteria

- `./kotlin build` and `./kotlin test` pass.
- Android and iOS launch to the Home tab in the Android254 theme. Switching tabs keeps each tab's back stack.
- Theme and shell previews render in light, dark and at 200% font scale. At 600dp and wider the shell shows a NavigationRail.

## Related Docs

- `docs/architecture.md`: modules, patterns, commands.
- `docs/preferences.md` and `.claude/rules/android-ui.md`: naming, testing, preview rules.
- `README.md`: Navigation & IA, Design system, Adaptive layouts.
- Figma: Foundations page (node `50:235`) and Components (`50:236`).
