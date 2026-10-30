#!/usr/bin/env bash
# Uploads the R8/ProGuard mapping for an Android release build to Sentry.
#
#   SENTRY_AUTH_TOKEN=<org token> scripts/sentry-release-android.sh
#
# The Sentry Gradle plugin is not used, so this does it by hand. A fresh UUID is
# written to androidApp/assets/sentry-debug-meta.properties (key io.sentry.ProguardUuids),
# the release variant is built so the APK carries that UUID, and the mapping.txt
# from that build is uploaded under the same UUID. The asset file is gitignored.
#
# Needs bash, uuidgen, sentry-cli (https://docs.sentry.io/cli/installation/) and the
# Kotlin Toolchain (./kotlin) on PATH. SENTRY_AUTH_TOKEN must be an org auth token.
set -euo pipefail

ASSET_FILE="androidApp/assets/sentry-debug-meta.properties"
SENTRY_ORG="org-5n"
SENTRY_PROJECT="android-254"

die() {
  echo "sentry-release-android: $*" >&2
  exit 1
}

# --- Preflight --------------------------------------------------------------
command -v uuidgen >/dev/null 2>&1 || die "uuidgen not found on PATH."
command -v sentry-cli >/dev/null 2>&1 || die "sentry-cli not found on PATH. Install it from https://docs.sentry.io/cli/installation/."
[[ -n "${SENTRY_AUTH_TOKEN:-}" ]] || die "SENTRY_AUTH_TOKEN is not set. Use an org auth token (CI secret, never commit it)."

# --- 1. Write the ProGuard UUID asset ----------------------------------------
UUID="$(uuidgen | tr A-Z a-z)"
mkdir -p "$(dirname "$ASSET_FILE")"
printf 'io.sentry.ProguardUuids=%s\n' "$UUID" > "$ASSET_FILE"
echo "Wrote ProGuard UUID ${UUID} to ${ASSET_FILE}"

# --- 2. Build the release variant (R8 runs here) -----------------------------
BUILD_LOG="${TMPDIR:-/tmp}/donatello-sentry-release.log"
./kotlin build -m androidApp -p android -v release > "$BUILD_LOG" 2>&1 \
  || die "release build failed. See ${BUILD_LOG}."

# --- 3. Find the mapping file from that build --------------------------------
MAPPING="$(find build -name mapping.txt -path '*androidApp*' -print 2>/dev/null | head -1)"
[[ -n "$MAPPING" ]] || die "no mapping.txt found under build/. R8 may not have run for release."
echo "Uploading mapping ${MAPPING}"

# --- 4. Upload -----------------------------------------------------------------
sentry-cli debug-files upload --type proguard --uuid "$UUID" \
  --org "$SENTRY_ORG" --project "$SENTRY_PROJECT" "$MAPPING"
echo "Uploaded ProGuard mapping ${UUID} to ${SENTRY_ORG}/${SENTRY_PROJECT}."
