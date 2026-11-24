#!/usr/bin/env bash
# Runs the Maestro feature tests (.maestro/tests) on a running resizable emulator,
# once per display size. Results land in <out>/<size>/ (JUnit report plus debug output).
#
#   scripts/feature-tests.sh [--apk <path>] [--size phone|foldable|tablet|desktop]... [--out <dir>]
#
# Needs adb and maestro on PATH and exactly one emulator created from the "resizable"
# device profile. Every size runs even if an earlier one fails; the exit code is 1 if any failed.
set -uo pipefail

ROOT="$(cd "$(dirname "$0")/.." && pwd)"
APK="$ROOT/build/tasks/_androidApp_buildAndroidDebug/gradle-project-debug.apk"
OUT="$ROOT/build/maestro"
SIZES=()

while [[ $# -gt 0 ]]; do
  case "$1" in
    --apk) APK="$2"; shift 2 ;;
    --out) OUT="$2"; shift 2 ;;
    --size) SIZES+=("$2"); shift 2 ;;
    *) echo "feature-tests: unknown argument: $1" >&2; exit 2 ;;
  esac
done
[[ ${#SIZES[@]} -gt 0 ]] || SIZES=(phone foldable tablet)

# Display modes of the resizable emulator's `resize-display` console command.
mode_for() {
  case "$1" in
    phone) echo 0 ;;
    foldable) echo 1 ;;
    tablet) echo 2 ;;
    desktop) echo 3 ;;
    *) echo "feature-tests: unknown size: $1" >&2; exit 2 ;;
  esac
}

adb install -r "$APK" || exit 1

failed=()
for size in "${SIZES[@]}"; do
  mode="$(mode_for "$size")"
  echo "::group::Feature tests ($size)"
  adb emu resize-display "$mode"
  # Give the display time to settle before the first launchApp.
  sleep 5
  adb shell wm size
  mkdir -p "$OUT/$size"
  if ! maestro test "$ROOT/.maestro/tests" \
      --format junit --output "$OUT/$size/report.xml" \
      --debug-output "$OUT/$size/debug"; then
    failed+=("$size")
  fi
  echo "::endgroup::"
done

if [[ ${#failed[@]} -gt 0 ]]; then
  echo "feature-tests: failed on: ${failed[*]}" >&2
  exit 1
fi
echo "feature-tests: all sizes passed"
