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
  local method="$1" path="$2" token="$3" data="${4:-}" key="${5:-}"
  local args=(-s -o /tmp/android254-smoke-body -w '%{http_code}' -X "$method" "$BASE$path")
  [[ -n "$token" ]] && args+=(-H "Authorization: Bearer $token")
  [[ -n "$data" ]] && args+=(-H 'Content-Type: application/json' -d "$data")
  [[ -n "$key" ]] && args+=(-H "Idempotency-Key: $key")
  STATUS="$(curl "${args[@]}")"
  BODY="$(cat /tmp/android254-smoke-body)"
  BODY="${BODY:-null}"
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
call GET /chapters/chp_nairobi/events ""
expect "GET chapter events lists events in start order" 200 '(.items | type == "array") and ([.items[].startsAt] == ([.items[].startsAt] | sort))'
call GET /chapters/chp_nope/events ""
expect "GET events for an unknown chapter is not found" 404 '.code == "NOT_FOUND"'
call GET "/chapters/chp_nairobi/events?limit=0" ""
expect "GET chapter events with limit 0 is rejected" 422 '.field == "limit"'
call GET /events/evt_nope ""
expect "GET an unknown event is not found" 404 '.code == "NOT_FOUND"'
call GET /events/evt_nope/sessions ""
expect "GET sessions of an unknown event is not found" 404 '.code == "NOT_FOUND"'
call GET /sessions/ses_nope ""
expect "GET an unknown session is not found" 404 '.code == "NOT_FOUND"'
call GET /events/evt_nope/rsvp ""
expect "GET an RSVP without a token is unauthorised" 401 '.code == "UNAUTHORIZED"'

call GET /jobs ""
expect "GET /jobs lists jobs with a total" 200 '(.items | type == "array") and (.totalCount | type == "number")'
call GET /jobs/job_nope ""
expect "GET an unknown job is not found" 404 '.code == "NOT_FOUND"'
call GET "/jobs?workMode=NOPE" ""
expect "GET /jobs with an unknown workMode is rejected" 422 '.code == "VALIDATION_FAILED" and .field == "workMode"'
call GET "/jobs?limit=60" ""
expect "GET /jobs accepts a limit of 60" 200 '.items | type == "array"'
call GET "/jobs?limit=101" ""
expect "GET /jobs with a limit over 100 is rejected" 422 '.code == "VALIDATION_FAILED" and .field == "limit"'
call GET /me/saved-jobs ""
expect "GET saved jobs without a token is unauthorised" 401 '.code == "UNAUTHORIZED"'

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
OTHER_IDS=()

cleanup() {
  curl -s -o /dev/null "${ADMIN[@]}" -X DELETE "$API_URL/auth/v1/admin/users/$MEMBER_ID" || true
  curl -s -o /dev/null "${ADMIN[@]}" -X DELETE "$API_URL/auth/v1/admin/users/$GUEST_ID" || true
  local other
  for other in "${OTHER_IDS[@]:-}"; do
    [[ -n "$other" ]] && curl -s -o /dev/null "${ADMIN[@]}" -X DELETE "$API_URL/auth/v1/admin/users/$other" || true
  done
}
trap cleanup EXIT

create_member() {
  curl -s "${ADMIN[@]}" -X POST "$API_URL/auth/v1/admin/users" -d "{
    \"email\": \"smoke-$1-$SUFFIX@example.com\",
    \"email_confirm\": true,
    \"user_metadata\": {\"full_name\": \"$2\", \"user_name\": \"smoke-$1-$SUFFIX\", \"iss\": \"https://api.github.com\"},
    \"app_metadata\": {\"provider\": \"github\", \"providers\": [\"github\"]}
  }" | jq -r '.id'
}

call GET /members/a0000000-0000-4000-8000-000000000001 "$TOKEN"
expect "GET /members/{id} for the seeded speaker lists the speaker tag first" 200 '.tags[0] == {"id": "speaker", "label": "Speaker"}'
call GET /members/not-a-uuid "$TOKEN"
expect "GET /members/not-a-uuid is not found" 404 '.code == "NOT_FOUND"'
call GET /members/a0000000-0000-4000-8000-000000000001/talks "$TOKEN"
expect "GET a speaker's talks lists them newest first" 200 \
  '(.items | length) >= 1 and ([.items[].startsAt] == ([.items[].startsAt] | sort | reverse)) and (.items[0] | has("sessionId") and has("eventId") and has("title") and has("eventTitle") and has("minutes") and (.startsAt | endswith("Z")))'
call GET /members/a0000000-0000-4000-8000-000000000006/talks "$TOKEN"
expect "GET a non-speaker's talks is empty" 200 '.items == []'
call GET /members/a0000000-0000-4000-8000-000000000001/talks "$GUEST_TOKEN"
expect "GET talks as a guest is unauthorised" 401 '.code == "UNAUTHORIZED"'
call GET /members/not-a-uuid/talks "$TOKEN"
expect "GET talks for a non-UUID is not found" 404 '.code == "NOT_FOUND"'
call GET /members/00000000-0000-0000-0000-000000000000/talks "$TOKEN"
expect "GET talks for an unknown member is not found" 404 '.code == "NOT_FOUND"'
call POST /members/a0000000-0000-4000-8000-000000000002/mentorship-requests "$GUEST_TOKEN"
expect "POST a mentorship request as a guest is unauthorised" 401 '.code == "UNAUTHORIZED"'
call POST /members/a0000000-0000-4000-8000-000000000002/mentorship-requests "$TOKEN"
expect "POST a mentorship request to the seeded mentor is created" 201 '. == null'
call POST /members/a0000000-0000-4000-8000-000000000002/mentorship-requests "$TOKEN"
expect "POST a second mentorship request is a conflict" 409 '.code == "CONFLICT"'
call POST /members/a0000000-0000-4000-8000-000000000003/mentorship-requests "$TOKEN"
expect "POST a mentorship request to a member who doesn't accept mentees is rejected" 422 '.code == "VALIDATION_FAILED"'
call POST "/members/$MEMBER_ID/mentorship-requests" "$TOKEN"
expect "POST a mentorship request to yourself is rejected" 422 '.code == "VALIDATION_FAILED"'
call POST /members/00000000-0000-0000-0000-000000000000/mentorship-requests "$TOKEN"
expect "POST a mentorship request to an unknown member is not found" 404 '.code == "NOT_FOUND"'
call GET /me "$GUEST_TOKEN"
expect "GET /me as a guest is unauthorised" 401 '.code == "UNAUTHORIZED"'
call PUT /me/topics "$GUEST_TOKEN" '{"topicIds": ["top_compose"]}'
expect "PUT /me/topics as a guest is unauthorised" 401 '.code == "UNAUTHORIZED"'

call GET /me "$TOKEN"
expect "GET /me returns the GitHub profile" 200 \
  ".displayName == \"Smoke Tester\" and .githubHandle == \"smoke-$SUFFIX\" and .onboardingCompletedAt == null and .links[0].type == \"GITHUB\" and .isOrganiser == false"
call PUT /me "$TOKEN" '{"displayName": "Smoke Tester", "isOrganiser": true}'
expect "PUT /me cannot make the member an organiser" 200 '.isOrganiser == false'
curl -s -o /dev/null "${ADMIN[@]}" -X POST "$API_URL/rest/v1/organisers" -d "{\"member_id\": \"$MEMBER_ID\"}"
call GET /me "$TOKEN"
expect "GET /me says when the member is an organiser" 200 '.isOrganiser == true'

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

CUSTOM="Smoke $SUFFIX"
call PUT /me/topics "$TOKEN" "{\"topicIds\": [\"top_compose\"], \"newTopics\": [\"$CUSTOM\"]}"
expect "PUT /me/topics creates a topic" 200 \
  "(.topicIds | length) == 2 and .customTopics[0].name == \"$CUSTOM\" and .customTopics[0].isCustom == true"
CUSTOM_ID="$(jq -r '.customTopics[0].id' <<<"$BODY")"
call PUT /me/topics "$TOKEN" "{\"topicIds\": [\"top_compose\", \"$CUSTOM_ID\"]}"
expect "PUT /me/topics keeps a created topic by its ID" 200 ".customTopics[0].id == \"$CUSTOM_ID\""
call PUT /me/topics "$TOKEN" '{"topicIds": [], "newTopics": ["https://spam.example"]}'
expect "PUT /me/topics rejects a link as a topic" 422 '.field == "newTopics" and (.message | length) > 0'
call GET /topics ""
expect "GET /topics leaves created topics out" 200 "[.items[].id] | index(\"$CUSTOM_ID\") == null"
call PUT /me/topics "$TOKEN" '{"topicIds": ["top_compose", "top_kmp", "top_testing"]}'
expect "PUT /me/topics without newTopics drops the created topic" 200 '.customTopics == []'

call GET /me/activity "$GUEST_TOKEN"
expect "GET /me/activity as a guest is unauthorised" 401 '.code == "UNAUTHORIZED"'
call GET /me/activity "$TOKEN"
expect "GET /me/activity lists the badges, all locked for a new member" 200 \
  '.season >= 2026 and .meetupsAttended == 0 and (.badges | length) == 6 and ([.badges[].earnedAt] | all(. == null))'

