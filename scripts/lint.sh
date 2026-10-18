#!/usr/bin/env bash
# Runs ktlint and detekt over the repo's Kotlin sources.
#
#   scripts/lint.sh            lint with ktlint, then detekt
#   scripts/lint.sh --format   auto-format with ktlint (ktlint only)
#
# Needs bash, curl and Java 17+ on PATH. Tools are downloaded once, verified
# against the SHA-256 pinned below, and cached outside the repo.
set -euo pipefail

# --- Pinned tools -----------------------------------------------------------
KTLINT_VERSION=1.8.0
KTLINT_SHA256=a3fd620207d5c40da6ca789b95e7f823c54e854b7fade7f613e91096a3706d75
DETEKT_VERSION=1.23.8
DETEKT_SHA256=2ce2ff952e150baf28a29cda70a363b0340b3e81a55f43e51ec5edffc3d066c1

KTLINT_URL="https://github.com/pinterest/ktlint/releases/download/${KTLINT_VERSION}/ktlint"
DETEKT_URL="https://github.com/detekt/detekt/releases/download/v${DETEKT_VERSION}/detekt-cli-${DETEKT_VERSION}-all.jar"

CACHE_DIR="${XDG_CACHE_HOME:-$HOME/.cache}/android254-lint"
REPORT_DIR="build/reports/lint"
DETEKT_CONFIG="config/detekt/detekt.yml"
KOTLIN_GLOBS=("**/*.kt" "**/*.kts" "!**/build/**" "!.claude/worktrees/**")

usage() {
  echo "usage: scripts/lint.sh [--format]" >&2
  echo "  (no args)   run ktlint, then detekt; exit 1 if either reports problems" >&2
  echo "  --format    run ktlint --format only" >&2
}

die() {
  echo "lint: $*" >&2
  exit 1
}

# --- Argument handling ------------------------------------------------------
MODE=lint
if [[ $# -gt 1 ]]; then
  usage
  exit 2
elif [[ $# -eq 1 ]]; then
  case "$1" in
    --format) MODE=format ;;
    *) usage; exit 2 ;;
  esac
fi

# --- Repo root --------------------------------------------------------------
cd "$(dirname "$0")/.."

# --- Java 17+ ---------------------------------------------------------------
command -v java >/dev/null 2>&1 || die "java not found on PATH; install Java 17+"
java_version_line="$(java -version 2>&1 | head -n 1)"
java_version="$(printf '%s\n' "$java_version_line" | sed -E 's/.*version "([^"]+)".*/\1/')"
java_major="${java_version%%.*}"
if [[ "$java_major" == "1" ]]; then
  java_major="$(printf '%s\n' "$java_version" | cut -d. -f2)"
fi
if ! [[ "$java_major" =~ ^[0-9]+$ ]] || (( java_major < 17 )); then
  die "Java 17+ is required, found: ${java_version_line}"
fi

# --- Download and verify ----------------------------------------------------
# fetch_tool <name> <url> <sha256>
# <name> includes the version (e.g. ktlint-1.8.0), so it is also the cache file name.
fetch_tool() {
  local name="$1" url="$2" sha="$3"
  local dest="${CACHE_DIR}/${name}"

  if [[ -f "$dest" ]] && verify_sha "$dest" "$sha"; then
    return 0
  fi

  mkdir -p "$CACHE_DIR"
  local part="${dest}.part"
  rm -f "$part"
  if ! curl -fsSL --retry 2 -o "$part" "$url"; then
    rm -f "$part"
    die "download failed: $url"
  fi
  if ! verify_sha "$part" "$sha"; then
    rm -f "$part" "$dest"
    die "checksum mismatch for ${name} (expected ${sha}); download deleted"
  fi
  mv "$part" "$dest"
}

verify_sha() {
  local file="$1" sha="$2"
  if command -v shasum >/dev/null 2>&1; then
    printf '%s  %s\n' "$sha" "$file" | shasum -a 256 -c >/dev/null 2>&1
  else
    printf '%s  %s\n' "$sha" "$file" | sha256sum -c >/dev/null 2>&1
  fi
}

KTLINT_JAR="${CACHE_DIR}/ktlint-${KTLINT_VERSION}"
DETEKT_JAR="${CACHE_DIR}/detekt-cli-${DETEKT_VERSION}-all.jar"
fetch_tool "ktlint-${KTLINT_VERSION}" "$KTLINT_URL" "$KTLINT_SHA256"
fetch_tool "detekt-cli-${DETEKT_VERSION}-all.jar" "$DETEKT_URL" "$DETEKT_SHA256"

# --- Format -----------------------------------------------------------------
if [[ "$MODE" == "format" ]]; then
  exec java -jar "$KTLINT_JAR" --format "${KOTLIN_GLOBS[@]}"
fi

# --- Lint -------------------------------------------------------------------
mkdir -p "$REPORT_DIR"

ktlint_rc=0
java -jar "$KTLINT_JAR" \
  --reporter=plain \
  --reporter="checkstyle,output=${REPORT_DIR}/ktlint.xml" \
  "${KOTLIN_GLOBS[@]}" || ktlint_rc=$?

detekt_args=(
  --input .
  --excludes '**/build/**,**/.claude/worktrees/**'
  --build-upon-default-config
  --report "html:${REPORT_DIR}/detekt.html"
)
if [[ -f "$DETEKT_CONFIG" ]]; then
  detekt_args+=(--config "$DETEKT_CONFIG")
fi

detekt_rc=0
java -jar "$DETEKT_JAR" "${detekt_args[@]}" || detekt_rc=$?

echo "lint: ktlint exit=${ktlint_rc}, detekt exit=${detekt_rc}"
if (( ktlint_rc != 0 || detekt_rc != 0 )); then
  exit 1
fi
exit 0
