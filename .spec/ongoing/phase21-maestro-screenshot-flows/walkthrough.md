# Phase 21: Walkthrough

## Current state

- Task 1 done: `.maestro/` config, launch-home and open-call-for-speakers subflows, and the submit-talk flow (9 screenshots).
- Task 2 done: panel-talk flow (6 screenshots).
- Next: Task 3 (panel invite flow), then Task 4 (scripts/screenshots.sh) and Task 5 (docs).
- Open: the device run still needs to confirm the "Jetpack Compose" topic chip, the uppercase "STEP 1 OF 4" selector, and the panel-talk invite steps (see Task 2 notes).
- Known issues: system python3 lacks pyyaml, so run the YAML parse check with pyyaml in a scratchpad venv. Agents never run maestro, adb or an emulator (NF1).

## How to verify

- YAML parse: `for f in .maestro/*.yaml .maestro/*/*.yaml; do python3 -c "import yaml,sys; list(yaml.safe_load_all(open(sys.argv[1])))" "$f" || echo "BAD $f"; done` prints no BAD (needs pyyaml).
- On a device (maintainer): `maestro --device <serial> test .maestro/flows/submit-talk.yaml` produces `01-pitch` … `09-talk-details`; `.maestro/flows/panel-talk.yaml` produces `01-panel-speakers` … `06-panel-ready`.

## Changes by task

### Task 1: Maestro config, subflows and the Submit a talk flow
- Added `.maestro/config.yaml`, `subflows/launch-home.yaml`, `subflows/open-call-for-speakers.yaml` and `flows/submit-talk.yaml`.
- Selectors are copied from strings.xml and the talks sources. Maestro text selectors are regexes, so `?` and `()` in copy are escaped. The step overline is matched as `.*STEP 1 OF 4.*` because `StepProgressHeader` uppercases it.
- App id `ke.kotlinke.android254` is confirmed in docs/architecture.md and Sentry.kt.
- NOTE: the topic "Jetpack Compose" (`PeopleFixtures.compose`) isn't confirmed to render in the content step's topic picker; check it on the device run.
- NOTE: the open-call-for-speakers selector depends on `.uppercase()` in `core/ui/src/components/StepProgressHeader.kt:66`.

### Task 2: Panel talk flow
- Added `.maestro/flows/panel-talk.yaml`. Its selectors come from strings.xml (`talks_panel_*`, `talks_invite_*`, `talks_pitch_*`, `talks_format_panel*`) and the `TopBarClose` content description. The fixture members are Brian Otieno (moderator) and Faith Achieng and Kevin Kipkemboi (panelists).
- "Who’s on the panel?" keeps the curly apostrophe from strings.xml. The role segments are tapped with `below: "Invite as"`, and the sheet closing is confirmed with `notVisible: "Close"`. Rows with merged semantics are matched by regex (`.*Invited.*`, `.*Sending.*`).
- `02-panel-rule-blocked` only shows that the rule message is present, because it already shows as a neutral note before Continue. `06-panel-ready` doesn't prove the rule is satisfied, because the task has no Continue step.
- NOTE: still untested on a device: `eraseText: 50` between searches, the Panelist tap in step 06, `.*Invited.*` after the moderator invite, and the "Invite <name> as <role>" content description.

## Deviations from spec

None.