call GET /me/notifications "$GUEST_TOKEN"
expect "GET /me/notifications as a guest is unauthorised" 401 '.code == "UNAUTHORIZED"'
call GET /me/notifications "$TOKEN"
expect "GET /me/notifications is empty for a new member" 200 '.items == [] and .nextCursor == null'
curl -s -o /dev/null "${ADMIN[@]}" -X POST "$API_URL/rest/v1/notifications" -d "[
  {\"member_id\": \"$MEMBER_ID\", \"type\": \"GENERAL\", \"title\": \"Older\", \"body\": \"b\", \"dedupe_key\": \"1\", \"target\": {\"type\": \"NONE\"}, \"created_at\": \"2026-12-01T09:00:00Z\"},
  {\"member_id\": \"$MEMBER_ID\", \"type\": \"MEETUP_REMINDER\", \"title\": \"Newer\", \"body\": \"b\", \"dedupe_key\": \"2\", \"target\": {\"type\": \"EVENT\", \"id\": \"evt_nairobi_next\"}, \"created_at\": \"2026-12-02T09:00:00Z\"}
]"
call GET "/me/notifications?limit=1" "$TOKEN"
expect "GET /me/notifications lists the newest first, with a cursor" 200 \
  '(.items | length) == 1 and .nextCursor != null and .items[0].title == "Newer" and .items[0].isRead == false and .items[0].target == {"type": "EVENT", "id": "evt_nairobi_next"}'
NOTIFICATION_ID="$(jq -r '.items[0].id' <<<"$BODY")"
call GET "/me/notifications?limit=1&cursor=$(jq -r '.nextCursor' <<<"$BODY")" "$TOKEN"
expect "GET /me/notifications follows the cursor" 200 '.items[0].title == "Older" and .nextCursor == null'
call POST "/me/notifications/$NOTIFICATION_ID/read" "$TOKEN"
expect "POST read marks one as read" 204 '. == null'
call POST "/me/notifications/$NOTIFICATION_ID/read" "$TOKEN"
expect "POST read again succeeds" 204 '. == null'
call GET /me/notifications "$TOKEN"
expect "GET /me/notifications shows which one is read" 200 '[.items[].isRead] == [true, false]'
call POST /me/notifications/00000000-0000-0000-0000-000000000000/read "$TOKEN"
expect "POST read for an unknown notification is not found" 404 '.code == "NOT_FOUND"'
call POST /me/notifications/nope/read "$TOKEN"
expect "POST read for a malformed ID is not found" 404 '.code == "NOT_FOUND"'
call POST /me/notifications/read-all "$TOKEN"
expect "POST read-all marks the rest" 204 '. == null'
call GET /me/notifications "$TOKEN"
expect "GET /me/notifications shows all as read" 200 '[.items[].isRead] == [true, true]'

call GET /me/notification-settings "$GUEST_TOKEN"
expect "GET notification settings as a guest is unauthorised" 401 '.code == "UNAUTHORIZED"'
call GET /me/notification-settings "$TOKEN"
expect "GET notification settings starts with everything on" 200 '. == {"meetupReminders": true, "events": true, "rsvps": true, "savedSessions": true}'
call PUT /me/notification-settings "$TOKEN" '{"meetupReminders": false, "events": true, "rsvps": false, "savedSessions": false}'
expect "PUT notification settings saves them" 200 '. == {"meetupReminders": false, "events": true, "rsvps": false, "savedSessions": false}'
call PUT /me/notification-settings "$TOKEN" '{"meetupReminders": false, "events": true}'
expect "PUT notification settings from an older app keeps the newer switches" 200 '. == {"meetupReminders": false, "events": true, "rsvps": false, "savedSessions": false}'
call GET /me/notification-settings "$TOKEN"
expect "GET notification settings returns what was saved" 200 '. == {"meetupReminders": false, "events": true, "rsvps": false, "savedSessions": false}'
call PUT /me/notification-settings "$TOKEN" '{"meetupReminders": true}'
expect "PUT notification settings needs every field" 422 '.field == "events"'

call POST /devices "" '{"token": "t", "platform": "ANDROID"}'
expect "POST /devices without a token is unauthorised" 401 '.code == "UNAUTHORIZED"'
call POST /devices "$GUEST_TOKEN" '{"token": "t", "platform": "ANDROID"}'
expect "POST /devices as a guest is unauthorised" 401 '.code == "UNAUTHORIZED"'
call POST /devices "$TOKEN" "{\"token\": \"smoke-$SUFFIX\", \"platform\": \"ANDROID\"}"
expect "POST /devices registers a phone" 200 '.id | length == 36'
DEVICE_ID="$(jq -r '.id' <<<"$BODY")"
call POST /devices "$TOKEN" "{\"token\": \"smoke-$SUFFIX\", \"platform\": \"ANDROID\"}"
expect "POST /devices again returns the same ID" 200 ".id == \"$DEVICE_ID\""
call POST /devices "$TOKEN" '{"token": "", "platform": "ANDROID"}'
expect "POST /devices with no push token is rejected" 422 '.field == "token"'
call POST /devices "$TOKEN" '{"token": "t", "platform": "WINDOWS"}'
expect "POST /devices with an unknown platform is rejected" 422 '.field == "platform"'
call DELETE "/devices/$DEVICE_ID" "$TOKEN"
expect "DELETE /devices/{id} removes it" 204 '. == null'
call DELETE "/devices/$DEVICE_ID" "$TOKEN"
expect "DELETE /devices/{id} again is not found" 404 '.code == "NOT_FOUND"'
call DELETE /devices/nope "$TOKEN"
expect "DELETE /devices with a malformed ID is not found" 404 '.code == "NOT_FOUND"'

call POST /push/send "$TOKEN"
expect "POST /push/send as a member is unauthorised" 401 '.code == "UNAUTHORIZED"'

call PUT /me/chapters/chp_online/follow "$TOKEN"
expect "PUT follow follows a chapter" 200 '.followedChapterIds | index("chp_online") != null'
call DELETE /me/chapters/chp_online/follow "$TOKEN"
expect "DELETE follow unfollows it" 200 '.followedChapterIds | index("chp_online") == null'

call PUT /me "$TOKEN" '{"displayName": "Smoke T.", "headline": "Android engineer", "bio": null, "links": [{"type": "WEBSITE", "url": "https://example.com"}], "openToWork": true}'
expect "PUT /me updates the profile" 200 '.displayName == "Smoke T." and .openToWork == true and .links[0].type == "WEBSITE"'
call PUT /me "$TOKEN" '{"displayName": "Smoke T.", "links": [], "openToWork": false, "location": "Nairobi", "openToCollaborate": true, "acceptsMentees": true}'
expect "PUT /me saves the location and visibility, with their tags" 200 \
  '.location == "Nairobi" and .showInNetwork == true and [.tags[].id] == ["mentor", "collaborate"]'
call PUT /me "$TOKEN" '{"displayName": "Smoke T.", "links": [], "openToWork": false}'
expect "PUT /me without the new fields keeps them" 200 '.location == "Nairobi" and .openToCollaborate == true'
call PUT /me "$TOKEN" '{"displayName": "Smoke T.", "links": [], "openToWork": false, "location": ""}'
expect "PUT /me with an empty location clears it" 200 '.location == null'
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

call GET "/chapters/chp_nairobi/events?limit=1" ""
expect "GET chapter events pages with a cursor" 200 '(.items | length) == 1 and .nextCursor != null'
call GET "/chapters/chp_nairobi/events?limit=1&cursor=$(jq -r '.nextCursor' <<<"$BODY")" ""
expect "GET chapter events follows the cursor" 200 '(.items | length) == 1'
call GET /events/evt_nairobi_next ""
expect "GET /events/{id} returns the event" 200 \
  '.chapterId == "chp_nairobi" and .location.type == "IN_PERSON" and .location.venue.wifi == null and .sessionCount == 3 and .sponsors[0].role == "HOST"'
GOING_BEFORE="$(jq -r '.goingCount' <<<"$BODY")"
call GET /events/evt_online_next ""
expect "GET an online event has a join link" 200 '.location.type == "ONLINE" and (.location.joinUrl | startswith("https://")) and .capacity == null'
call GET /events/evt_nairobi_next/sessions ""
expect "GET sessions lists them in start order" 200 \
  '(.items | length) == 4 and .items[0].id == "ses_next_opening" and .items[0].speakers[0].name == "Wanjiru Kamau"'
call GET /sessions/ses_next_panel ""
expect "GET /sessions/{id} returns the session with its poll" 200 '.format == "PANEL" and (.speakers | length) == 2 and .poll.isOpen == true'

call GET /events/evt_nairobi_next/rsvp "$GUEST_TOKEN"
expect "GET an RSVP as a guest is unauthorised" 401 '.code == "UNAUTHORIZED"'
call POST /events/evt_nairobi_next/rsvp "$GUEST_TOKEN"
expect "POST an RSVP as a guest is unauthorised" 401 '.code == "UNAUTHORIZED"'
call GET /events/evt_nairobi_next/rsvp "$TOKEN"
expect "GET an RSVP before responding is NOT_RESPONDED" 200 '.status.type == "NOT_RESPONDED" and .updatedAt != null'
call POST /events/evt_nairobi_next/rsvp "$TOKEN"
expect "POST an RSVP makes the member GOING" 200 '.status.type == "GOING"'
call POST /events/evt_nairobi_next/rsvp "$TOKEN"
expect "POST an RSVP twice is a conflict" 409 '.code == "CONFLICT"'
call GET /events/evt_nairobi_next ""
expect "GET the event counts the new RSVP" 200 ".goingCount == $((GOING_BEFORE + 1))"
call POST /events/evt_nairobi_cancelled/rsvp "$TOKEN"
expect "POST an RSVP to a cancelled event is rejected" 422 '.code == "VALIDATION_FAILED"'
call POST /events/evt_nope/rsvp "$TOKEN"
expect "POST an RSVP to an unknown event is not found" 404 '.code == "NOT_FOUND"'

call GET "/jobs?featuredOnly=true" ""
expect "GET /jobs?featuredOnly=true lists only featured jobs" 200 '(.items | length) >= 1 and ([.items[].placement.type] | all(. == "FEATURED")) and .totalCount == (.items | length)'
call GET /jobs ""
expect "GET /jobs puts featured jobs first, then newest" 200 '([.items[].placement.type] | . == sort) and ([.items | group_by(.placement.type)[] | [.[].postedAt] | . == (sort | reverse)] | all) and .totalCount >= (.items | length)'
call GET "/jobs?q=KASHA" ""
expect "GET /jobs?q= matches the company case-insensitively" 200 '[.items[].id] == ["job_kasha_android"]'
call GET "/jobs?workMode=REMOTE&workMode=ONSITE&employmentType=FULL_TIME" ""
expect "GET /jobs filters by repeated workMode and employmentType" 200 '(.items | length) >= 1 and ([.items[] | select(.employmentType != "FULL_TIME" or (.workMode == "HYBRID"))] | length == 0)'
call GET "/jobs?topic=top_kmp" ""
expect "GET /jobs?topic= keeps each job's full topic list" 200 '[.items[].id] == ["job_mwanga_kmp"] and (.items[0].topicIds | length) == 2'
call GET "/jobs?limit=2" ""
expect "GET /jobs pages with a cursor" 200 '(.items | length) == 2 and .nextCursor != null and .totalCount > 2'
call GET /jobs/job_kasha_android ""
expect "GET a job returns the contract's fields" 200 '.placement.type == "FEATURED" and .placement.sponsor.id == "spn_kasha" and .salaryRange.min.currency == "KES" and .employmentType == "FULL_TIME" and .seniority == "SENIOR" and (.responsibilities | length) == 2 and (.companyAbout | type) == "string"'
call GET /jobs/job_baobab_contract ""
expect "GET a standard job without a salary has a null range and no responsibilities" 200 '.placement == {"type": "STANDARD"} and .salaryRange == null and .responsibilities == [] and .seniority == null'

call GET /me/saved-jobs "$GUEST_TOKEN"
expect "GET saved jobs as a guest is unauthorised" 401 '.code == "UNAUTHORIZED"'
call PUT /me/saved-jobs/job_kasha_android "$GUEST_TOKEN"
expect "PUT a saved job as a guest is unauthorised" 401 '.code == "UNAUTHORIZED"'
call PUT /me/saved-jobs/job_kasha_android "$TOKEN"
expect "PUT /me/saved-jobs saves a job" 204 '. == null'
call PUT /me/saved-jobs/job_kasha_android "$TOKEN"
expect "PUT /me/saved-jobs twice is fine" 204 '. == null'
call PUT /me/saved-jobs/job_nope "$TOKEN"
expect "PUT /me/saved-jobs with an unknown job is not found" 404 '.code == "NOT_FOUND"'
call GET /me/saved-jobs "$TOKEN"
expect "GET /me/saved-jobs lists the saved job IDs" 200 '.items == ["job_kasha_android"]'
call DELETE /me/saved-jobs/job_kasha_android "$TOKEN"
expect "DELETE /me/saved-jobs unsaves the job" 204 '. == null'
call DELETE /me/saved-jobs/job_nope "$TOKEN"
expect "DELETE /me/saved-jobs with an unknown job is not found" 404 '.code == "NOT_FOUND"'
call GET /me/saved-jobs "$TOKEN"
expect "GET /me/saved-jobs is empty after unsaving" 200 '.items == []'

call GET /me/saved-sessions "$GUEST_TOKEN"
expect "GET saved sessions as a guest is unauthorised" 401 '.code == "UNAUTHORIZED"'
call PUT /me/saved-sessions/ses_next_opening "$TOKEN"
expect "PUT /me/saved-sessions saves a session" 204 '. == null'
call PUT /me/saved-sessions/ses_next_opening "$TOKEN"
expect "PUT /me/saved-sessions twice is fine" 204 '. == null'
call PUT /me/saved-sessions/ses_nope "$TOKEN"
expect "PUT /me/saved-sessions with an unknown session is not found" 404 '.code == "NOT_FOUND"'
call GET /me/saved-sessions "$TOKEN"
expect "GET /me/saved-sessions lists the saved session IDs" 200 '.items == ["ses_next_opening"]'
call GET /sessions/ses_next_opening/saves "$GUEST_TOKEN"
expect "GET a session's saves as a guest is unauthorised" 401 '.code == "UNAUTHORIZED"'
call GET /sessions/ses_next_opening/saves "$TOKEN"
expect "GET a session's saves is forbidden to anyone but its speakers" 403 '.code == "FORBIDDEN"'
call GET /sessions/ses_nope/saves "$TOKEN"
expect "GET an unknown session's saves is not found" 404 '.code == "NOT_FOUND"'
call DELETE /me/saved-sessions/ses_next_opening "$TOKEN"
expect "DELETE /me/saved-sessions unsaves the session" 204 '. == null'
call GET /me/saved-sessions "$TOKEN"
expect "GET /me/saved-sessions is empty after unsaving" 200 '.items == []'

KEY="smoke-$SUFFIX"
idempotent_call() {
  local method="$1" path="$2"
  STATUS="$(curl -s -o /tmp/android254-smoke-body -w '%{http_code}' -X "$method" "$BASE$path" \
    -H "Authorization: Bearer $TOKEN" -H "Idempotency-Key: $KEY")"
  BODY="$(cat /tmp/android254-smoke-body)"
}
call DELETE /events/evt_nairobi_next/rsvp "$TOKEN"
expect "DELETE an RSVP cancels it" 200 '.status.type == "CANCELLED"'
idempotent_call POST /events/evt_nairobi_next/rsvp
expect "POST an RSVP again after cancelling makes the member GOING" 200 '.status.type == "GOING"'
FIRST_RSVP="$BODY"
idempotent_call POST /events/evt_nairobi_next/rsvp
expect "POST again with the same Idempotency-Key replays the first response, not a conflict" 200 ". == $FIRST_RSVP"

call GET /me/connections "$GUEST_TOKEN"
expect "GET /me/connections as a guest is unauthorised" 401 '.code == "UNAUTHORIZED"'
call GET /me/connections ""
expect "GET /me/connections without a token is unauthorised" 401 '.code == "UNAUTHORIZED"'
call GET /me/network "$GUEST_TOKEN"
expect "GET /me/network as a guest is unauthorised" 401 '.code == "UNAUTHORIZED"'
call GET /me/connection-code "$GUEST_TOKEN"
expect "GET /me/connection-code as a guest is unauthorised" 401 '.code == "UNAUTHORIZED"'
call POST "/me/connection-requests/$MEMBER_ID" "$GUEST_TOKEN" '{}'
expect "POST a connection request as a guest is unauthorised" 401 '.code == "UNAUTHORIZED"'
call GET /me/connection-requests "$GUEST_TOKEN"
expect "GET /me/connection-requests as a guest is unauthorised" 401 '.code == "UNAUTHORIZED"'
call GET /me/connection-requests ""
expect "GET /me/connection-requests without a token is unauthorised" 401 '.code == "UNAUTHORIZED"'
call DELETE "/me/connection-requests/$MEMBER_ID" "$GUEST_TOKEN"
expect "DELETE a connection request as a guest is unauthorised" 401 '.code == "UNAUTHORIZED"'
for action in accept ignore restore; do
  call POST "/me/connection-requests/$MEMBER_ID/$action" "$GUEST_TOKEN"
  expect "POST a connection request $action as a guest is unauthorised" 401 '.code == "UNAUTHORIZED"'
done

BOLA_ID="$(create_member bola "Bola Smoke")"
CHIDI_ID="$(create_member chidi "Chidi Smoke")"
DARA_ID="$(create_member dara "Dara Smoke")"
OTHER_IDS=("$BOLA_ID" "$CHIDI_ID" "$DARA_ID")
BOLA_TOKEN="$(mint_token "$BOLA_ID")"
CHIDI_TOKEN="$(mint_token "$CHIDI_ID")"
DARA_TOKEN="$(mint_token "$DARA_ID")"
call PUT /me/topics "$BOLA_TOKEN" '{"topicIds": ["top_compose", "top_kmp"]}'
expect "a second member saves two topics the first member shares" 200 '(.topicIds | length) == 2'
call PUT /me/topics "$CHIDI_TOKEN" '{"topicIds": ["top_compose", "top_kotlin"]}'
expect "a third member saves one shared topic" 200 '(.topicIds | length) == 2'
call GET /me "$DARA_TOKEN"
expect "a fourth member shares no topics" 200 '.topicIds == []'

call GET /me/connections "$TOKEN"
expect "GET /me/connections is empty for a new member" 200 '.items == [] and .nextCursor == null'
call GET "/me/connections?limit=60" "$TOKEN"
expect "GET /me/connections accepts a limit of 60" 200 '.items | type == "array"'
call GET "/me/talk-submissions?limit=60" "$TOKEN"
expect "GET /me/talk-submissions accepts a limit of 60" 200 '.items | type == "array"'
call GET /me/network "$TOKEN"
expect "GET /me/network is empty for a new member" 200 '. == {"connectionCount": 0, "sharedTopicCount": 0, "members": [], "links": []}'

call GET /me/connection-code "$TOKEN"
expect "GET /me/connection-code returns a kke254 payload" 200 '.qrPayload | test("^kke254:member:[0-9a-f]{24}$")'
FIRST_CODE="$(jq -r '.qrPayload' <<<"$BODY")"
call GET /me/connection-code "$TOKEN"
expect "GET /me/connection-code returns the same code again" 200 ".qrPayload == \"$FIRST_CODE\""
call POST /me/connection-code/reset "$TOKEN"
expect "POST /me/connection-code/reset issues a new code" 200 ".qrPayload != \"$FIRST_CODE\" and (.qrPayload | test(\"^kke254:member:[0-9a-f]{24}$\"))"
NEW_CODE="$(jq -r '.qrPayload' <<<"$BODY")"
call GET /me/connection-code "$TOKEN"
expect "GET /me/connection-code returns the reset code" 200 ".qrPayload == \"$NEW_CODE\""

call POST /me/connections "$BOLA_TOKEN" "{\"qrPayload\": \"$FIRST_CODE\"}"
expect "POST /me/connections with the old code is not found" 404 '.code == "NOT_FOUND"'
call POST /me/connections "$TOKEN" "{\"qrPayload\": \"$NEW_CODE\"}"
expect "POST /me/connections with your own code is rejected" 422 '.code == "VALIDATION_FAILED" and .field == "qrPayload"'
call POST /me/connections "$TOKEN" '{"qrPayload": "hello"}'
expect "POST /me/connections with a malformed code is rejected" 422 '.field == "qrPayload"'
call POST /me/connections "$TOKEN" '{}'
expect "POST /me/connections without a code is rejected" 422 '.field == "qrPayload"'
call POST /me/connections "$TOKEN" '{"qrPayload": "kke254:member:000000000000000000000000"}'
expect "POST /me/connections with an unknown code is not found" 404 '.code == "NOT_FOUND"'

call GET "/me/connections/$BOLA_ID" "$TOKEN"
expect "GET a connection state before connecting is NOT_CONNECTED" 200 '. == {"type": "NOT_CONNECTED"}'
call GET /me/connections/00000000-0000-0000-0000-000000000000 "$TOKEN"
expect "GET a connection state for an unknown member is not found" 404 '.code == "NOT_FOUND"'
call GET /me/connections/nope "$TOKEN"
expect "GET a connection state for a malformed ID is not found" 404 '.code == "NOT_FOUND"'
call POST "/me/connections/$BOLA_ID" "$TOKEN" '{}'
expect "POST /me/connections/{memberId} is gone" 404 '.code == "NOT_FOUND"'
call POST "/me/connection-requests/$MEMBER_ID" "$TOKEN" '{}'
expect "POST a connection request to yourself is rejected" 422 '.field == "memberId"'
call POST /me/connection-requests/00000000-0000-0000-0000-000000000000 "$TOKEN" '{}'
expect "POST a connection request to an unknown member is not found" 404 '.code == "NOT_FOUND"'
call POST /me/connection-requests/nope "$TOKEN" '{}'
expect "POST a connection request to a malformed ID is not found" 404 '.code == "NOT_FOUND"'
call POST "/me/connection-requests/$BOLA_ID" "$TOKEN" '{"note": 5}'
expect "POST a connection request with a non-text note is rejected" 422 '.field == "note"'
call POST "/me/connection-requests/$BOLA_ID" "$TOKEN" "{\"note\": \"$(printf 'x%.0s' $(seq 201))\"}"
expect "POST a connection request with a note over 200 characters is rejected" 422 '.field == "note"'
call DELETE "/me/connection-requests/$BOLA_ID" "$TOKEN"
expect "DELETE a connection request that does not exist is not found" 404 '.code == "NOT_FOUND"'
call DELETE /me/connection-requests/nope "$TOKEN"
expect "DELETE a connection request with a malformed ID is not found" 404 '.code == "NOT_FOUND"'
for action in accept ignore restore; do
  call POST "/me/connection-requests/$BOLA_ID/$action" "$TOKEN"
  expect "POST a connection request $action with no request is not found" 404 '.code == "NOT_FOUND"'
  call POST "/me/connection-requests/nope/$action" "$TOKEN"
  expect "POST a connection request $action with a malformed ID is not found" 404 '.code == "NOT_FOUND"'
done

call POST "/me/connection-requests/$BOLA_ID" "$TOKEN" '{"note": "  Met you at the meetup  "}' "request-$SUFFIX"
expect "POST /me/connection-requests/{memberId} sends a request" 201 '.type == "REQUEST_SENT" and (.sentAt | length) > 0'
FIRST_REQUEST="$BODY"
call POST "/me/connection-requests/$BOLA_ID" "$TOKEN" '{"note": "  Met you at the meetup  "}' "request-$SUFFIX"
expect "POST again with the same Idempotency-Key replays the first reply" 201 ". == $FIRST_REQUEST"
call POST "/me/connection-requests/$BOLA_ID" "$TOKEN" '{}'
expect "POST again with no key is a conflict" 409 '.code == "CONFLICT"'
call GET "/me/connections/$BOLA_ID" "$TOKEN"
expect "GET a connection state after asking is REQUEST_SENT" 200 '.type == "REQUEST_SENT" and (.sentAt | length) > 0'
call GET "/me/connections/$MEMBER_ID" "$BOLA_TOKEN"
expect "GET a connection state for the recipient is REQUEST_RECEIVED with the note and shared topics" 200 \
  ".type == \"REQUEST_RECEIVED\" and .request.member.id == \"$MEMBER_ID\" and .request.note == \"Met you at the meetup\" and (.request.sharedTopics | type == \"array\") and (.request.sentAt | length) > 0"
call GET /me/connection-requests "$BOLA_TOKEN"
expect "GET /me/connection-requests lists the received request with the full member" 200 \
  ".sentCount == 0 and ([.received[].member.id] == [\"$MEMBER_ID\"]) and (.received[0].member | has(\"topicIds\")) and .received[0].note == \"Met you at the meetup\""
call GET /me/connection-requests "$TOKEN"
expect "GET /me/connection-requests counts the sent request and lists none received" 200 '.sentCount == 1 and .received == []'
call POST "/me/connection-requests/$MEMBER_ID/accept" "$TOKEN"
expect "POST accept by the sender is not found" 404 '.code == "NOT_FOUND"'
call POST "/me/connection-requests/$MEMBER_ID/restore" "$BOLA_TOKEN"
expect "POST restore on a pending request is not found" 404 '.code == "NOT_FOUND"'

call POST "/me/connection-requests/$MEMBER_ID/ignore" "$BOLA_TOKEN"
expect "POST ignore moves the request out of the list" 204 '. == null'
call GET /me/connection-requests "$BOLA_TOKEN"
expect "GET /me/connection-requests no longer lists an ignored request" 200 '.received == []'
call GET "/me/connections/$BOLA_ID" "$TOKEN"
expect "GET a connection state after an ignore is still REQUEST_SENT for the sender" 200 '.type == "REQUEST_SENT"'
call GET "/me/connections/$MEMBER_ID" "$BOLA_TOKEN"
expect "GET a connection state after an ignore is NOT_CONNECTED for the recipient" 200 '. == {"type": "NOT_CONNECTED"}'
call POST "/me/connection-requests/$MEMBER_ID/ignore" "$BOLA_TOKEN"
expect "POST ignore twice is not found" 404 '.code == "NOT_FOUND"'
call POST "/me/connection-requests/$MEMBER_ID/restore" "$BOLA_TOKEN"
expect "POST restore brings the request back" 204 '. == null'
call GET "/me/connections/$MEMBER_ID" "$BOLA_TOKEN"
expect "GET a connection state after a restore is REQUEST_RECEIVED" 200 '.type == "REQUEST_RECEIVED"'

call DELETE "/me/connection-requests/$BOLA_ID" "$TOKEN"
expect "DELETE /me/connection-requests/{memberId} withdraws the request" 204 '. == null'
call GET "/me/connections/$BOLA_ID" "$TOKEN"
expect "GET a connection state after a withdrawal is NOT_CONNECTED" 200 '. == {"type": "NOT_CONNECTED"}'
call GET /me/connection-requests "$BOLA_TOKEN"
expect "GET /me/connection-requests is empty after a withdrawal" 200 '.received == [] and .sentCount == 0'

call POST "/me/connection-requests/$BOLA_ID" "$TOKEN" '{"note": null}'
expect "POST a connection request again after a withdrawal sends it" 201 '.type == "REQUEST_SENT"'
call POST "/me/connection-requests/$MEMBER_ID" "$BOLA_TOKEN" '{}' "answer-$SUFFIX"
expect "POST a request back to a member who asked connects the two at once" 201 '.type == "CONNECTED" and (.since | length) > 0'
call GET /me/connection-requests "$TOKEN"
expect "GET /me/connection-requests is empty once the two connect" 200 '.received == [] and .sentCount == 0'
call DELETE "/me/connections/$BOLA_ID" "$TOKEN"
expect "DELETE removes the connection made by answering a request" 204 '. == null'

call POST "/me/connection-requests/$BOLA_ID" "$TOKEN" '{}'
expect "POST a connection request after the removal sends it" 201 '.type == "REQUEST_SENT"'
call POST "/me/connection-requests/$MEMBER_ID/accept" "$BOLA_TOKEN"
expect "POST accept connects and returns the full member" 201 \
  ".member.id == \"$MEMBER_ID\" and (.member.topicIds | length) > 0 and .connectedAt != null"
call POST "/me/connection-requests/$BOLA_ID" "$TOKEN" '{}'
expect "POST a connection request when connected is a conflict" 409 '.code == "CONFLICT"'
call POST "/me/connection-requests/$MEMBER_ID" "$BOLA_TOKEN" '{}'
expect "POST from the other side when connected is a conflict too" 409 '.code == "CONFLICT"'
call GET "/me/connections/$BOLA_ID" "$TOKEN"
expect "GET a connection state after connecting is CONNECTED" 200 '.type == "CONNECTED" and (.since | length) > 0'
call GET "/me/connections/$MEMBER_ID" "$BOLA_TOKEN"
expect "GET a connection state is the same from the other side" 200 '.type == "CONNECTED"'

call GET /me/connection-code "$CHIDI_TOKEN"
CHIDI_CODE="$(jq -r '.qrPayload' <<<"$BODY")"
call POST /me/connections "$TOKEN" "{\"qrPayload\": \"$CHIDI_CODE\"}" "code-$SUFFIX"
expect "POST /me/connections by code connects and returns the full member" 201 ".member.id == \"$CHIDI_ID\" and (.member.topicIds | length) == 2"
FIRST_CODE_CONNECTION="$BODY"
call POST /me/connections "$TOKEN" "{\"qrPayload\": \"$CHIDI_CODE\"}" "code-$SUFFIX"
expect "POST /me/connections by code replays the first reply for the same key" 201 ". == $FIRST_CODE_CONNECTION"
call POST /me/connections "$TOKEN" "{\"qrPayload\": \"$CHIDI_CODE\"}"
expect "POST /me/connections by code when connected is a conflict" 409 '.code == "CONFLICT"'
call POST "/me/connection-requests/$DARA_ID" "$TOKEN" '{}'
expect "POST a connection request to a member who shares no topics" 201 '.type == "REQUEST_SENT"'
call POST "/me/connection-requests/$MEMBER_ID/accept" "$DARA_TOKEN"
expect "POST accept connects a member who shares no topics" 201 ".member.id == \"$MEMBER_ID\""

call GET /me/connections "$TOKEN"
expect "GET /me/connections lists the newest first, with full members" 200 \
  "[.items[].member.id] == [\"$DARA_ID\", \"$CHIDI_ID\", \"$BOLA_ID\"] and ([.items[].connectedAt] == ([.items[].connectedAt] | sort | reverse)) and (.items[0].member | has(\"topicIds\")) and .nextCursor == null"
call GET "/me/connections?limit=2" "$TOKEN"
expect "GET /me/connections pages with a cursor" 200 "(.items | length) == 2 and .nextCursor != null"
call GET "/me/connections?limit=2&cursor=$(jq -r '.nextCursor' <<<"$BODY")" "$TOKEN"
expect "GET /me/connections follows the cursor" 200 ".items[0].member.id == \"$BOLA_ID\" and .nextCursor == null"
call GET /me/connections "$BOLA_TOKEN"
expect "GET /me/connections shows the connection to the other member too" 200 ".items[0].member.id == \"$MEMBER_ID\" and (.items | length) == 1"

call POST "/me/connection-requests/$CHIDI_ID" "$BOLA_TOKEN" '{}'
expect "POST a connection request between two other members" 201 '.type == "REQUEST_SENT"'
call POST "/me/connection-requests/$BOLA_ID/accept" "$CHIDI_TOKEN"
expect "POST accept connects two other members" 201 ".member.id == \"$BOLA_ID\""
call GET /me/network "$TOKEN"
expect "GET /me/network counts connections and shared topics" 200 \
  '.connectionCount == 3 and .sharedTopicCount == 2'
call GET /me/network "$TOKEN"
expect "GET /me/network orders members by shared topics, most first, with a summary each" 200 \
  "([.members[] | {id: .member.id, sharedTopics}] == [{id: \"$BOLA_ID\", sharedTopics: 2}, {id: \"$CHIDI_ID\", sharedTopics: 1}, {id: \"$DARA_ID\", sharedTopics: 0}]) and (.members[0].member | keys == [\"avatarUrl\", \"displayName\", \"githubHandle\", \"id\"])"
call GET /me/network "$TOKEN"
LOW_ID="$BOLA_ID"
HIGH_ID="$CHIDI_ID"
if [[ "$CHIDI_ID" < "$BOLA_ID" ]]; then LOW_ID="$CHIDI_ID"; HIGH_ID="$BOLA_ID"; fi
expect "GET /me/network links only members of the network who are connected" 200 \
  ".links == [{a: \"$LOW_ID\", b: \"$HIGH_ID\"}]"

call GET /members/directory ""
expect "GET /members/directory without a token is unauthorised" 401 '.code == "UNAUTHORIZED"'
call GET "/members/directory?limit=101" "$TOKEN"
expect "GET /members/directory with limit 101 is rejected" 422 '.field == "limit"'
call GET "/members/directory?limit=100" "$TOKEN"
expect "GET /members/directory returns seeded members, never the caller or the hidden one" 200 \
  "([.items[].id] | index(\"a0000000-0000-4000-8000-000000000002\") != null) and ([.items[].id] | index(\"$MEMBER_ID\") == null) and ([.items[].id] | index(\"a0000000-0000-4000-8000-000000000005\") == null)"
call GET "/members/directory?tag=mentor&limit=100" "$TOKEN"
expect "GET /members/directory?tag=mentor returns only Mentor members" 200 \
  '(.items | length) > 0 and all(.items[]; [.tags[].label] | index("Mentor") != null)'
call GET "/members/directory?tag=speaker&limit=100" "$TOKEN"
expect "GET /members/directory?tag=speaker returns the seeded speaker" 200 \
  '[.items[].id] | index("a0000000-0000-4000-8000-000000000001") != null'
call GET /me/suggested-members ""
expect "GET /me/suggested-members without a token is unauthorised" 401 '.code == "UNAUTHORIZED"'
call GET /me/suggested-members "$TOKEN"
expect "GET /me/suggested-members returns at most 10, none connected to the caller" 200 \
  "(.items | length) <= 10 and ([.items[].id] | index(\"$BOLA_ID\") == null and index(\"$CHIDI_ID\") == null and index(\"$DARA_ID\") == null and index(\"$MEMBER_ID\") == null)"

call DELETE "/me/connections/$BOLA_ID" "$GUEST_TOKEN"
expect "DELETE a connection as a guest is unauthorised" 401 '.code == "UNAUTHORIZED"'
call DELETE "/me/connections/$MEMBER_ID" "$BOLA_TOKEN"
expect "DELETE /me/connections/{memberId} removes it from the other side" 204 '. == null'
call GET "/me/connections/$BOLA_ID" "$TOKEN"
expect "GET a connection state after removal is NOT_CONNECTED" 200 '. == {"type": "NOT_CONNECTED"}'
call DELETE "/me/connections/$BOLA_ID" "$TOKEN"
expect "DELETE a connection that is gone is not found" 404 '.code == "NOT_FOUND"'
call DELETE /me/connections/nope "$TOKEN"
expect "DELETE a connection with a malformed ID is not found" 404 '.code == "NOT_FOUND"'
call GET /me/network "$TOKEN"
expect "GET /me/network drops the removed member and their link" 200 \
  ".connectionCount == 2 and .sharedTopicCount == 1 and ([.members[].member.id] == [\"$CHIDI_ID\", \"$DARA_ID\"]) and .links == []"
call POST "/me/connection-requests/$BOLA_ID" "$TOKEN" '{}'
expect "POST a connection request after a removal sends it" 201 '.type == "REQUEST_SENT"'
call POST "/me/connection-requests/$MEMBER_ID/accept" "$BOLA_TOKEN"
expect "POST accept reconnects after a removal" 201 ".member.id == \"$MEMBER_ID\""
call DELETE "/me/connections/$BOLA_ID" "$TOKEN"
expect "DELETE removes the reconnection" 204 '. == null'
call DELETE "/me/connections/$CHIDI_ID" "$TOKEN"
expect "DELETE removes the connection by code" 204 '. == null'
call DELETE "/me/connections/$DARA_ID" "$TOKEN"
expect "DELETE removes the last connection" 204 '. == null'
call GET /me/connections "$TOKEN"
expect "GET /me/connections is empty again" 200 '.items == []'

call GET /me/talk-submissions "$GUEST_TOKEN"
expect "GET /me/talk-submissions as a guest is unauthorised" 401 '.code == "UNAUTHORIZED"'
call GET /me/talk-submissions ""
expect "GET /me/talk-submissions without a token is unauthorised" 401 '.code == "UNAUTHORIZED"'
call GET /me/talk-submissions "$TOKEN"
expect "GET /me/talk-submissions is empty for a new member" 200 '.items == [] and .nextCursor == null'

TALK_ID="tsb_smoke_$SUFFIX"
SECOND_TALK_ID="tsb_smoke2_$SUFFIX"
PANEL_ID="tsb_smoke_panel_$SUFFIX"
call PUT "/me/talk-submissions/$TALK_ID" "$TOKEN" '{"id": "x", "title": "Compose state", "format": "FULL_SESSION", "status": {"type": "DRAFT"}}'
expect "PUT a new draft under the app's ID creates it" 200 \
  ".id == \"$TALK_ID\" and .title == \"Compose state\" and .level == null and .panelists == [] and .ownRole == \"PANELIST\" and .status.type == \"DRAFT\" and (.status.lastSavedAt | length) > 0"
call GET "/me/talk-submissions/$TALK_ID" "$TOKEN"
expect "GET /me/talk-submissions/{id} returns the draft" 200 ".id == \"$TALK_ID\" and .status.type == \"DRAFT\" and .topicIds == []"
call GET "/me/talk-submissions/$TALK_ID" "$BOLA_TOKEN"
expect "GET another member's talk is not found" 404 '.code == "NOT_FOUND"'
call PUT "/me/talk-submissions/$TALK_ID" "$BOLA_TOKEN" '{"title": "Mine now", "format": "LIGHTNING"}'
expect "PUT another member's talk ID is not found" 404 '.code == "NOT_FOUND"'
call GET /me/talk-months "$GUEST_TOKEN"
expect "GET /me/talk-months as a guest is unauthorised" 401 '.code == "UNAUTHORIZED"'
call GET /me/talk-months "$TOKEN"
expect "GET /me/talk-months lists the open months, without November and December" 200 \
  '(.items | length) == 10 and (.items == (.items | sort)) and all(.items[]; test("^[0-9]{4}-(0[1-9]|10)$"))'
TALK_MONTH="$(printf '%s' "$BODY" | jq -r '.items[0]')"
call PUT "/me/talk-submissions/$TALK_ID" "$TOKEN" "{\"preferredMonth\": \"$TALK_MONTH\"}"
expect "PUT a talk with an open month saves it" 200 ".preferredMonth == \"$TALK_MONTH\" and .title == \"Compose state\""
call PUT "/me/talk-submissions/$TALK_ID" "$TOKEN" '{"preferredMonth": "2027-12"}'
expect "PUT a talk with a closed month is rejected" 422 '.code == "VALIDATION_FAILED" and .field == "preferredMonth"'
call PUT "/me/talk-submissions/$TALK_ID" "$TOKEN" '{"preferredMonth": null}'
expect "PUT a talk for any month clears it" 200 '.preferredMonth == null'
call GET /me/talk-submissions/tsb_nope "$TOKEN"
expect "GET an unknown talk is not found" 404 '.code == "NOT_FOUND"'
call PUT "/me/talk-submissions/$SECOND_TALK_ID" "$TOKEN" '{"format": "NOPE"}'
expect "PUT a talk with an unknown format is rejected" 422 '.code == "VALIDATION_FAILED" and .field == "format"'
call POST "/me/talk-submissions/$TALK_ID/submit" "$GUEST_TOKEN"
expect "POST submit as a guest is unauthorised" 401 '.code == "UNAUTHORIZED"'
call POST "/me/talk-submissions/$TALK_ID/submit" "$TOKEN"
expect "POST submit with a missing abstract names the field" 422 '.code == "VALIDATION_FAILED" and .field == "abstract"'
call POST "/me/talk-submissions/$TALK_ID/submit" "$BOLA_TOKEN"
expect "POST submit on another member's talk is not found" 404 '.code == "NOT_FOUND"'
call PUT "/me/talk-submissions/$TALK_ID" "$TOKEN" \
  '{"title": "Compose state", "format": "FULL_SESSION", "abstract": "A tour.", "outline": "Three patterns.", "level": "INTERMEDIATE", "topicIds": ["top_compose"], "materialLinks": ["https://example.com/deck"], "isFirstTimeSpeaker": true, "panelists": [{"ignored": true}]}'
expect "PUT fills in the draft and ignores panelists" 200 \
  '.level == "INTERMEDIATE" and .topicIds == ["top_compose"] and .isFirstTimeSpeaker == true and .materialLinks == ["https://example.com/deck"] and .panelists == []'
call POST "/me/talk-submissions/$TALK_ID/submit" "$TOKEN" "" "submit-$SUFFIX"
expect "POST submit moves the talk to SUBMITTED" 200 '.status.type == "SUBMITTED" and (.status.at | length) > 0 and .status.editedAt == null'
FIRST_SUBMIT="$BODY"
call POST "/me/talk-submissions/$TALK_ID/submit" "$TOKEN" "" "submit-$SUFFIX"
expect "POST submit again with the same Idempotency-Key replays the first reply" 200 ". == $FIRST_SUBMIT"
call POST "/me/talk-submissions/$TALK_ID/submit" "$TOKEN"
expect "POST submit again with no key is a conflict" 409 '.code == "CONFLICT"'
call PUT "/me/talk-submissions/$TALK_ID" "$TOKEN" '{"title": "Compose state", "format": "FULL_SESSION", "status": {"type": "DRAFT"}}'
expect "PUT a draft over a submitted talk is a conflict" 409 '.code == "CONFLICT"'

call PUT "/me/talk-submissions/$SECOND_TALK_ID" "$TOKEN" '{"title": "Second", "format": "LIGHTNING"}'
expect "PUT a second draft" 200 '.status.type == "DRAFT"'
call GET /me/talk-submissions "$TOKEN"
expect "GET /me/talk-submissions lists the most recently changed first" 200 \
  "[.items[].id] == [\"$SECOND_TALK_ID\", \"$TALK_ID\"] and .nextCursor == null"
call PUT "/me/talk-submissions/$TALK_ID" "$TOKEN" '{"title": "Compose state, edited", "status": {"type": "SUBMITTED"}}'
expect "PUT edits a submitted talk and sets editedAt" 200 '.title == "Compose state, edited" and .status.type == "SUBMITTED" and (.status.editedAt | length) > 0'
call GET /me/talk-submissions "$TOKEN"
expect "GET /me/talk-submissions moves the edited submitted talk up" 200 "[.items[].id] == [\"$TALK_ID\", \"$SECOND_TALK_ID\"]"
call GET "/me/talk-submissions?limit=1" "$TOKEN"
expect "GET /me/talk-submissions pages with a cursor" 200 "(.items | length) == 1 and .items[0].id == \"$TALK_ID\" and .nextCursor != null"
call GET "/me/talk-submissions?limit=1&cursor=$(jq -r '.nextCursor' <<<"$BODY")" "$TOKEN"
expect "GET /me/talk-submissions follows the cursor" 200 ".items[0].id == \"$SECOND_TALK_ID\" and .nextCursor == null"
call GET "/me/talk-submissions?limit=0" "$TOKEN"
expect "GET /me/talk-submissions with limit 0 is rejected" 422 '.field == "limit"'

call PUT "/me/talk-submissions/$PANEL_ID" "$TOKEN" \
  '{"title": "Panels", "format": "PANEL", "abstract": "A.", "outline": "O.", "level": "BEGINNER", "topicIds": ["top_compose"], "ownRole": "MODERATOR"}'
expect "PUT a panel draft" 200 '.format == "PANEL" and .ownRole == "MODERATOR"'
call POST "/me/talk-submissions/$PANEL_ID/submit" "$TOKEN"
expect "POST submit a panel with no panelists names panelists" 422 '.field == "panelists"'
call POST "/me/talk-submissions/$TALK_ID/panelists" "$TOKEN" "{\"memberId\": \"$BOLA_ID\", \"role\": \"PANELIST\"}"
expect "POST panelists on a talk that is not a panel is rejected" 422 '.field == "format"'
call POST "/me/talk-submissions/$PANEL_ID/panelists" "$GUEST_TOKEN" "{\"memberId\": \"$BOLA_ID\", \"role\": \"PANELIST\"}"
expect "POST panelists as a guest is unauthorised" 401 '.code == "UNAUTHORIZED"'
call POST "/me/talk-submissions/$PANEL_ID/panelists" "$BOLA_TOKEN" "{\"memberId\": \"$CHIDI_ID\", \"role\": \"PANELIST\"}"
expect "POST panelists on another member's talk is not found" 404 '.code == "NOT_FOUND"'
call POST "/me/talk-submissions/$PANEL_ID/panelists" "$TOKEN" '{"memberId": "nope", "role": "PANELIST"}'
expect "POST panelists with a malformed member ID is rejected" 422 '.field == "memberId"'
call POST "/me/talk-submissions/$PANEL_ID/panelists" "$TOKEN" "{\"memberId\": \"$BOLA_ID\", \"role\": \"MODERATOR\"}"
expect "POST panelists with a second moderator is rejected" 422 '.field == "panelists"'
call POST "/me/talk-submissions/$PANEL_ID/panelists" "$TOKEN" "{\"memberId\": \"$BOLA_ID\", \"role\": \"PANELIST\"}" "invite-$SUFFIX"
expect "POST panelists invites a member with the full member nested" 201 \
  ".member.id == \"$BOLA_ID\" and (.member | has(\"topicIds\")) and .role == \"PANELIST\" and .status == \"PENDING\" and (.expiresAt | length) > 0"
FIRST_INVITE="$BODY"
call POST "/me/talk-submissions/$PANEL_ID/panelists" "$TOKEN" "{\"memberId\": \"$BOLA_ID\", \"role\": \"PANELIST\"}" "invite-$SUFFIX"
expect "POST panelists again with the same Idempotency-Key replays the first reply" 201 ". == $FIRST_INVITE"
call POST "/me/talk-submissions/$PANEL_ID/panelists" "$TOKEN" "{\"memberId\": \"$BOLA_ID\", \"role\": \"PANELIST\"}"
expect "POST panelists for a member already invited is a conflict" 409 '.code == "CONFLICT"'
call GET "/me/talk-submissions/$PANEL_ID" "$TOKEN"
expect "GET a panel lists its panelists with the full member" 200 "(.panelists | length) == 1 and .panelists[0].member.id == \"$BOLA_ID\""

call GET "/me/panel-invites/$PANEL_ID" "$CHIDI_TOKEN"
expect "GET a panel invitation for a member who is not invited is not found" 404 '.code == "NOT_FOUND"'
call GET "/me/panel-invites/$PANEL_ID" "$GUEST_TOKEN"
expect "GET a panel invitation as a guest is unauthorised" 401 '.code == "UNAUTHORIZED"'
call GET "/me/panel-invites/$PANEL_ID" "$BOLA_TOKEN"
expect "GET a panel invitation lists the submitter first as ACCEPTED" 200 \
  ".submissionId == \"$PANEL_ID\" and .invitedBy.id == \"$MEMBER_ID\" and .myStatus == \"PENDING\" and .myRole == \"PANELIST\" and .topicIds == [\"top_compose\"] and ([.speakers[] | {id: .member.id, role, status}] == [{id: \"$MEMBER_ID\", role: \"MODERATOR\", status: \"ACCEPTED\"}, {id: \"$BOLA_ID\", role: \"PANELIST\", status: \"PENDING\"}])"
call POST "/me/panel-invites/$PANEL_ID/response" "$CHIDI_TOKEN" '{"accept": true}'
expect "POST a response from a member who is not invited is not found" 404 '.code == "NOT_FOUND"'
call POST "/me/panel-invites/$PANEL_ID/response" "$BOLA_TOKEN" '{}'
expect "POST a response without accept is rejected" 422 '.field == "accept"'
call POST "/me/panel-invites/$PANEL_ID/response" "$BOLA_TOKEN" '{"accept": true}'
expect "POST a response accepts the invite" 200 '.myStatus == "ACCEPTED"'
call POST "/me/panel-invites/$PANEL_ID/response" "$BOLA_TOKEN" '{"accept": false}'
expect "POST a response to an answered invite is a conflict" 409 '.code == "CONFLICT"'
call POST "/me/talk-submissions/$PANEL_ID/submit" "$TOKEN"
expect "POST submit a panel with one panelist is rejected" 422 '.field == "panelists"'
call POST "/me/talk-submissions/$PANEL_ID/panelists" "$TOKEN" "{\"memberId\": \"$DARA_ID\", \"role\": \"PANELIST\"}"
expect "POST panelists invites a second panelist" 201 ".member.id == \"$DARA_ID\""
call POST "/me/talk-submissions/$PANEL_ID/submit" "$TOKEN"
expect "POST submit a panel with a moderator and two panelists" 200 \
  '.status.type == "SUBMITTED" and ([.panelists[].status] | sort) == ["ACCEPTED", "PENDING"]'

call DELETE "/me/talk-submissions/$PANEL_ID/panelists/me" "$GUEST_TOKEN"
expect "DELETE leaving a panel as a guest is unauthorised" 401 '.code == "UNAUTHORIZED"'
call DELETE "/me/talk-submissions/$PANEL_ID/panelists/me" "$CHIDI_TOKEN"
expect "DELETE leaving a panel you are not on is not found" 404 '.code == "NOT_FOUND"'
call DELETE "/me/talk-submissions/$PANEL_ID/panelists/me" "$BOLA_TOKEN"
expect "DELETE /me/talk-submissions/{id}/panelists/me leaves the panel" 204 '. == null'
call GET "/me/panel-invites/$PANEL_ID" "$BOLA_TOKEN"
expect "GET a panel invitation after leaving shows DECLINED" 200 '.myStatus == "DECLINED"'

call DELETE "/me/talk-submissions/$PANEL_ID" "$GUEST_TOKEN"
expect "DELETE a talk as a guest is unauthorised" 401 '.code == "UNAUTHORIZED"'
call DELETE "/me/talk-submissions/$PANEL_ID" "$BOLA_TOKEN"
expect "DELETE another member's talk is not found" 404 '.code == "NOT_FOUND"'
call DELETE "/me/talk-submissions/$SECOND_TALK_ID" "$TOKEN"
expect "DELETE a draft" 204 '. == null'
call DELETE "/me/talk-submissions/$PANEL_ID" "$TOKEN"
expect "DELETE a submitted talk" 204 '. == null'
call GET "/me/talk-submissions/$PANEL_ID" "$TOKEN"
expect "GET a deleted talk is not found" 404 '.code == "NOT_FOUND"'
call DELETE "/me/talk-submissions/$PANEL_ID" "$TOKEN"
expect "DELETE a talk again is not found" 404 '.code == "NOT_FOUND"'

call GET "/members?q=Bola" "$TOKEN"
expect "GET /members?q= finds a member before any block" 200 "[.items[].id] | index(\"$BOLA_ID\") != null"
call POST "/members/$BOLA_ID/reports" "$GUEST_TOKEN" '{"reason": "SPAM"}'
expect "POST a report as a guest is unauthorised" 401 '.code == "UNAUTHORIZED"'
call POST "/members/$BOLA_ID/reports" "" '{"reason": "SPAM"}'
expect "POST a report without a token is unauthorised" 401 '.code == "UNAUTHORIZED"'
call POST "/members/$BOLA_ID/reports" "$TOKEN" '{"reason": "SPAM"}'
expect "POST /members/{memberId}/reports files the report" 201 '. == {}'
call POST "/members/$BOLA_ID/reports" "$TOKEN" '{"reason": "RUDE"}'
expect "POST a report with an unknown reason is rejected" 422 '.code == "VALIDATION_FAILED" and .field == "reason"'
call POST "/members/$BOLA_ID/reports" "$TOKEN" '{}'
expect "POST a report with no reason is rejected" 422 '.code == "VALIDATION_FAILED" and .field == "reason"'
call POST "/members/$MEMBER_ID/reports" "$TOKEN" '{"reason": "SPAM"}'
expect "POST a report about yourself is rejected" 422 '.code == "VALIDATION_FAILED" and .field == "memberId"'
call POST /members/00000000-0000-0000-0000-000000000000/reports "$TOKEN" '{"reason": "SPAM"}'
expect "POST a report about an unknown member is not found" 404 '.code == "NOT_FOUND"'
call POST /members/nope/reports "$TOKEN" '{"reason": "SPAM"}'
expect "POST a report with a malformed member ID is not found" 404 '.code == "NOT_FOUND"'

call POST "/me/connection-requests/$BOLA_ID" "$TOKEN" '{}'
expect "POST a request before blocking sends it" 201 '.type == "REQUEST_SENT"'
call POST "/me/blocks/$BOLA_ID" "$GUEST_TOKEN"
expect "POST a block as a guest is unauthorised" 401 '.code == "UNAUTHORIZED"'
call POST "/me/blocks/$BOLA_ID" ""
expect "POST a block without a token is unauthorised" 401 '.code == "UNAUTHORIZED"'
call POST "/me/blocks/$MEMBER_ID" "$TOKEN"
expect "POST a block of yourself is rejected" 422 '.code == "VALIDATION_FAILED" and .field == "memberId"'
call POST /me/blocks/00000000-0000-0000-0000-000000000000 "$TOKEN"
expect "POST a block of an unknown member is not found" 404 '.code == "NOT_FOUND"'
call POST /me/blocks/nope "$TOKEN"
expect "POST a block with a malformed ID is not found" 404 '.code == "NOT_FOUND"'
call POST "/me/blocks/$BOLA_ID" "$TOKEN"
expect "POST /me/blocks/{memberId} blocks the member" 204 '. == null'
call POST "/me/blocks/$BOLA_ID" "$TOKEN"
expect "POST a block twice is a conflict" 409 '.code == "CONFLICT"'
call GET /me/connection-requests "$TOKEN"
expect "A block deletes the request between the two" 200 '.sentCount == 0 and .received == []'
call POST "/me/connection-requests/$MEMBER_ID" "$BOLA_TOKEN" '{}'
expect "POST a request to a member who blocked you is not found" 404 '.code == "NOT_FOUND"'
call GET "/members/$BOLA_ID" "$TOKEN"
expect "GET /members/{id} hides a member you blocked" 404 '.code == "NOT_FOUND"'
call GET "/members/$MEMBER_ID" "$BOLA_TOKEN"
expect "GET /members/{id} hides you from a member who blocked you" 404 '.code == "NOT_FOUND"'
call GET "/members?q=Bola" "$TOKEN"
expect "GET /members?q= leaves out a member you blocked" 200 "[.items[].id] | index(\"$BOLA_ID\") == null"
call GET "/members/directory?limit=100" "$TOKEN"
expect "GET /members/directory leaves out a member you blocked" 200 "[.items[].id] | index(\"$BOLA_ID\") == null"
call GET /me/suggested-members "$TOKEN"
expect "GET /me/suggested-members leaves out a member you blocked" 200 "[.items[].id] | index(\"$BOLA_ID\") == null"
call GET "/members/$BOLA_ID/talks" "$TOKEN"
expect "GET a blocked member's talks is not found" 404 '.code == "NOT_FOUND"'
call GET /me/blocks "$GUEST_TOKEN"
expect "GET /me/blocks as a guest is unauthorised" 401 '.code == "UNAUTHORIZED"'
call GET /me/blocks "$TOKEN"
expect "GET /me/blocks lists the blocked member with a summary" 200 \
  "([.items[].id] == [\"$BOLA_ID\"]) and (.items[0] | keys == [\"avatarUrl\", \"displayName\", \"githubHandle\", \"id\"])"
call DELETE "/me/blocks/$BOLA_ID" "$GUEST_TOKEN"
expect "DELETE /me/blocks/{memberId} as a guest is unauthorised" 401 '.code == "UNAUTHORIZED"'
call DELETE "/me/blocks/$BOLA_ID" "$TOKEN"
expect "DELETE /me/blocks/{memberId} unblocks the member" 204 '. == null'
call DELETE "/me/blocks/$BOLA_ID" "$TOKEN"
expect "DELETE a block that is gone is not found" 404 '.code == "NOT_FOUND"'
call DELETE /me/blocks/nope "$TOKEN"
expect "DELETE a block with a malformed ID is not found" 404 '.code == "NOT_FOUND"'
call GET "/members/$BOLA_ID" "$TOKEN"
expect "GET /members/{id} shows the member again after unblocking" 200 "$(printf '.id == \"%s\"' "$BOLA_ID")"
call GET /me/blocks "$TOKEN"
expect "GET /me/blocks is empty after unblocking" 200 '.items == []'
call GET /me/connection-requests "$TOKEN"
expect "Unblocking restores no request" 200 '.sentCount == 0 and .received == []'

PHOTO_FILE="$(mktemp)"
photo_call() {
  STATUS="$(curl -s -o /tmp/android254-smoke-body -w '%{http_code}' -X PUT "$BASE/me/photo" \
    ${1:+-H "Authorization: Bearer $1"} -H "Content-Type: image/png" --data-binary "@$PHOTO_FILE")"
  BODY="$(cat /tmp/android254-smoke-body)"
}
expect_photo() {
  STATUS="$(curl -s -o /dev/null -w '%{http_code}' "$2")"
  BODY=null
  expect "$1" "$3"
}
printf 'not a picture' > "$PHOTO_FILE"
photo_call "$TOKEN"
expect "PUT /me/photo refuses a file that is not a picture" 422 '.field == "photo"'
head -c 1100000 /dev/zero > "$PHOTO_FILE"
photo_call "$TOKEN"
expect "PUT /me/photo refuses a big file" 422 '.field == "photo"'
printf 'iVBORw0KGgoAAAANSUhEUgAAAAEAAAABCAYAAAAfFcSJAAAADUlEQVR42mNk+M9QDwADhgGAWjR9awAAAABJRU5ErkJggg==' | openssl base64 -d -A > "$PHOTO_FILE"
photo_call ""
expect "PUT /me/photo without a token is unauthorised" 401 '.code == "UNAUTHORIZED"'
photo_call "$GUEST_TOKEN"
expect "PUT /me/photo as a guest is unauthorised" 401 '.code == "UNAUTHORIZED"'
photo_call "$TOKEN"
expect "PUT /me/photo saves the photo" 200 '.avatarUrl | test("/storage/v1/object/public/avatars/.+[.]png$")'
FIRST_PHOTO="$(jq -r .avatarUrl <<<"$BODY")"
expect_photo "The saved photo opens" "$FIRST_PHOTO" 200
photo_call "$TOKEN"
expect "PUT /me/photo again gives a new address" 200 ".avatarUrl != \"$FIRST_PHOTO\""
SECOND_PHOTO="$(jq -r .avatarUrl <<<"$BODY")"
expect_photo "The old photo is gone" "$FIRST_PHOTO?again" 400
call DELETE /me/photo ""
expect "DELETE /me/photo without a token is unauthorised" 401 '.code == "UNAUTHORIZED"'
call DELETE /me/photo "$TOKEN"
expect "DELETE /me/photo goes back to the GitHub photo" 200 '.avatarUrl == null'
expect_photo "The removed photo is gone" "$SECOND_PHOTO?again" 400
photo_call "$TOKEN"
LAST_PHOTO="$(jq -r .avatarUrl <<<"$BODY")"

meetup() {
  local changes='{}'
  [[ -n "${1:-}" ]] && changes="$1"
  jq -nc --argjson changes "$changes" '{
    title: "Smoke meetup", description: "A meetup made by the smoke test.", chapterId: "chp_nairobi",
    startsAt: (now + 864000 | todate), endsAt: (now + 874800 | todate), locationType: "IN_PERSON",
    venueId: "ven_westlands", capacity: 50, topicIds: ["top_compose"], organiserIds: []
  } + $changes'
}
poster_call() {
  STATUS="$(curl -s -o /tmp/android254-smoke-body -w '%{http_code}' -X PUT "$BASE/organiser/events/$1/poster" \
    -H "Authorization: Bearer $2" -H "Content-Type: image/png" --data-binary "@$PHOTO_FILE")"
  BODY="$(cat /tmp/android254-smoke-body)"
}
calendar_has() {
  STATUS="$(curl -s -o /tmp/android254-smoke-body -w '%{http_code}' "$BASE/calendar/meetups.ics")"
  BODY="$(jq -Rs --arg text "$2" 'contains($text)' /tmp/android254-smoke-body)"
  expect "$1" 200 ". == $3"
}

