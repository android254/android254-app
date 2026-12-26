package ke.kotlinke.android254.core.network.community

import io.ktor.client.request.HttpRequestData
import io.ktor.http.HttpStatusCode
import io.ktor.http.content.OutgoingContent
import ke.kotlinke.android254.core.network.common.PageDto
import ke.kotlinke.android254.core.network.fixtures.CONNECTIONS_PAGE_JSON
import ke.kotlinke.android254.core.network.fixtures.CONNECTION_CODE_JSON
import ke.kotlinke.android254.core.network.fixtures.CONNECTION_JSON
import ke.kotlinke.android254.core.network.fixtures.CONNECTION_STATE_CONNECTED_JSON
import ke.kotlinke.android254.core.network.fixtures.CONNECTION_STATE_NOT_CONNECTED_JSON
import ke.kotlinke.android254.core.network.fixtures.MEMBER_FOUND_JSON
import ke.kotlinke.android254.core.network.fixtures.NETWORK_JSON
import ke.kotlinke.android254.core.network.people.MemberDto
import ke.kotlinke.android254.core.network.people.MemberSummaryDto
import ke.kotlinke.android254.core.network.people.ProfileLinkDto
import ke.kotlinke.android254.core.network.people.ProfileLinkType
import ke.kotlinke.android254.core.network.people.TagDto
import ke.kotlinke.android254.core.network.result.NetworkError
import ke.kotlinke.android254.core.network.result.NetworkResult
import ke.kotlinke.android254.core.network.support.mockClient
import ke.kotlinke.android254.core.network.support.respondJson
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDate
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.time.Instant

class ConnectionsApiContractTest {
    private val expectedMember =
        MemberDto(
            id = "mem_01",
            displayName = "Zawadi Otieno",
            githubHandle = "zawadi",
            avatarUrl = null,
            headline = "Android engineer",
            bio = null,
            homeChapterId = "chp_nairobi",
            followedChapterIds = listOf("chp_nairobi", "chp_online"),
            topicIds = listOf("top_compose", "top_kmp"),
            links = listOf(ProfileLinkDto(type = ProfileLinkType.GITHUB, url = "https://github.com/zawadi")),
            openToWork = false,
            joinedOn = LocalDate.parse("2026-03-14"),
        )

    private val expectedConnection =
        ConnectionDto(
            member = expectedMember,
            connectedAt = Instant.parse("2027-01-22T16:05:00Z"),
        )

    @Test
    fun `GET connections sends paging and decodes the page with the full member`() =
        runTest {
            val sent = mutableListOf<HttpRequestData>()
            val api =
                KtorConnectionsApi(
                    mockClient { request ->
                        sent += request
                        respondJson(CONNECTIONS_PAGE_JSON)
                    },
                )

            val result = api.getConnections(cursor = "cur_1", limit = 20)

            assertEquals(NetworkResult.Success(PageDto(listOf(expectedConnection), nextCursor = "cur_2")), result)
            val request = sent.single()
            assertEquals("GET", request.method.value)
            assertEquals("/v1/me/connections", request.url.encodedPath)
            assertEquals("cur_1", request.url.parameters["cursor"])
            assertEquals("20", request.url.parameters["limit"])
            assertEquals(null, request.headers["Idempotency-Key"])
        }

    @Test
    fun `GET connections leaves out cursor and limit when they are null`() =
        runTest {
            val sent = mutableListOf<HttpRequestData>()
            val api =
                KtorConnectionsApi(
                    mockClient { request ->
                        sent += request
                        respondJson("""{"items":[],"nextCursor":null}""")
                    },
                )

            api.getConnections(cursor = null, limit = null)

            val parameters = sent.single().url.parameters
            assertNull(parameters["cursor"])
            assertNull(parameters["limit"])
        }

    @Test
    fun `GET connection for a connected member decodes CONNECTED with since`() =
        runTest {
            val sent = mutableListOf<HttpRequestData>()
            val api =
                KtorConnectionsApi(
                    mockClient { request ->
                        sent += request
                        respondJson(CONNECTION_STATE_CONNECTED_JSON)
                    },
                )

            val result = api.getConnection("mem_07")

            assertEquals(
                NetworkResult.Success(ConnectionStateDto.Connected(since = Instant.parse("2027-01-22T16:05:00Z"))),
                result,
            )
            val request = sent.single()
            assertEquals("GET", request.method.value)
            assertEquals("/v1/me/connections/mem_07", request.url.encodedPath)
        }

    @Test
    fun `GET connection for a member not connected decodes NOT_CONNECTED`() =
        runTest {
            val api = KtorConnectionsApi(mockClient { respondJson(CONNECTION_STATE_NOT_CONNECTED_JSON) })

            assertEquals(NetworkResult.Success(ConnectionStateDto.NotConnected), api.getConnection("mem_07"))
        }

    @Test
    fun `GET connection for an unknown member gives NotFound`() =
        runTest {
            val api =
                KtorConnectionsApi(
                    mockClient { respondJson("""{"code":"NOT_FOUND"}""", HttpStatusCode.NotFound) },
                )

            assertEquals(NetworkResult.Failure(NetworkError.NotFound), api.getConnection("mem_missing"))
        }

    @Test
    fun `POST connections sends the code with the idempotency key and decodes the connection`() =
        runTest {
            val sent = mutableListOf<HttpRequestData>()
            val api =
                KtorConnectionsApi(
                    mockClient { request ->
                        sent += request
                        respondJson(CONNECTION_JSON, HttpStatusCode.Created)
                    },
                )

            val result = api.connect(code = "A254:mem_01:code_7c1e", idempotencyKey = "key-connect-1")

            assertEquals(NetworkResult.Success(expectedConnection), result)
            val request = sent.single()
            assertEquals("POST", request.method.value)
            assertEquals("/v1/me/connections", request.url.encodedPath)
            assertEquals("key-connect-1", request.headers["Idempotency-Key"])
            assertEquals(
                buildJsonObject { put("qrPayload", "A254:mem_01:code_7c1e") },
                request.jsonBody(),
            )
        }

