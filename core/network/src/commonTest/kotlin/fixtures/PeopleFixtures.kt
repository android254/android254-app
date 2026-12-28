package ke.kotlinke.android254.core.network.fixtures

/** `Member` from the contract's People and topics → Models. */
internal const val MEMBER_JSON = """
{
  "id": "mem_01",
  "displayName": "Zawadi Otieno",
  "githubHandle": "zawadi",
  "avatarUrl": null,
  "headline": "Android engineer",
  "bio": null,
  "homeChapterId": "chp_nairobi",
  "followedChapterIds": ["chp_nairobi", "chp_online"],
  "topicIds": ["top_compose", "top_kmp"],
  "links": [
    { "type": "GITHUB", "url": "https://github.com/zawadi" }
  ],
  "openToWork": false,
  "joinedOn": "2026-03-14"
}
"""

/** A `Member` with server tags and `acceptsMentees`, from the contract's People and topics → Models. */
internal const val MEMBER_TAGGED_JSON = """
{
  "id": "mem_01",
  "displayName": "Zawadi Otieno",
  "githubHandle": "zawadi",
  "avatarUrl": null,
  "headline": "Android engineer",
  "bio": null,
  "homeChapterId": "chp_nairobi",
  "followedChapterIds": ["chp_nairobi", "chp_online"],
  "topicIds": ["top_compose", "top_kmp"],
  "links": [
    { "type": "GITHUB", "url": "https://github.com/zawadi" }
  ],
  "tags": [
    { "id": "mentor", "label": "Mentor" }
  ],
  "acceptsMentees": true,
  "openToWork": false,
  "joinedOn": "2026-03-14"
}
"""

internal const val MEMBER_ORGANISER_JSON = """
{
  "id": "mem_01",
  "displayName": "Zawadi Otieno",
  "githubHandle": "zawadi",
  "avatarUrl": null,
  "headline": "Android engineer",
  "bio": null,
  "homeChapterId": "chp_nairobi",
  "followedChapterIds": ["chp_nairobi", "chp_online"],
  "topicIds": ["top_compose", "top_kmp"],
  "links": [
    { "type": "GITHUB", "url": "https://github.com/zawadi" }
  ],
  "openToWork": false,
  "joinedOn": "2026-03-14",
  "isOrganiser": true
}
"""

/** A `{ "items": [ MemberTalk ] }` reply from `GET /v1/members/{id}/talks`. */
internal const val MEMBER_TALKS_JSON = """
{
  "items": [
    {
      "sessionId": "ses_01",
      "eventId": "evt_01",
      "title": "Compose in production",
      "eventTitle": "Nairobi meetup",
      "startsAt": "2027-01-23T10:00:00Z",
      "minutes": 30
    }
  ]
}
"""

/** The signed-in member after finishing onboarding, from `PUT /v1/me/onboarding`. */
internal const val ONBOARDED_MEMBER_JSON = """
{
  "id": "mem_01",
  "displayName": "Zawadi Otieno",
  "githubHandle": "zawadi",
  "avatarUrl": null,
  "headline": "Android engineer",
  "bio": null,
  "homeChapterId": "chp_nairobi",
  "followedChapterIds": ["chp_nairobi", "chp_online"],
  "topicIds": ["top_compose", "top_kmp"],
  "links": [
    { "type": "GITHUB", "url": "https://github.com/zawadi" }
  ],
  "openToWork": false,
  "joinedOn": "2026-03-14",
  "onboardingCompletedAt": "2026-11-22T08:40:00.123Z"
}
"""

/** A paged `Member` reply from `GET /v1/members`, with a next cursor. */
internal const val MEMBERS_PAGE_JSON = """
{
  "items": [ $MEMBER_JSON ],
  "nextCursor": "cur_2"
}
"""

/** `Chapter` from the contract's People and topics → Models. */
internal const val CHAPTER_JSON = """
{
  "id": "chp_nairobi",
  "name": "Nairobi",
  "city": "Nairobi",
  "kind": "CITY",
  "memberCount": 1240
}
"""

/** A `{ "items": [ Chapter ] }` reply from `GET /v1/chapters`. */
internal const val CHAPTERS_JSON = """
{
  "items": [ $CHAPTER_JSON ]
}
"""

/** `Topic` from the contract's People and topics → Models. */
internal const val TOPIC_JSON =
    """{ "id": "top_compose", "name": "Jetpack Compose", "category": "STACK", "description": "Declarative UI for Android" }"""

/** A `{ "items": [ Topic ] }` reply from `GET /v1/topics` or `GET /v1/me/topics`. */
internal const val TOPICS_JSON = """
{
  "items": [ $TOPIC_JSON ]
}
"""

/** A `{ "items": [ TrendingTopic ] }` reply from `GET /v1/chapters/{chapterId}/trending-topics`. */
internal const val TRENDING_TOPICS_JSON = """
{
  "items": [ { "topic": $TOPIC_JSON, "count": 42 } ]
}
"""