call GET /organiser/events ""
expect "GET /organiser/events without a token is unauthorised" 401 '.code == "UNAUTHORIZED"'
call GET /organiser/events "$GUEST_TOKEN"
expect "GET /organiser/events as a guest is unauthorised" 401 '.code == "UNAUTHORIZED"'
call GET /organiser/events "$BOLA_TOKEN"
expect "GET /organiser/events as a member is forbidden" 403 '.code == "FORBIDDEN"'
call POST /organiser/events "$BOLA_TOKEN" "$(meetup)"
expect "POST /organiser/events as a member is forbidden" 403 '.code == "FORBIDDEN"'
call GET /organiser/team "$TOKEN"
expect "GET /organiser/team lists the organisers" 200 "[.items[].id] | index(\"$MEMBER_ID\") != null"
call GET /organiser/venues "$TOKEN"
expect "GET /organiser/venues lists the venues" 200 '[.items[].id] | index("ven_westlands") != null'
call POST /organiser/events "$TOKEN" "$(meetup '{"title": ""}')"
expect "POST /organiser/events needs a title" 422 '.field == "title"'
call POST /organiser/events "$TOKEN" "$(meetup)" "meetup-$SUFFIX"
expect "POST /organiser/events creates a draft" 201 \
  "(.status == \"DRAFT\") and .createdByMe and (.organisers[0].id == \"$MEMBER_ID\") and ([.topics[].id] == [\"top_compose\"]) and (.announcedAt == null)"
