package ke.kotlinke.android254.core.network.organiser

import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.request.HttpRequestData
import io.ktor.http.HttpStatusCode
import io.ktor.http.content.OutgoingContent
import ke.kotlinke.android254.core.network.NetworkConfig
import ke.kotlinke.android254.core.network.auth.InMemoryTokenStore
import ke.kotlinke.android254.core.network.auth.RefreshSessionImpl
import ke.kotlinke.android254.core.network.client.AuthClientImpl
import ke.kotlinke.android254.core.network.client.BackendClient
import ke.kotlinke.android254.core.network.client.BackendClientImpl
import ke.kotlinke.android254.core.network.client.HttpClientBuilderImpl
import ke.kotlinke.android254.core.network.common.ItemsDto
import ke.kotlinke.android254.core.network.events.EventLocationDto
import ke.kotlinke.android254.core.network.events.SessionDto
import ke.kotlinke.android254.core.network.events.SessionFormat
import ke.kotlinke.android254.core.network.events.VenueDto
import ke.kotlinke.android254.core.network.organiser.models.AgendaTimesDto
import ke.kotlinke.android254.core.network.organiser.models.BreakFormDto
import ke.kotlinke.android254.core.network.organiser.models.EventFormDto
import ke.kotlinke.android254.core.network.organiser.models.ManagedEventDto
import ke.kotlinke.android254.core.network.organiser.models.ManagedEventStatusDto
import ke.kotlinke.android254.core.network.organiser.models.NewVenueDto
import ke.kotlinke.android254.core.network.organiser.models.SessionFormDto
import ke.kotlinke.android254.core.network.organiser.models.SessionPlaceDto
import ke.kotlinke.android254.core.network.organiser.models.SessionSpeakerDto
import ke.kotlinke.android254.core.network.organiser.models.SessionTimesDto
import ke.kotlinke.android254.core.network.organiser.models.TimesFormDto
import ke.kotlinke.android254.core.network.people.MemberSummaryDto
import ke.kotlinke.android254.core.network.people.TopicDto
import ke.kotlinke.android254.core.network.result.NetworkError
import ke.kotlinke.android254.core.network.result.NetworkResult
import ke.kotlinke.android254.core.network.support.respondJson
import ke.kotlinke.android254.core.network.support.testSupabaseConfig
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Instant

class OrganiserContractTest {
    private val sent = mutableListOf<HttpRequestData>()

    private val savedJson =
        """
        {
          "id": "evt_1", "chapterId": "nairobi", "title": "March meetup", "description": "Talks on testing.",
          "startsAt": "2027-03-20T06:00:00Z", "endsAt": "2027-03-20T09:00:00Z", "doorsOpenAt": "2027-03-20T05:30:00Z",
          "location": {"type": "IN_PERSON", "venue": {"id": "ven_1", "name": "Hub", "address": "Westlands", "directions": null, "wifi": null, "mapUrl": null}},
          "capacity": 80, "goingCount": 0, "sessionCount": 0, "status": "DRAFT", "sponsors": [], "coverImageUrl": null,
          "topics": [{"id": "compose", "name": "Compose", "category": null, "description": null}],
          "organisers": [{"id": "mem_1", "displayName": "Njeri Mwangi", "githubHandle": "njeri", "avatarUrl": null}],
          "announcedAt": null
        }
        """.trimIndent()

    private val saved =
        ManagedEventDto(
            id = "evt_1",
            chapterId = "nairobi",
            title = "March meetup",
            description = "Talks on testing.",
            startsAt = Instant.parse("2027-03-20T06:00:00Z"),
            endsAt = Instant.parse("2027-03-20T09:00:00Z"),
            doorsOpenAt = Instant.parse("2027-03-20T05:30:00Z"),
            location = EventLocationDto.InPerson(VenueDto("ven_1", "Hub", "Westlands", directions = null, wifi = null, mapUrl = null)),
            capacity = 80,
            goingCount = 0,
            status = ManagedEventStatusDto.DRAFT,
            coverImageUrl = null,
            topics = listOf(TopicDto("compose", "Compose")),
            organisers = listOf(MemberSummaryDto("mem_1", "Njeri Mwangi", "njeri", avatarUrl = null)),
            announcedAt = null,
        )

    private val form =
        EventFormDto(
            title = "March meetup",
            description = "Talks on testing.",
            chapterId = "nairobi",
            startsAt = saved.startsAt,
            endsAt = saved.endsAt,
            doorsOpenAt = null,
            locationType = "IN_PERSON",
            venueId = null,
            newVenue = NewVenueDto("Hub", "Westlands", directions = null, mapUrl = null),
            joinUrl = null,
            capacity = 80,
            topicIds = listOf("compose"),
            organiserIds = listOf("mem_2"),
            copiedFromEventId = "evt_0",
        )

    @Test
    fun `GET organiser events gives the meetups the viewer runs`() =
        runTest {
            val reply = GetManagedEventsImpl(replying("""{"items":[$savedJson]}""")).all()

            assertEquals(NetworkResult.Success(ItemsDto(listOf(saved))), reply)
            assertEquals("GET /v1/organiser/events", sent.single().line())
        }

