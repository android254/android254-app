package ke.kotlinke.android254.core.network.safety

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
import ke.kotlinke.android254.core.network.common.ItemsDto
import ke.kotlinke.android254.core.network.people.MemberSummaryDto
import ke.kotlinke.android254.core.network.result.NetworkError
import ke.kotlinke.android254.core.network.result.NetworkResult
import ke.kotlinke.android254.core.network.support.respondJson
import ke.kotlinke.android254.core.network.support.testSupabaseConfig
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import kotlin.test.Test
import kotlin.test.assertEquals

class SafetyContractTest {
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
    fun `POST block sends to me blocks and gives Success Unit on a 204`() =
        runTest {
            val sent = mutableListOf<HttpRequestData>()
            val call =
                BlockMemberImpl(
                    backendClient { request ->
                        sent += request
                        respondJson("", HttpStatusCode.NoContent)
                    },
                )

            assertEquals(NetworkResult.Success(Unit), call("mem_11"))
            val request = sent.single()
            assertEquals("POST", request.method.value)
            assertEquals("/v1/me/blocks/mem_11", request.url.encodedPath)
        }

    @Test
    fun `a 409 on block maps to Conflict with the message`() =
        runTest {
            val call =
                BlockMemberImpl(
                    backendClient { respondJson("""{"code":"CONFLICT","message":"Already blocked."}""", HttpStatusCode.Conflict) },
                )

            assertEquals(NetworkResult.Failure(NetworkError.Conflict("Already blocked.")), call("mem_11"))
        }

    @Test
    fun `DELETE block sends to me blocks and gives Success Unit on a 204`() =
        runTest {
            val sent = mutableListOf<HttpRequestData>()
            val call =
                UnblockMemberImpl(
                    backendClient { request ->
                        sent += request
                        respondJson("", HttpStatusCode.NoContent)
                    },
                )

            assertEquals(NetworkResult.Success(Unit), call("mem_11"))
            val request = sent.single()
            assertEquals("DELETE", request.method.value)
            assertEquals("/v1/me/blocks/mem_11", request.url.encodedPath)
        }

    @Test
    fun `GET blocks gives the blocked members`() =
        runTest {
            val sent = mutableListOf<HttpRequestData>()
            val call =
                GetBlockedMembersImpl(
                    backendClient { request ->
                        sent += request
                        respondJson("""{"items":[{"id":"mem_11","displayName":"Brian Otieno","githubHandle":"brian","avatarUrl":null,"tags":[]}]}""")
                    },
                )

            assertEquals(NetworkResult.Success(ItemsDto(listOf(MemberSummaryDto("mem_11", "Brian Otieno", "brian", avatarUrl = null)))), call())
            val request = sent.single()
            assertEquals("GET", request.method.value)
            assertEquals("/v1/me/blocks", request.url.encodedPath)
        }

    @Test
    fun `POST report sends the reason and gives Success Unit on a 201`() =
        runTest {
            val sent = mutableListOf<HttpRequestData>()
            val call =
                ReportMemberImpl(
                    backendClient { request ->
                        sent += request
                        respondJson("{}", HttpStatusCode.Created)
                    },
                )

            assertEquals(NetworkResult.Success(Unit), call(memberId = "mem_11", reason = "SPAM"))
            val request = sent.single()
            assertEquals("POST", request.method.value)
            assertEquals("/v1/members/mem_11/reports", request.url.encodedPath)
            assertEquals(buildJsonObject { put("reason", "SPAM") }, request.jsonBody())
        }

    @Test
    fun `a 404 on report maps to NotFound`() =
        runTest {
            val call =
                ReportMemberImpl(
                    backendClient { respondJson("""{"code":"NOT_FOUND"}""", HttpStatusCode.NotFound) },
                )

            assertEquals(NetworkResult.Failure(NetworkError.NotFound), call(memberId = "mem_missing", reason = "OTHER"))
        }

    private fun HttpRequestData.jsonBody(): JsonElement {
        val content = body as OutgoingContent.ByteArrayContent
        return Json.parseToJsonElement(content.bytes().decodeToString())
    }
}
