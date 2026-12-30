package ke.kotlinke.android254.core.network.fixtures

/** `Rsvp` with the `GOING` status. */
internal const val RSVP_GOING_JSON = """
{
  "eventId": "evt_2701",
  "status": { "type": "GOING" },
  "updatedAt": "2027-01-10T09:12:00Z"
}
"""

/** `Rsvp` with the `WAITLISTED` status and a position. */
internal const val RSVP_WAITLISTED_JSON = """
{
  "eventId": "evt_2701",
  "status": { "type": "WAITLISTED", "position": 3 },
  "updatedAt": "2027-01-10T09:12:00Z"
}
"""

/** `Rsvp` with the `NOT_RESPONDED` status. */
internal const val RSVP_NOT_RESPONDED_JSON = """
{
  "eventId": "evt_2701",
  "status": { "type": "NOT_RESPONDED" },
  "updatedAt": "2027-01-01T08:00:00Z"
}
"""

/** `Rsvp` with the `CANCELLED` status. */
internal const val RSVP_CANCELLED_JSON = """
{
  "eventId": "evt_2701",
  "status": { "type": "CANCELLED" },
  "updatedAt": "2027-01-11T10:00:00Z"
}
"""

/** `Ticket` from the contract's Attendance → Models. */
internal const val TICKET_JSON = """
{
  "id": "tkt_9981",
  "eventId": "evt_2701",
  "attendeeName": "Zawadi Otieno",
  "entryType": "GENERAL",
  "hall": "Hall A",
  "floor": "2",
  "qrPayload": "A254:tkt_9981:sig_3f9a",
  "shortCode": "AB12CD",
  "checkedInAt": "2027-01-23T06:41:00Z"
}
"""

/** `Ticket` for a venue with no hall or floor, so `hall` and `floor` are `null`. */
internal const val TICKET_NO_HALL_OR_FLOOR_JSON = """
{
  "id": "tkt_9982",
  "eventId": "evt_2702",
  "attendeeName": "Zawadi Otieno",
  "entryType": "GENERAL",
  "hall": null,
  "floor": null,
  "qrPayload": "A254:tkt_9982:sig_7c21",
  "shortCode": "ZX34QW"
}
"""

/** The error body for a `404` with `NOT_FOUND`. */
internal const val NOT_FOUND_JSON = """{"code":"NOT_FOUND","message":"No ticket for this event."}"""

/** `CheckInResult` with the `CHECKED_IN` case. */
internal const val CHECKED_IN_JSON = """
{ "type": "CHECKED_IN", "attendeeName": "Zawadi Otieno", "entryType": "GENERAL", "at": "2027-01-22T14:30:00Z" }
"""

/** `CheckInResult` with the `ALREADY_CHECKED_IN` case. */
internal const val ALREADY_CHECKED_IN_JSON = """
{ "type": "ALREADY_CHECKED_IN", "attendeeName": "Zawadi Otieno", "firstCheckedInAt": "2027-01-22T14:30:00Z" }
"""

/** `CheckInResult` with the `NOT_ON_LIST` case. */
internal const val NOT_ON_LIST_JSON = """{ "type": "NOT_ON_LIST", "scannedCode": "AB12CD" }"""

/** `CheckInSummary` from the contract's Attendance → Models. */
internal const val CHECK_IN_SUMMARY_JSON = """
{
  "eventId": "evt_2701",
  "checkedIn": 62,
  "capacity": 100
}
"""

/** `CheckInSummary` for an event with no limit, so `capacity` is `null`. */
internal const val CHECK_IN_SUMMARY_UNLIMITED_JSON = """
{
  "eventId": "evt_2702",
  "checkedIn": 12,
  "capacity": null
}
"""

/** A page of recent check-ins, one of each case, with a next cursor. */
internal const val CHECK_INS_RECENT_PAGE_JSON = """
{
  "items": [
    { "type": "CHECKED_IN", "attendeeName": "Zawadi Otieno", "entryType": "GENERAL", "at": "2027-01-22T14:30:00Z" },
    { "type": "ALREADY_CHECKED_IN", "attendeeName": "Amina Hassan", "firstCheckedInAt": "2027-01-22T14:01:00Z" },
    { "type": "NOT_ON_LIST", "scannedCode": "AB12CD" }
  ],
  "nextCursor": "cur_2"
}
"""

/** The error body for a `409` with `CONFLICT`. */
internal const val CONFLICT_JSON = """{"code":"CONFLICT","message":"Nothing to undo."}"""
