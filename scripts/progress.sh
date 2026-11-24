#!/usr/bin/env bash
# Writes a job's progress to ~/.claude-progress/<project>--<id>.json, which the Claude Code status
# line shows under the prompt in every session of every project: blue in progress, yellow needs
# attention (paused), green done (passed), red failed or interrupted.
# Long-running scripts (Maestro runs) and agents (Donatello phase tasks) call it as they go;
# without the mod the file is just ignored.
#
#   scripts/progress.sh <id> --title "<title>" --total <n> [--done <n>] [--failed <n>]
#                       [--current "<what's running>"] [--state running|paused|passed|failed|interrupted]
#   scripts/progress.sh <id> --clear
#
# Every call writes the whole file, so pass all the fields each time. --state defaults to running;
# use paused while the job waits on a person (fold the phone, reconnect it, answer a question), and
# interrupted when it was stopped (Ctrl-C). Finished jobs stay on screen for 3 minutes; a running
# job with no update for 10 minutes shows as interrupted.
set -euo pipefail

ROOT="$(cd "$(dirname "$0")/.." && pwd)"
PROJECT="$(basename "$ROOT")"
DIR="${CLAUDE_PROGRESS_DIR:-$HOME/.claude-progress}"

[[ $# -ge 1 ]] || { sed -n '2,12p' "$0" | sed 's/^# \{0,1\}//' >&2; exit 2; }
ID="$1"; shift
[[ "$ID" =~ ^[A-Za-z0-9._-]+$ ]] || { echo "progress: bad id: $ID" >&2; exit 2; }

TITLE="$ID"; TOTAL=0; DONE=0; FAILED=0; CURRENT=""; STATE=running
while [[ $# -gt 0 ]]; do
  case "$1" in
    --title) TITLE="$2"; shift 2 ;;
    --total) TOTAL="$2"; shift 2 ;;
    --done) DONE="$2"; shift 2 ;;
    --failed) FAILED="$2"; shift 2 ;;
    --current) CURRENT="$2"; shift 2 ;;
    --state) STATE="$2"; shift 2 ;;
    --clear) rm -f "$DIR/$PROJECT--$ID.json"; exit 0 ;;
    *) echo "progress: unknown argument: $1" >&2; exit 2 ;;
  esac
done
case "$STATE" in running|paused|passed|failed|interrupted) ;; *) echo "progress: bad state: $STATE" >&2; exit 2 ;; esac

# JSON-escape backslashes and quotes in the free-text fields.
esc() { local s="${1//\\/\\\\}"; printf '%s' "${s//\"/\\\"}"; }

mkdir -p "$DIR"
tmp="$(mktemp "$DIR/.$PROJECT--$ID.XXXXXX")"
printf '{"project":"%s","title":"%s","total":%d,"done":%d,"failed":%d,"current":"%s","state":"%s","updatedAt":%d}\n' \
  "$(esc "$PROJECT")" "$(esc "$TITLE")" "$TOTAL" "$DONE" "$FAILED" "$(esc "$CURRENT")" "$STATE" "$(($(date +%s) * 1000))" > "$tmp"
# Rename into place so the mod never reads a half-written file.
mv -f "$tmp" "$DIR/$PROJECT--$ID.json"
