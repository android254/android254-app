package ke.kotlinke.android254.core.data.fixtures

/** An in-person `Event` with a venue and Wi-Fi, from the contract's Meetups → Models. */
internal const val IN_PERSON_EVENT_JSON = """
{
  "id": "evt_2701",
  "chapterId": "chp_nairobi",
  "title": "Android254 January meetup",
  "description": "Compose, coroutines and a lightning round.",
  "startsAt": "2027-01-22T15:00:00Z",
  "endsAt": "2027-01-22T18:00:00Z",
  "doorsOpenAt": "2027-01-22T14:00:00Z",
  "location": {
    "type": "IN_PERSON",
    "venue": {
      "id": "ven_01",
      "name": "Kasha Hub",
      "address": "Westlands, Nairobi",
      "directions": "Lifts on the left after security. Bring an ID.",
      "wifi": { "network": "Android254", "password": "compose2027" },
      "mapUrl": null
    }
  },
  "capacity": 120,
  "goingCount": 85,
  "sessionCount": 6,
  "status": "SCHEDULED",
  "sponsors": [
    {
      "sponsor": {
        "id": "spn_kasha",
        "name": "Kasha Health",
        "logoUrl": "https://cdn.example.com/kasha.png",
        "websiteUrl": null,
        "description": null
      },
      "role": "HOST"
    }
  ],
  "coverImageUrl": null
}
"""

/** A `Ticket` for [IN_PERSON_EVENT_JSON]'s event, from the contract's Attendance → Models. */
internal const val IN_PERSON_TICKET_JSON = """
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
