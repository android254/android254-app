---
name: device-screenshots
description: Run the Maestro screenshot flows on a real phone with scripts/screenshots.sh, report progress as a pass/fail grid while it runs, diagnose failures, and package the shots for a PR. Use when asked to take, run, rerun, fix or check screenshots, Maestro flows or PR screenshots on a device.
---

# Device screenshots

`scripts/screenshots.sh` runs `.maestro/flows/*.yaml` for every theme (light, dark) × font scale (1.0, 2.0), which is 20 runs for 5 flows. It collects the PNGs into `<out>/<flow>/<theme>-<font>/` and Maestro's output into `<out>/logs/`. `docs/screenshots.md` covers setup and how to add a flow. This skill is the agent's source for the lessons below; add new ones here. (`articles/screenshot-learnings.md` is a human-only write-up of them; agents don't use `articles/`.) This skill covers running it from a Claude session, and everything learned from the first real-device runs (phase 21, Pixel Fold, 2026-11-18).

## Rules

- **Ask before touching the device.** Running the script, `maestro test`, `adb` and `./gradlew :androidApp:installStagingDebug` all need the user's OK. Subagents never touch the device. They may only run `maestro check-syntax`, `scripts/screenshots.sh --dry-run` and `--help`, and they get device findings from you (paths and observed facts).
- **Leave the phone as you found it.** After every run or probe, the theme, font scale, animations, stay-awake and Do Not Disturb must be back to their values from before the run. Check this with adb (see "After a run").
- **Always show the progress grid** (below) while a run is going.

## Before a run

1. **Find the device:** run `adb devices -l` and pass `-d <serial>` to everything. ANDROID_SERIAL is ignored.
2. **Phone state** (the user does this):
   - **Unlocked**, with the screen on. A locked screen makes every flow fail at its first step with Home not found, and the failure shot shows the lock screen. The script wakes the screen and dismisses a swipe keyguard, but it can't get past a PIN.
   - **Plugged in.** The script turns **Stay awake** on (`stay_on_while_plugged_in` = 7) during a run and restores the saved value afterwards. Between runs the screen sleeps as usual, so ask the user to unlock the phone before each run.
   - The phone isn't being used, and Oh My Android isn't driving it.
   - **OnePlus and OPPO phones** refuse `settings put` over adb ("not granted WRITE_SETTINGS"), so the script stops at the first font change. The user can turn on "Disable permission monitoring" in Developer options, or use an emulator. Don't work around it.
   - Every flow that uses `launch-home` **clears the app's data**. Tell the user before running on their own phone.
3. **The app:** after app code changes, reinstall it with `ANDROID_SERIAL=<serial> ./gradlew :androidApp:installStagingDebug` (ask first). Confirm the install with `adb shell dumpsys package ke.kotlinke.android254.staging | grep lastUpdateTime`. The flows run against whatever is installed. The `run-on-device` skill covers the Supabase credentials and a stale asset merge leaving them out of the APK.
4. **Foldables:** check the posture with `adb shell cmd device_state state` (OPENED or CLOSED) and `wm size`. Use a separate `--out` per posture, e.g. `build/screenshots/pr` (folded) and `build/screenshots/pr-unfolded`. Maestro warns "Multiple displays" on the Fold but targets the active display.
5. **Syntax:** run `cd .maestro && maestro check-syntax <file>` for every flow or subflow you changed. Maestro is stricter than YAML (see the quirks below). The pyyaml loop alone isn't enough. Flows start with `appId: ${APP_ID}`; the scripts pass `-e APP_ID=ke.kotlinke.android254.staging`, so pass it too when you run `maestro test` by hand.

## What the script handles (save on start, restore in the EXIT/INT/TERM trap)

- Night mode (`cmd uimode night`), font scale (`settings system font_scale`), and the three animation scales (set to 0 during runs).
- **Unset or unreadable animation scales are restored as 1.0, not deleted or skipped.** Android keeps the in-memory 0 after a `settings delete` and only re-reads the value on change, so a deleted scale leaves the phone on reduced motion until reboot (seen on a Pixel Fold, 2026-12-19).
- **Stay awake:** sets `stay_on_while_plugged_in` to 7, then restores it. A saved `null` is restored by deleting the key.
- **Do Not Disturb:** saves `zen_mode` and runs `cmd notification set_dnd on` (total silence, which blocks heads-up notifications). On restore it maps 0→off, 1→priority, 2→on, 3→alarms, anything else→off. Never write `zen_mode` with `settings put`.
- **Before the loop and before each flow:** it wakes the screen, runs `wm dismiss-keyguard`, and runs `cmd statusbar collapse`. An open notification shade once hid Home and broke a run.
- **Screenshot collection:** Maestro ignores the working directory for `takeScreenshot` and writes to its own output folder. The script passes `--test-output-dir <out>/logs/raw/<flow>-<theme>-<font>` and copies `takeScreenshot/*.png` into the run folder. Failure shots are copied as `FAILED-<step>.png`.
- **Clean reruns:** each run empties its raw and run folders first, so a rerun into the same `--out` doesn't bring back stale `FAILED-` shots.

## Phone settings over adb (for probes, or fixing a phone left in test state)

```sh
S=<serial>
# Stay awake: note the value first, and put it back when done
adb -s $S shell settings get global stay_on_while_plugged_in
adb -s $S shell settings put global stay_on_while_plugged_in 7
# Do Not Disturb: save first, then restore with the mapping 0→off, 1→priority, 2→on, 3→alarms
ZEN=$(adb -s $S shell settings get global zen_mode | tr -d '\r')
adb -s $S shell cmd notification set_dnd on
adb -s $S shell cmd notification set_dnd off      # or priority / alarms, to restore $ZEN
# Wake, dismiss a swipe lock, close the shade
adb -s $S shell input keyevent KEYCODE_WAKEUP
adb -s $S shell wm dismiss-keyguard
adb -s $S shell cmd statusbar collapse
# Theme, font and animations (only if a run was killed before its restore ran)
adb -s $S shell cmd uimode night yes              # the user's normal setting
adb -s $S shell settings put system font_scale 1.0
adb -s $S shell settings put global window_animation_scale 1.0
adb -s $S shell settings put global transition_animation_scale 1.0
adb -s $S shell settings put global animator_duration_scale 1.0  # deleting it leaves Android at 0 (reduced motion)
```

Wrap any change you make outside the script in a `trap … EXIT` that restores it. Never write `zen_mode` with `settings put`.

## Running

- **Progress line:** `scripts/screenshots.sh` and `scripts/feature-tests.sh` report each run to `~/.claude-progress/` through `scripts/progress.sh`; the user's status line shows it under the prompt (blue in progress, yellow needs attention while paused for them, green done, red failed or interrupted). Still show the progress grid in replies.
- **Run in the background**, with output going to a scratchpad log, e.g. `scripts/screenshots.sh -d <serial> --out build/screenshots/pr > <scratchpad>/run.log 2>&1`.
- **First run is the contact-sheet run:** every screenshot run, including the first, is the full set a contact sheet needs: all themes and fonts (light/dark × 1.0/2.0), in both postures on a foldable (folded, then ask the user to unfold), each posture in its own `--out`. Then build the sheets with `scripts/contact-sheets.sh` straight away. Don't do a `--theme light --font 1.0` quick check first: the user wants no separate check-then-rerun pass. Fill any failed gaps afterwards with `--flow`/`--theme`/`--font` into the same `--out`, and rebuild the sheet.
- **Fill gaps** with `--flow X --flow Y`, `--theme` and `--font` into the same `--out`.
- **To stop a run:** run `pkill -TERM -f "scripts/screenshots.sh -d <serial>"` *and* `pkill -TERM -f "maestro.*test"`. Bash defers the restore trap until the running maestro java process exits. Then check that the phone was restored.
- **Direct probes** (`maestro test` on a scratch flow, or `maestro hierarchy`) bypass the script. Wake the phone first (`input keyevent KEYCODE_WAKEUP`). If a probe needs stay-awake or DND, set it yourself and restore it in a trap. Probes are the fastest way to test a selector fix: drive to the screen with a scratch flow that runs the real subflows by absolute path.

## Always show progress as a grid

Whenever a run is going (when it starts, at every check-in or answer, when anything fails, and at the end), show a grid with one row per theme-font and one column per flow:

| | panel-invite | panel-talk | submit-talk |
|---|---|---|---|
| light 1.0 | ✅ | ✅ | ✅ |
| light 2.0 | ✅ | ❌ (row below the fold; fixed, rerun queued) | ⏳ running |
| dark 1.0 | queued | queued | queued |
| dark 2.0 | queued | queued | queued |

- Read the statuses from the log's `== <theme>, font <f>` headers and its `PASS` / `FAIL <flow> <theme>-<font>` lines.
- The running flow is the one in the live maestro process: `ps aux | grep -E "maestro.*test" | grep -v grep | grep -oE "flows/[a-z-]+\.yaml"`.
- Give each ❌ a short reason and its fix status.
- Under the grid, show runs done out of total, the time left (about 2 minutes per run), and the posture (folded or unfolded).
- Leave out cells that aren't part of the run. For a combined view across several runs, mark which run each cell came from.

## After a run

- **Check the phone is restored:**
  ```
  adb -s <serial> shell cmd uimode night
  adb -s <serial> shell settings get system font_scale
  adb -s <serial> shell settings get global stay_on_while_plugged_in   # same as before the run
  adb -s <serial> shell settings get global zen_mode
  adb -s <serial> shell settings list global | grep -E "animation_scale|animator"
  ```
  All three animation scales must read 1.0 (or the value saved before the run). A missing `animator_duration_scale` after a run means check it, not that it's fine: the key was deleted, so Android is probably at 0.
- **Diagnose a failure:**
  1. Grep `<out>/logs/<flow>-<theme>-<font>.log` for `Assertion is false|not found|No visible|Parsing Failed`.
  2. Look at `FAILED-*.png` in the run folder; it shows what was really on screen.
  3. If an element is "not found" but visible, get Maestro's view with `maestro --device <serial> hierarchy`, and summarise the JSON with a short Python script rather than reading it in full.
  4. Test the fix with a scratch-flow probe before handing it to an agent.
- **Count the shots:** each `<flow>/<combo>/` should hold that flow's full set (submit-talk 8, my-talks 3, panel-talk 6, panel-invite 4, jobs 6), with no `FAILED-*` files left.

Assertion-only feature tests live apart in `.maestro/tests/` (run with `maestro test .maestro/tests`, not by `scripts/screenshots.sh`). The quirks below apply to them too. Run them with `scripts/feature-tests.sh [-d <serial>] [--size phone|foldable|tablet|desktop]... [--font 1.0|2.0]... [--no-install]` (defaults: phone and foldable, each at font 1.0 and 2.0). It turns on Do Not Disturb, keeps the screen awake, turns animations off and collapses the shade, and restores all of it (plus font scale and any `wm` override) on exit. On a Pixel Fold, phone is the folded posture and foldable the unfolded one: the script prints "Fold/Unfold the phone" and waits for the hinge. **Never force the posture with `adb shell cmd device_state state`**: on a physically folded Fold it left the cover screen black until the phone was unfolded and refolded. When running it for the user, ask them to fold or unfold before each posture's run. On an emulator from the `resizable` profile it uses `adb emu resize-display`; on other phones, foldable, tablet and desktop are `wm size`/`wm density` overrides. Flows tagged `single-pane` run only at phone size and flows tagged `two-pane` only at the others; untagged flows must pass at every width and font. Select profile buttons with `rightOf: "Back"` (the profile's Back arrow), and open a member by their headline via `subflows/open-member.yaml`: their name is also on their suggestion card, which opens nothing. In CI the same script runs only for release candidates (`v*-rc*` tags or a manual run of `.github/workflows/feature-tests.yml`).

