# Screenshots

Two tools cover screenshots. Use Maestro for the PR shots that must repeat, and Oh My Android for looking at screens and checking accessibility.

For what tends to go wrong on a real phone, and why, see the article [Screenshot learnings](../articles/screenshot-learnings.md).

## When to use which

- **Maestro** (`scripts/screenshots.sh`): repeatable PR screenshots. The same flows run in light and dark mode, at 100% and 200% font, with animations off, so two runs give the same file names.
- **Oh My Android** (an MCP server for Claude Code): ad hoc exploration, and the TalkBack and touch-target audit. Nothing in it is repeatable, so don't use it for PR shots.

## Maestro

### Install

1. Install Maestro: `curl -Ls https://get.maestro.mobile.dev | bash`
2. Install Android platform tools, which provide `adb`: `brew install android-platform-tools`
3. Connect a phone with USB debugging on, unlock it, and check that it shows up: `adb devices`

### Install the app on the phone

The script never builds or installs the app. Install the app first:

```bash
ANDROID_SERIAL=<serial> ./gradlew :androidApp:installStagingDebug
```

### Run the script

```bash
scripts/screenshots.sh -d <serial>                     # every flow, light and dark, 100% and 200% font
scripts/screenshots.sh -d <serial> --flow submit-talk  # one flow (repeatable); flows: submit-talk, my-talks, panel-talk, panel-invite, profile, settings, jobs, people, event-waitlist, session-detail, organise, rate-meetup
scripts/screenshots.sh -d <serial> --theme dark        # one theme (repeatable)
scripts/screenshots.sh -d <serial> --font 2.0          # one font scale (repeatable)
scripts/screenshots.sh -d <serial> --out <dir>         # output folder; a relative path starts at the repo root
scripts/screenshots.sh --dry-run -d <serial>           # print the planned runs; no adb or maestro calls
scripts/screenshots.sh --help
```

`-d` is required. The script changes these device settings, and restores each one when it exits, including on failure or Ctrl-C:

- night mode and font scale
- window, transition and animator animation scales (set to 0)
- `stay_on_while_plugged_in` (set to 7, so the screen stays on for AC, USB and wireless charging)
- Do Not Disturb (`zen_mode`, turned on for the run, because a notification in a screenshot can leak a personal message)

**Unlock the phone before you start.** The script wakes the screen and dismisses a swipe lock before each run, but it can't get past a PIN or pattern. If the phone is still locked, the script prints a hint to unlock it, and the runs fail with the app behind the lock screen.

### Output layout

With the default `--out`, a run writes to `build/screenshots/<YYYYMMDD-HHMMSS>/`:

```
<out>/
  submit-talk/
    light-1.0/   01-pitch.png, 02-title-error.png, …
    dark-2.0/    …
  my-talks/
    light-1.0/   01-my-talks.png, 02-your-talk.png, 03-edit-talk.png
    …
  panel-talk/
    …
  jobs/
    light-1.0/   01-board.png, 02-full-time.png, …, 06-closed-detail.png
    …
  people/
    light-1.0/   01-network.png, 02-map.png, …, 06-connected.png
    …
  logs/
    submit-talk-light-1.0.log    maestro output for that run
    raw/                         maestro's own output folders (commands, hierarchy, failure shots)
    …
```

- Each screenshot folder is `<flow>/<theme>-<font>/`. The font is `1.0` or `2.0` (200%).
- The script runs maestro with `--test-output-dir` and copies each `takeScreenshot` PNG into the run folder. If a run fails, maestro's failure screenshot is copied there as `FAILED-<name>.png`.
- Each run's maestro output goes to `<out>/logs/<flow>-<theme>-<font>.log`. Read it when a run fails.
- The script ends by printing the passed and failed runs and the output path. It exits 1 if any run failed.

### Contact sheets

Every feature PR shows its flows as contact sheets: one JPEG per flow and posture, with a column per screenshot step and a row per theme and font (light 1.0, dark 1.0, light 2.0, dark 2.0).

```sh
scripts/contact-sheets.sh --in build/screenshots/<pr> --device "Pixel Fold, folded (phone)"
scripts/contact-sheets.sh --in build/screenshots/<pr>-unfolded --device "Pixel Fold, unfolded"
```

