#!/usr/bin/env bash
# Runs the Maestro feature tests (.maestro/tests) once per display size and font scale, on an
# emulator or a physical device. Results land in <out>/<size>-<font>/ (JUnit report plus debug
# output).
#
#   scripts/feature-tests.sh [-d <serial>] [--size phone|foldable|tablet|desktop]...
#                            [--font 1.0|2.0]... [--apk <path> | --no-install] [--out <dir>]
#
# Defaults: sizes phone and foldable; fonts 1.0 and 2.0.
#
# Sizes:
#   Emulator (from the "resizable" device profile): switched with `adb emu resize-display`.
#   Foldable phone: phone is the folded posture and foldable the unfolded one. The script never
#     changes the posture itself; it asks you to fold or unfold and waits until the hinge reports it.
#   Other phones: phone is the device's own screen; foldable is faked with `wm size`/`wm density`.
#   tablet (2560x1600 @ 320dpi) and desktop (1920x1080 @ 160dpi) are `wm` overrides on any phone.
#
# Flows tagged single-pane run only at phone size; flows tagged two-pane run only at the others.
#
# For the run, animations are off, Do Not Disturb is on, the screen stays awake and the
# notification shade is collapsed. Those settings, the font scale and any size or density override
# are restored on exit, including on failure or Ctrl-C.
#
# Needs adb and maestro on PATH. Every combination runs even if an earlier one fails; the exit
# code is 1 if any failed.
set -uo pipefail

ROOT="$(cd "$(dirname "$0")/.." && pwd)"
APP_ID=ke.kotlinke.android254.staging
APK="$ROOT/androidApp/build/outputs/apk/staging/debug/androidApp-staging-debug.apk"
OUT="$ROOT/build/maestro"
SERIAL=""
INSTALL=1
SIZES=()
FONTS=()
POSTURE_TIMEOUT=300

usage() {
  sed -n '2,26p' "$0" | sed 's/^# \{0,1\}//'
}

while [[ $# -gt 0 ]]; do
  case "$1" in
    -d) SERIAL="$2"; shift 2 ;;
    --apk) APK="$2"; shift 2 ;;
    --no-install) INSTALL=0; shift ;;
    --out) OUT="$2"; shift 2 ;;
    --size) SIZES+=("$2"); shift 2 ;;
    --font) FONTS+=("$2"); shift 2 ;;
    --help|-h) usage; exit 0 ;;
    *) echo "feature-tests: unknown argument: $1" >&2; usage >&2; exit 2 ;;
  esac
