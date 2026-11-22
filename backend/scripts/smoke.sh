#!/usr/bin/env bash
set -euo pipefail

usage() {
  cat <<'EOF'
Usage:
  scripts/smoke.sh                          every endpoint, against the local stack (supabase start + functions serve)
  scripts/smoke.sh --public-only <url>      only the Public read endpoints, against a project URL such as production
EOF
}

PUBLIC_ONLY=no
if [[ "${1:-}" == "--public-only" ]]; then
  [[ -n "${2:-}" ]] || { usage; exit 2; }
  PUBLIC_ONLY=yes
  API_URL="${2%/}"
elif [[ -n "${1:-}" ]]; then
  usage
  exit 2
else
  cd "$(dirname "$0")/.."
  eval "$(supabase status -o env 2>/dev/null | grep -E '^(API_URL|ANON_KEY|SERVICE_ROLE_KEY|JWT_SECRET)=')"
fi

BASE="$API_URL/functions/v1"
PASSED=0
FAILED=0
BODY=""

call() {
  local method="$1" path="$2" token="$3" data="${4:-}"
  local args=(-s -o /tmp/android254-smoke-body -w '%{http_code}' -X "$method" "$BASE$path")
  [[ -n "$token" ]] && args+=(-H "Authorization: Bearer $token")
  [[ -n "$data" ]] && args+=(-H 'Content-Type: application/json' -d "$data")
  STATUS="$(curl "${args[@]}")"
  BODY="$(cat /tmp/android254-smoke-body)"
}

expect() {
  local label="$1" status="$2" filter="${3:-true}"
  if [[ "$STATUS" == "$status" ]] && jq -e "$filter" >/dev/null 2>&1 <<<"$BODY"; then
    PASSED=$((PASSED + 1))
    echo "✅ $label"
  else
    FAILED=$((FAILED + 1))
    echo "❌ $label (status $STATUS, body $BODY)"
  fi
}

b64url() { openssl base64 -A | tr '+/' '-_' | tr -d '='; }

mint_token() {
  local sub="$1" now exp header payload signature
  now="$(date +%s)"
  exp=$((now + 3600))
  header="$(printf '{"alg":"HS256","typ":"JWT"}' | b64url)"
  payload="$(printf '{"sub":"%s","role":"authenticated","aud":"authenticated","iat":%s,"exp":%s,"is_anonymous":false}' "$sub" "$now" "$exp" | b64url)"
  signature="$(printf '%s.%s' "$header" "$payload" | openssl dgst -sha256 -hmac "$JWT_SECRET" -binary | b64url)"
  printf '%s.%s.%s' "$header" "$payload" "$signature"
}

call GET /chapters ""
expect "GET /chapters lists the chapters" 200 '(.items | length) >= 1 and (.items[0] | has("memberCount"))'
call GET /topics ""
expect "GET /topics lists the topics" 200 '(.items | length) >= 1'
call GET "/topics?category=STACK" ""
expect "GET /topics?category=STACK lists only Stack topics" 200 '[.items[].category] | all(. == "STACK")'
call GET "/topics?category=NOPE" ""
expect "GET /topics with an unknown category is rejected" 422 '.code == "VALIDATION_FAILED" and .field == "category"'
call GET /chapters/chp_nope/trending-topics ""
expect "GET trending topics for an unknown chapter is not found" 404 '.code == "NOT_FOUND"'
call GET /me ""
expect "GET /me without a token is unauthorised" 401 '.code == "UNAUTHORIZED"'

if [[ "$PUBLIC_ONLY" == yes ]]; then
  echo "$PASSED passed, $FAILED failed"
  [[ "$FAILED" == 0 ]]
  exit
fi

ADMIN=(-H "apikey: $SERVICE_ROLE_KEY" -H "Authorization: Bearer $SERVICE_ROLE_KEY" -H 'Content-Type: application/json')
SUFFIX="$(date +%s)$RANDOM"
MEMBER_ID="$(curl -s "${ADMIN[@]}" -X POST "$API_URL/auth/v1/admin/users" -d "{
  \"email\": \"smoke-$SUFFIX@example.com\",
  \"email_confirm\": true,
  \"user_metadata\": {\"full_name\": \"Smoke Tester\", \"user_name\": \"smoke-$SUFFIX\", \"avatar_url\": \"https://avatars.example/smoke.png\", \"iss\": \"https://api.github.com\"},
  \"app_metadata\": {\"provider\": \"github\", \"providers\": [\"github\"]}
}" | jq -r '.id')"
GUEST="$(curl -s -H "apikey: $ANON_KEY" -H 'Content-Type: application/json' -X POST "$API_URL/auth/v1/signup" -d '{}')"
GUEST_TOKEN="$(jq -r '.access_token' <<<"$GUEST")"
GUEST_ID="$(jq -r '.user.id' <<<"$GUEST")"
TOKEN="$(mint_token "$MEMBER_ID")"

