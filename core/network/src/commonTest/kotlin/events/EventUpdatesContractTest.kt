package ke.kotlinke.android254.core.network.events

import io.ktor.client.HttpClient
import io.ktor.http.HttpStatusCode
import io.ktor.http.content.OutgoingContent
import ke.kotlinke.android254.core.network.client.BackendClient
import ke.kotlinke.android254.core.network.events.models.EventUpdateDto
import ke.kotlinke.android254.core.network.events.models.NewEventUpdateDto
import ke.kotlinke.android254.core.network.events.models.SentUpdateDto
import ke.kotlinke.android254.core.network.events.models.SentUpdatesDto
import ke.kotlinke.android254.core.network.organiser.SentEventUpdatesImpl
import ke.kotlinke.android254.core.network.result.NetworkResult
import ke.kotlinke.android254.core.network.support.mockClient
import ke.kotlinke.android254.core.network.support.respondJson
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.time.Instant

class EventUpdatesContractTest {
    private val updateJson = """{ "id": "upd_1", "text": "We moved to Hall B", "sentAt": "2027-01-23T06:14:00.000Z" }"""
    private val update = EventUpdateDto("upd_1", "We moved to Hall B", Instant.parse("2027-01-23T06:14:00Z"))

    @Test
    fun `GET a meetup's updates decodes them`() =
        runTest {
            val client =
                backend { path, _, _ ->
                    assertEquals("GET /v1/events/evt_1/updates", path)
                    """{ "items": [$updateJson] }"""
                }

            assertEquals(NetworkResult.Success(listOf(update)), GetEventUpdatesImpl(client).invoke("evt_1"))
        }

    @Test
    fun `GET sent updates decodes how many people are going`() =
        runTest {
            val client =
                backend { path, _, _ ->
                    assertEquals("GET /v1/organiser/events/evt_1/updates", path)
                    """{ "items": [$updateJson], "audienceCount": 42 }"""
                }

            assertEquals(NetworkResult.Success(SentUpdatesDto(listOf(update), 42)), SentEventUpdatesImpl(client).all("evt_1"))
        }

    @Test
    fun `POST an update sends its text and key`() =
        runTest {
            val client =
                backend(HttpStatusCode.Created) { path, body, key ->
                    assertEquals("POST /v1/organiser/events/evt_1/updates", path)
                    assertEquals("""{"text":"We moved to Hall B"}""", body)
                    assertEquals("key-1", key)
                    """{ "update": $updateJson, "notifiedCount": 42 }"""
                }

            assertEquals(
                NetworkResult.Success(SentUpdateDto(update, 42)),
                SentEventUpdatesImpl(client).send("evt_1", NewEventUpdateDto("We moved to Hall B"), "key-1"),
            )
        }

    private fun backend(
        status: HttpStatusCode = HttpStatusCode.OK,
        reply: (path: String, body: String?, key: String?) -> String,
    ): BackendClient =
        object : BackendClient {
            override val httpClient: HttpClient =
                mockClient { request ->
                    val body = (request.body as? OutgoingContent.ByteArrayContent)?.bytes()?.decodeToString()
                    respondJson(reply("${request.method.value} ${request.url.encodedPath}", body, request.headers["Idempotency-Key"]), status)
                }
        }

    @Test
    fun `an event nobody can see is a failure`() =
        runTest {
            val client = backend(HttpStatusCode.NotFound) { _, _, _ -> """{ "code": "NOT_FOUND", "message": "No event with that ID.", "field": null }""" }

            assertIs<NetworkResult.Failure>(GetEventUpdatesImpl(client).invoke("evt_1"))
        }
}
