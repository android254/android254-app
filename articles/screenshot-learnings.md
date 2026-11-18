# Screenshot learnings

What we learned the first time the Maestro screenshot flows ran on a real phone (phase 21, Pixel Fold, November 2026). [docs/screenshots.md](../docs/screenshots.md) covers how to install and run things. This page covers what goes wrong and why, so the next person doesn't lose an afternoon to it.

## In short

- Unlock the phone, plug it in and turn on **Stay awake** before you start.
- The script handles the rest of the phone's settings: theme, font size, animations, stay-awake and Do Not Disturb. It puts them back when it finishes, even if a run fails.
- Run one theme and one font first (`--theme light --font 1.0`, about 5 minutes) before the full 12 runs (about 25 minutes).
- Look at every screenshot before you share it.
- Running flows on a device finds real bugs. Our first runs found four.

## Getting the phone ready

**Unlock it and keep it unlocked.** If the screen locks, every flow fails at its first step: Maestro launches the app behind the lock screen and never finds Home. The failure screenshot shows your lock screen. The script wakes the screen and dismisses a swipe lock, but it can't get past a PIN.

**Turn on Stay awake** (Developer options → Stay awake). The screen then never sleeps while the phone is plugged in, so it can't lock between runs. The script also forces Stay awake on during a run and restores your setting afterwards. Leaving it on permanently is simpler.

**Do Not Disturb is on during a run.** Before we added it, pop-up notifications (real people's names and messages) landed on top of the app and ended up in the screenshots. The script turns on Do Not Disturb at total silence, which also silences alarms, and restores your previous setting at the end. It also closes the notification shade before each flow, because an open shade once hid Home and broke a run.

### Phone settings over adb

You can set or check all of this from your computer instead of the phone's Settings app. Add `-s <serial>` after `adb` when more than one device is connected.

```sh
# Stay awake while plugged in (same as Developer options → Stay awake)
adb shell settings put global stay_on_while_plugged_in 7    # on: AC, USB and wireless charging
adb shell settings put global stay_on_while_plugged_in 0    # off
adb shell settings get global stay_on_while_plugged_in      # check (7 = on, 0 = off)

# Do Not Disturb
adb shell cmd notification set_dnd on        # total silence: blocks pop-up notifications (and alarms)
adb shell cmd notification set_dnd priority  # priority only
adb shell cmd notification set_dnd off       # off
adb shell settings get global zen_mode       # check (0 = off, 1 = priority, 2 = total silence, 3 = alarms only)

# Wake the screen, dismiss a swipe lock, close the notification shade
adb shell input keyevent KEYCODE_WAKEUP
adb shell wm dismiss-keyguard
adb shell cmd statusbar collapse

# Theme and font size (the script sets these per run and restores them)
adb shell cmd uimode night yes                  # dark; "no" for light
adb shell settings put system font_scale 2.0    # 200%; 1.0 for normal
```

Change Do Not Disturb with `cmd notification set_dnd`, not `settings put global zen_mode`. Writing the setting directly doesn't reliably switch the mode.

**Reinstall the app after code changes.** The flows test whatever is installed: `./kotlin run -m androidApp -p android -d <serial>`.

**Foldables:** folded and unfolded are different layouts, so give each its own folder (`--out build/screenshots/pr` and `--out build/screenshots/pr-unfolded`).

## How Maestro behaves

These caught us out. All of them are handled in the flows and subflows now.

- **A text field's label isn't the field.** Tapping "Talk title (required)" doesn't focus the field, and anything typed then goes to the app instead, which can even open another screen. Tap the field itself: the subflows find it as the element between its label and whatever sits below it.
- **Tapping a field puts the cursor where you tapped,** often mid-text, so erasing leaves the text to the right of the cursor. `subflows/clear-field.yaml` moves the cursor to the end before erasing. It works for single-line fields only.
- **`hideKeyboard` presses Back when no keyboard is open,** which leaves the screen. Only hide the keyboard straight after typing. `subflows/type-in-field.yaml` clears, types and hides the keyboard in one step.
- **The keyboard covers the bottom of the screen,** including the Continue button and character counters. Hide it before tapping or checking anything down there.
- **While a dialog is open, Maestro sees only the dialog.** The screen behind it isn't in the tree, so a plain `tapOn: "Leave panel"` hits the dialog's button. Anchors that point at content behind the dialog find nothing.
- **At 200% font, things fall below the fold.** Use `scrollUntilVisible` rather than `assertVisible` for anything not near the top of the screen.
- **Text selectors are regular expressions.** Escape `?`, `(`, `)` and `.`. Rows that read out as one label (e.g. "Njeri Mwangi, Panelist, Accepted") need a pattern like `.*Accepted.*`.
- **Maestro is stricter than YAML.** For example, `eraseText` takes only a plain number, not a variable. Run `maestro check-syntax <file>` after every change; it needs no phone.
- **Maestro decides where screenshots go.** It ignores the folder you run it from, so the script points it at its own output folder and copies the images into place.

## The demo data

- **The signed-in demo user is Njeri, a returning speaker with a saved draft.** Call for Speakers opens with the title, format, abstract and track already filled in, so the flows clear fields before typing.
- **Her "we've skipped the speaking experience question" note is wrong:** the step still shows. That's a copy issue to fix in the app.
- **The flows invite fixture members** (Brian Otieno, Faith Achieng, Kevin Kipkemboi) from `core/testing`. If the fixtures change, the flows need updating too.

## Bugs the runs found

All four are fixed in #176:

1. **Leaving a panel from a pending invite failed** with "Couldn't leave the panel". The demo repository looked for the panel in the wrong place.
2. **"You left the panel" and "Talk submitted" never showed.** The toast belonged to the screen that was closing, so it disappeared with it. A toast sent just before navigating has to be app-scoped (`showAppScoped`).
3. **Link fields turned "github.com" into "github. com".** The keyboard's autocorrect added a space after the dot. Link fields now use the URL keyboard, through the new `keyboardOptions` on `TextField`.
4. **The invite sheet kept its last search when reopened.** It now starts empty every time.

One known gap isn't treated as a bug yet: **on a wide screen (an unfolded Fold) most Talks screens stretch edge to edge.** We're keeping the current designs until wide-screen designs exist.

## Sharing screenshots

- **Check every image** for notifications, messages or anything personal. Status-bar icons are fine.
- **GitHub only takes images by drag and drop** in the browser; the `gh` command can't upload them. To keep it manageable, combine each journey into one contact sheet (a grid of theme and font by step) and drag in three images instead of 72.

## When something fails

1. Open the run's log in `<out>/logs/` and look for "Assertion is false" or "not found".
2. Open the `FAILED-…png` in that run's folder; it shows what was actually on screen. Most of our failures were obvious from it: a lock screen, an open notification shade, the keyboard covering a button, or a row below the fold.
3. If an element is on screen but Maestro can't find it, `maestro --device <serial> hierarchy` shows what Maestro sees.
4. To stop a run early, stop the script *and* Maestro (`pkill -f "maestro.*test"`). Otherwise the script waits for the current flow before putting your settings back.