    @Test
    fun `POST organiser events sends the form with its key`() =
        runTest {
            val reply = SaveManagedEventImpl(replying(savedJson, HttpStatusCode.Created)).create(form, "key-1")

            assertEquals(NetworkResult.Success(saved), reply)
            val request = sent.single()
            assertEquals("POST /v1/organiser/events", request.line())
            assertEquals("key-1", request.headers["Idempotency-Key"])
            val body = Json.parseToJsonElement((request.body as OutgoingContent.ByteArrayContent).bytes().decodeToString()).jsonObject
            assertEquals("evt_0", body["copiedFromEventId"]?.jsonPrimitive?.content)
            assertEquals(
                "Hub",
                body["newVenue"]
                    ?.jsonObject
                    ?.get("name")
                    ?.jsonPrimitive
                    ?.content,
            )
            assertEquals(null, body["venueId"])
        }

    @Test
    fun `PUT organiser event changes one meetup`() =
        runTest {
            assertEquals(NetworkResult.Success(saved), SaveManagedEventImpl(replying(savedJson)).update("evt_1", form))
            assertEquals("PUT /v1/organiser/events/evt_1", sent.single().line())
        }

    @Test
    fun `each action has its own address`() =
        runTest {
            ChangeManagedEventStatusImpl(replying(savedJson)).publish("evt_1")
            ChangeManagedEventStatusImpl(replying(savedJson)).cancel("evt_1")
            val removed = ChangeManagedEventStatusImpl(replying("", HttpStatusCode.NoContent)).remove("evt_1")

            assertEquals(NetworkResult.Success(Unit), removed)
            assertEquals(
                listOf(
                    "POST /v1/organiser/events/evt_1/publish",
                    "POST /v1/organiser/events/evt_1/cancel",
                    "DELETE /v1/organiser/events/evt_1",
                ),
                sent.map { it.line() },
            )
        }

    @Test
    fun `an announcement says how many members were told`() =
        runTest {
            val reply = ChangeManagedEventStatusImpl(replying("""{"event":$savedJson,"notifiedCount":42}""")).announce("evt_1")

            assertEquals(42, (reply as NetworkResult.Success).value.notifiedCount)
            assertEquals("POST /v1/organiser/events/evt_1/announce", sent.single().line())
        }

    @Test
    fun `the poster is sent as a JPEG`() =
        runTest {
            val jpeg = byteArrayOf(1, 2, 3)

            assertEquals(NetworkResult.Success(saved), ChangeEventPosterImpl(replying(savedJson)).set("evt_1", jpeg))

            val request = sent.single()
            assertEquals("PUT /v1/organiser/events/evt_1/poster", request.line())
            val body = request.body as OutgoingContent.ByteArrayContent
            assertEquals("image/jpeg", body.contentType.toString())
            assertContentEquals(jpeg, body.bytes())
        }

    @Test
    fun `a refused answer names its field`() =
        runTest {
            val reply =
                SaveManagedEventImpl(
                    replying("""{"code":"VALIDATION_FAILED","message":"Too few seats.","field":"capacity"}""", HttpStatusCode.UnprocessableEntity),
                ).update("evt_1", form)

            assertEquals("capacity", assertIs<NetworkError.Validation>((reply as NetworkResult.Failure).error).field)
        }

    private fun HttpRequestData.line(): String = "${method.value} ${url.encodedPath}"

    @Test
    fun `each agenda call has its own address and gives the whole agenda`() =
        runTest {
            val agenda =
                ChangeAgendaImpl(
                    replying(
                        """
                        {"items":[{
                          "id": "ses_1", "eventId": "evt_1", "title": "Opening talk", "description": "", "format": "TALK",
                          "startsAt": "2027-03-20T06:15:00Z", "endsAt": "2027-03-20T06:45:00Z", "speakers": [], "room": null, "poll": null
                        }]}
                        """.trimIndent(),
                    ),
                )
            val session =
                SessionFormDto(
                    title = "Opening talk",
                    description = "",
                    format = SessionFormat.TALK,
                    startsAt = Instant.parse("2027-03-20T06:15:00Z"),
                    endsAt = Instant.parse("2027-03-20T06:45:00Z"),
                    room = null,
                    speakers = listOf(SessionSpeakerDto(name = "Jane Doe")),
                )

            val replies =
                listOf(
                    agenda.all("evt_1"),
                    agenda.add("evt_1", session, "key-1"),
                    agenda.update("evt_1", "ses_1", session),
                    agenda.remove("evt_1", "ses_1"),
                    agenda.place("evt_1", "ses_1", SessionPlaceDto(before = "ses_2")),
                )

            assertEquals(List(5) { listOf("ses_1") }, replies.map { reply -> assertIs<NetworkResult.Success<List<SessionDto>>>(reply).value.map { it.id } })
            assertEquals(
                listOf(
                    "GET /v1/organiser/events/evt_1/sessions",
                    "POST /v1/organiser/events/evt_1/sessions",
                    "PUT /v1/organiser/events/evt_1/sessions/ses_1",
                    "DELETE /v1/organiser/events/evt_1/sessions/ses_1",
                    "POST /v1/organiser/events/evt_1/sessions/ses_1/place",
                ),
                sent.map { it.line() },
            )
            assertEquals("key-1", sent[1].headers["Idempotency-Key"])
            assertEquals("""{"before":"ses_2"}""", (sent[4].body as OutgoingContent.ByteArrayContent).bytes().decodeToString())
        }

