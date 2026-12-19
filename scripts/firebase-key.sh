#!/usr/bin/env bash
# Writes the Firebase app values into a gitignored file that the Android app bundles and reads at startup.
#
#   FIREBASE_APPLICATION_ID=<id> FIREBASE_API_KEY=<key> FIREBASE_PROJECT_ID=<id> FIREBASE_SENDER_ID=<id> scripts/firebase-key.sh [staging|prod]
#   scripts/firebase-key.sh [staging|prod]      # any of them unset or empty: delete the file
#
# The flavour defaults to staging, and the file is androidApp/src/<flavour>/assets/firebase.properties. The values are never
# printed. Without the file, push is off. Use the Firebase project that belongs to the flavour's backend: staging's for staging,
# production's for prod.
# Only the app's own values go here, never the service account key.
set -euo pipefail

flavour="${1:-staging}"
if [[ "$flavour" != "staging" && "$flavour" != "prod" ]]; then
  echo "firebase-key: the flavour must be staging or prod." >&2
  exit 1
fi

FILE="androidApp/src/${flavour}/assets/firebase.properties"

application_id="${FIREBASE_APPLICATION_ID:-}"
api_key="${FIREBASE_API_KEY:-}"
project_id="${FIREBASE_PROJECT_ID:-}"
sender_id="${FIREBASE_SENDER_ID:-}"

for value in "$application_id" "$api_key" "$project_id" "$sender_id"; do
  if [[ -z "${value//[[:space:]]/}" ]]; then
    rm -f "$FILE"
    echo "A FIREBASE_ value is unset or empty; ${FILE} removed if it existed"
    exit 0
  fi
  if [[ "$value" == *$'\n'* || "$value" == *$'\r'* ]]; then
    echo "firebase-key: the FIREBASE_ values must be single lines." >&2
    exit 1
  fi
done

mkdir -p "$(dirname "$FILE")"
printf 'firebase.applicationId=%s\nfirebase.apiKey=%s\nfirebase.projectId=%s\nfirebase.senderId=%s\n' \
  "$application_id" "$api_key" "$project_id" "$sender_id" > "$FILE"
echo "Wrote the Firebase config to ${FILE}"