MEETUP_ID="$(jq -r .id <<<"$BODY")"
call POST /organiser/events "$TOKEN" "$(meetup)" "meetup-$SUFFIX"
expect "POST the same meetup again with the same key makes no second one" 201 ".id == \"$MEETUP_ID\""
call GET "/events/$MEETUP_ID" ""
expect "GET a draft as anyone is not found" 404 '.code == "NOT_FOUND"'
calendar_has "The calendar leaves out drafts" "$MEETUP_ID" false
poster_call "$MEETUP_ID" "$BOLA_TOKEN"
expect "PUT a poster as a member is forbidden" 403 '.code == "FORBIDDEN"'
poster_call "$MEETUP_ID" "$TOKEN"
expect "PUT a poster saves it" 200 '.coverImageUrl | test("/storage/v1/object/public/event-posters/.+[.]png$")'
POSTER="$(jq -r .coverImageUrl <<<"$BODY")"
expect_photo "The poster opens" "$POSTER" 200
call PUT "/organiser/events/$MEETUP_ID" "$TOKEN" "$(meetup '{"title": "Smoke meetup, edited"}')"
expect "PUT /organiser/events/{id} edits the meetup" 200 ".title == \"Smoke meetup, edited\" and .coverImageUrl == \"$POSTER\""
call PUT "/organiser/events/$MEETUP_ID" "$TOKEN" "$(meetup '{"title": "Smoke meetup, edited", "wifi": {"network": "Smoke guest", "password": ""}}')"
expect "PUT a Wi-Fi name without a password is refused" 422 '.field == "wifiPassword"'
call PUT "/organiser/events/$MEETUP_ID" "$TOKEN" "$(meetup '{"title": "Smoke meetup, edited", "wifi": {"network": "Smoke guest", "password": "today"}}')"
expect "PUT a meetup's own Wi-Fi saves it" 200 '.location.venue.wifi == {network: "Smoke guest", password: "today"}'
expect "A description saved without a format is plain" 200 '.descriptionFormat == "PLAIN"'
call PUT "/organiser/events/$MEETUP_ID" "$TOKEN" "$(meetup '{"description": "[a](javascript:alert(1))", "descriptionFormat": "MARKDOWN"}')"
expect "PUT a description with an unsafe link is refused" 422 '.field == "description"'
TAGGED="$(jq -nc --arg id "$BOLA_ID" '{
  title: "Smoke meetup, edited", description: "**Hosted** by [@Old name](member:\($id))", descriptionFormat: "MARKDOWN"
}')"
call PUT "/organiser/events/$MEETUP_ID" "$TOKEN" "$(meetup "$TAGGED")"
expect "PUT a formatted description keeps the tag, with the member's current name" 200 \
  ".descriptionFormat == \"MARKDOWN\" and (.description | endswith(\"](member:$BOLA_ID)\") and (contains(\"Old name\") | not))"
