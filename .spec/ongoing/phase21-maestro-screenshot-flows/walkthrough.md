# Phase 21: Walkthrough

## Current state

- All 5 tasks done: `.maestro/` config, subflows and three flows (submit-talk 9, panel-talk 6, panel-invite 4 screenshots), `scripts/screenshots.sh`, and the docs (`docs/screenshots.md`, CONTRIBUTING, architecture).
- Next: `/donatello:phase-review`, then `/donatello:phase-archive`.
- Open (needs a device run by the maintainer): the "Jetpack Compose" topic chip, the uppercase "STEP 1 OF 4" selector, the panel-talk invite steps (Task 2), the Leave confirm `rightOf` tap (Task 3), the script's preflight, settings restore and maestro calls (Task 4), and the Oh My Android "Read only" menu label (Task 5).
- Known issues: system python3 lacks pyyaml, so run the YAML parse check with pyyaml in a scratchpad venv. shellcheck isn't installed. Agents never run maestro, adb or an emulator (NF1).

## How to verify

- YAML parse: `for f in .maestro/*.yaml .maestro/*/*.yaml; do python3 -c "import yaml,sys; list(yaml.safe_load_all(open(sys.argv[1])))" "$f" || echo "BAD $f"; done` prints no BAD (needs pyyaml).
- On a device (maintainer): `maestro --device <serial> test .maestro/flows/submit-talk.yaml` produces `01-pitch` … `09-talk-details`; `.maestro/flows/panel-talk.yaml` produces `01-panel-speakers` … `06-panel-ready`; `.maestro/flows/panel-invite.yaml` produces `01-pending` … `04-left`.
- Script (static): `bash -n scripts/screenshots.sh`; `scripts/screenshots.sh --help` exits 0; `scripts/screenshots.sh --dry-run -d test` prints 12 runs; an unknown argument exits 2. On a device (maintainer): `scripts/screenshots.sh -d <serial>`.
- Docs: every command and option in `docs/screenshots.md` matches `scripts/screenshots.sh --help` and the files in `.maestro/flows/`.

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

### Task 3: Panel invite flow
- Added `.maestro/flows/panel-invite.yaml`. It runs `../subflows/launch-home.yaml` and taps `Panel invite \(demo\)`. Its strings come from `home_panel_invite_demo`, `talks_panel_invite_expires`, `talks_panel_invite_accept`, `talks_panel_invite_leave_title` and `talks_panel_invite_left`.
- The dialog's confirm button and the action bar button are both labelled "Leave panel". Confirm is tapped with `{text: "Leave panel", rightOf: "Stay on panel"}`, which works because `ConfirmDialog` puts both buttons in one end-aligned row (`core/ui/src/components/ConfirmDialog.kt:138-155`). This came from a fix round: the first version used `index: 1`, which depends on Maestro's match order.
- The tap that opens the dialog (`tapOn: "Leave panel"`) is unambiguous, because only the action bar button is on screen at that point.
- NOTE: the `rightOf` tap is untested on a device.

### Task 4: scripts/screenshots.sh
- Added `scripts/screenshots.sh` (executable). It is Bash 3.2-safe and runs theme, then font, then flow. Exit codes: 2 for bad arguments or unknown flow names, 1 for a failed preflight or any failed run.
- A relative `--out` resolves from the repo root, so dry-run paths print as absolute paths.
- Each run's maestro output goes to `<out>/logs/<flow>-<theme>-<font>.log`, and the summary names the log on failure. The spec doesn't ask for these logs.
- NOTE: only static checks ran. The preflight, settings save/restore trap and maestro calls are untested on a device.
- NOTE (reviewer): mention the extra logs in `docs/screenshots.md` in Task 5.

### Task 5: Docs: screenshots.md, CONTRIBUTING and architecture
- Added `docs/screenshots.md`, with Maestro, Oh My Android and When to use which sections. The output layout includes the `<out>/logs/` run logs.
- `CONTRIBUTING.md`: PR rule 3 now links `docs/screenshots.md`. `docs/architecture.md`: added the `scripts/screenshots.sh` command and replaced the "no screenshot-test command" line with a pointer.
- NOTE: the Oh My Android "Read only" access setting has no menu path because the label isn't verified. Add the path once the maintainer confirms the label.

## Deviations from spec

None.
