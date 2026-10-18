#!/usr/bin/env bash
# Applies the branch and repository rules for android254/android254-app.
#
#   scripts/github/branch-rules.sh             dry run (default): print requests, send nothing
#   scripts/github/branch-rules.sh --dry-run   same as above
#   scripts/github/branch-rules.sh --apply     send the requests to GitHub
#
# Needs bash and gh, authenticated with admin rights on the repo for --apply.
# Dry run makes no network calls. Change rules here, not in the GitHub UI.
set -euo pipefail

REPO=android254/android254-app

usage() {
  echo "usage: scripts/github/branch-rules.sh [--dry-run | --apply]" >&2
  echo "  (no args) or --dry-run  print each request and payload, send nothing" >&2
  echo "  --apply                 send the requests to GitHub" >&2
}

MODE=dry-run
if [[ $# -gt 1 ]]; then
  usage
  exit 2
fi
case "${1:-}" in
  "" | --dry-run) MODE=dry-run ;;
  --apply) MODE=apply ;;
  *)
    usage
    exit 2
    ;;
esac

# --- Payloads ---------------------------------------------------------------

main_protection_payload() {
  cat <<'JSON'
{
  "required_status_checks": {
    "strict": true,
    "checks": [
      {"context": "Tests (Android)", "app_id": 15368},
      {"context": "Build (Android)", "app_id": 15368},
      {"context": "Lint", "app_id": 15368}
    ]
  },
  "enforce_admins": false,
  "required_pull_request_reviews": {
    "required_approving_review_count": 1,
    "dismiss_stale_reviews": true,
    "require_code_owner_reviews": true,
    "require_last_push_approval": false,
    "bypass_pull_request_allowances": {
      "users": ["donald-okara"]
    }
  },
  "restrictions": null,
  "required_linear_history": true,
  "allow_force_pushes": false,
  "allow_deletions": false,
  "required_conversation_resolution": true
}
JSON
}

repo_settings_payload() {
  cat <<'JSON'
{"allow_auto_merge": true}
JSON
}

releases_ruleset_payload() {
  cat <<'JSON'
{
  "name": "releases",
  "target": "branch",
  "enforcement": "active",
  "conditions": {
    "ref_name": {
      "include": ["refs/heads/releases/*"],
      "exclude": []
    }
  },
  "rules": [
    {"type": "non_fast_forward"}
  ]
}
JSON
}

# --- Sending ----------------------------------------------------------------

# send_request <method> <endpoint> <payload>
send_request() {
  local method=$1 endpoint=$2 payload=$3
  printf '%s %s\n' "$method" "$endpoint"
  printf '%s\n' "$payload"
  if [[ $MODE == apply ]]; then
    printf '%s\n' "$payload" | gh api --method "$method" "$endpoint" --input - >/dev/null
    echo "  sent"
  fi
  echo
}

echo "Branch rules for $REPO ($MODE)"
echo

send_request PUT "repos/$REPO/branches/main/protection" "$(main_protection_payload)"
send_request PATCH "repos/$REPO" "$(repo_settings_payload)"

if [[ $MODE == apply ]]; then
  ruleset_id=$(gh api "repos/$REPO/rulesets" --jq '.[] | select(.name=="releases") | .id')
  if [[ -n $ruleset_id ]]; then
    send_request PUT "repos/$REPO/rulesets/$ruleset_id" "$(releases_ruleset_payload)"
  else
    send_request POST "repos/$REPO/rulesets" "$(releases_ruleset_payload)"
  fi
else
  printf 'POST repos/%s/rulesets (PUT repos/%s/rulesets/<id> instead if a ruleset named "releases" exists)\n' "$REPO" "$REPO"
  releases_ruleset_payload
  echo
  echo "Dry run: nothing was sent. Re-run with --apply to change settings."
fi