call GET /organiser/venues "$TOKEN"
expect "The venue keeps its own Wi-Fi" 200 '.items[] | select(.id == "ven_westlands") | .wifi.network != "Smoke guest"'
call POST "/organiser/events/$MEETUP_ID/publish" "$TOKEN"
expect "POST …/publish publishes it" 200 '.status == "SCHEDULED"'
call GET "/events/$MEETUP_ID" ""
expect "GET the published meetup hides its Wi-Fi from visitors" 200 '.location.venue | has("wifi") and .wifi == null'
call GET "/events/$MEETUP_ID" "$BOLA_TOKEN"
expect "GET the published meetup hides its Wi-Fi from a member who isn't going" 200 '.location.venue.wifi == null'
call GET "/events/$MEETUP_ID" "$GUEST_TOKEN"
expect "GET the published meetup hides its Wi-Fi from a guest" 200 '.location.venue.wifi == null'
call GET "/events/$MEETUP_ID" "$TOKEN"
expect "GET the published meetup shows its Wi-Fi to an organiser" 200 '.location.venue.wifi.network == "Smoke guest"'
call GET "/events/$MEETUP_ID" "not-a-token"
expect "GET an event with a bad token is unauthorised, so the app refreshes it" 401 '.code == "UNAUTHORIZED"'
STATUS="$(curl -s -o /tmp/android254-smoke-body -w '%{http_code}' -H "apikey: $ANON_KEY" "$API_URL/rest/v1/venues?select=wifi_password")"
BODY="$(cat /tmp/android254-smoke-body)"
expect "The venues table doesn't give the password away" 401 '.code == "42501"'
call GET "/events/$MEETUP_ID" "$TOKEN"
expect "GET a tagged member as a member has a link" 200 ".description | contains(\"(member:$BOLA_ID)\")"
call GET "/events/$MEETUP_ID" ""
expect "GET a tagged member as a visitor has only the name" 200 '.description | startswith("**Hosted** by @") and (contains("member:") | not)'
calendar_has "The calendar has the description without symbols" "DESCRIPTION:Hosted by @" true
call GET "/events/$MEETUP_ID" ""
expect "GET the published meetup shows its topics and organisers" 200 \
  "([.topics[].id] == [\"top_compose\"]) and (.organisers[0].id == \"$MEMBER_ID\")"
