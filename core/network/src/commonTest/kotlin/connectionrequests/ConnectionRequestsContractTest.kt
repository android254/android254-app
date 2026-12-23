package ke.kotlinke.android254.core.network.connectionrequests

import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.MockRequestHandler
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
import ke.kotlinke.android254.core.network.community.ConnectionDto
import ke.kotlinke.android254.core.network.community.ConnectionStateDto
import ke.kotlinke.android254.core.network.connectionrequests.models.ConnectionRequestDto
import ke.kotlinke.android254.core.network.connectionrequests.models.ConnectionRequestsDto
import ke.kotlinke.android254.core.network.fixtures.CONNECTION_JSON
import ke.kotlinke.android254.core.network.fixtures.CONNECTION_REQUESTS_JSON
import ke.kotlinke.android254.core.network.fixtures.CONNECTION_STATE_CONNECTED_JSON
import ke.kotlinke.android254.core.network.fixtures.CONNECTION_STATE_REQUEST_RECEIVED_JSON
import ke.kotlinke.android254.core.network.fixtures.CONNECTION_STATE_REQUEST_SENT_JSON
import ke.kotlinke.android254.core.network.fixtures.CONNECTION_STATE_UNKNOWN_JSON
import ke.kotlinke.android254.core.network.people.MemberDto
import ke.kotlinke.android254.core.network.result.NetworkError
import ke.kotlinke.android254.core.network.result.NetworkResult
import ke.kotlinke.android254.core.network.support.respondJson
import ke.kotlinke.android254.core.network.support.testSupabaseConfig
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDate
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Instant

class ConnectionRequestsContractTest {
    private val expectedRequest =
        ConnectionRequestDto(
            member =
                MemberDto(
                    id = "mem_11",
                    displayName = "Amina Otieno",
                    githubHandle = "amina",
                    avatarUrl = null,
                    headline = "Kotlin developer",
                    bio = null,
                    homeChapterId = "chp_nairobi",
                    followedChapterIds = listOf("chp_nairobi"),
                    topicIds = listOf("top_compose", "top_ktor"),
                    links = emptyList(),
                    openToWork = true,
                    joinedOn = LocalDate.parse("2026-08-14"),
                ),
            note = "Saw your Ktor talk. Would love to compare notes.",
            sentAt = Instant.parse("2027-01-20T09:30:00Z"),
            sharedTopics = listOf("Compose", "Ktor"),
        )

    private fun backendClient(handler: MockRequestHandler): BackendClient {
        val builder = HttpClientBuilderImpl(MockEngine(handler))
        return BackendClientImpl(
            config = NetworkConfig("https://api.test"),
            tokenStore = InMemoryTokenStore(),
            refreshSession = RefreshSessionImpl(AuthClientImpl(testSupabaseConfig, builder)),
            builder = builder,
        )
    }

    @Test
    fun `GET connection requests decodes the received list and the sent count`() =
        runTest {
            val sent = mutableListOf<HttpRequestData>()
            val call =
                GetConnectionRequestsImpl(
                    backendClient { request ->
                        sent += request
                        respondJson(CONNECTION_REQUESTS_JSON)
                    },
                )

            val result = call()

            assertEquals(NetworkResult.Success(ConnectionRequestsDto(listOf(expectedRequest), sentCount = 2)), result)
            assertEquals("GET", sent.single().method.value)
            assertEquals("/v1/me/connection-requests", sent.single().url.encodedPath)
        }

    @Test
    fun `POST connection request sends the note and idempotency key and decodes REQUEST_SENT`() =
        runTest {
            val sent = mutableListOf<HttpRequestData>()
            val call =
                SendConnectionRequestImpl(
                    backendClient { request ->
                        sent += request
                        respondJson(CONNECTION_STATE_REQUEST_SENT_JSON, HttpStatusCode.Created)
                    },
                )

            val result = call(memberId = "mem_11", note = "Hello", idempotencyKey = "key-1")

            assertEquals(
                NetworkResult.Success(ConnectionStateDto.RequestSent(Instant.parse("2027-01-20T09:30:00Z"))),
                result,
            )
            val request = sent.single()
            assertEquals("POST", request.method.value)
            assertEquals("/v1/me/connection-requests/mem_11", request.url.encodedPath)
            assertEquals("key-1", request.headers["Idempotency-Key"])
            assertEquals(buildJsonObject { put("note", "Hello") }, request.jsonBody())
        }