done
[[ ${#SIZES[@]} -gt 0 ]] || SIZES=(phone foldable)
[[ ${#FONTS[@]} -gt 0 ]] || FONTS=(1.0 2.0)

for size in "${SIZES[@]}"; do
  case "$size" in
    phone|foldable|tablet|desktop) ;;
    *) echo "feature-tests: unknown size: $size" >&2; exit 2 ;;
  esac
done
for font in "${FONTS[@]}"; do
  case "$font" in
    1.0|2.0) ;;
    *) echo "feature-tests: unknown font scale: $font (use 1.0 or 2.0)" >&2; exit 2 ;;
  esac
done

for tool in adb maestro; do
  command -v "$tool" >/dev/null 2>&1 || { echo "feature-tests: $tool not found on PATH" >&2; exit 1; }
done

# --- Device -----------------------------------------------------------------
if [[ -z "$SERIAL" ]]; then
  serials=()
  while read -r s; do serials+=("$s"); done < <(adb devices | awk 'NR > 1 && $2 == "device" { print $1 }')
  if [[ ${#serials[@]} -ne 1 ]]; then
    echo "feature-tests: found ${#serials[@]} connected devices; pick one with -d <serial>" >&2
    adb devices >&2
    exit 1
  fi
  SERIAL="${serials[0]}"
fi

adb_shell() {
  adb -s "$SERIAL" shell "$@" | tr -d '\r'
}

# Progress for the Claude Code status line (~/.claude-progress/<project>--feature-tests.json).
PROGRESS_TOTAL=$(( ${#SIZES[@]} * ${#FONTS[@]} ))
PROGRESS_DONE=0
progress() {
  "$ROOT/scripts/progress.sh" feature-tests --title "Maestro feature tests" --total "$PROGRESS_TOTAL" \
    --done "$PROGRESS_DONE" --failed "${#failed[@]}" --current "$1" --state "${2:-running}" || true
}
failed=()

# ensure_connected <seconds>: if the device dropped off adb (a bumped cable, say), asks for it
# back and waits up to <seconds>.
ensure_connected() {
  local waited=0
  [[ "$(adb -s "$SERIAL" get-state 2>/dev/null)" == "device" ]] && return 0
  progress "waiting: reconnect $SERIAL" paused
  echo "feature-tests: >>> $SERIAL is disconnected. Plug it back in and unlock it; waiting up to $(($1 / 60)) minutes..." >&2
  while [[ "$(adb -s "$SERIAL" get-state 2>/dev/null)" != "device" ]]; do
    if (( waited >= $1 )); then
      echo "feature-tests: $SERIAL never came back" >&2
      return 1
    fi
    sleep 2
    waited=$((waited + 2))
  done
  echo "feature-tests: $SERIAL is back" >&2
  sleep 3
}

if [[ "$(adb_shell getprop ro.kernel.qemu)" == "1" ]]; then
  KIND=emulator
elif adb_shell cmd device_state print-states 2>/dev/null | grep -q "name='OPENED'"; then
  KIND=foldable
else
  KIND=phone
fi
echo "feature-tests: $SERIAL ($KIND)"

# --- Device state -------------------------------------------------------------
# "Override size: WxH" / "Override density: N" lines are present only when an override is set.
SIZE_SAVED="$(adb_shell wm size | awk -F': ' '/Override/ { print $2 }')"
DENSITY_SAVED="$(adb_shell wm density | awk -F': ' '/Override/ { print $2 }')"
FONT_SAVED="$(adb_shell settings get system font_scale)"
WINDOW_SAVED="$(adb_shell settings get global window_animation_scale)"
TRANSITION_SAVED="$(adb_shell settings get global transition_animation_scale)"
ANIMATOR_SAVED="$(adb_shell settings get global animator_duration_scale)"
STAY_SAVED="$(adb_shell settings get global stay_on_while_plugged_in)"
ZEN_SAVED="$(adb_shell settings get global zen_mode)"

# restore_setting <namespace> <key> <saved value> [default]: "null" or empty means the key was unset.
# Unset keys are deleted, unless a default is given: deleting an animation scale leaves Android at 0.
restore_setting() {
  if [[ -z "$3" || "$3" == "null" ]] && [[ -n "${4:-}" ]]; then
    adb_shell settings put "$1" "$2" "$4" || true
  elif [[ -z "$3" || "$3" == "null" ]]; then
    adb_shell settings delete "$1" "$2" || true
  else
    adb_shell settings put "$1" "$2" "$3" || true
  fi
}

restore_size() {
  if [[ -n "$SIZE_SAVED" ]]; then adb_shell wm size "$SIZE_SAVED"; else adb_shell wm size reset; fi
  if [[ -n "$DENSITY_SAVED" ]]; then adb_shell wm density "$DENSITY_SAVED"; else adb_shell wm density reset; fi
}

restore_settings() {
  [[ "$KIND" == "emulator" ]] || restore_size
  restore_setting system font_scale "$FONT_SAVED"
  restore_setting global window_animation_scale "$WINDOW_SAVED" 1.0
  restore_setting global transition_animation_scale "$TRANSITION_SAVED" 1.0
  restore_setting global animator_duration_scale "$ANIMATOR_SAVED" 1.0
  restore_setting global stay_on_while_plugged_in "$STAY_SAVED"
  local mode
  case "$ZEN_SAVED" in
    1) mode=priority ;; 2) mode=on ;; 3) mode=alarms ;; *) mode=off ;;
  esac
  adb_shell cmd notification set_dnd "$mode" || true
} >/dev/null 2>&1

restore_device() {
  if ! ensure_connected 300; then
    echo "feature-tests: couldn't restore $SERIAL. Turn animations back on and Do Not Disturb off, and set the font scale to $FONT_SAVED" >&2
    return
  fi
  restore_settings
  echo "feature-tests: restored $SERIAL's settings" >&2
}

trap restore_device EXIT
trap 'progress "stopped" interrupted; exit 130' INT
trap 'progress "stopped" interrupted; exit 143' TERM

{
  adb_shell settings put global window_animation_scale 0
  adb_shell settings put global transition_animation_scale 0
  adb_shell settings put global animator_duration_scale 0
  # 7 = stay awake on AC, USB and wireless power.
  adb_shell settings put global stay_on_while_plugged_in 7
  adb_shell cmd notification set_dnd on
} >/dev/null 2>&1

# --- Sizes --------------------------------------------------------------------
posture() {
  adb_shell cmd device_state state | sed -n "s/.*Committed state:.*name='\([A-Z_]*\)'.*/\1/p" | head -1
}

# wait_for_posture <OPENED|CLOSED> <instruction>: asks once, then polls the hinge.
wait_for_posture() {
  local want="$1" waited=0
  [[ "$(posture)" == "$want" ]] && return 0
  progress "waiting: $2" paused
  echo "feature-tests: >>> $2, then unlock it if needed. Waiting up to $((POSTURE_TIMEOUT / 60)) minutes..." >&2
  while [[ "$(posture)" != "$want" ]]; do
    if (( waited >= POSTURE_TIMEOUT )); then
      echo "feature-tests: the phone never reported $want" >&2
      return 1
    fi
    sleep 2
    waited=$((waited + 2))
  done
  echo "feature-tests: phone is $want" >&2
  # The screen switch and any unlock take a moment.
  sleep 5
}

# apply_size <size>
apply_size() {
  if [[ "$KIND" == "emulator" ]]; then
    local mode
    case "$1" in
      phone) mode=0 ;; foldable) mode=1 ;; tablet) mode=2 ;; desktop) mode=3 ;;
    esac
    adb -s "$SERIAL" emu resize-display "$mode" >/dev/null
  else
    restore_size >/dev/null 2>&1
    case "$KIND:$1" in
      foldable:phone) wait_for_posture CLOSED "Fold the phone" || return 1 ;;
      foldable:foldable) wait_for_posture OPENED "Unfold the phone" || return 1 ;;
      phone:foldable) adb_shell wm size 1840x2208; adb_shell wm density 420 ;;
      *:tablet) adb_shell wm size 2560x1600; adb_shell wm density 320 ;;
      *:desktop) adb_shell wm size 1920x1080; adb_shell wm density 160 ;;
    esac
  fi
  # Give the display time to settle before the first launchApp.
  sleep 5
  adb_shell wm size | tail -1
}

