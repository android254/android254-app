# Phase 21: Walkthrough

## Current state

- Shipped: `.maestro/` with three flows (submit-talk 8 shots, panel-talk 6, panel-invite 4) and four subflows (launch-home, open-call-for-speakers, clear-field, type-in-field), `scripts/screenshots.sh`, `docs/screenshots.md`, the human-only article `articles/screenshot-learnings.md`, and the agent skill `.claude/skills/device-screenshots`.
- Verified on the Pixel Fold on 2026-11-18: all 12 runs pass folded and unfolded (144 shots). The contact sheets are on PR #176, which is stacked on #175.
- The device runs found and fixed four app bugs: leaving a panel from an invite, toasts lost on navigation, URL autocorrect spaces, and the invite search not resetting.
- Deferred: wide layouts stretch edge to edge on most Talks screens, kept as-is until wide designs exist. The "skipped the speaking experience question" copy is wrong, because the step still shows. The Oh My Android "Read only" menu label is unverified. The TalkBack and touch-target audit hasn't been run.
- Carried over: none.
- Known issues: shellcheck isn't installed, and system python3 lacks pyyaml. Agents use `maestro check-syntax` and `--dry-run` only; device runs need the user's OK.

## How to verify

- Static: `cd .maestro && for f in flows/*.yaml subflows/*.yaml; do maestro check-syntax "$f"; done` prints OK for each file. `bash -n scripts/screenshots.sh`. `scripts/screenshots.sh --help` exits 0. `scripts/screenshots.sh --dry-run -d test` lists 12 runs. An unknown argument exits 2.
- Tests: `./kotlin test -m impl -p android`, `-m testing` and `-m ui` pass. `scripts/lint.sh` is clean.
- On a device (maintainer; the phone unlocked and plugged in, with Stay awake on): `scripts/screenshots.sh -d <serial>` passes all 12 runs and writes 72 PNGs to `<out>/<flow>/<theme>-<font>/`. Theme, font scale, animations, stay-awake and Do Not Disturb (`zen_mode`) match their values from before the run.
- In the app: Panel invite (demo) → Accept → Leave panel → confirm lands on Home with "You left the panel". A `https://github.com/...` link in Materials gets no autocorrect space. Reopening the invite sheet shows an empty search.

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
- Confirm is a plain `tapOn: "Leave panel"`. With the dialog open, Maestro's hierarchy holds only the dialog's nodes ("Leave this panel?", the body, "Stay on panel", "Leave panel"), so the action-bar button and member rows aren't matched. Verified on a Pixel Fold with `maestro hierarchy`, which replaced the earlier `rightOf`/`below`/`above` anchors.
- The tap that opens the dialog (`tapOn: "Leave panel"`) is unambiguous, because only the action bar button is on screen at that point.
- NOTE: the full leave run (04-left) is untested on a device until the separate app fix for leave lands.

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

- R1: submit-talk has 8 shots, not 9. The demo user is a returning speaker with a saved draft, so the flow works from the draft and drops the "Yes, I have" experience shot (user decision). The panel-invite flow ends on Home with the "You left the panel" toast, as specified, after the app fix.
- R2: the script also saves and restores stay-awake and Do Not Disturb, wakes the screen, dismisses a swipe lock, and closes the notification shade. It collects screenshots through Maestro's `--test-output-dir`, because `takeScreenshot` ignores the working directory. Each run's Maestro log goes to `<out>/logs/`, and failure shots are saved as `FAILED-*.png`.
- R3: the Oh My Android "Read only" menu label is unverified. Lessons from the device runs are in `articles/screenshot-learnings.md` (for people) and the `device-screenshots` skill (for agents).
- Outside the spec: four app bug fixes in feature/talks, core/testing and core/ui, all found by the device runs.

### Fix rounds after device runs
- screenshots.sh now uses `maestro test --test-output-dir` and copies PNGs into `<out>/<flow>/<theme>-<font>/` (failure shots as `FAILED-*.png`).
- hideKeyboard removed from all flows (it sent Back). submit-talk follows the returning-speaker draft (8 shots: 01-pitch, 02-title-error, 03-content, 04-content-errors, 05-content-filled, 06-experience, 07-materials, 08-talk-details). panel-talk clears the pre-filled title. panel-invite's confirm tap was briefly anchored `below` the dialog title and `above` the member row; round 2 replaced it with a plain `tapOn` (see Task 3).

- Round 3 (device-verified on the Fold): reusable `subflows/clear-field.yaml` (tap the field node, Dpad Down, erase 100; `eraseText` takes only a literal number) and `subflows/type-in-field.yaml` (clear, type, `hideKeyboard`). `hideKeyboard` is only used right after typing, since without a keyboard it acts as Back. Screenshots are collected from Maestro's `--test-output-dir`, and the script keeps the screen on and restores stay-awake.
- App fixes found by the device run: `FakeTalkSubmissionRepository.leavePanelIfAllowed` now handles invitation-only panels. "You left the panel" and the submitted toasts use `showAppScoped`. `TextField` gained `keyboardOptions`, and the Materials link fields use the URI keyboard. The invite sheet sends `InviteSpeakerEvent.Closed` to clear the search on every close path.
- Round 4 (2.0 font on the device): flows scroll to rows and errors that fall below the fold (`scrollUntilVisible` instead of `assertVisible`), and hide the keyboard before checking the cleared title counter. The script now empties each run's raw and run folders first, so a rerun into the same `--out` doesn't copy back stale `FAILED-` shots.
- Round 5: heads-up notifications (personal messages) showed up in screenshots, so screenshots.sh now turns on Do Not Disturb with `cmd notification set_dnd on` after saving `zen_mode`, and restores it on exit by mapping 0 off, 1 priority, 2 on, 3 alarms, anything else off. It also collapses the notification shade (`cmd statusbar collapse`) before the loop and before each maestro run. All skipped in --dry-run. Device-verified on the Pixel Fold on 2026-11-18 (one panel-invite run): zen_mode went 0, then 2 during the run, then back to 0.