- Sheets land in `<in>/contact-sheets/<flow>.jpg`, each under 2 MB so GitHub accepts it.
- Step headers come from the screenshot names (`04-saved-card.png` becomes "4 · Saved card"). With `--flow <name>`, `--label "4=Saved job"` overrides one.
- `--note "…"` adds a footnote, for example a fixture caveat.
- The first run installs Pillow into a cached venv outside the repo (`~/.cache/android254-contact-sheets`).
- Drag the sheets into the PR's "📱 Screenshots / recordings" section, one heading per flow and posture.

### Add a flow

Flows live in `.maestro/flows/`, and reusable steps live in `.maestro/subflows/`. Maestro runs only the top-level flows, because `.maestro/config.yaml` lists `flows/*.yaml`. Subflows run only when a flow calls them with `runFlow`.

- **Clear a text field with `subflows/clear-field.yaml`, never a bare `tapOn` + `eraseText`.** A tap lands the cursor mid-text, so `eraseText` leaves the text to the right of it. The subflow moves the cursor to the end first, and works on single-line fields only.
- **Type with `subflows/type-in-field.yaml`; call `hideKeyboard` only right after typing (with no keyboard up it acts as Back).** Typing leaves the keyboard open and it covers Continue and the lower list, and tapping a neutral label does not close it. A bare `clear-field.yaml` also opens the keyboard, so `hideKeyboard` before tapping Continue.
- **Start from a subflow.** `launch-home.yaml` clears state and opens the app on Home in demo mode: the `demo: true` launch argument makes a debug build use fakes for sign-in, onboarding, members, chapters and topics, so it's signed in as the demo member Njeri with no network or GitHub account needed. Only `onboarding.yaml` signs in for real. `open-call-for-speakers.yaml` (Home → My talks → the saved draft) and `open-jobs.yaml` (Community → Jobs board) and `open-people.yaml` (Community → People) build on it. `clear-field.yaml` clears a single-line field. `type-in-field.yaml` clears a field, types into it and closes the keyboard. Add a new subflow when two flows need the same steps.
- **Make flows work at every width.** Job detail opens full screen at single pane and beside the board from 600dp, so `jobs.yaml` waits for the detail's content and leaves with the back arrow (`Back`), which exists at both.
- **Check the syntax without a phone:** `maestro check-syntax .maestro/flows/<flow>.yaml` (and each subflow you touched). Maestro is stricter than YAML, e.g. `eraseText` takes only a literal number.
- **Use text from strings.xml.** Copy the English text from the string resource, for example `home_call_for_speakers` in `core/ui/composeResources/values/strings.xml`, into the selector. Maestro treats text selectors as regular expressions, so escape `?`, `(` and `)`: `"Talk title \\(required\\)"`.
- **Name screenshots with a number.** Use `NN-name`, starting at `01`, in the order the screens appear: `takeScreenshot: 01-pitch`. A reader can then see the flow's order from the file names.
- **Assert before you shoot.** Put an `assertVisible` on the screen's key text before each `takeScreenshot`, so a screen that didn't load fails the run instead of producing a wrong image.

## Oh My Android

### Install

1. Install the app with Homebrew: `brew install --cask ateymoori/tap/oh-my-android`
2. Add the MCP server to Claude Code for your user:
   ```bash
   claude mcp add --scope user oh-my-android -- ohmyandroid-mcp
   ```

### Agent access

Set the agent's access to **Read only** in Oh My Android. Switch it to tap only when an agent needs to move through a flow. With Read only, an agent can look at the screen but can't change the app.

### Exploring screens

Ask the agent to open a screen and describe what it sees, or to list the states it can reach. Use this to find states to cover before writing a Maestro flow.

### Accessibility checks

- **TalkBack order:** ask the agent to walk the screen in TalkBack order and report any element that's out of order or unlabelled.
- **Touch targets:** ask the agent to check that interactive elements are at least 48dp.

### PR screenshots

For a PR's manual shots, turn on dark mode and set the font to 200%, and turn animations off first. Then take the states the PR changes. Prefer Maestro when the shots must be repeatable.

### Privacy

Oh My Android sends what's on the screen to the model provider. Don't open screens that show real member data, tokens or other secrets while an agent can read the screen.
