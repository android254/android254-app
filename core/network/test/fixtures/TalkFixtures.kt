package ke.kotlinke.android254.core.network.fixtures

/** A `TalkSubmission` draft with no level yet, from the contract's Talks and notifications → Models. */
internal const val TALK_SUBMISSION_DRAFT_JSON = """
{
  "id": "tsb_01",
  "title": "Compose state without tears",
  "format": "TALK",
  "abstract": "A practical tour of state hoisting.",
  "outline": "Problem, three patterns, a demo.",
  "level": null,
  "topicIds": ["top_compose"],
  "priorSpeaking": "Two meetup talks in 2026.",
  "isFirstTimeSpeaker": false,
  "materialLinks": ["https://speakerdeck.com/example/compose-state"],
  "panelists": [],
  "status": { "type": "DRAFT", "lastSavedAt": "2027-01-10T09:00:00Z" }
}
"""

/** A submitted panel with one pending invite, which nests the full `Member`. */
internal const val TALK_SUBMISSION_PANEL_SUBMITTED_JSON = """
{
  "id": "tsb_02",
  "title": "Panel: Android at scale",
  "format": "PANEL",
  "abstract": "Four engineers on shipping large apps.",
  "outline": "Introductions, questions, audience Q&A.",
  "level": "ADVANCED",
  "topicIds": ["top_compose", "top_kmp"],
  "priorSpeaking": "Panels at two conferences.",
  "isFirstTimeSpeaker": false,
  "materialLinks": [],
  "panelists": [
    { "member": $MEMBER_JSON, "status": "PENDING" }
  ],
  "status": { "type": "SUBMITTED", "at": "2027-01-11T12:30:00Z" }
}
"""

/** A paged `TalkSubmission` reply from `GET /v1/me/talk-submissions`, with a next cursor. */
internal const val TALK_SUBMISSIONS_PAGE_JSON = """
{
  "items": [ $TALK_SUBMISSION_DRAFT_JSON ],
  "nextCursor": "cur_2"
}
"""

/** A `PanelInvite` reply from `POST /v1/me/talk-submissions/{id}/panelists`, with status `PENDING`. */
internal const val PANEL_INVITE_JSON = """
{
  "member": $MEMBER_JSON,
  "status": "PENDING"
}
"""

/** The `CONFLICT` error body for a save or invite on a talk that is already submitted or invited. */
internal const val TALK_CONFLICT_JSON = """{"code":"CONFLICT","message":"Already submitted."}"""
