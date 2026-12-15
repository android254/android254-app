#!/usr/bin/env bash
set -euo pipefail

PRODUCTION_URL="https://tzrxirfqqifvoglskouh.supabase.co"
CONFIG="base/assets/supabase.properties"

die() {
  echo "check-release-backend: $*" >&2
  exit 1
}

[[ $# == 1 ]] || die "usage: scripts/check-release-backend.sh <bundle.aab>"
[[ -f "$1" ]] || die "no bundle at $1"

config="$(unzip -p "$1" "$CONFIG" 2>/dev/null)" || die "the bundle has no $CONFIG. Run scripts/supabase-key.sh with the production values, then build again."
url="$(sed -n 's/^supabase\.url=//p' <<<"$config")"
url="${url%/}"

[[ "$url" == "$PRODUCTION_URL" ]] || die "the bundle points at '${url:-nothing}', not production ($PRODUCTION_URL)."
grep -q '^supabase\.publishableKey=.' <<<"$config" || die "the bundle has no publishable key."

echo "The bundle points at production ($url)"