## Maestro quirks (learned on the device)

- **Tapping a label doesn't focus its field.** The field is a separate node between its label and the element below it. Use `subflows/clear-field.yaml` (FIELD_LABEL, FIELD_BELOW) or `subflows/type-in-field.yaml` (plus TEXT).
- **`tapOn` puts the cursor mid-text,** so a bare `eraseText` leaves the text to the right. clear-field presses `Remote Dpad Down`, which moves to the end of a single-line field, before erasing. It doesn't work for multi-line fields.
- **`eraseText` takes only a literal number.** `${VAR}` fails Maestro's parser, and the error shows on the *caller's* `runFlow` line.
- **`hideKeyboard` with no keyboard up acts as Back** and leaves the screen. Call it only right after typing into a focused field. type-in-field does this.
- **Typing with nothing focused** sends key events to the app and can trigger navigation, e.g. a stray "Detail 1" screen.
- **The keyboard covers the lower screen,** including Continue, counters and lists. Hide it before tapping or checking anything below.
- **While a dialog is open, only the dialog's nodes are in the hierarchy,** so `tapOn: "Leave panel"` is unambiguous. `rightOf` and `above`/`below` anchors on content behind the dialog fail.
- **Merged-semantics rows** expose one combined label (e.g. "Njeri Mwangi, Panelist, Accepted"), so match them with a regex (`.*Invited.*`). Text selectors are regexes: escape `?`, `(`, `)` and `.`.
- **Uppercased text** (step headers, overlines) is matched as rendered, e.g. `.*STEP 1 OF 4.*`.
- **At 2.0 font, rows, errors and counters fall below the fold.** Use `scrollUntilVisible` instead of `assertVisible` for anything not near the top.
- **`scrollUntilVisible` swipes in the middle of the screen.** In a list-detail layout (unfolded Fold, from 600dp), that lands on the detail pane, so the list never scrolls. Use a `repeat` with `while: notVisible` around a `swipe` from `20%, 75%` to `20%, 35%`, which is inside the list at every width (jobs.yaml does this).
- **Toasts are short-lived.** Wait for them with `extendedWaitUntil` straight after the action.
- **A text selector must match the whole label.** "Wi-Fi" inside a paragraph, or "Amina Yusuf" in a speaker row read as "Amina Yusuf, Staff engineer, …", needs `.*Wi-Fi.*` or `Amina Yusuf.*`. A selected calendar day reads "2027-01-23, 1 event, selected", so tap it with `"2027-01-23, 1 event.*"`.
- **Text in double quotes can't hold a backslash escape** (`"…completed\. Try"` fails `check-syntax`). Leave `.` unescaped; it matches itself anyway.
- **`scrollUntilVisible` doesn't wait for content to appear.** It scrolls straight away, so text that shows up a few seconds later (an RSVP timeout message) can be scrolled past. Wait for the pending state to clear first (`extendedWaitUntil: notVisible: "Sending your RSVP.*"`), then scroll.
- **A slow phone can time out with the target already on screen.** One screen read took up to 43 seconds on a CPH2363 (2026-12-14), over Wi-Fi and USB alike, so a 20-second `scrollUntilVisible` ended after one swipe. Compare the step times in `logs/raw/<run>/**/maestro.log` before changing a selector. `session-detail.yaml` and `event-detail.yaml` allow 90 seconds per scroll for this.
- **`extendedWaitUntil: visible` needs the element on screen.** For anything that can sit below the fold at 2.0 font, such as inline errors under a button, status badges above a scrolled page, or debug-menu options in a sheet, use `scrollUntilVisible` with the right direction (UP for badges at the top of a scrolled page). After scrolling down in the debug sheet, scroll back UP to "Close".
- **Horizontal chip rows** (the Events filter) scroll sideways, and at 2.0 font "Past" is off screen. Bring it in with a `repeat` (`times: 5`, `while: notVisible: "Past"`) around `swipe: {from: "Upcoming", direction: LEFT}`.
- **The Events tab opens on the next event (phase 26), not today.** The month calendar at 2.0 font, or the offline note, pushes the day's list below the fold, so after picking a day the event flows tap "Week" to collapse the calendar, then scroll to the card.

