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
  "shortCode": "AB12CD"
}
"""

/** The error body for a `404` with `NOT_FOUND`. */
internal const val NOT_FOUND_JSON = """{"code":"NOT_FOUND","message":"No ticket for this event."}"""
