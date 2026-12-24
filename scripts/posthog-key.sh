#!/usr/bin/env bash
# Writes the PostHog project key into a gitignored file that the app bundles and reads at startup.
#
#   POSTHOG_API_KEY=<key> scripts/posthog-key.sh   # write androidApp/src/main/assets/posthog.properties
#   scripts/posthog-key.sh                         # key unset or empty: delete that file
#
# The key is never printed. Without the file the app doesn't set up PostHog, so nothing is sent.
set -euo pipefail

ASSET_FILE="androidApp/src/main/assets/posthog.properties"
KEY_NAME="posthog.apiKey"

die() {
  echo "posthog-key: $*" >&2
  exit 1
}

key="${POSTHOG_API_KEY:-}"

if [[ -n "${key//[[:space:]]/}" ]]; then
  # A newline would split the properties line, so refuse it. The message doesn't include the key.
  [[ "$key" != *$'\n'* && "$key" != *$'\r'* ]] || die "POSTHOG_API_KEY must be a single line."
  mkdir -p "$(dirname "$ASSET_FILE")"
  printf '%s=%s\n' "$KEY_NAME" "$key" > "$ASSET_FILE"
  echo "Wrote the PostHog key to ${ASSET_FILE}"
else
  rm -f "$ASSET_FILE"
  echo "POSTHOG_API_KEY is unset or empty; ${ASSET_FILE} removed if it existed"
fi