## App and demo-data facts that affect flows

- **Demo mode:** since #183 a cleared app opens on Welcome, not Home. `launch-home.yaml` launches with `arguments: {demo: true}`, which makes a debug build swap auth, onboarding, members, chapters and topics for the fakes (`enableDemoMode()` in `shared/src/demo/DemoMode.kt`: it turns on `DemoModeSwitch`, which `repositoryModule` reads for members, chapters and topics, and overrides auth and onboarding. A second `single<MemberRepository>` anywhere in `shared` fails the iOS compile, because the Koin compiler plugin's generated helpers clash on Kotlin/Native), so it opens on Home as Njeri, offline. A flow that skips `launch-home` needs the same argument. A release build ignores it. Only `onboarding.yaml` signs in for real, and it needs a GitHub account that hasn't onboarded yet.

- The demo user is **Njeri, a returning speaker with a saved draft**. Call for Speakers opens prefilled with the title "Previews that earn their place", Full session, the abstract and the Jetpack Compose track. The experience step still shows, even though her note says it was skipped (a known copy mismatch). submit-talk has 8 shots, not 9. Home's "Submit a talk" opens My talks (draft, two submitted, three decided talks from the fixtures), so `open-call-for-speakers.yaml` taps the draft row to reach the prefilled form; a new talk starts blank. The call for speakers never closes, so Edit talk and Submit a talk show on any date.
- **Toasts sent just before navigating** must use `showAppScoped`, or they die with the screen. Two were fixed: "You left the panel" and "submitted".
- **Gboard autocorrect adds a space after "."** in plain text fields. URL fields need the URI keyboard (`TextField(keyboardOptions = …)`), as the Materials links now have.
- **The invite sheet clears its search on close.** A reopened sheet shows "Type a name to find a member.".
- **Jobs flow:** the closed fixture job (`Jetpack Compose engineer`, closes 2026-12-15) is only closed once the device date passes that, since the app uses the real clock. Before then its detail shot shows an open job. Jobs opens beside the board from 600dp, so jobs.yaml leaves detail with the `Back` arrow, which exists at every width.
- **Demo events and RSVPs are fakes too.** `repositoryModule` also swaps `EventRepository` and `RsvpRepository` for `FakeEventRepository` and `FakeRsvpRepository` in demo mode, so event data comes from `core/testing`'s `EventFixtures` (the January meetup's host is Twiga Cloud Services, with Pwani Studio supporting). Assert on fixture names, and update the flows when the fixtures change.
- **The demo user organises the January meetup,** so event detail shows "You’re organising" and "Add to calendar" there, with no RSVP button or seat badge. For the attendee view, use `subflows/set-rsvp-scenario.yaml` (SCENARIO), which picks "View as: Member" and an RSVP scenario in the debug menu. `launch-home.yaml` resets both choices, so run `set-rsvp-scenario.yaml` again after it.
- **An emulator works for every flow except `onboarding.yaml`,** because demo mode needs no account. Create one with the `android` CLI (`android emulator create medium_phone`; the first run downloads a ~1.5 GB system image), start it with `android emulator start medium_phone` (it comes up as `emulator-5554`), and pass that serial as `-d`. A fresh emulator's night mode can be `custom_bedtime`, which the script restores as `no`.
- **Event detail refreshes after a 32dp pull past the top.** `scrollUntilVisible` with `direction: UP`, or any long swipe, can overshoot and refresh, which changes the RSVP under `WaitlistPromoted`. Scroll up to the title first, then swipe in steps shorter than 32dp (`event-waitlist.yaml` does this). A half-hidden badge already counts as visible.
- **Reuse an emulator the user already has** by starting it with `emulator -avd <name> -read-only -no-snapshot-save`, so the run leaves nothing behind on it.
- **Wide layouts stretch edge to edge** (unfolded Fold). That's accepted as-is until new wide designs exist, so don't treat it as a flow failure.

