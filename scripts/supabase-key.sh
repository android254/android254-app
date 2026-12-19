#!/usr/bin/env bash
# Writes the Supabase project URL and publishable key into gitignored files that the apps bundle and read at startup.
#
#   SUPABASE_URL=<url> SUPABASE_PUBLISHABLE_KEY=<key> scripts/supabase-key.sh   # write both files below
#   scripts/supabase-key.sh                                                     # either unset or empty: delete them
#
# Android bundles androidApp/src/main/assets/supabase.properties; iOS bundles iosApp/iosApp/supabase.properties (a bundle resource
# of the Xcode project).
#
# The key is never printed. Without the file, every build uses the placeholder in BackendConfig, which can't sign in. Debug
# builds normally take the staging values, and release builds need the production ones.
# Only the publishable key goes here, never the service_role key.
set -euo pipefail

FILES=("androidApp/src/main/assets/supabase.properties" "iosApp/iosApp/supabase.properties")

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
  for file in "${FILES[@]}"; do
    mkdir -p "$(dirname "$file")"
    printf 'supabase.url=%s\nsupabase.publishableKey=%s\n' "$url" "$key" > "$file"
    echo "Wrote the Supabase config to ${file}"
  done
else
  rm -f "${FILES[@]}"
  echo "SUPABASE_URL or SUPABASE_PUBLISHABLE_KEY is unset or empty; ${FILES[*]} removed if they existed"
fi
