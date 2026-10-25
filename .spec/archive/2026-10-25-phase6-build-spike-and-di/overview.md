# Phase 6: Build Spike and DI

## Goal

Prove that Koin (DI, compiler plugin, no annotations) and Room (KMP, via KSP) build and pass tests on `android` and `iosSimulatorArm64` under the Kotlin Toolchain, then set up the app's Koin modules in `shared`. This is the gate the roadmap puts before the data layer: nothing in phase 2 builds on Koin or Room until it passes.

## What This Phase Delivers

- A throwaway `spike` module showing a Koin module resolving a binding and a Room database (one entity, one DAO) passing an in-memory read/write test, on both targets.
- A written gate result (pass or fail, with versions and the working `module.yaml` settings) in `docs/architecture.md`.
- A Koin `appModule` in `shared`, started once per process on Android and iOS by `initKoin()`, that `App()` resolves from.
- The spike module removed once its findings are recorded.

## Out of Scope

- The Navigation 3 shell, adaptive bar or rail, and MVI conventions (a later Track C phase).
- The fake/real repository switch and `core/testing` fakes.
- The real `core/local` module, entities and DAOs (data layer sprint).
- detekt, ktlint, string resources and the analytics interface.
- Koin annotations (`@Single` etc.) and Koin Annotations/KSP.
- Choosing a fallback if Room, or Koin without its plugin, fails the gate. A failure stops the phase and goes back to the main session.

## Success Criteria

- `./kotlin test -m spike -p android` and `./kotlin test -m spike -p iosSimulatorArm64` pass before the spike is removed, for both the Koin and the Room tests.
- `docs/architecture.md` records the gate result and no longer says Koin and Room are unproven.
- `./kotlin test -m shared -p android` passes, with a test that resolves a binding from the started Koin app.
- `./kotlin build -m androidApp -p android` succeeds, and the app launches on an iOS simulator.

## Related Docs

- Gate definition and fallbacks (written for Metro; see `design.md` for the switch to Koin): `docs/roadmap.md` → Phase 1 Track C item 1, and Risks.
- Stack and source-set conventions: `docs/architecture.md`.
- Preferences: `docs/preferences.md` (testing: assert results, hand-written fakes).
