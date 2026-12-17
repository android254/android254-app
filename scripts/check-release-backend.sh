#!/usr/bin/env bash
# Fails unless a release bundle uses production's Supabase and Firebase projects.
#
#   SUPABASE_URL=<production url> STAGING_SUPABASE_URL=<staging url> FIREBASE_PROJECT_ID=<production id> \
#     scripts/check-release-backend.sh <bundle.aab>
set -euo pipefail

SUPABASE_CONFIG="base/assets/supabase.properties"
FIREBASE_CONFIG="base/assets/firebase.properties"

die() {
  echo "check-release-backend: $*" >&2
  exit 1
}

[[ $# == 1 ]] || die "usage: scripts/check-release-backend.sh <bundle.aab>"
[[ -f "$1" ]] || die "no bundle at $1"

production_url="${SUPABASE_URL:-}"
staging_url="${STAGING_SUPABASE_URL:-}"
project_id="${FIREBASE_PROJECT_ID:-}"
[[ -n "$production_url" && -n "$staging_url" && -n "$project_id" ]] || die "set SUPABASE_URL, STAGING_SUPABASE_URL and FIREBASE_PROJECT_ID."
production_url="${production_url%/}"
staging_url="${staging_url%/}"
[[ "$production_url" != "$staging_url" ]] || die "SUPABASE_URL is the staging project."
[[ "$project_id" != *staging* ]] || die "FIREBASE_PROJECT_ID is a staging project."

supabase="$(unzip -p "$1" "$SUPABASE_CONFIG" 2>/dev/null)" || die "the bundle has no $SUPABASE_CONFIG. Run scripts/supabase-key.sh with the production values, then build again."
url="$(sed -n 's/^supabase\.url=//p' <<<"$supabase")"
[[ "${url%/}" == "$production_url" ]] || die "the bundle doesn't point at the production Supabase project."
grep -q '^supabase\.publishableKey=.' <<<"$supabase" || die "the bundle has no publishable key."

firebase="$(unzip -p "$1" "$FIREBASE_CONFIG" 2>/dev/null)" || die "the bundle has no $FIREBASE_CONFIG. Run scripts/firebase-key.sh with the production values, then build again."
[[ "$(sed -n 's/^firebase\.projectId=//p' <<<"$firebase")" == "$project_id" ]] || die "the bundle doesn't use the production Firebase project."

echo "The bundle uses the production Supabase and Firebase projects"