## Privacy and sharing

- **Look at every shot before sharing.** Heads-up notifications showed real people's names and messages before DND was added. Reshoot any affected frame. Status-bar icons are fine.
- **Contact sheets (the standard for every feature PR):** build them with `scripts/contact-sheets.sh --in <screenshots out> --device "Pixel Fold, folded (phone)"` (and again with the unfolded `--out` folder and `"Pixel Fold, unfolded"`). One JPEG per flow, under 2 MB: the title is "<Flow> · <device>", columns are steps ("4 · Saved card", from `04-saved-card.png`; override one with `--label "4=…"` alongside `--flow`), rows are light 1.0, dark 1.0, light 2.0, dark 2.0, and `--note` adds footnotes. Sheets land in `<out>/contact-sheets/<flow>.jpg`. Pillow comes from a cached venv outside the repo; don't hand-roll Pillow code. In the PR, put the sheets under "📱 Screenshots / recordings", one bold heading per flow and posture, each with a `<!-- drag <file> here -->` placeholder.
- **Uploading the sheets:** recent `gh` versions can (seen in 2.103.3). Write `![<alt>](./settings.jpg)` in the PR body and pass `--attach <path to settings.jpg>` to `gh pr create` or `gh pr comment`, which swaps in the uploaded address. If `gh pr create --help` doesn't list `--attach`, open the folder in Finder (`open <dir>`) so the user can drag the sheets in, and put `<!-- drag <file> here -->` placeholders in the PR body.
- **This branch stacks on another PR,** so check `git log origin/main..HEAD` before opening one and target the parent branch if needed.
