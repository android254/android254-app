#!/usr/bin/env bash
# Uploads the R8/ProGuard mapping of the Android release bundle (AAB) to Sentry.
#
#   scripts/sentry-release-android.sh            # prepare, release bundle build, upload
#   scripts/sentry-release-android.sh prepare    # write a fresh UUID asset, build nothing
#   SENTRY_AUTH_TOKEN=<org token> scripts/sentry-release-android.sh upload
#                                                # upload mapping.txt under the asset's UUID
#
# The Sentry Gradle plugin is not used, so this does it by hand. `prepare` writes a
# fresh UUID to androidApp/assets/sentry-debug-meta.properties (key io.sentry.ProguardUuids).
# The release bundle is then built so the AAB carries that UUID, and `upload` sends
# the mapping.txt from that bundle build under the same UUID. The asset file is gitignored.
#
# Needs bash, uuidgen, sentry-cli (https://docs.sentry.io/cli/installation/) and the
# Kotlin Toolchain (./kotlin) on PATH. `upload` needs SENTRY_AUTH_TOKEN, an org auth token.
set -euo pipefail

ASSET_FILE="androidApp/assets/sentry-debug-meta.properties"
SENTRY_ORG="org-5n"
SENTRY_PROJECT="android-254"
UUID_KEY="io.sentry.ProguardUuids"

die() {
  echo "sentry-release-android: $*" >&2
  exit 1
}

usage() {
  echo "usage: scripts/sentry-release-android.sh [prepare|upload]" >&2
  echo "  no argument: prepare, release bundle build, then upload" >&2
  exit "${1:-2}"
}

# --- Preflight checks -----------------------------------------------------------
require_uuidgen() {
  command -v uuidgen >/dev/null 2>&1 || die "uuidgen not found on PATH."
}

require_upload_tools() {
  [[ -n "${SENTRY_AUTH_TOKEN:-}" ]] || die "SENTRY_AUTH_TOKEN is not set. Use an org auth token (CI secret, never commit it)."
  command -v sentry-cli >/dev/null 2>&1 || die "sentry-cli not found on PATH. Install it from https://docs.sentry.io/cli/installation/."
}

# --- prepare: write a fresh UUID asset --------------------------------------------
prepare() {
  require_uuidgen
  local uuid
  uuid="$(uuidgen | tr A-Z a-z)"
  mkdir -p "$(dirname "$ASSET_FILE")"
  printf '%s=%s\n' "$UUID_KEY" "$uuid" > "$ASSET_FILE"
  echo "Wrote ProGuard UUID ${uuid} to ${ASSET_FILE}"
}

# --- upload: send the mapping under the asset's UUID ------------------------------
upload() {
  require_upload_tools
  [[ -f "$ASSET_FILE" ]] || die "${ASSET_FILE} not found. Run 'scripts/sentry-release-android.sh prepare' first."

  local uuid mapping
  uuid="$(sed -n "s/^${UUID_KEY}=//p" "$ASSET_FILE" | head -1)"
  [[ "$uuid" =~ ^[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}$ ]] \
    || die "${ASSET_FILE} has no valid ${UUID_KEY}. Run 'prepare' again."

  mapping="$(find build -name mapping.txt -path '*bundleAndroid*/outputs/mapping/release/*' -print 2>/dev/null | head -1 || true)"
  [[ -n "$mapping" ]] || die "no bundle mapping.txt found under build/. Build the release bundle first (R8 must run)."

  echo "Uploading mapping ${mapping}"
  sentry-cli debug-files upload --type proguard --uuid "$uuid" \
    --org "$SENTRY_ORG" --project "$SENTRY_PROJECT" "$mapping"
  echo "Uploaded ProGuard mapping ${uuid} to ${SENTRY_ORG}/${SENTRY_PROJECT}."
}

# --- Default flow: prepare, release bundle build (R8 runs here), upload -----------
full() {
  require_uuidgen
  require_upload_tools
  prepare

  local build_log="${TMPDIR:-/tmp}/donatello-sentry-release.log"
  ./kotlin package -m androidApp -p android -v release -f aab > "$build_log" 2>&1 \
    || die "release bundle build failed. See ${build_log}."

  upload
}

case "${1:-}" in
  "")       full ;;
  prepare)  prepare ;;
  upload)   upload ;;
  -h|--help) usage 0 ;;
  *)        usage ;;
esac
