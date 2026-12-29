#!/usr/bin/env bash
# Writes the Android254 website's address into gitignored files that the apps bundle and read at startup.
#
#   WEBSITE_URL=<url> scripts/website-url.sh [staging|prod]   # write both files below
#   scripts/website-url.sh [staging|prod]                     # unset or empty: delete them
#
# The flavour defaults to staging. Android bundles androidApp/src/<flavour>/assets/website.properties into that flavour's
# build; iOS has no flavours yet and bundles iosApp/iosApp/website.properties with whatever value this run gets.
#
# Without the file, the welcome screen names the code of conduct and terms without linking to them.
set -euo pipefail

die() {
  echo "website-url: $*" >&2
  exit 1
}

flavour="${1:-staging}"
[[ "$flavour" == "staging" || "$flavour" == "prod" ]] || die "the flavour must be staging or prod."

FILES=("androidApp/src/${flavour}/assets/website.properties" "iosApp/iosApp/website.properties")

url="${WEBSITE_URL:-}"

if [[ -n "${url//[[:space:]]/}" ]]; then
  [[ "$url" != *[[:space:]]* ]] || die "WEBSITE_URL must not contain spaces or line breaks."
  if [[ "$flavour" == "prod" ]]; then
    [[ "$url" == https://?* ]] || die "WEBSITE_URL must start with https:// for prod."
  else
    [[ "$url" == http://?* || "$url" == https://?* ]] || die "WEBSITE_URL must start with http:// or https://."
  fi
  for file in "${FILES[@]}"; do
    mkdir -p "$(dirname "$file")"
    printf 'website.url=%s\n' "$url" > "$file"
    echo "Wrote the website address to ${file}"
  done
else
  rm -f "${FILES[@]}"
  echo "WEBSITE_URL is unset or empty; ${FILES[*]} removed if they existed"
fi
