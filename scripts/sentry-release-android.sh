#!/usr/bin/env bash
# Uploads the R8/ProGuard mapping of the Android release bundle (AAB) to Sentry.
#
#   scripts/sentry-release-android.sh            # build, prepare, rebuild, upload
#   scripts/sentry-release-android.sh prepare    # write the asset from the existing bundle mapping
#   SENTRY_AUTH_TOKEN=<org token> scripts/sentry-release-android.sh upload
#                                                # upload mapping.txt (checks the asset matches it)
#
# The Sentry Gradle plugin is not used, so this does it by hand. sentry-cli upload-proguard
# cannot take a chosen UUID: it derives one from the mapping's contents. So `prepare` asks
# sentry-cli for that UUID (`--no-upload --write-properties`, no token needed) and writes it to
# androidApp/assets/sentry-debug-meta.properties (key io.sentry.ProguardUuids, gitignored).
# The next bundle build packs the asset, and `upload` checks the asset still equals the UUID
# of the mapping, then uploads it. The asset is an app asset, so it does not change the R8
# mapping; the default flow builds once to get the mapping, then rebuilds with the asset.
#
# Needs bash, sentry-cli (https://docs.sentry.io/cli/installation/) and the Kotlin
# Toolchain (./kotlin) on PATH. `upload` needs SENTRY_AUTH_TOKEN, an org auth token.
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
  echo "  no argument: build, prepare, rebuild, then upload" >&2
  exit "${1:-2}"
}

# --- Preflight checks -----------------------------------------------------------
require_cli() {
  command -v sentry-cli >/dev/null 2>&1 || die "sentry-cli not found on PATH. Install it from https://docs.sentry.io/cli/installation/."
}

require_upload_tools() {
  [[ -n "${SENTRY_AUTH_TOKEN:-}" ]] || die "SENTRY_AUTH_TOKEN is not set. Use an org auth token (CI secret, never commit it)."
  require_cli
}

find_mapping() {
  local mapping
  mapping="$(find build -name mapping.txt -path '*bundleAndroid*/outputs/mapping/release/*' -print 2>/dev/null | head -1 || true)"
  [[ -n "$mapping" ]] || die "no bundle mapping.txt found under build/. Build the release bundle first (R8 must run)."
  echo "$mapping"
}

# Writes the UUID sentry-cli derives from the mapping into the given properties file.
derive_uuid() {
  local mapping="$1" out="$2"
  env -u SENTRY_AUTH_TOKEN sentry-cli upload-proguard --no-upload --write-properties "$out" "$mapping" >/dev/null 2>&1     || die "sentry-cli could not read ${mapping}."
  sed -n "s/^${UUID_KEY}=//p" "$out" | head -1
}

# --- prepare: write the asset from the existing mapping ---------------------------
prepare() {
  require_cli
  local mapping uuid
  mapping="$(find_mapping)"
  mkdir -p "$(dirname "$ASSET_FILE")"
  uuid="$(derive_uuid "$mapping" "$ASSET_FILE")"
  [[ -n "$uuid" ]] || die "sentry-cli wrote no ${UUID_KEY}."
  echo "Wrote ProGuard UUID ${uuid} to ${ASSET_FILE}"
}

# --- upload: send the mapping, after checking it matches the asset ----------------
upload() {
  require_upload_tools
  [[ -f "$ASSET_FILE" ]] || die "${ASSET_FILE} not found. Run 'scripts/sentry-release-android.sh prepare' first."

  local uuid mapping derived tmp
  uuid="$(sed -n "s/^${UUID_KEY}=//p" "$ASSET_FILE" | head -1)"
  [[ "$uuid" =~ ^[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}$ ]] \
    || die "${ASSET_FILE} has no valid ${UUID_KEY}. Run 'prepare' again."

  mapping="$(find_mapping)"
  tmp="$(mktemp)"
  derived="$(derive_uuid "$mapping" "$tmp")"
  rm -f "$tmp"
  [[ "$derived" == "$uuid" ]] || die "mapping UUID ${derived} differs from the asset's ${uuid}. Run 'prepare' and rebuild the bundle."

  echo "Uploading mapping ${mapping}"
  sentry-cli upload-proguard --org "$SENTRY_ORG" --project "$SENTRY_PROJECT" "$mapping"
  echo "Uploaded ProGuard mapping ${uuid} to ${SENTRY_ORG}/${SENTRY_PROJECT}."
}

# --- Default flow: build (R8), prepare, rebuild with the asset, upload ------------
build_bundle() {
  local build_log="${TMPDIR:-/tmp}/donatello-sentry-release.log"
  ./kotlin package -m androidApp -p android -v release -f aab > "$build_log" 2>&1 \
    || die "release bundle build failed. See ${build_log}."
}

full() {
  require_upload_tools
  build_bundle
  prepare
  build_bundle
  upload
}

case "${1:-}" in
  "")       full ;;
  prepare)  prepare ;;
  upload)   upload ;;
  -h|--help) usage 0 ;;
  *)        usage ;;
esac
