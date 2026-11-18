# Phase 21: Specification

## Requirements

### R1. Maestro flows for Call for Speakers
- `.maestro/` holds a `config.yaml`, shared subflows, and one flow per journey, all for app id `ke.kotlinke.android254`. Each flow starts from a fresh launch (`launchApp` with `clearState`), so the fakes start from their fixtures.
- **Submit a talk** (`flows/submit-talk.yaml`): Home → Call for Speakers. It covers step 1, the title error, step 2, its errors, step 2 filled, step 3 (with "Yes, I have" showing the where-and-when field), step 4 with a demo repo link, Submit, the "Talk submitted" toast and Talk details.
- **Panel talk** (`flows/panel-talk.yaml`): Panel discussion → Panel speakers, Continue blocked by the panel rule, the invite sheet (search, results, inviting a moderator and panelists), then the panel rule satisfied.
- **Panel invite** (`flows/panel-invite.yaml`): Home → Panel invite (demo). It covers Pending, Accept → Accepted, Leave panel → the confirm dialog, then confirm → Home.
- Each flow takes a screenshot of every state above with `takeScreenshot`, using a short ordered name (e.g. `01-pitch`, `02-title-error`). It asserts the state's key text first, so the shot isn't taken mid-transition.
- **Check:** each file parses with `python3 -c "import yaml,sys; list(yaml.safe_load_all(open(sys.argv[1])))" <file>`, and the selectors match strings in `core/ui/composeResources/values/strings.xml` or fixtures in `core/testing/src/fixtures/`. The maintainer runs the flows on a device.

### R2. Screenshot runner script
- `scripts/screenshots.sh -d <serial> [--flow <name>]... [--theme light|dark]... [--font 1.0|2.0]... [--out <dir>] [--dry-run] [--help]`. By default it runs every flow in `.maestro/flows/` in light and dark at 1.0 and 2.0.
- Before running it checks that `adb` and `maestro` are on the PATH, that the device is connected, and that `ke.kotlinke.android254` is installed. Each failure exits non-zero with a message saying how to fix it. It never builds or installs the app.
- For each theme × font, it sets night mode, the font scale and the three animation scales to 0, then runs the flows with `maestro --device <serial> test`. Screenshots go to `<out>/<flow>/<theme>-<font>/`, where the default `<out>` is `build/screenshots/<YYYYMMDD-HHMMSS>/`.
- It reads the device's night mode, font scale and animation scales at the start and restores them on exit, including on failure or Ctrl-C.
- It prints a summary at the end: the runs that passed, the runs that failed, and the output folder. It exits non-zero if any run failed.
- `--dry-run` prints the planned runs and folders and calls neither `adb` nor `maestro`.
- **Check:** `bash -n scripts/screenshots.sh`; `shellcheck scripts/screenshots.sh` when installed; `scripts/screenshots.sh --help`; `scripts/screenshots.sh --dry-run -d test` lists 3 flows × 2 themes × 2 fonts = 12 runs.

### R3. Documentation
- `docs/screenshots.md` covers:
  - installing Maestro
  - installing the app on a phone: `./kotlin run -m androidApp -p android -d <serial>`
  - running the script, and where the output goes
  - writing a new flow: subflows, selector rules, screenshot names
  - the Oh My Android workflow: install (`brew install --cask ateymoori/tap/oh-my-android`); `claude mcp add --scope user oh-my-android -- ohmyandroid-mcp`; read-only agent access by default; exploring screens; the TalkBack order audit and touch-target check; PR screenshots with dark mode and the font toggle; and a privacy note that screen contents go to the model provider
- `CONTRIBUTING.md`'s screenshot rule links to it. `docs/architecture.md` → Build and test commands lists `scripts/screenshots.sh -d <serial>` in place of "There's no screenshot-test command yet."
- **Check:** read the docs; every command in them matches the script's `--help` and the files in `.maestro/`.

## Non-Functional Requirements

- **NF1. No device without permission:** implementer and reviewer agents never run the script, `maestro` or `adb` against a device. Checks are static (`bash -n`, `--dry-run`, YAML parsing). The maintainer runs the device check.
- **NF2. Repeatable:** two runs on the same device produce the same set of file names, because fakes and fixtures are fixed and animations are off.