# --- Run ----------------------------------------------------------------------
if [[ "$INSTALL" == "1" ]]; then
  adb -s "$SERIAL" install -r "$APK" || exit 1
fi

for size in "${SIZES[@]}"; do
  if [[ "$size" == "phone" ]]; then exclude=two-pane; else exclude=single-pane; fi
  if ! apply_size "$size"; then
    failed+=("$size (not set up)")
    PROGRESS_DONE=$((PROGRESS_DONE + ${#FONTS[@]}))
    continue
  fi
  for font in "${FONTS[@]}"; do
    run="$size-$font"
    [[ -n "${GITHUB_ACTIONS:-}" ]] && echo "::group::Feature tests ($run)"
    echo "feature-tests: $run"
    progress "$run"
    if ! ensure_connected 300; then
      failed+=("$run (disconnected)")
      PROGRESS_DONE=$((PROGRESS_DONE + 1))
      continue
    fi
    adb_shell settings put system font_scale "$font" >/dev/null
    adb_shell cmd statusbar collapse >/dev/null 2>&1 || true
    mkdir -p "$OUT/$run"
    if ! maestro --device "$SERIAL" test -e APP_ID="$APP_ID" "$ROOT/.maestro/tests" \
        --exclude-tags "$exclude" \
        --format junit --output "$OUT/$run/report.xml" \
        --debug-output "$OUT/$run/debug"; then
      failed+=("$run")
    fi
    PROGRESS_DONE=$((PROGRESS_DONE + 1))
    [[ -n "${GITHUB_ACTIONS:-}" ]] && echo "::endgroup::"
  done
done

if [[ ${#failed[@]} -gt 0 ]]; then
  progress "failed: ${failed[*]}" failed
  echo "feature-tests: failed: ${failed[*]}" >&2
  exit 1
fi
progress "all runs passed" passed
echo "feature-tests: all runs passed"
