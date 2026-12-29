package ke.kotlinke.android254.core.network.fixtures

/** A `TalkSubmission` draft with no level yet, from the contract's Talks and notifications → Models. */
internal const val TALK_SUBMISSION_DRAFT_JSON = """
{
  "id": "tsb_01",
  "title": "Compose state without tears",
  "format": "FULL_SESSION",
  "abstract": "A practical tour of state hoisting.",
  "outline": "Problem, three patterns, a demo.",
  "level": null,
  "topicIds": ["top_compose"],
  "priorSpeaking": "Two meetup talks in 2026.",
  "isFirstTimeSpeaker": false,
  "materialLinks": ["https://speakerdeck.com/example/compose-state"],
  "panelists": [],
  "ownRole": "PANELIST",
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
    { "member": $MEMBER_JSON, "role": "PANELIST", "expiresAt": "2027-01-17T09:00:00Z", "status": "PENDING" }
  ],
  "ownRole": "MODERATOR",
  "preferredMonth": "2027-03",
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

/** A `PanelInvite` reply from `POST /v1/me/talk-submissions/{id}/panelists`, with role `PANELIST` and status `PENDING`. */
internal const val PANEL_INVITE_JSON = """
{
  "member": $MEMBER_JSON,
  "role": "PANELIST",
  "expiresAt": "2027-01-17T09:00:00Z",
  "status": "PENDING"
}
"""

/**
 * A `PanelInvitation` from `GET /v1/me/panel-invites/{submissionId}`, from the contract's Talks and notifications →
 * Models. Nests `MemberSummary` values; the submitter is listed first.
 */
internal const val PANEL_INVITATION_JSON = """
{
  "submissionId": "tsb_02",
  "title": "Panels that don't run over",
  "format": "PANEL",
  "topicIds": ["top_compose"],
  "invitedBy": {
    "id": "mem_01",
    "displayName": "Amara Otieno",
    "githubHandle": "amara",
    "avatarUrl": null
  },
  "expiresAt": "2027-01-17T09:00:00Z",
  "myStatus": "PENDING",
  "myRole": "PANELIST",
  "speakers": [
    {
      "member": { "id": "mem_01", "displayName": "Amara Otieno", "githubHandle": "amara", "avatarUrl": null },
      "role": "MODERATOR",
      "status": "ACCEPTED"
    },
    {
      "member": { "id": "mem_07", "displayName": "Wanjiru Kamau", "githubHandle": "wanjiru", "avatarUrl": null },
      "role": "PANELIST",
      "status": "PENDING"
    }
  ]
}
"""

/** The `PanelInvitation` reply to `POST /v1/me/panel-invites/{submissionId}/response` with `accept: true`. */
internal const val PANEL_INVITATION_ACCEPTED_JSON = """
{
  "submissionId": "tsb_02",
  "title": "Panels that don't run over",
  "format": "PANEL",
  "topicIds": ["top_compose"],
  "invitedBy": {
    "id": "mem_01",
    "displayName": "Amara Otieno",
    "githubHandle": "amara",
    "avatarUrl": null
  },
  "expiresAt": "2027-01-17T09:00:00Z",
  "myStatus": "ACCEPTED",
  "myRole": "PANELIST",
  "speakers": [
    {
      "member": { "id": "mem_01", "displayName": "Amara Otieno", "githubHandle": "amara", "avatarUrl": null },
      "role": "MODERATOR",
      "status": "ACCEPTED"
    },
    {
      "member": { "id": "mem_07", "displayName": "Wanjiru Kamau", "githubHandle": "wanjiru", "avatarUrl": null },
      "role": "PANELIST",
      "status": "ACCEPTED"
    }
  ]
}
"""

/** The `CONFLICT` error body for an invitation response after it expired. */
internal const val PANEL_INVITE_EXPIRED_JSON = """{"code":"CONFLICT","message":"The invite has expired.","field":null}"""

/** The `CONFLICT` error body for a save or invite on a talk that is already submitted or invited. */
internal const val TALK_CONFLICT_JSON = """{"code":"CONFLICT","message":"Already submitted."}"""

/**
 * A page of `Notification`s from `GET /v1/me/notifications`, newest first, with a next cursor. Together the eight items
 * cover every `NotificationType` and every `NotificationTarget` case.
 */
internal const val NOTIFICATIONS_PAGE_JSON = """
{
  "items": [
    { "id": "not_08", "type": "GENERAL", "title": "Welcome", "body": "Thanks for joining Android254.", "createdAt": "2027-01-12T08:00:00Z", "isRead": true, "target": { "type": "NONE" } },
    { "id": "not_07", "type": "TALK_ACCEPTED", "title": "Your talk was accepted", "body": "Compose state without tears is on the 22 January agenda.", "createdAt": "2027-01-11T10:00:00Z", "isRead": false, "target": { "type": "TALK_SUBMISSION", "id": "tsb_01" } },
    { "id": "not_06", "type": "MEETUP_REMINDER", "title": "Meetup tomorrow", "body": "The Nairobi meetup starts at 18:00.", "createdAt": "2027-01-10T09:00:00Z", "isRead": false, "target": { "type": "EVENT", "id": "evt_2701" } },
    { "id": "not_05", "type": "MENTOR_ASSIGNED", "title": "Mentor assigned", "body": "Wanjiru Kamau will mentor you.", "createdAt": "2027-01-09T16:45:00Z", "isRead": false, "target": { "type": "MEMBER", "id": "mem_07" } },
    { "id": "not_04", "type": "RECORDING_AVAILABLE", "title": "Recording ready", "body": "The Compose session recording is online.", "createdAt": "2027-01-08T12:00:00Z", "isRead": true, "target": { "type": "SESSION", "eventId": "evt_2701", "sessionId": "ses_01" } },
    { "id": "not_03", "type": "TRENDING_TOPIC", "title": "Compose is trending", "body": "Compose is trending in Nairobi.", "createdAt": "2027-01-07T07:30:00Z", "isRead": false, "target": { "type": "TOPIC", "id": "top_compose" } },
    { "id": "not_02", "type": "WAITLIST_PROMOTED", "title": "You are going", "body": "A place opened up for you.", "createdAt": "2027-01-06T18:20:00Z", "isRead": true, "target": { "type": "EVENT", "id": "evt_2702" } },
    { "id": "not_01", "type": "GENERAL", "title": "New job", "body": "A role matching your topics was posted.", "createdAt": "2027-01-05T11:00:00Z", "isRead": false, "target": { "type": "JOB", "id": "job_12" } }
  ],
  "nextCursor": "cur_2"
}
"""
