package ke.kotlinke.android254.core.network.fixtures

/** A featured `Job` with a salary range, from the contract's Community → Models. */
internal const val JOB_JSON = """
{
  "id": "job_12",
  "title": "Android engineer",
  "company": "Kasha Health",
  "companyLogoUrl": null,
  "location": "Nairobi",
  "workMode": "HYBRID",
  "placement": { "type": "FEATURED", "sponsor": { "id": "spn_kasha", "name": "Kasha Health", "logoUrl": "https://cdn.example.com/kasha.png", "websiteUrl": null, "description": null } },
  "salaryRange": {
    "min": { "amountCents": 15000000, "currency": "KES" },
    "max": { "amountCents": 25000000, "currency": "KES" }
  },
  "status": "OPEN",
  "postedAt": "2027-01-05T08:00:00Z",
  "closesAt": null,
  "applyUrl": "https://kasha.example.com/careers/android",
  "description": "Build the Kasha patient app in Compose.",
  "topicIds": ["top_compose"],
  "employmentType": "FULL_TIME",
  "seniority": "SENIOR",
  "responsibilities": [
    { "title": "Own the Android app", "detail": "Ship the patient app in Compose." },
    { "title": "Review pull requests", "detail": null }
  ],
  "companyAbout": "Kasha Health builds software for clinics."
}
"""

/** A standard `Job` with no salary range, no logo and a closing time. */
internal const val JOB_STANDARD_JSON = """
{
  "id": "job_13",
  "title": "Data analyst",
  "company": "Tembo Labs",
  "companyLogoUrl": null,
  "location": "Remote",
  "workMode": "REMOTE",
  "placement": { "type": "STANDARD" },
  "salaryRange": null,
  "status": "CLOSED",
  "postedAt": "2027-01-02T09:30:00Z",
  "closesAt": "2027-01-30T17:00:00Z",
  "applyUrl": "https://tembo.example.com/careers/analyst",
  "description": "Model product usage.",
  "topicIds": [],
  "employmentType": "CONTRACT",
  "seniority": null,
  "responsibilities": [],
  "companyAbout": null
}
"""

/** A paged `Job` reply from `GET /v1/jobs`, with a next cursor. */
internal const val JOBS_PAGE_JSON = """
{
  "items": [ $JOB_JSON ],
  "nextCursor": "cur_2",
  "totalCount": 42
}
"""

/** The `GET /v1/me/saved-jobs` reply: job IDs only. */
internal const val SAVED_JOBS_JSON = """
{
  "items": [ "job_12" ]
}
"""

/** A `Connection` from the contract's Community → Models, with the full `Member`. */
internal const val CONNECTION_JSON = """
{
  "member": $MEMBER_JSON,
  "connectedAt": "2027-01-22T16:05:00Z"
}
"""

/** A paged `Connection` reply from `GET /v1/me/connections`, with a next cursor. */
internal const val CONNECTIONS_PAGE_JSON = """
{
  "items": [ $CONNECTION_JSON ],
  "nextCursor": "cur_2"
}
"""

/** A `ConnectionState` of `CONNECTED`. */
internal const val CONNECTION_STATE_CONNECTED_JSON = """
{ "type": "CONNECTED", "since": "2027-01-22T16:05:00Z" }
"""

/** A `ConnectionState` of `NOT_CONNECTED`. */
internal const val CONNECTION_STATE_NOT_CONNECTED_JSON = """
{ "type": "NOT_CONNECTED" }
"""

/** A `MemberFound` reply from `GET /v1/members/by-code`: the member `mem_01` and a `NOT_CONNECTED` state. */
internal const val MEMBER_FOUND_JSON = """
{
  "member": $MEMBER_JSON,
  "connection": { "type": "NOT_CONNECTED" }
}
"""

/** The `{ "qrPayload": ... }` reply of the connection code endpoints. */
internal const val CONNECTION_CODE_JSON = """
{ "qrPayload": "A254:mem_01:code_7c1e" }
"""

/** A `Network` from the contract's Community → Connections, with one link between two connections. */
internal const val NETWORK_JSON = """
{
  "connectionCount": 2,
  "sharedTopicCount": 5,
  "members": [
    {
      "member": { "id": "mem_07", "displayName": "Amina Yusuf", "githubHandle": "amina", "avatarUrl": null, "tags": [ { "id": "speaker", "label": "Speaker" } ] },
      "sharedTopics": 3
    },
    {
      "member": { "id": "mem_09", "displayName": "Brian Kiptoo", "githubHandle": "brian", "avatarUrl": "https://cdn.example.com/brian.png" },
      "sharedTopics": 2
    }
  ],
  "links": [ { "a": "mem_07", "b": "mem_09" } ]
}
"""

internal const val CONNECTION_REQUEST_JSON = """
{
  "member": {
    "id": "mem_11",
    "displayName": "Amina Otieno",
    "githubHandle": "amina",
    "avatarUrl": null,
    "headline": "Kotlin developer",
    "bio": null,
    "homeChapterId": "chp_nairobi",
    "followedChapterIds": ["chp_nairobi"],
    "topicIds": ["top_compose", "top_ktor"],
    "links": [],
    "openToWork": true,
    "joinedOn": "2026-08-14"
  },
  "note": "Saw your Ktor talk. Would love to compare notes.",
  "sentAt": "2027-01-20T09:30:00Z",
  "sharedTopics": ["Compose", "Ktor"]
}
"""

internal const val CONNECTION_REQUESTS_JSON = """
{
  "received": [ $CONNECTION_REQUEST_JSON ],
  "sentCount": 2
}
"""

internal const val CONNECTION_STATE_REQUEST_SENT_JSON = """
{ "type": "REQUEST_SENT", "sentAt": "2027-01-20T09:30:00Z" }
"""

internal const val CONNECTION_STATE_REQUEST_RECEIVED_JSON = """
{ "type": "REQUEST_RECEIVED", "request": $CONNECTION_REQUEST_JSON }
"""

internal const val CONNECTION_STATE_UNKNOWN_JSON = """
{ "type": "BLOCKED_BY_THEM", "since": "2027-01-22T16:05:00Z" }
"""
