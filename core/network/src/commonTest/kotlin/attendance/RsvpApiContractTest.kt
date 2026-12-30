package ke.kotlinke.android254.core.network.attendance

import io.ktor.client.request.HttpRequestData
import io.ktor.http.HttpStatusCode
import ke.kotlinke.android254.core.network.fixtures.NOT_FOUND_JSON
import ke.kotlinke.android254.core.network.fixtures.RSVP_CANCELLED_JSON
import ke.kotlinke.android254.core.network.fixtures.RSVP_GOING_JSON
import ke.kotlinke.android254.core.network.fixtures.RSVP_NOT_RESPONDED_JSON
import ke.kotlinke.android254.core.network.fixtures.RSVP_WAITLISTED_JSON
import ke.kotlinke.android254.core.network.fixtures.TICKET_JSON
import ke.kotlinke.android254.core.network.fixtures.TICKET_NO_HALL_OR_FLOOR_JSON
import ke.kotlinke.android254.core.network.result.NetworkError
import ke.kotlinke.android254.core.network.result.NetworkResult
import ke.kotlinke.android254.core.network.support.mockClient
import ke.kotlinke.android254.core.network.support.respondJson
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Instant

class RsvpApiContractTest {
    private val expectedGoingRsvp =
        RsvpDto(
            eventId = "evt_2701",
            status = RsvpStatusDto.Going,
            updatedAt = Instant.parse("2027-01-10T09:12:00Z"),
        )

    private val expectedTicket =
        TicketDto(
            id = "tkt_9981",
            eventId = "evt_2701",
            attendeeName = "Zawadi Otieno",
            entryType = EntryType.GENERAL,
            hall = "Hall A",
            floor = "2",
            qrPayload = "A254:tkt_9981:sig_3f9a",
            shortCode = "AB12CD",
            checkedInAt = Instant.parse("2027-01-23T06:41:00Z"),
        )

    @Test
    fun `GET rsvp decodes every status case`() =
        runTest {
            val cases =
                listOf(
                    RSVP_GOING_JSON to RsvpStatusDto.Going,
                    RSVP_WAITLISTED_JSON to RsvpStatusDto.Waitlisted(position = 3),
                    RSVP_NOT_RESPONDED_JSON to RsvpStatusDto.NotResponded,
                    RSVP_CANCELLED_JSON to RsvpStatusDto.Cancelled,
                )

            cases.forEach { (json, expectedStatus) ->
                val api = KtorRsvpApi(mockClient { respondJson(json) })

                val result = api.getRsvp("evt_2701")

                val success = result as NetworkResult.Success
                assertEquals(expectedStatus, success.value.status)
                assertEquals("evt_2701", success.value.eventId)
            }
        }

    @Test
    fun `GET rsvp decodes the RSVP and sends no idempotency key`() =
        runTest {
            val sent = mutableListOf<HttpRequestData>()
            val api =
                KtorRsvpApi(
                    mockClient { request ->
                        sent += request
                        respondJson(RSVP_GOING_JSON)
                    },
                )

            val result = api.getRsvp("evt_2701")

            assertEquals(NetworkResult.Success(expectedGoingRsvp), result)
            val request = sent.single()
            assertEquals("GET", request.method.value)
            assertEquals("/v1/events/evt_2701/rsvp", request.url.encodedPath)
            assertEquals(null, request.headers["Idempotency-Key"])
        }

    @Test
    fun `POST rsvp sends the idempotency key and decodes the RSVP`() =
        runTest {
            val sent = mutableListOf<HttpRequestData>()
            val api =
                KtorRsvpApi(
                    mockClient { request ->
                        sent += request
                        respondJson(RSVP_GOING_JSON)
                    },
                )

            val result = api.rsvp("evt_2701", idempotencyKey = "key-rsvp-1")

            assertEquals(NetworkResult.Success(expectedGoingRsvp), result)
            val request = sent.single()
            assertEquals("POST", request.method.value)
            assertEquals("/v1/events/evt_2701/rsvp", request.url.encodedPath)
            assertEquals("key-rsvp-1", request.headers["Idempotency-Key"])
        }

    @Test
    fun `DELETE rsvp sends the idempotency key and decodes the cancelled RSVP`() =
        runTest {
            val sent = mutableListOf<HttpRequestData>()
            val api =
                KtorRsvpApi(
                    mockClient { request ->
                        sent += request
                        respondJson(RSVP_CANCELLED_JSON)
                    },
                )

            val result = api.cancelRsvp("evt_2701", idempotencyKey = "key-cancel-1")

            val expected =
                RsvpDto(
                    eventId = "evt_2701",
                    status = RsvpStatusDto.Cancelled,
                    updatedAt = Instant.parse("2027-01-11T10:00:00Z"),
                )
            assertEquals(NetworkResult.Success(expected), result)
            val request = sent.single()
            assertEquals("DELETE", request.method.value)
            assertEquals("/v1/events/evt_2701/rsvp", request.url.encodedPath)
            assertEquals("key-cancel-1", request.headers["Idempotency-Key"])
        }

    @Test
    fun `GET ticket decodes the ticket`() =
        runTest {
            val sent = mutableListOf<HttpRequestData>()
            val api =
                KtorRsvpApi(
                    mockClient { request ->
                        sent += request
                        respondJson(TICKET_JSON)
                    },
                )

            val result = api.getTicket("evt_2701")

            assertEquals(NetworkResult.Success(expectedTicket), result)
            val request = sent.single()
            assertEquals("GET", request.method.value)
            assertEquals("/v1/events/evt_2701/ticket", request.url.encodedPath)
        }

    @Test
    fun `GET ticket decodes a ticket with a null hall and floor`() =
        runTest {
            val api =
                KtorRsvpApi(
                    mockClient { respondJson(TICKET_NO_HALL_OR_FLOOR_JSON) },
                )

            val result = api.getTicket("evt_2702")

            val ticket = (result as NetworkResult.Success).value
            assertEquals(null, ticket.hall)
            assertEquals(null, ticket.floor)
        }

    @Test
    fun `GET ticket from a backend without a check-in time decodes as not checked in`() =
        runTest {
            val api = KtorRsvpApi(mockClient { respondJson(TICKET_NO_HALL_OR_FLOOR_JSON) })

            val result = api.getTicket("evt_2702")

            assertEquals(null, (result as NetworkResult.Success).value.checkedInAt)
        }

    @Test
    fun `GET ticket with a NOT_FOUND reply gives NotFound`() =
        runTest {
            val api =
                KtorRsvpApi(
                    mockClient {
                        respondJson(NOT_FOUND_JSON, status = HttpStatusCode.NotFound)
                    },
                )

            val result = api.getTicket("evt_2701")

            assertEquals(NetworkResult.Failure(NetworkError.NotFound), result)
        }
}
