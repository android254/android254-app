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

/** A paged `Member` reply from `GET /v1/members`, with a next cursor. */
internal const val MEMBERS_PAGE_JSON = """
{
  "items": [ $MEMBER_JSON ],
  "nextCursor": "cur_2"
}
"""