cleanup() {
  curl -s -o /dev/null "${ADMIN[@]}" -X DELETE "$API_URL/auth/v1/admin/users/$MEMBER_ID" || true
  curl -s -o /dev/null "${ADMIN[@]}" -X DELETE "$API_URL/auth/v1/admin/users/$GUEST_ID" || true
}
trap cleanup EXIT

call GET /me "$GUEST_TOKEN"
expect "GET /me as a guest is unauthorised" 401 '.code == "UNAUTHORIZED"'
call PUT /me/topics "$GUEST_TOKEN" '{"topicIds": ["top_compose"]}'
expect "PUT /me/topics as a guest is unauthorised" 401 '.code == "UNAUTHORIZED"'

call GET /me "$TOKEN"
expect "GET /me returns the GitHub profile" 200 \
  ".displayName == \"Smoke Tester\" and .githubHandle == \"smoke-$SUFFIX\" and .onboardingCompletedAt == null and .links[0].type == \"GITHUB\""

call PUT /me/home-chapter "$TOKEN" '{"chapterId": "chp_nairobi"}'
expect "PUT /me/home-chapter sets the home chapter" 200 '.homeChapterId == "chp_nairobi"'
call PUT /me/home-chapter "$TOKEN" '{"chapterId": "chp_online"}'
expect "PUT /me/home-chapter rejects the Online chapter" 422 '.field == "chapterId"'
call PUT /me/home-chapter "$TOKEN" '{"chapterId": "chp_nope"}'
expect "PUT /me/home-chapter with an unknown chapter is not found" 404 '.code == "NOT_FOUND"'

call PUT /me/topics "$TOKEN" '{"topicIds": ["top_compose", "top_kmp", "top_testing"]}'
expect "PUT /me/topics saves the topics" 200 '.topicIds == ["top_compose", "top_kmp", "top_testing"]'
call PUT /me/topics "$TOKEN" '{"topicIds": ["top_nope"]}'
expect "PUT /me/topics rejects an unknown topic" 422 '.field == "topicIds"'
call GET /me/topics "$TOKEN"
expect "GET /me/topics lists the saved topics" 200 '[.items[].id] | sort == ["top_compose", "top_kmp", "top_testing"]'

call PUT /me/chapters/chp_online/follow "$TOKEN"
expect "PUT follow follows a chapter" 200 '.followedChapterIds | index("chp_online") != null'
call DELETE /me/chapters/chp_online/follow "$TOKEN"
expect "DELETE follow unfollows it" 200 '.followedChapterIds | index("chp_online") == null'

call PUT /me "$TOKEN" '{"displayName": "Smoke T.", "headline": "Android engineer", "bio": null, "links": [{"type": "WEBSITE", "url": "https://example.com"}], "openToWork": true}'
expect "PUT /me updates the profile" 200 '.displayName == "Smoke T." and .openToWork == true and .links[0].type == "WEBSITE"'
call PUT /me "$TOKEN" '{"displayName": "Smoke T.", "links": [{"type": "WEBSITE", "url": "ftp://example.com"}], "openToWork": false}'
expect "PUT /me rejects a bad link" 422 '.field == "links"'

call PUT /me/onboarding "$TOKEN"
expect "PUT /me/onboarding marks onboarding done" 200 '.onboardingCompletedAt != null'
FIRST_DONE="$(jq -r '.onboardingCompletedAt' <<<"$BODY")"
call PUT /me/onboarding "$TOKEN"
expect "PUT /me/onboarding again keeps the first time" 200 ".onboardingCompletedAt == \"$FIRST_DONE\""

call GET "/members/$MEMBER_ID" "$TOKEN"
expect "GET /members/{id} returns the member" 200 ".id == \"$MEMBER_ID\""
call GET /members/00000000-0000-0000-0000-000000000000 "$TOKEN"
expect "GET /members/{id} for an unknown member is not found" 404 '.code == "NOT_FOUND"'
call GET "/members?q=smoke-$SUFFIX" "$TOKEN"
expect "GET /members?q= finds the member" 200 ".items[0].id == \"$MEMBER_ID\" and .nextCursor == null"
call GET "/members?q=s" "$TOKEN"
expect "GET /members?q= with 1 character is rejected" 422 '.field == "q"'

call GET /chapters ""
expect "GET /chapters counts the new home member" 200 '.items[] | select(.id == "chp_nairobi") | .memberCount >= 1'
call GET /chapters/chp_nairobi/trending-topics ""
expect "GET trending topics includes the member's topics" 200 '[.items[].topic.id] | index("top_compose") != null'

echo "$PASSED passed, $FAILED failed"
[[ "$FAILED" == 0 ]]
