# Phase 21: Tasks

No agent runs `maestro`, `adb` or the app on a device or emulator (NF1). Checks are static, and the maintainer runs flows on a device.

```
1. Maestro config, subflows and Submit a talk flow
├─> 2. Panel talk flow
├─> 3. Panel invite flow
└─> 4. scripts/screenshots.sh
    2 + 3 + 4 ─> 5. Docs: screenshots.md, CONTRIBUTING, architecture
```

---

### Task 1: Maestro config, subflows and the Submit a talk flow
**Serves:** R1, NF1
**Files:** `.maestro/config.yaml` (new), `.maestro/subflows/launch-home.yaml` (new), `.maestro/subflows/open-call-for-speakers.yaml` (new), `.maestro/flows/submit-talk.yaml` (new)

- [x] `config.yaml`: run only `flows/*.yaml` (the subflows aren't run on their own).
- [x] `subflows/launch-home.yaml`: `appId: ke.kotlinke.android254`, `launchApp` with `clearState: true`, then wait until Home shows its "Call for Speakers" button. `subflows/open-call-for-speakers.yaml` runs launch-home, taps "Call for Speakers" and waits for "STEP 1 OF 4".
- [x] `flows/submit-talk.yaml`: run open-call-for-speakers, then take screenshots in order: `01-pitch`; `02-title-error` (Continue with an empty title); `03-content` (type a title, pick "Full session", Continue); `04-content-errors` (Continue with no takeaway or level); `05-content-filled` (abstract, takeaway, level "Intermediate", one topic); `06-experience`; `07-experience-yes` ("Yes, I have" and its field); `08-materials` (type a demo repo URL only); `09-talk-details` (Submit, then wait for "Your talk"). Before each screenshot, `assertVisible` that state's key text. Use `scrollUntilVisible` for elements below the fold, and `hideKeyboard` after `inputText`.
- [x] Take every selector from `core/ui/composeResources/values/strings.xml` (`talks_*`, `home_*`) or `core/testing/src/fixtures/` (topic names). Grep each one, and don't guess the copy.
- [x] Check: `for f in .maestro/*.yaml .maestro/*/*.yaml; do python3 -c "import yaml,sys; list(yaml.safe_load_all(open(sys.argv[1])))" "$f" || echo "BAD $f"; done` prints no BAD. Don't run maestro.
- [x] Commit: `test(maestro): submit a talk screenshot flow`

### Task 2: Panel talk flow
**Serves:** R1, NF1
**Files:** `.maestro/flows/panel-talk.yaml` (new)
**Pattern:** `.maestro/flows/submit-talk.yaml`

- [x] Run open-call-for-speakers, type a title, pick "Panel discussion" and Continue. Screenshots: `01-panel-speakers`; `02-panel-rule-blocked` (Continue shows the rule's message); `03-invite-sheet` ("Invite a speaker"); `04-invite-results` (type a fixture member's name from `core/testing/src/fixtures/PeopleFixtures.kt`); `05-invited` (pick Moderator under "Invite as", tap the member's row, then close the sheet). Invite two more fixture members as panelists, then take `06-panel-ready`.
- [x] Assert visible text before each screenshot; selectors come from strings.xml and the fixtures, as in Task 1.
- [x] Check: the YAML parse loop from Task 1 prints no BAD.
- [x] Commit: `test(maestro): panel talk screenshot flow`

### Task 3: Panel invite flow
**Serves:** R1, NF1
**Files:** `.maestro/flows/panel-invite.yaml` (new)
**Pattern:** `.maestro/flows/submit-talk.yaml`

- [ ] Run launch-home, then tap "Panel invite (demo)". Screenshots: `01-pending` (wait for the "expires in" header); `02-accepted` (tap "Accept invite"); `03-leave-confirm` (tap "Leave panel"); `04-left` (confirm, then wait for Home and the "You left the panel" toast).
- [ ] Assert visible text before each screenshot; selectors come from strings.xml (`talks_panel_invite_*`, `talks_leave_*` or whatever the keys are; grep for them).
- [ ] Check: the YAML parse loop from Task 1 prints no BAD.
- [ ] Commit: `test(maestro): panel invite screenshot flow`

### Task 4: scripts/screenshots.sh
**Serves:** R2, NF1, NF2
**Files:** `scripts/screenshots.sh` (new)
**Pattern:** `scripts/lint.sh`

- [ ] Parse the R2 arguments: `-d` is required unless `--help`. Default flows are every `.maestro/flows/*.yaml`, by basename. Default themes are `light dark`, default fonts `1.0 2.0`, and the default out is `build/screenshots/$(date +%Y%m%d-%H%M%S)`. Unknown arguments print usage and exit 2.
- [ ] `--dry-run` prints each planned run as `<flow> <theme> <font> -> <out>/<flow>/<theme>-<font>/` and exits 0 without calling `adb` or `maestro`.
- [ ] Preflight (skipped in dry run): `command -v adb` and `command -v maestro` (if either is missing, print the install hint and exit 1); `adb -s <serial> get-state` must be `device`; and `adb -s <serial> shell pm path ke.kotlinke.android254` must succeed (otherwise print the `./kotlin run -m androidApp -p android -d <serial>` hint and exit 1).
- [ ] Save `cmd uimode night`, `settings get system font_scale` and the three `settings get global *_animation_scale` / `animator_duration_scale` values, and restore them in a `trap ... EXIT INT TERM`. For each theme and font, set night mode (`yes` for dark, `no` for light), the font scale and the animation scales (0). For each flow, run `maestro --device <serial> test .maestro/flows/<flow>.yaml` from inside its output folder, so `takeScreenshot` writes there. Record pass or fail and keep going.
- [ ] Print the summary (passed, failed, output folder) and exit 1 if anything failed. `chmod +x`.
- [ ] Check: `bash -n scripts/screenshots.sh`; `shellcheck scripts/screenshots.sh` if installed; `scripts/screenshots.sh --help`; `scripts/screenshots.sh --dry-run -d test` prints 12 runs (3 flows × 2 themes × 2 fonts) once Tasks 2–3 are in. Don't run without `--dry-run`.
- [ ] Commit: `chore(scripts): screenshot runner for maestro flows`

### Task 5: Docs: screenshots.md, CONTRIBUTING and architecture
**Serves:** R3
**Files:** `docs/screenshots.md` (new), `CONTRIBUTING.md` (edit), `docs/architecture.md` (edit)
**Pattern:** `docs/preferences.md` (tone and length)

- [ ] `docs/screenshots.md`, with these sections:
  - **Maestro:** install, installing the app on a phone, running `scripts/screenshots.sh` with its options from `--help`, the output layout, and adding a flow (subflows, text selectors from strings.xml, numbered screenshot names, assert before shooting).
  - **Oh My Android:** install with brew, `claude mcp add --scope user oh-my-android -- ohmyandroid-mcp`, setting agent access to Read only unless an agent should tap, exploring screens, the TalkBack order audit and touch targets, PR screenshots with the dark-mode and font toggles and animations off, and the privacy note (screen contents go to the model provider).
  - **When to use which:** Maestro for repeatable PR screenshots; Oh My Android for ad hoc exploration and the accessibility audit.
- [ ] `CONTRIBUTING.md` → Pull requests rule 3: add one sentence linking `docs/screenshots.md` for producing the light, dark and 200% shots.
- [ ] `docs/architecture.md` → Build and test commands: add `scripts/screenshots.sh -d <serial>   # Maestro screenshots (see docs/screenshots.md)` to the code block, and replace "There's no screenshot-test command yet." with a pointer to `docs/screenshots.md`.
- [ ] Check: every command and option in the docs matches `scripts/screenshots.sh --help` and the files in `.maestro/flows/`.
- [ ] Commit: `docs: maestro and oh my android screenshot workflow`