    @Test
    fun `DELETE connection gives Success Unit on a 204`() =
        runTest {
            val sent = mutableListOf<HttpRequestData>()
            val api =
                KtorConnectionsApi(
                    mockClient { request ->
                        sent += request
                        respondJson("", HttpStatusCode.NoContent)
                    },
                )

            val result = api.removeConnection("mem_07")

            assertEquals(NetworkResult.Success(Unit), result)
            val request = sent.single()
            assertEquals("DELETE", request.method.value)
            assertEquals("/v1/me/connections/mem_07", request.url.encodedPath)
        }

    @Test
    fun `GET my code decodes the QR payload`() =
        runTest {
            val sent = mutableListOf<HttpRequestData>()
            val api =
                KtorConnectionsApi(
                    mockClient { request ->
                        sent += request
                        respondJson(CONNECTION_CODE_JSON)
                    },
                )

            val result = api.getMyCode()

            assertEquals(NetworkResult.Success(ConnectionCodeDto("A254:mem_01:code_7c1e")), result)
            val request = sent.single()
            assertEquals("GET", request.method.value)
            assertEquals("/v1/me/connection-code", request.url.encodedPath)
        }

    @Test
    fun `POST reset code decodes the new QR payload`() =
        runTest {
            val sent = mutableListOf<HttpRequestData>()
            val api =
                KtorConnectionsApi(
                    mockClient { request ->
                        sent += request
                        respondJson(CONNECTION_CODE_JSON)
                    },
                )

            val result = api.resetMyCode()

            assertEquals(NetworkResult.Success(ConnectionCodeDto("A254:mem_01:code_7c1e")), result)
            val request = sent.single()
            assertEquals("POST", request.method.value)
            assertEquals("/v1/me/connection-code/reset", request.url.encodedPath)
        }

    @Test
    fun `GET network sends the request and decodes the counts, members and links`() =
        runTest {
            val sent = mutableListOf<HttpRequestData>()
            val api =
                KtorConnectionsApi(
                    mockClient { request ->
                        sent += request
                        respondJson(NETWORK_JSON)
                    },
                )

            val result = api.getNetwork()

            assertEquals(
                NetworkResult.Success(
                    NetworkDto(
                        connectionCount = 2,
                        sharedTopicCount = 5,
                        members =
                            listOf(
                                NetworkMemberDto(
                                    member =
                                        MemberSummaryDto(
                                            id = "mem_07",
                                            displayName = "Amina Yusuf",
                                            githubHandle = "amina",
                                            avatarUrl = null,
                                            tags = listOf(TagDto(id = "speaker", label = "Speaker")),
                                        ),
                                    sharedTopics = 3,
                                ),
                                NetworkMemberDto(
                                    member =
                                        MemberSummaryDto(
                                            id = "mem_09",
                                            displayName = "Brian Kiptoo",
                                            githubHandle = "brian",
                                            avatarUrl = "https://cdn.example.com/brian.png",
                                        ),
                                    sharedTopics = 2,
                                ),
                            ),
                        links = listOf(NetworkLinkDto(a = "mem_07", b = "mem_09")),
                    ),
                ),
                result,
            )
            val request = sent.single()
            assertEquals("GET", request.method.value)
            assertEquals("/v1/me/network", request.url.encodedPath)
        }

    @Test
    fun `GET members by-code sends the payload and decodes the member with the connection state`() =
        runTest {
            val sent = mutableListOf<HttpRequestData>()
            val api =
                KtorConnectionsApi(
                    mockClient { request ->
                        sent += request
                        respondJson(MEMBER_FOUND_JSON)
                    },
                )

            val result = api.lookUpCode(qrPayload = "A254:mem_01:code_7c1e")

            assertEquals(
                NetworkResult.Success(
                    MemberFoundDto(member = expectedMember, connection = ConnectionStateDto.NotConnected),
                ),
                result,
            )
            val request = sent.single()
            assertEquals("GET", request.method.value)
            assertEquals("/v1/members/by-code", request.url.encodedPath)
            assertEquals("A254:mem_01:code_7c1e", request.url.parameters["qrPayload"])
        }

    @Test
    fun `GET members by-code gives NotFound on a 404`() =
        runTest {
            val api =
                KtorConnectionsApi(
                    mockClient { respondJson("""{"code":"NOT_FOUND"}""", HttpStatusCode.NotFound) },
                )

            assertEquals(NetworkResult.Failure(NetworkError.NotFound), api.lookUpCode(qrPayload = "A254:mem_x:code_0"))
        }

    @Test
    fun `GET members by-code gives Validation with the field on a 422`() =
        runTest {
            val api =
                KtorConnectionsApi(
                    mockClient {
                        respondJson(
                            """{"code":"VALIDATION_FAILED","message":"Own code","field":"qrPayload"}""",
                            HttpStatusCode.UnprocessableEntity,
                        )
                    },
                )

            assertEquals(
                NetworkResult.Failure(NetworkError.Validation(field = "qrPayload", message = "Own code")),
                api.lookUpCode(qrPayload = "A254:mem_01:code_7c1e"),
            )
        }

    /** The request body as parsed JSON, so key order and whitespace don't matter. */
    private fun HttpRequestData.jsonBody(): JsonElement {
        val content = body as OutgoingContent.ByteArrayContent
        return Json.parseToJsonElement(content.bytes().decodeToString())
    }
}
