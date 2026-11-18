# Phase 21: Maestro and Oh My Android screenshot flows

## Goal

PR screenshots for the talks feature come from one command instead of hand-taken shots. Maestro flows walk Call for Speakers on a real device, and a script runs them in light and dark at 1× and 2× font. Oh My Android is documented as the agent workflow for exploring screens and auditing accessibility. Every UI PR needs light, dark and 200% screenshots (CONTRIBUTING.md), and phase 20 needed 10 taken by hand.

## What This Phase Delivers

- Maestro flows under `.maestro/` for Submit a talk, a panel talk with invites, and the Panel invite demo, each taking named screenshots of every state it passes.
- `scripts/screenshots.sh`, which runs the flows on a given device for each theme and font scale and writes the screenshots under `build/screenshots/`, then restores the device's settings.
- `docs/screenshots.md`, covering how to install and run Maestro and how to add a flow, plus the Oh My Android workflow: install, MCP setup with read-only access, exploring screens, the TalkBack and touch-target audit, and PR screenshots.
- Links from `CONTRIBUTING.md` and the build commands in `docs/architecture.md`.

## Out of Scope

- A CI job that runs the flows on an emulator. The script runs locally, and the maintainer runs it.
- Flows for the shell tabs and placeholder screens. They come with each feature.
- `testTag`s and `testTagsAsResourceId`. The flows match visible text and content descriptions (design.md).
- An in-app theme setting. The script switches theme with `adb`.
- A Claude skill that drives Oh My Android. The workflow is documentation only.
- Compose preview screenshot tests (a separate, planned skill).

## Success Criteria

- `scripts/screenshots.sh --dry-run` prints every flow × theme × font run and its output folder without touching a device.
- On the maintainer's phone, `scripts/screenshots.sh -d <serial>` finishes all three flows in light and dark at 1× and 2×, writes their screenshots under `build/screenshots/`, and leaves the phone's theme, font scale and animation settings as they were.
- `docs/screenshots.md` lets a contributor install Maestro and Oh My Android and produce PR screenshots without asking anyone.
- Every flow file parses as YAML, and the script passes `bash -n` (and `shellcheck` when installed).

## Related Docs

- `docs/preferences.md`: agent workflow and "no emulator without permission".
- `docs/architecture.md` → Build and test commands.
- `CONTRIBUTING.md` → Pull requests (screenshot rules).
- `.spec/archive/2026-11-18-phase20-call-for-speakers/`: the screens the flows cover.
