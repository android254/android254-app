#!/usr/bin/env bash
# Writes the Supabase project URL and publishable key into gitignored files that the apps bundle and read at startup.
#
#   SUPABASE_URL=<url> SUPABASE_PUBLISHABLE_KEY=<key> scripts/supabase-key.sh [staging|prod]   # write both files below
#   scripts/supabase-key.sh [staging|prod]                                                     # either unset or empty: delete them
#
# The flavour defaults to staging. Android bundles androidApp/src/<flavour>/assets/supabase.properties into that flavour's
# build; iOS has no flavours yet and bundles iosApp/iosApp/supabase.properties (a bundle resource of the Xcode project) with
# whatever values this run gets.
#
# The key is never printed. Without the file, the build uses the placeholder in BackendConfig, which can't sign in. The staging
# flavour takes the staging values, and the prod flavour needs the production ones.
# Only the publishable key goes here, never the service_role key.
set -euo pipefail

die() {
  echo "supabase-key: $*" >&2
  exit 1
}

flavour="${1:-staging}"
[[ "$flavour" == "staging" || "$flavour" == "prod" ]] || die "the flavour must be staging or prod."

FILES=("androidApp/src/${flavour}/assets/supabase.properties" "iosApp/iosApp/supabase.properties")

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