calendar_has "The calendar has the published meetup" "SUMMARY:Smoke meetup\\, edited" true
call PUT /me/home-chapter "$BOLA_TOKEN" '{"chapterId": "chp_nairobi"}'
call POST "/organiser/events/$MEETUP_ID/announce" "$TOKEN"
expect "POST …/announce tells the chapter" 200 '.notifiedCount >= 1 and .event.announcedAt != null'
call GET /me/notifications "$BOLA_TOKEN"
expect "A member of the chapter gets the announcement" 200 \
  "any(.items[]; .type == \"EVENT_ANNOUNCED\" and .target.id == \"$MEETUP_ID\")"
call POST "/organiser/events/$MEETUP_ID/announce" "$TOKEN"
expect "POST …/announce again is a conflict" 409 '.code == "CONFLICT"'

UPDATE_BODY='{"text": "We moved to Hall B"}'
call POST "/organiser/events/$MEETUP_ID/updates" "$BOLA_TOKEN" "$UPDATE_BODY"
expect "POST an update as a member is forbidden" 403 '.code == "FORBIDDEN"'
call GET "/events/$MEETUP_ID/updates" "$GUEST_TOKEN"
expect "GET a meetup's updates as a guest is unauthorised" 401 '.code == "UNAUTHORIZED"'
call POST "/events/$MEETUP_ID/rsvp" "$BOLA_TOKEN"
expect "A member RSVPs before the update" 200 '.status.type == "GOING"'
call GET "/organiser/events/$MEETUP_ID/updates" "$TOKEN"
expect "GET sent updates counts who the next one goes to" 200 '.items == [] and .audienceCount == 1'
call POST "/organiser/events/$MEETUP_ID/updates" "$TOKEN" '{"text": " "}'
expect "POST an empty update is refused" 422 '.field == "text"'
call POST "/organiser/events/$MEETUP_ID/updates" "$TOKEN" "$UPDATE_BODY" "update-$SUFFIX"
expect "POST an update tells everyone going" 201 '.update.text == "We moved to Hall B" and .notifiedCount == 1'
UPDATE_ID="$(jq -r .update.id <<<"$BODY")"
call POST "/organiser/events/$MEETUP_ID/updates" "$TOKEN" "$UPDATE_BODY" "update-$SUFFIX"
expect "POST the same update again with the same key makes no second one" 201 ".update.id == \"$UPDATE_ID\""
call GET "/events/$MEETUP_ID/updates" "$BOLA_TOKEN"
expect "GET a meetup's updates as someone going lists it once" 200 ".items | length == 1 and .[0].id == \"$UPDATE_ID\""
call GET /me/notifications "$BOLA_TOKEN"
expect "Someone going is notified about the update" 200 \
  "any(.items[]; .type == \"EVENT_UPDATE\" and .target.id == \"$MEETUP_ID\" and .body == \"We moved to Hall B\")"
