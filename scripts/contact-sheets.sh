#!/usr/bin/env bash
# Builds PR contact sheets from scripts/screenshots.sh output: one JPEG per flow, columns for
# screenshot steps and rows for light/dark at font 1.0 and 2.0, each kept under 2 MB.
#
#   scripts/contact-sheets.sh --in <screenshots out> --device "<device, posture>"
#                             [--flow <name>]... [--label "N=<step header>"]...
#                             [--note "<footnote>"]... [--out <dir>]
#
# e.g. scripts/contact-sheets.sh --in build/screenshots/pr --device "Pixel Fold, folded (phone)"
#
# Sheets land in <in>/contact-sheets/<flow>.jpg unless --out is given. Step headers come from
# the screenshot names: 04-saved-card.png becomes "4 · Saved card"; --label "4=Saved job"
# overrides one (use it with a single --flow).
# Needs python3. Pillow is installed into a cached venv outside the repo on first use.
set -euo pipefail

ROOT="$(cd "$(dirname "$0")/.." && pwd)"
PILLOW_VERSION=11.0.0
VENV="${XDG_CACHE_HOME:-$HOME/.cache}/android254-contact-sheets/venv-$PILLOW_VERSION"

if [[ ! -x "$VENV/bin/python" ]]; then
  echo "contact-sheets: setting up Pillow $PILLOW_VERSION in $VENV" >&2
  python3 -m venv "$VENV"
  "$VENV/bin/pip" install --quiet --disable-pip-version-check "pillow==$PILLOW_VERSION"
fi

cd "$ROOT"
exec "$VENV/bin/python" -I "$ROOT/scripts/contact-sheets.py" "$@"
