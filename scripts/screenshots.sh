#!/usr/bin/env bash
# Runs the Maestro screenshot flows on one connected phone, once per theme and
# font scale, with animations off. Screenshots land in <out>/<flow>/<theme>-<font>/.
#
#   scripts/screenshots.sh -d <serial> [--flow <name>]... [--theme light|dark]...
#                          [--font 1.0|2.0]... [--out <dir>] [--dry-run] [--help]
#
# Needs adb and maestro on PATH. The device's night mode, font scale, animation
# scales, stay-awake setting and Do Not Disturb mode are restored on exit, including on failure or Ctrl-C.
# Unlock the phone first: the script can dismiss a swipe lock but not a PIN or pattern.
# The app must already be installed; this script never builds or installs it.
set -euo pipefail

APP_ID=ke.kotlinke.android254.staging
ROOT="$(cd "$(dirname "$0")/.." && pwd)"
FLOWS_DIR="$ROOT/.maestro/flows"

usage() {
  cat <<'EOF'
usage: scripts/screenshots.sh -d <serial> [options]

  -d <serial>          device serial from `adb devices` (required unless --help)
  --flow <name>        flow file name without .yaml (repeatable; default: every flow)
  --theme light|dark   theme (repeatable; default: light and dark)
  --font 1.0|2.0       font scale (repeatable; default: 1.0 and 2.0)
  --out <dir>          output folder; relative paths start at the repo root
                       (default: build/screenshots/<YYYYMMDD-HHMMSS>)
  --dry-run            print the planned runs and exit; calls neither adb nor maestro
  --help               print this and exit
EOF
}

arg_error() {
  echo "screenshots: $*" >&2
  usage >&2
  exit 2
}

# --- Arguments --------------------------------------------------------------
SERIAL=""
FLOWS=()
THEMES=()
FONTS=()
OUT=""
DRY_RUN=0

while [[ $# -gt 0 ]]; do
  case "$1" in
    -d)
      [[ $# -ge 2 ]] || arg_error "-d needs a serial"
      SERIAL="$2"; shift 2 ;;
    --flow)
      [[ $# -ge 2 ]] || arg_error "--flow needs a flow name"
      FLOWS+=("$2"); shift 2 ;;
    --theme)
      [[ $# -ge 2 ]] || arg_error "--theme needs light or dark"
      case "$2" in
        light|dark) THEMES+=("$2") ;;
        *) arg_error "unknown theme: $2" ;;
      esac
      shift 2 ;;
    --font)
      [[ $# -ge 2 ]] || arg_error "--font needs 1.0 or 2.0"
      case "$2" in
        1.0|2.0) FONTS+=("$2") ;;
        *) arg_error "unknown font scale: $2" ;;
      esac
      shift 2 ;;
    --out)
      [[ $# -ge 2 ]] || arg_error "--out needs a directory"
      OUT="$2"; shift 2 ;;
    --dry-run)
      DRY_RUN=1; shift ;;
    --help|-h)
      usage; exit 0 ;;
    *)
      arg_error "unknown argument: $1" ;;
  esac
done

[[ -n "$SERIAL" ]] || arg_error "-d <serial> is required"

