#!/usr/bin/env bash
# Runs the Android host tests under Kover and prints line coverage as a whole percentage.
# Outputs: build/reports/kover/{report.xml,html/}. Covers Android host tests only.
set -euo pipefail

cd "$(cd "$(dirname "$0")/.." && pwd)"

LOG="${TMPDIR:-/tmp}/donatello-coverage.log"
XML=build/reports/kover/report.xml

fail() {
  echo "$1" >&2
  if [ -s "$LOG" ]; then
    echo "--- Last 60 lines of $LOG ---" >&2
    tail -n 60 "$LOG" >&2
  fi
  echo "Full log: $LOG" >&2
  exit 1
}

set +e
./gradlew -q --console=plain koverXmlReport koverHtmlReport > "$LOG" 2>&1
STATUS=$?
set -e
if [ "$STATUS" -ne 0 ]; then
  grep -E "^e: |error:|ERROR:|FAILED|What went wrong|Exception" "$LOG" | head -40 >&2 || true
  fail "Coverage run failed (exit $STATUS)."
fi
[ -s "$XML" ] || fail "Kover wrote no XML report at $XML."

# Report-level counters come last, so the last LINE counter is the total.
line=$(grep -oE '<counter type="LINE"[^>]*>' "$XML" | tail -1)
covered=$(echo "$line" | sed -E 's/.*covered="([0-9]+)".*/\1/')
missed=$(echo "$line" | sed -E 's/.*missed="([0-9]+)".*/\1/')
total=$((covered + missed))
[ "$total" -gt 0 ] || fail "No line counters found in $XML."

echo "coverage: $((covered * 100 / total))"