call DELETE "/events/$MEETUP_ID/rsvp" "$BOLA_TOKEN"
expect "The member cancels their RSVP" 200 '.status.type == "CANCELLED"'
call GET "/events/$MEETUP_ID/updates" "$BOLA_TOKEN"
expect "GET a meetup's updates after cancelling is empty" 200 '.items == []'

session() {
  jq -nc --arg title "$1" --argjson from "$2" --argjson to "$3" --arg start "$MEETUP_START" '($start | fromdate) as $start | {
    title: $title, description: "A session made by the smoke test.", format: "TALK", room: "Hall A",
    startsAt: ($start + $from * 60 | todate), endsAt: ($start + $to * 60 | todate), speakers: [{name: "Smoke Speaker"}]
  }'
}
call GET "/organiser/events/$MEETUP_ID" "$TOKEN"
MEETUP_START="$(jq -r .startsAt <<<"$BODY")"
call POST "/organiser/events/$MEETUP_ID/sessions" "$BOLA_TOKEN" "$(session "Not mine" 0 30)"
expect "POST a session as a member is forbidden" 403 '.code == "FORBIDDEN"'
call POST "/organiser/events/$MEETUP_ID/sessions" "$TOKEN" "$(session "Smoke opening" 0 30)" "session-$SUFFIX"
expect "POST a session adds it with its speaker" 201 \
  '(.items | length) == 1 and .items[0].title == "Smoke opening" and .items[0].speakers[0].name == "Smoke Speaker"'
OPENING_ID="$(jq -r '.items[0].id' <<<"$BODY")"
call POST "/organiser/events/$MEETUP_ID/sessions" "$TOKEN" "$(session "Smoke opening" 0 30)" "session-$SUFFIX"
expect "POST the same session again with the same key adds no second one" 201 '(.items | length) == 1'
call POST "/organiser/events/$MEETUP_ID/sessions" "$TOKEN" "$(session "Smoke clash" 20 50)"
expect "POST an overlapping session is refused" 422 '.field == "overlap" and (.message | test("Smoke opening"))'
call POST "/organiser/events/$MEETUP_ID/sessions" "$TOKEN" "$(session "Smoke closing" 40 50)"
expect "POST a second session lists both in order" 201 '[.items[].title] == ["Smoke opening", "Smoke closing"]'
CLOSING_ID="$(jq -r '.items[1].id' <<<"$BODY")"
call POST "/organiser/events/$MEETUP_ID/sessions/$CLOSING_ID/place" "$TOKEN" "{\"before\": \"$OPENING_ID\"}"
expect "POST …/place swaps two sessions" 200 '[.items[].title] == ["Smoke closing", "Smoke opening"]'
call POST "/organiser/events/$MEETUP_ID/sessions/$CLOSING_ID/place" "$TOKEN" '{}'
expect "POST …/place needs the other session" 422 '.field == "before"'
call PUT "/organiser/events/$MEETUP_ID/sessions/$OPENING_ID" "$TOKEN" \
  "$(session "Smoke opening" 60 90 | jq -c --arg id "$BOLA_ID" '.speakers = [{memberId: $id}]')"
expect "PUT a session with a member as its speaker" 200 "any(.items[]; .speakers[0].memberId == \"$BOLA_ID\")"
call PUT "/me/saved-sessions/$OPENING_ID" "$TOKEN"
call PUT "/me/saved-sessions/$OPENING_ID" "$BOLA_TOKEN"
call GET "/sessions/$OPENING_ID/saves" "$BOLA_TOKEN"
expect "GET a session's saves as its speaker counts everyone else's" 200 '. == {"count": 1}'
call DELETE "/me/saved-sessions/$OPENING_ID" "$TOKEN"
call DELETE "/me/saved-sessions/$OPENING_ID" "$BOLA_TOKEN"
call PUT "/organiser/events/$MEETUP_ID/sessions/$OPENING_ID" "$TOKEN" "$(session "Smoke keynote" 60 90)"
expect "PUT a session changes it" 200 'any(.items[]; .title == "Smoke keynote")'
call GET "/events/$MEETUP_ID/sessions" ""
expect "Everyone sees the programme" 200 '[.items[].title] == ["Smoke closing", "Smoke keynote"]'
call DELETE "/organiser/events/$MEETUP_ID/sessions/$CLOSING_ID" "$TOKEN"
expect "DELETE a session removes it" 200 '[.items[].title] == ["Smoke keynote"]'
call GET "/organiser/events/$MEETUP_ID/sessions" "$TOKEN"
expect "GET the programme as its organiser lists it" 200 '(.items | length) == 1'
call POST "/organiser/events/$MEETUP_ID/breaks" "$TOKEN" '{"title": "Smoke tea", "minutes": 5.5}'
expect "POST a break needs whole minutes" 422 '.field == "minutes"'
call POST "/organiser/events/$MEETUP_ID/breaks" "$BOLA_TOKEN" '{"title": "Smoke tea", "minutes": 10}'
expect "POST a break as a member is forbidden" 403 '.code == "FORBIDDEN"'
call POST "/organiser/events/$MEETUP_ID/breaks" "$TOKEN" "{\"title\": \"Smoke tea\", \"minutes\": 10, \"after\": \"$OPENING_ID\"}" "break-$SUFFIX"
expect "POST a break adds it after a session" 201 '[.items[].format] == ["TALK", "BREAK"] and .items[1].startsAt == .items[0].endsAt'
BREAK_ID="$(jq -r '.items[1].id' <<<"$BODY")"
call POST "/organiser/events/$MEETUP_ID/breaks" "$TOKEN" "{\"title\": \"Smoke tea\", \"minutes\": 10, \"after\": \"$OPENING_ID\"}" "break-$SUFFIX"
expect "POST the same break again with the same key adds no second one" 201 '(.items | length) == 2'
call PUT "/organiser/events/$MEETUP_ID/breaks/$BREAK_ID" "$TOKEN" '{"title": "Smoke lunch", "minutes": 15}'
expect "PUT a break changes its name and length" 200 \
  '.items[1] | .title == "Smoke lunch" and (.endsAt | sub("\\.[0-9]+"; "") | sub("\\+00:00"; "Z") | fromdate) - (.startsAt | sub("\\.[0-9]+"; "") | sub("\\+00:00"; "Z") | fromdate) == 900'
times_change() {
  jq -c --arg id "$OPENING_ID" --argjson preview "$1" '.items[] | select(.id == $id) | {
    startsAt, endsAt: ((.endsAt | fromdate) + 600 | todate), previousStartsAt: .startsAt, previousEndsAt: .endsAt, preview: $preview
  }' <<<"$AGENDA"
}
AGENDA="$BODY"
call PUT "/organiser/events/$MEETUP_ID/sessions/$OPENING_ID/times" "$BOLA_TOKEN" "$(times_change false)"
expect "PUT new times as a member is forbidden" 403 '.code == "FORBIDDEN"'
call PUT "/organiser/events/$MEETUP_ID/sessions/$OPENING_ID/times" "$TOKEN" '{"startsAt": "soon"}'
expect "PUT new times needs real times" 422 '.code == "VALIDATION_FAILED"'
call PUT "/organiser/events/$MEETUP_ID/sessions/$OPENING_ID/times" "$TOKEN" "$(times_change true)"
expect "PUT new times as a preview shows them" 200 ".items[0].endsAt == .items[1].startsAt and .items[0].endsAt != ($AGENDA | .items[0].endsAt)"
call GET "/organiser/events/$MEETUP_ID/sessions" "$TOKEN"
expect "A preview changes nothing" 200 ". == $AGENDA"
call PUT "/organiser/events/$MEETUP_ID/sessions/$OPENING_ID/times" "$TOKEN" "$(times_change false)"
expect "PUT new times moves what comes later" 200 ".items[1].startsAt == .items[0].endsAt and .items[0].endsAt != ($AGENDA | .items[0].endsAt)"
call PUT "/organiser/events/$MEETUP_ID/sessions/$OPENING_ID/times" "$TOKEN" "$(times_change false)"
expect "PUT new times again from old ones is a conflict" 409 '.code == "CONFLICT"'
call DELETE "/organiser/events/$MEETUP_ID/breaks/$BREAK_ID" "$TOKEN"
expect "DELETE a break removes it" 200 '[.items[].title] == ["Smoke keynote"]'
call DELETE "/organiser/events/$MEETUP_ID/sessions/$OPENING_ID" "$TOKEN"
expect "DELETE the last session leaves an empty programme" 200 '.items == []'

COPY="$(jq -nc --arg id "$MEETUP_ID" '{title: "Smoke copy", copiedFromEventId: $id}')"
call POST /organiser/events "$TOKEN" "$(meetup "$COPY")"
expect "POST a copy starts a draft with its own poster" 201 \
  ".status == \"DRAFT\" and (.coverImageUrl | test(\"event-posters\")) and .coverImageUrl != \"$POSTER\""
COPY_ID="$(jq -r .id <<<"$BODY")"
COPY_POSTER="$(jq -r .coverImageUrl <<<"$BODY")"
call DELETE "/organiser/events/$COPY_ID/poster" "$TOKEN"
expect "DELETE …/poster removes it" 200 '.coverImageUrl == null'
expect_photo "The copy's poster is gone" "$COPY_POSTER" 400
expect_photo "The original's poster stays" "$POSTER?again" 200

call POST "/events/$MEETUP_ID/rsvp" "$BOLA_TOKEN"
expect "POST an RSVP to the new meetup" 200 '.status.type == "GOING"'
call GET "/events/$MEETUP_ID" "$BOLA_TOKEN"
expect "GET the meetup shows its Wi-Fi to someone going" 200 '.location.venue.wifi == {network: "Smoke guest", password: "today"}'
call GET "/me/notifications" "$TOKEN"
expect "GET /me/notifications tells the organiser about the RSVP" 200 \
  "[.items[] | select(.type == \"RSVP_RECEIVED\" and .target.id == \"$MEETUP_ID\")] | length == 1 and (.[0].body | startswith(\"1 person RSVP'd to\"))"
call GET "/me/notifications" "$BOLA_TOKEN"
expect "GET /me/notifications doesn't tell the member who RSVP'd" 200 '[.items[] | select(.type == "RSVP_RECEIVED")] == []'
call GET "/chapters/chp_nairobi/events?limit=100" "$BOLA_TOKEN"
expect "GET chapter events shows the Wi-Fi only for the ones they're going to" 200 \
  "[.items[] | select(.location.venue.wifi != null) | .id] == [\"$MEETUP_ID\"]"

call GET "/events/$MEETUP_ID/ticket" ""
expect "GET a ticket without a token is unauthorised" 401 '.code == "UNAUTHORIZED"'
call GET "/events/$MEETUP_ID/ticket" "$GUEST_TOKEN"
expect "GET a ticket as a guest is unauthorised" 401 '.code == "UNAUTHORIZED"'
call GET /events/evt_nope/ticket "$BOLA_TOKEN"
expect "GET a ticket for an unknown event is not found" 404 '.code == "NOT_FOUND"'
call GET "/events/$MEETUP_ID/ticket" "$BOLA_TOKEN"
expect "GET a ticket after an RSVP" 200 \
  ".eventId == \"$MEETUP_ID\" and .entryType == \"GENERAL\" and .hall == null and .floor == null and .checkedInAt == null and (.shortCode | test(\"^[A-Z0-9]{6}$\")) and (.shortCode as \$code | .qrPayload | endswith(\"-\" + \$code))"