# Defaults. The arrays are never empty after this, so loops below can expand them.
if [[ ${#FLOWS[@]} -eq 0 ]]; then
  for f in "$FLOWS_DIR"/*.yaml; do
    [[ -f "$f" ]] || continue
    FLOWS+=("$(basename "$f" .yaml)")
  done
fi
[[ ${#FLOWS[@]} -gt 0 ]] || { echo "screenshots: no flows found in .maestro/flows" >&2; exit 1; }
for flow in "${FLOWS[@]}"; do
  [[ -f "$FLOWS_DIR/$flow.yaml" ]] || arg_error "unknown flow: $flow"
done
[[ ${#THEMES[@]} -gt 0 ]] || THEMES=(light dark)
[[ ${#FONTS[@]} -gt 0 ]] || FONTS=(1.0 2.0)

if [[ -z "$OUT" ]]; then
  OUT="build/screenshots/$(date +%Y%m%d-%H%M%S)"
fi
case "$OUT" in
  /*) ;;
  *) OUT="$ROOT/$OUT" ;;
esac

# --- Dry run ----------------------------------------------------------------
if [[ "$DRY_RUN" -eq 1 ]]; then
  for theme in "${THEMES[@]}"; do
    for font in "${FONTS[@]}"; do
      for flow in "${FLOWS[@]}"; do
        echo "$flow $theme $font -> $OUT/$flow/$theme-$font/"
      done
    done
  done
  exit 0
fi

# --- Preflight --------------------------------------------------------------
adb_shell() {
  adb -s "$SERIAL" shell "$@" | tr -d '\r'
}

preflight() {
  if ! command -v adb >/dev/null 2>&1; then
    echo "screenshots: adb not found; install Android platform-tools (brew install android-platform-tools) and put it on PATH" >&2
    exit 1
  fi
  if ! command -v maestro >/dev/null 2>&1; then
    echo "screenshots: maestro not found; install it with: curl -Ls https://get.maestro.mobile.dev | bash" >&2
    exit 1
  fi

  local state
  state="$(adb -s "$SERIAL" get-state 2>/dev/null || true)"
  if [[ "$state" != "device" ]]; then
    echo "screenshots: device $SERIAL is not ready (state: ${state:-not found}); check 'adb devices' and unlock the phone" >&2
    exit 1
  fi

  local pm_out
  pm_out="$(adb_shell pm path "$APP_ID" 2>/dev/null || true)"
  if [[ "$pm_out" != package:* ]]; then
    echo "screenshots: $APP_ID is not installed on $SERIAL; install it with: ./gradlew :androidApp:installStagingDebug" >&2
    exit 1
  fi
}

# --- Device settings --------------------------------------------------------
SAVED=0
NIGHT_SAVED=""
FONT_SAVED=""
WINDOW_SAVED=""
TRANSITION_SAVED=""
ANIMATOR_SAVED=""
STAY_SAVED=""
ZEN_SAVED=""
LOCK_HINTED=0

save_state() {
  NIGHT_SAVED="$(adb_shell cmd uimode night 2>/dev/null | awk '{print $NF}' || true)"
  FONT_SAVED="$(adb_shell settings get system font_scale 2>/dev/null || true)"
  WINDOW_SAVED="$(adb_shell settings get global window_animation_scale 2>/dev/null || true)"
  TRANSITION_SAVED="$(adb_shell settings get global transition_animation_scale 2>/dev/null || true)"
  ANIMATOR_SAVED="$(adb_shell settings get global animator_duration_scale 2>/dev/null || true)"
  STAY_SAVED="$(adb_shell settings get global stay_on_while_plugged_in 2>/dev/null || true)"
  ZEN_SAVED="$(adb_shell settings get global zen_mode 2>/dev/null || true)"
  SAVED=1
}

# restore_setting <namespace> <key> <saved value> [default]: "null" means the key was unset.
# Unset or unread keys take the default when one is given (deleting an animation scale leaves Android at 0); otherwise unset keys are deleted.
restore_setting() {
  local ns="$1" key="$2" value="$3" default="${4:-}"
  if [[ ( -z "$value" || "$value" == "null" ) && -n "$default" ]]; then
    adb_shell settings put "$ns" "$key" "$default" >/dev/null 2>&1 || true
  elif [[ -z "$value" ]]; then
    return 0
  elif [[ "$value" == "null" ]]; then
    adb_shell settings delete "$ns" "$key" >/dev/null 2>&1 || true
  else
    adb_shell settings put "$ns" "$key" "$value" >/dev/null 2>&1 || true
  fi
}

restore_device() {
  [[ "$SAVED" -eq 1 ]] || return 0
  SAVED=0
  if [[ "$NIGHT_SAVED" == yes || "$NIGHT_SAVED" == no ]]; then
    adb_shell cmd uimode night "$NIGHT_SAVED" >/dev/null 2>&1 || true
  fi
  restore_setting system font_scale "$FONT_SAVED"
  restore_setting global window_animation_scale "$WINDOW_SAVED" 1.0
  restore_setting global transition_animation_scale "$TRANSITION_SAVED" 1.0
  restore_setting global animator_duration_scale "$ANIMATOR_SAVED" 1.0
  restore_setting global stay_on_while_plugged_in "$STAY_SAVED"
  restore_dnd
}

# Restores Do Not Disturb from the saved zen_mode: 0 off, 1 priority, 2 total silence,
# 3 alarms only. Anything else (empty, "null", unreadable) maps to off.
restore_dnd() {
  local mode
  case "$ZEN_SAVED" in
    1) mode=priority ;;
    2) mode=on ;;
    3) mode=alarms ;;
    *) mode=off ;;
  esac
  adb_shell cmd notification set_dnd "$mode" >/dev/null 2>&1 || true
}

# Turns Do Not Disturb on (total silence) so heads-up notifications stay out of the
# screenshots. Restored by restore_device.
enable_dnd() {
  adb_shell cmd notification set_dnd on >/dev/null 2>&1 || true
}

apply_settings() {
  local theme="$1" font="$2" night=no
  [[ "$theme" == dark ]] && night=yes
  if ! { adb_shell cmd uimode night "$night" >/dev/null &&
         adb_shell settings put system font_scale "$font" &&
         adb_shell settings put global window_animation_scale 0 &&
         adb_shell settings put global transition_animation_scale 0 &&
         adb_shell settings put global animator_duration_scale 0 >/dev/null; }; then
    echo "screenshots: could not set device to $theme at font $font" >&2
    return 1
  fi
}

# Keeps the screen on while plugged in (AC, USB and wireless). Restored by restore_device.
keep_screen_on() {
  adb_shell settings put global stay_on_while_plugged_in 7 >/dev/null 2>&1 || true
}

# Closes an open notification shade, which would otherwise cover the app.
collapse_shade() {
  adb_shell cmd statusbar collapse >/dev/null 2>&1 || true
}

# Wakes the screen and dismisses a swipe-only keyguard. A PIN or pattern lock survives
# this, so print one hint when the phone still looks locked.
wake_device() {
  adb_shell input keyevent KEYCODE_WAKEUP >/dev/null 2>&1 || true
  adb_shell wm dismiss-keyguard >/dev/null 2>&1 || true
  if [[ "$LOCK_HINTED" -eq 0 ]]; then
    local dump
    dump="$(adb_shell dumpsys window 2>/dev/null || true)"
    if grep -qE 'mDreamingLockscreen=true|mShowingLockscreen=true' <<<"$dump"; then
      echo "screenshots: $SERIAL is still locked (PIN or pattern); unlock the phone before running" >&2
      LOCK_HINTED=1
    fi
  fi
}

# --- Run --------------------------------------------------------------------
# run_flow <flow> <run dir> <log file>: maestro ignores the working directory for
# takeScreenshot, so its artifacts go to a raw folder (--test-output-dir) and the PNGs
# are copied into the run folder afterwards. A failure screenshot is copied as FAILED-<name>.png.
run_flow() {
  local flow="$1" run_dir="$2" log="$3" status=0
  local raw
  raw="$(dirname "$log")/raw/$(basename "$log" .log)"
  # Start each run from an empty raw folder and run folder, so a rerun into the same --out
  # doesn't copy back screenshots (or FAILED- shots) from an earlier attempt.
  rm -rf "$raw" "$run_dir"
  mkdir -p "$run_dir" "$raw" "$(dirname "$log")"
  maestro --device "$SERIAL" test -e APP_ID="$APP_ID" --test-output-dir "$raw" "$FLOWS_DIR/$flow.yaml" >"$log" 2>&1 || status=$?
  local png
  while IFS= read -r png; do
    [[ -n "$png" ]] || continue
    case "$png" in
      */takeScreenshot/*) cp "$png" "$run_dir/$(basename "$png")" ;;
      */screenshots/*) cp "$png" "$run_dir/FAILED-$(basename "$png")" ;;
    esac
  done < <(find "$raw" -type f -name '*.png' 2>/dev/null)
  return "$status"
}

PASSED=()
FAILED=()

# Progress for the Claude Code status line (~/.claude-progress/<project>--screenshots.json).
PROGRESS_TOTAL=$(( ${#THEMES[@]} * ${#FONTS[@]} * ${#FLOWS[@]} ))
if [[ ${#FLOWS[@]} -le 2 ]]; then PROGRESS_TITLE="Maestro screenshots · ${FLOWS[*]}"; else PROGRESS_TITLE="Maestro screenshots · ${#FLOWS[@]} flows"; fi
POSTURE="$(adb -s "$SERIAL" shell cmd device_state state 2>/dev/null | tr -d '\r' | sed -n "s/.*Committed state:.*name='\([A-Z_]*\)'.*/\1/p" | head -1 || true)"
case "$POSTURE" in OPENED) PROGRESS_TITLE+=" (unfolded)" ;; CLOSED) PROGRESS_TITLE+=" (folded)" ;; esac
progress() {
  "$ROOT/scripts/progress.sh" screenshots --title "$PROGRESS_TITLE" --total "$PROGRESS_TOTAL" \
    --done $(( ${#PASSED[@]} + ${#FAILED[@]} )) --failed "${#FAILED[@]}" --current "$1" --state "${2:-running}" || true
}

trap restore_device EXIT
trap 'progress "stopped" interrupted; exit 130' INT
trap 'progress "stopped" interrupted; exit 143' TERM

preflight
mkdir -p "$OUT"
save_state
keep_screen_on
enable_dnd
wake_device
collapse_shade

for theme in "${THEMES[@]}"; do
  for font in "${FONTS[@]}"; do
    echo "== $theme, font $font"
    apply_settings "$theme" "$font"
    for flow in "${FLOWS[@]}"; do
      label="$flow $theme-$font"
      log="$OUT/logs/$flow-$theme-$font.log"
      progress "$flow $theme-$font"
      wake_device
      collapse_shade
      if run_flow "$flow" "$OUT/$flow/$theme-$font" "$log"; then
        PASSED+=("$label")
        echo "PASS $label"
      else
        FAILED+=("$label")
        echo "FAIL $label (log: $log)"
      fi
    done
  done
done

echo
echo "Passed: ${#PASSED[@]}"
if [[ ${#PASSED[@]} -gt 0 ]]; then
  for label in "${PASSED[@]}"; do echo "  $label"; done
fi
echo "Failed: ${#FAILED[@]}"
if [[ ${#FAILED[@]} -gt 0 ]]; then
  for label in "${FAILED[@]}"; do echo "  $label"; done
fi
echo "Output: $OUT"

if [[ ${#FAILED[@]} -eq 0 ]]; then progress "all runs passed" passed; else progress "failed: ${FAILED[*]}" failed; fi
[[ ${#FAILED[@]} -eq 0 ]]
