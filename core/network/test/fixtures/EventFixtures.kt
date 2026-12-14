package ke.kotlinke.android254.core.network.fixtures

/** `Venue` from the contract's Meetups → Models, with Wi-Fi details. */
internal const val VENUE_JSON = """
{
  "id": "ven_01",
  "name": "Kasha Hub",
  "address": "Westlands, Nairobi",
  "directions": "Lifts on the left after security. Bring an ID.",
  "wifi": { "network": "Android254", "password": "compose2027" },
  "mapUrl": null
}
"""

/** `Sponsor` from the contract's Meetups → Models. */
internal const val SPONSOR_JSON = """
{
  "id": "spn_kasha",
  "name": "Kasha Health",
  "logoUrl": "https://cdn.example.com/kasha.png",
  "websiteUrl": null,
  "description": null
}
"""

/** `Event` with an `IN_PERSON` location and a capacity. */
internal const val EVENT_IN_PERSON_JSON = """
{
  "id": "evt_2701",
  "chapterId": "chp_nairobi",
  "title": "Android254 January meetup",
  "description": "Compose, coroutines and a lightning round.",
  "startsAt": "2027-01-22T15:00:00Z",
  "endsAt": "2027-01-22T18:00:00Z",
  "doorsOpenAt": "2027-01-22T14:00:00Z",
  "location": { "type": "IN_PERSON", "venue": $VENUE_JSON },
  "capacity": 120,
  "goingCount": 85,
  "sessionCount": 6,
  "status": "SCHEDULED",
  "sponsors": [
    { "sponsor": $SPONSOR_JSON, "role": "HOST" }
  ],
  "coverImageUrl": null
}
"""

/** `Event` with an `ONLINE` location and no capacity limit. */
internal const val EVENT_ONLINE_JSON = """
{
  "id": "evt_2702",
  "chapterId": "chp_online",
  "title": "Online Kotlin hour",
  "description": "Flows in practice.",
  "startsAt": "2027-02-05T17:00:00Z",
  "endsAt": "2027-02-05T18:00:00Z",
  "doorsOpenAt": "2027-02-05T16:55:00Z",
  "location": { "type": "ONLINE", "joinUrl": "https://meet.example.com/android254" },
  "capacity": null,
  "goingCount": 12,
  "sessionCount": 1,
  "status": "CANCELLED",
  "sponsors": [],
  "coverImageUrl": "https://cdn.example.com/cover.png"
}
"""

/** A paged `Event` reply from `GET /v1/chapters/{chapterId}/events`, with a next cursor. */
internal const val EVENTS_PAGE_JSON = """
{
  "items": [ $EVENT_IN_PERSON_JSON ],
  "nextCursor": "cur_2"
}
"""

/** A paged `MemberSummary` reply from `GET /v1/events/{eventId}/attendees`, with a next cursor. */
internal const val ATTENDEES_PAGE_JSON = """
{
  "items": [
    { "id": "mem_01", "displayName": "Zawadi Otieno", "githubHandle": "zawadi", "avatarUrl": null }
  ],
  "nextCursor": "cur_2"
}
"""

/** `Speaker` from the contract's Meetups → Models. */
internal const val SPEAKER_JSON = """
{
  "id": "spk_01",
  "name": "Wanjiru Kamau",
  "headline": "Android lead",
  "company": "Safaricom",
  "avatarUrl": null,
  "bio": null,
  "memberId": "mem_07",
  "tag": "Google Developer Expert"
}
"""

/** `Session` with a sponsored live poll that is open, and the topics, takeaways and resources. */
internal const val SESSION_WITH_POLL_JSON = """
{
  "id": "ses_01",
  "eventId": "evt_2701",
  "title": "Compose state without tears",
  "description": "Where state lives and why.",
  "format": "TALK",
  "startsAt": "2027-01-22T15:20:00Z",
  "endsAt": "2027-01-22T15:45:00Z",
  "speakers": [ $SPEAKER_JSON ],
  "room": "Hall A",
  "poll": { "sponsor": $SPONSOR_JSON, "isOpen": true },
  "topics": [
    { "id": "top_compose", "name": "Compose", "category": "STACK", "description": "Declarative UI on Android." },
    { "id": "top_architecture", "name": "Architecture", "category": "ARCHITECTURE", "description": null }
  ],
  "takeaways": [
    { "title": "Where state should live", "description": "Hoist it to the lowest common ancestor." },
    { "title": "When to use remember", "description": null },
    { "title": "How to test state holders", "description": "Plain functions and a fake clock." }
  ],
  "resources": [
    { "kind": "SLIDES", "url": "https://slides.example.com/compose-state.pdf", "detail": "PDF · 14 MB" },
    { "kind": "DEMO_REPO", "url": "https://github.com/android254/compose-previews", "detail": "android254/compose-previews" },
    { "kind": "RECORDING", "url": null, "detail": null }
  ]
}
"""

/** `Session` with `poll: null`. */
internal const val SESSION_WITHOUT_POLL_JSON = """
{
  "id": "ses_02",
  "eventId": "evt_2701",
  "title": "Lunch",
  "description": "Food and networking.",
  "format": "BREAK",
  "startsAt": "2027-01-22T16:00:00Z",
  "endsAt": "2027-01-22T16:30:00Z",
  "speakers": [],
  "room": null,
  "poll": null
}
"""

/** A `{ "items": [ Session ] }` reply from `GET /v1/events/{eventId}/sessions`. */
internal const val SESSIONS_JSON = """
{
  "items": [ $SESSION_WITH_POLL_JSON, $SESSION_WITHOUT_POLL_JSON ]
}
"""
