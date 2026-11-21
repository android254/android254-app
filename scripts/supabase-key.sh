#!/usr/bin/env bash
# Writes the Supabase project URL and publishable key into a gitignored file that the app bundles and reads at startup.
#
#   SUPABASE_URL=<url> SUPABASE_PUBLISHABLE_KEY=<key> scripts/supabase-key.sh   # write androidApp/assets/supabase.properties
#   scripts/supabase-key.sh                                                     # either unset or empty: delete that file
#
# The key is never printed. Without the file the app falls back to the placeholder in BackendConfig.
# Only the publishable key goes here, never the service_role key.
set -euo pipefail

ASSET_FILE="androidApp/assets/supabase.properties"

die() {
  echo "supabase-key: $*" >&2
  exit 1
}

url="${SUPABASE_URL:-}"
key="${SUPABASE_PUBLISHABLE_KEY:-}"

if [[ -n "${url//[[:space:]]/}" && -n "${key//[[:space:]]/}" ]]; then
  # A newline would split the properties line, so refuse it. The message doesn't include the values.
  for value in "$url" "$key"; do
    [[ "$value" != *$'\n'* && "$value" != *$'\r'* ]] || die "SUPABASE_URL and SUPABASE_PUBLISHABLE_KEY must be single lines."
  done
  [[ "$key" != sb_secret_* ]] || die "SUPABASE_PUBLISHABLE_KEY is a secret key; use the publishable key."
  mkdir -p "$(dirname "$ASSET_FILE")"
  printf 'supabase.url=%s\nsupabase.publishableKey=%s\n' "$url" "$key" > "$ASSET_FILE"
  echo "Wrote the Supabase config to ${ASSET_FILE}"
else
  rm -f "$ASSET_FILE"
  echo "SUPABASE_URL or SUPABASE_PUBLISHABLE_KEY is unset or empty; ${ASSET_FILE} removed if it existed"
fi
