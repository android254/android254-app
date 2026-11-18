# Phase 21: Design

### The phase branch stacks on PR #175
**Decision:** `chore/maestro-screenshots` starts from `feat/call-for-speakers`, not `main`.
**Why:** User decision (2026-11-18). The flows cover the Call for Speakers screens, which exist only on #175's branch.
**Tradeoff:** The PR waits for #175 to merge, or targets its branch until then. Changes to #175 need a rebase here.

### Flows run locally from one script; no CI job
**Decision:** `scripts/screenshots.sh -d <serial>` runs every flow on a device the maintainer chooses. CI is unchanged.
**Why:** User decision (2026-11-18). CONTRIBUTING.md asks for real-device screenshots, and an emulator CI job adds setup and minutes for screenshots no one reviews in CI.
**Tradeoff:** Nobody notices a broken flow until someone runs it. The script is the only entry point, so it is easy to run before a PR.

### Theme, font scale and animations are switched with adb
**Decision:** The script sets `cmd uimode night yes|no`, `settings put system font_scale`, and the three animation scales to 0 before each run, then restores the values it read at the start.
**Why:** The app follows the system theme and has no in-app toggle. With animations off, screenshots are stable, and `animator_duration_scale = 0` also turns on the app's reduce-motion path.
**Tradeoff:** Screenshots show reduce motion, not the animations. A run that is killed midway leaves the device changed; the script restores the settings on exit through a trap.

### Flows match visible text and content descriptions
**Decision:** No `testTag`s or `testTagsAsResourceId`. Selectors use the English copy from `core/ui` strings and fixture names from `core/testing`.
**Why:** The talks screens label everything a flow taps, and adding tags touches every screen for little gain now.
**Tradeoff:** A copy change breaks a flow. Selectors that repeat across steps live in shared subflows, so one edit fixes them.

### Oh My Android is a documented workflow, not a dependency
**Decision:** `docs/screenshots.md` describes installing Oh My Android and adding its MCP server with read-only access by default. No script or skill depends on it.
**Why:** User decision (2026-11-18). It is macOS-only and young, and everything it reads goes to the model provider, so it stays optional.
**Tradeoff:** Its accessibility audit isn't automated. Contributors run it by hand or through an agent.