    @Test
    fun `breaks have their own addresses`() =
        runTest {
            val breaks = ChangeBreaksImpl(replying("""{"items":[]}"""))

            val replies =
                listOf(
                    breaks.add("evt_1", BreakFormDto("Tea break", minutes = 15, after = "ses_1"), "key-1"),
                    breaks.update("evt_1", "ses_9", BreakFormDto("Lunch", minutes = 45)),
                    breaks.remove("evt_1", "ses_9"),
                )

            assertEquals(List(3) { NetworkResult.Success(emptyList<SessionDto>()) }, replies)
            assertEquals(
                listOf(
                    "POST /v1/organiser/events/evt_1/breaks",
                    "PUT /v1/organiser/events/evt_1/breaks/ses_9",
                    "DELETE /v1/organiser/events/evt_1/breaks/ses_9",
                ),
                sent.map { it.line() },
            )
            assertEquals("key-1", sent.first().headers["Idempotency-Key"])
            assertEquals("""{"title":"Tea break","minutes":15,"after":"ses_1"}""", (sent.first().body as OutgoingContent.ByteArrayContent).bytes().decodeToString())
        }

    @Test
    fun `picking what's on now and going back to the planned times`() =
        runTest {
            val onNow = PickOnNowImpl(replying("""{"items":[]}"""))

            onNow.start("evt_1", "ses_1", moveTimes = true)
            onNow.followPlannedTimes("evt_1")

            assertEquals(listOf("PUT /v1/organiser/events/evt_1/on-now", "DELETE /v1/organiser/events/evt_1/on-now"), sent.map { it.line() })
            assertEquals("""{"sessionId":"ses_1","moveTimes":true}""", (sent.first().body as OutgoingContent.ByteArrayContent).bytes().decodeToString())
        }

    @Test
    fun `an alert is answered with minutes or by starting the next one`() =
        runTest {
            val onNow = PickOnNowImpl(replying("""{"items":[]}"""))

            onNow.answerAlert("evt_1", "left:1:ses_1", 10)
            onNow.answerAlert("evt_1", "left:1:ses_1", null)

            assertEquals(List(2) { "POST /v1/organiser/events/evt_1/on-now/alert" }, sent.map { it.line() })
            assertEquals(
                listOf("""{"alertId":"left:1:ses_1","addMinutes":10}""", """{"alertId":"left:1:ses_1"}"""),
                sent.map { (it.body as OutgoingContent.ByteArrayContent).bytes().decodeToString() },
            )
        }

    @Test
    fun `a preview of new times is asked for as one`() =
        runTest {
            val client = replying("""{"endsAt":"2027-02-20T10:20:00Z","items":[{"id":"ses_1","startsAt":"2027-02-20T06:20:00Z","endsAt":"2027-02-20T06:50:00Z"}]}""")
            val planned = Instant.parse("2027-02-20T06:00:00Z")
            val form = TimesFormDto(startsAt = planned + 20.minutes, endsAt = planned + 50.minutes, previousStartsAt = planned, previousEndsAt = planned + 30.minutes)
            val times = AgendaTimesDto(endsAt = planned + 260.minutes, items = listOf(SessionTimesDto("ses_1", planned + 20.minutes, planned + 50.minutes)))

            assertEquals(NetworkResult.Success(times), PickOnNowImpl(client).preview("evt_1", "ses_1", moveTimes = true))
            assertEquals(NetworkResult.Success(times), ChangeSessionTimesImpl(client).preview("evt_1", "ses_1", form))

            assertEquals(listOf("PUT /v1/organiser/events/evt_1/on-now", "PUT /v1/organiser/events/evt_1/sessions/ses_1/times"), sent.map { it.line() })
            assertEquals(listOf(true, true), sent.map { """"preview":true""" in (it.body as OutgoingContent.ByteArrayContent).bytes().decodeToString() })
        }

    private fun replying(
        body: String,
        status: HttpStatusCode = HttpStatusCode.OK,
    ): BackendClient {
        val builder =
            HttpClientBuilderImpl(
                MockEngine { request ->
                    sent += request
                    respondJson(body, status)
                },
            )
        return BackendClientImpl(
            config = NetworkConfig("https://api.test"),
            tokenStore = InMemoryTokenStore(),
            refreshSession = RefreshSessionImpl(AuthClientImpl(testSupabaseConfig, builder)),
            builder = builder,
        )
    }
}