    @Test
    fun `POST connection request without a note sends a JSON object with no note`() =
        runTest {
            val sent = mutableListOf<HttpRequestData>()
            val call =
                SendConnectionRequestImpl(
                    backendClient { request ->
                        sent += request
                        respondJson(CONNECTION_STATE_CONNECTED_JSON, HttpStatusCode.Created)
                    },
                )

            val result = call(memberId = "mem_11", note = null, idempotencyKey = "key-2")

            assertEquals(
                NetworkResult.Success(ConnectionStateDto.Connected(Instant.parse("2027-01-22T16:05:00Z"))),
                result,
            )
            assertEquals(JsonObject(emptyMap()), sent.single().jsonBody())
        }

    @Test
    fun `REQUEST_RECEIVED decodes with the nested request`() =
        runTest {
            val call =
                SendConnectionRequestImpl(
                    backendClient { respondJson(CONNECTION_STATE_REQUEST_RECEIVED_JSON, HttpStatusCode.Created) },
                )

            assertEquals(
                NetworkResult.Success(ConnectionStateDto.RequestReceived(expectedRequest)),
                call(memberId = "mem_11", note = null, idempotencyKey = "key-3"),
            )
        }

    @Test
    fun `an unknown connection state type decodes as NotConnected`() =
        runTest {
            val call =
                SendConnectionRequestImpl(
                    backendClient { respondJson(CONNECTION_STATE_UNKNOWN_JSON, HttpStatusCode.Created) },
                )

            assertEquals(
                NetworkResult.Success(ConnectionStateDto.NotConnected),
                call(memberId = "mem_11", note = null, idempotencyKey = "key-4"),
            )
        }

    @Test
    fun `DELETE connection request withdraws on a 204`() =
        runTest {
            val sent = mutableListOf<HttpRequestData>()
            val api =
                AnswerConnectionRequestImpl(
                    backendClient { request ->
                        sent += request
                        respondJson("", HttpStatusCode.NoContent)
                    },
                )

            assertEquals(NetworkResult.Success(Unit), api.withdraw("mem_11"))
            assertEquals("DELETE", sent.single().method.value)
            assertEquals("/v1/me/connection-requests/mem_11", sent.single().url.encodedPath)
        }

    @Test
    fun `POST accept decodes the connection`() =
        runTest {
            val sent = mutableListOf<HttpRequestData>()
            val api =
                AnswerConnectionRequestImpl(
                    backendClient { request ->
                        sent += request
                        respondJson(CONNECTION_JSON, HttpStatusCode.Created)
                    },
                )

            val result = api.accept("mem_11")

            assertEquals(
                Instant.parse("2027-01-22T16:05:00Z"),
                (result as NetworkResult.Success<ConnectionDto>).value.connectedAt,
            )
            assertEquals("POST", sent.single().method.value)
            assertEquals("/v1/me/connection-requests/mem_11/accept", sent.single().url.encodedPath)
        }

    @Test
    fun `POST ignore and restore give Success Unit on a 204`() =
        runTest {
            val sent = mutableListOf<HttpRequestData>()
            val api =
                AnswerConnectionRequestImpl(
                    backendClient { request ->
                        sent += request
                        respondJson("", HttpStatusCode.NoContent)
                    },
                )

            assertEquals(NetworkResult.Success(Unit), api.ignore("mem_11"))
            assertEquals(NetworkResult.Success(Unit), api.restore("mem_11"))
            assertEquals(
                listOf("/v1/me/connection-requests/mem_11/ignore", "/v1/me/connection-requests/mem_11/restore"),
                sent.map { it.url.encodedPath },
            )
            assertEquals(listOf("POST", "POST"), sent.map { it.method.value })
        }

    @Test
    fun `a 404 maps to NotFound`() =
        runTest {
            val api =
                AnswerConnectionRequestImpl(
                    backendClient { respondJson("""{"code":"NOT_FOUND"}""", HttpStatusCode.NotFound) },
                )

            assertEquals(NetworkResult.Failure(NetworkError.NotFound), api.ignore("mem_missing"))
        }

    private fun HttpRequestData.jsonBody(): JsonElement {
        val content = body as OutgoingContent.ByteArrayContent
        return Json.parseToJsonElement(content.bytes().decodeToString())
    }
}