TICKET_QR="$(jq -c '{type: "QR_PAYLOAD", value: .qrPayload}' <<<"$BODY")"
TICKET_CODE="$(jq -c '{type: "SHORT_CODE", value: .shortCode}' <<<"$BODY")"
call GET "/events/$MEETUP_ID/ticket" "$TOKEN"
expect "GET a ticket as an organiser needs no RSVP" 200 '.entryType == "ORGANISER"'
DOOR="/events/$MEETUP_ID/check-ins"
call POST "$DOOR" "" "$TICKET_QR"
expect "POST a check-in without a token is unauthorised" 401 '.code == "UNAUTHORIZED"'
call POST "$DOOR" "$BOLA_TOKEN" "$TICKET_QR"
expect "POST a check-in as a member is forbidden" 403 '.code == "FORBIDDEN"'
call GET "/events/$MEETUP_ID/check-in-summary" "$BOLA_TOKEN"
expect "GET the check-in summary as a member is forbidden" 403 '.code == "FORBIDDEN"'
call GET "$DOOR/recent" "$BOLA_TOKEN"
expect "GET recent check-ins as a member is forbidden" 403 '.code == "FORBIDDEN"'
call POST "$DOOR/undo" "$BOLA_TOKEN"
expect "POST an undo as a member is forbidden" 403 '.code == "FORBIDDEN"'
call POST /events/evt_nope/check-ins "$TOKEN" "$TICKET_QR"
expect "POST a check-in to an unknown event is not found" 404 '.code == "NOT_FOUND"'
call POST "$DOOR" "$TOKEN" '{"type": "QR_PAYLOAD", "value": "https://example.com"}'
expect "POST a check-in with another QR code is rejected" 422 '.code == "VALIDATION_FAILED"'
call POST "$DOOR" "$TOKEN" '{"type": "SHORT_CODE", "value": "000000"}'
expect "POST a check-in with an unknown code is not on the list" 200 '. == {"type": "NOT_ON_LIST", "scannedCode": "000000"}'
call POST "$DOOR/undo" "$TOKEN"
expect "POST an undo with nothing to undo is a conflict" 409 '.code == "CONFLICT"'
call POST "$DOOR" "$TOKEN" "$TICKET_QR" "door-$SUFFIX"
expect "POST a check-in with the QR code" 200 '.type == "CHECKED_IN" and .entryType == "GENERAL" and (.attendeeName | length) > 0 and (.at | endswith("Z"))'
CHECKED_IN="$BODY"
call GET "/events/$MEETUP_ID/ticket" "$BOLA_TOKEN"
expect "GET the ticket says when they were checked in" 200 ".checkedInAt == ($CHECKED_IN | .at)"
call POST "$DOOR" "$TOKEN" "$TICKET_CODE" "door-$SUFFIX"
expect "POST the check-in again with the same key gives the first answer" 200 ". == $CHECKED_IN"
call POST "$DOOR" "$TOKEN" "$TICKET_CODE"
expect "POST a second check-in says they are already in" 200 '.type == "ALREADY_CHECKED_IN" and (.firstCheckedInAt | endswith("Z"))'
call GET "/events/$MEETUP_ID/check-in-summary" "$TOKEN"
expect "GET the check-in summary counts them once" 200 ". == {\"eventId\": \"$MEETUP_ID\", \"checkedIn\": 1, \"capacity\": 50}"
call GET "$DOOR/recent?limit=1" "$TOKEN"
expect "GET recent check-ins lists them" 200 ".items == [$CHECKED_IN] and .nextCursor == null"
call GET "$DOOR/recent?limit=101" "$TOKEN"
expect "GET recent check-ins with a limit over 100 is rejected" 422 '.field == "limit"'
call POST "$DOOR/undo" "$TOKEN" "" "undo-$SUFFIX"
expect "POST an undo returns the check-in it undid" 200 ". == $CHECKED_IN"
call POST "$DOOR/undo" "$TOKEN" "" "undo-$SUFFIX"
expect "POST the undo again with the same key gives the first answer" 200 ". == $CHECKED_IN"
call GET "/events/$MEETUP_ID/check-in-summary" "$TOKEN"
expect "GET the check-in summary after the undo" 200 '.checkedIn == 0'

call GET "/events/$MEETUP_ID/rating" "$GUEST_TOKEN"
expect "GET my rating as a guest is unauthorised" 401 '.code == "UNAUTHORIZED"'
call GET "/events/$MEETUP_ID/rating" "$BOLA_TOKEN"
expect "GET my rating before the meetup ends" 200 '.canRate == false and .rating == null and .sessions == []'
call PUT "/events/$MEETUP_ID/rating" "$BOLA_TOKEN" '{"stars": 5}'
expect "PUT a rating before the meetup ends is a conflict" 409 '.code == "CONFLICT"'
call GET "/events/$MEETUP_ID" ""
MEETUP_TIMES="$(jq -c '{starts_at: .startsAt, ends_at: .endsAt, doors_open_at: .doorsOpenAt}' <<<"$BODY")"
RATED_SESSION="ses_smoke_$SUFFIX"
curl -sf -o /dev/null -X PATCH "$API_URL/rest/v1/events?id=eq.$MEETUP_ID" "${ADMIN[@]}" \
  -d '{"starts_at": "'"$(date -u -v-3H +%FT%TZ 2>/dev/null || date -u -d '3 hours ago' +%FT%TZ)"'", "doors_open_at": "'"$(date -u -v-3H +%FT%TZ 2>/dev/null || date -u -d '3 hours ago' +%FT%TZ)"'", "ends_at": "'"$(date -u -v-1H +%FT%TZ 2>/dev/null || date -u -d '1 hour ago' +%FT%TZ)"'"}'
curl -sf -o /dev/null -X POST "$API_URL/rest/v1/sessions" "${ADMIN[@]}" \
  -d "{\"id\": \"$RATED_SESSION\", \"event_id\": \"$MEETUP_ID\", \"title\": \"Smoke talk\", \"description\": \"A talk.\", \"format\": \"TALK\", \"starts_at\": \"2026-01-01T10:00:00Z\", \"ends_at\": \"2026-01-01T10:30:00Z\"}"
call PUT "/organiser/events/$MEETUP_ID/on-now" "$TOKEN" "{\"sessionId\": \"$RATED_SESSION\"}"
expect "PUT what's on now once the meetup has ended is a conflict" 409 '.code == "CONFLICT"'
admin_event_times() {
  curl -sf -o /dev/null -X PATCH "$API_URL/rest/v1/events?id=eq.$MEETUP_ID" "${ADMIN[@]}" -d "$(jq -nc --argjson hours "$1" '{ends_at: (now + $hours * 3600 | todate)}')"
}
admin_event_times 2
call PUT "/organiser/events/$MEETUP_ID/on-now" "$BOLA_TOKEN" "{\"sessionId\": \"$RATED_SESSION\"}"
expect "PUT what's on now as a member is forbidden" 403 '.code == "FORBIDDEN"'
call PUT "/organiser/events/$MEETUP_ID/on-now" "$TOKEN" '{}'
expect "PUT what's on now needs a session" 422 '.field == "sessionId"'
call PUT "/organiser/events/$MEETUP_ID/on-now" "$TOKEN" "{\"sessionId\": \"$RATED_SESSION\", \"moveTimes\": true, \"preview\": true}"
expect "PUT what's on now as a preview shows the new times" 200 ".items[0].id == \"$RATED_SESSION\" and (now - (.items[0].startsAt | fromdate) | . >= 0 and . < 120)"
call PUT "/organiser/events/$MEETUP_ID/on-now" "$TOKEN" "{\"sessionId\": \"$RATED_SESSION\"}"
expect "PUT what's on now starts it" 200 '[.items[] | select(.stage == "LIVE") | .title] == ["Smoke talk"]'
call GET "/sessions/$RATED_SESSION" ""
expect "Everyone sees the session on now" 200 '.stage == "LIVE"'
call POST "/organiser/events/$MEETUP_ID/on-now/alert" "$BOLA_TOKEN" '{"alertId": "left:1:ses_1", "addMinutes": 5}'
expect "POST an answer to a time alert as a member is forbidden" 403 '.code == "FORBIDDEN"'
call POST "/organiser/events/$MEETUP_ID/on-now/alert" "$TOKEN" '{}'
expect "POST an answer needs its alert" 422 '.field == "alertId"'
call POST "/organiser/events/$MEETUP_ID/on-now/alert" "$TOKEN" '{"alertId": "left:1:ses_1", "addMinutes": 5}'
expect "POST an answer to an alert that is settled is a conflict" 409 '.code == "CONFLICT"'
call DELETE "/organiser/events/$MEETUP_ID/on-now" "$TOKEN"
expect "DELETE what's on now goes back to the planned times" 200 'all(.items[]; .stage == null)'
admin_event_times -1
call PUT "/events/$MEETUP_ID/rating" "$BOLA_TOKEN" '{"stars": 6}'
expect "PUT a rating of six stars is rejected" 422 '.field == "stars"'
call PUT "/events/$MEETUP_ID/rating" "$BOLA_TOKEN" '{"stars": 4, "comment": " More chairs "}'
expect "PUT a rating once it has ended" 200 '.canRate == true and .rating == {"stars": 4, "comment": "More chairs", "firstMeetup": null}'
call PUT "/events/$MEETUP_ID/rating" "$TOKEN" '{"stars": 5}'
expect "PUT a rating as the meetup's organiser is forbidden" 403 '.code == "FORBIDDEN"'
call PUT "/events/$MEETUP_ID/rating" "$BOLA_TOKEN" '{"firstMeetup": "yes"}'
expect "PUT a first meetup answer that isn't true or false is rejected" 422 '.field == "firstMeetup"'
call PUT "/events/$MEETUP_ID/rating" "$BOLA_TOKEN" "{\"firstMeetup\": true, \"sessions\": [{\"sessionId\": \"$RATED_SESSION\", \"stars\": 5, \"comment\": \"Great\"}]}"
expect "PUT a talk's rating with the meetup's" 200 '.rating.firstMeetup == true and .sessions[0].title == "Smoke talk" and .sessions[0].speakerNames == [] and .sessions[0].rating == {"stars": 5, "comment": "Great"}'
call PUT "/events/$MEETUP_ID/rating" "$BOLA_TOKEN" '{"sessions": [{"sessionId": "ses_nope", "stars": 5}]}'
expect "PUT a rating on an unknown talk is not found" 404 '.code == "NOT_FOUND"'
call PUT "/events/$MEETUP_ID/rating" "$BOLA_TOKEN" '{"sessions": [{"sessionId": "ses_nope"}]}'
expect "PUT a talk without stars is rejected" 422 '.field == "stars"'
call GET /me/meetup-to-rate "$BOLA_TOKEN"
expect "GET the meetup to rate once it is rated" 200 '.meetup.eventId != "'"$MEETUP_ID"'"'
call GET "/events/$MEETUP_ID/feedback" "$BOLA_TOKEN"
expect "GET the feedback as an attendee is forbidden" 403 '.code == "FORBIDDEN"'
call GET "/events/$MEETUP_ID/feedback" "$TOKEN"
expect "GET the feedback before five ratings holds it back" 200 '.ready == false and .average == null and .ratingCount == null and .comments == []'
call GET "/sessions/$RATED_SESSION/feedback" "$TOKEN"
expect "GET a talk's feedback as the organiser" 200 '.ready == false'
call PUT "/sessions/$RATED_SESSION/feedback/comments/nope" "$TOKEN" '{"status": "APPROVED"}'
expect "PUT a status on an unknown comment is not found" 404 '.code == "NOT_FOUND"'
call PUT "/events/$MEETUP_ID/rating" "$BOLA_TOKEN" '{}'
expect "PUT an empty form takes the ratings back" 200 '.rating == null and .sessions[0].rating == null'
call GET /me/meetup-to-rate "$BOLA_TOKEN"
expect "GET the meetup to rate" 200 '.meetup.eventId == "'"$MEETUP_ID"'" and .meetup.canRate'
call GET /me/meetup-to-rate "$TOKEN"
expect "GET the meetup to rate leaves out one you organise" 200 '.meetup.eventId != "'"$MEETUP_ID"'"'
curl -sf -o /dev/null -X PATCH "$API_URL/rest/v1/events?id=eq.$MEETUP_ID" "${ADMIN[@]}" -d "$MEETUP_TIMES"
call DELETE "/organiser/events/$MEETUP_ID" "$TOKEN"
expect "DELETE a meetup people have RSVP'd to is a conflict" 409 '.code == "CONFLICT"'
call POST "/organiser/events/$MEETUP_ID/cancel" "$TOKEN"
expect "POST …/cancel cancels it" 200 '.status == "CANCELLED"'
calendar_has "The calendar marks it as cancelled" "SUMMARY:Cancelled: Smoke meetup" true
call DELETE "/events/$MEETUP_ID/rsvp" "$BOLA_TOKEN"
call DELETE "/organiser/events/$MEETUP_ID" "$TOKEN"
expect "DELETE a meetup nobody is going to removes it" 204 '. == null'
expect_photo "Its poster is gone" "$POSTER?gone" 400
call DELETE "/organiser/events/$COPY_ID" "$TOKEN"
expect "DELETE the draft copy" 204 '. == null'
call GET "/organiser/events/$COPY_ID" "$TOKEN"
expect "GET a removed meetup is not found" 404 '.code == "NOT_FOUND"'
rm -f "$PHOTO_FILE"

call DELETE /me ""
expect "DELETE /me without a token is unauthorised" 401 '.code == "UNAUTHORIZED"'
call DELETE /me "$GUEST_TOKEN"
expect "DELETE /me as a guest is unauthorised" 401 '.code == "UNAUTHORIZED"'
call DELETE /me "$TOKEN"
expect "DELETE /me deletes the account" 204 '. == null'
call GET /me "$TOKEN"
expect "GET /me after deleting the account is unauthorised" 401 '.code == "UNAUTHORIZED"'
expect_photo "Deleting the account deletes the photo" "$LAST_PHOTO" 400
call GET /events/evt_nairobi_next ""
expect "GET the event no longer counts the deleted member" 200 ".goingCount == $GOING_BEFORE"

echo "$PASSED passed, $FAILED failed"
[[ "$FAILED" == 0 ]]
