package ke.kotlinke.android254.core.network.auth

import io.ktor.client.engine.mock.respond
import io.ktor.client.request.HttpRequestData
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.content.OutgoingContent
import ke.kotlinke.android254.core.network.NetworkConfig
import ke.kotlinke.android254.core.network.fixtures.AUTH_TOKENS_JSON
import ke.kotlinke.android254.core.network.result.NetworkError
import ke.kotlinke.android254.core.network.result.NetworkResult
import ke.kotlinke.android254.core.network.support.mockClient
import ke.kotlinke.android254.core.network.support.respondJson
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.time.Instant

class AuthApiContractTest {
    private val config = NetworkConfig("https://api.test")

    private val expectedTokens =
        AuthTokensDto(
            accessToken = "eyJhbGciOi...",
            refreshToken = "rt_8f2c...",
            expiresAt = Instant.parse("2027-01-22T18:15:00Z"),
            memberId = "mem_01",
        )

    @Test
    fun `the authorize URL encodes the redirect URI and state`() {
        val api = KtorAuthApi(mockClient { error("no request expected") }, config)

        val url = api.gitHubAuthorizeUrl(redirectUri = "android254://auth/callback", state = "s-123")

        assertEquals(
            "https://api.test/v1/auth/github/authorize?redirectUri=android254%3A%2F%2Fauth%2Fcallback&state=s-123",
            url,
        )
    }

    @Test
    fun `the token exchange posts the code and decodes the tokens`() =
        runTest {
            val sent = mutableListOf<HttpRequestData>()
            val api =
                KtorAuthApi(
                    mockClient { request ->
                        sent += request
                        respondJson(AUTH_TOKENS_JSON)
                    },
                    config,
                )

            val result = api.exchangeGitHubCode(code = "gh-code", redirectUri = "android254://auth/callback")

            assertEquals(NetworkResult.Success(expectedTokens), result)
            val request = sent.single()
            assertEquals("POST", request.method.value)
            assertEquals("/v1/auth/github/token", request.url.encodedPath)
            assertEquals(
                buildJsonObject {
                    put("code", "gh-code")
                    put("redirectUri", "android254://auth/callback")
                },
                request.jsonBody(),
            )
            assertNull(request.headers[HttpHeaders.Authorization])
        }

    @Test
    fun `sign-out posts the refresh token and a 204 gives Success Unit`() =
        runTest {
            val sent = mutableListOf<HttpRequestData>()
            val api =
                KtorAuthApi(
                    mockClient { request ->
                        sent += request
                        respond("", HttpStatusCode.NoContent)
                    },
                    config,
                )

            val result = api.signOut(refreshToken = "rt_8f2c")

            assertEquals(NetworkResult.Success(Unit), result)
            val request = sent.single()
            assertEquals("POST", request.method.value)
            assertEquals("/v1/auth/sign-out", request.url.encodedPath)
            assertEquals(buildJsonObject { put("refreshToken", "rt_8f2c") }, request.jsonBody())
        }

    @Test
    fun `a VALIDATION_FAILED reply to the exchange gives Validation with its field and message`() =
        runTest {
            val api =
                KtorAuthApi(
                    mockClient {
                        respondJson(
                            """{"code":"VALIDATION_FAILED","message":"Code expired or already used.","field":"code"}""",
                            HttpStatusCode.UnprocessableEntity,
                        )
                    },
                    config,
                )

            val result = api.exchangeGitHubCode(code = "gh-code", redirectUri = "android254://auth/callback")

            assertEquals(
                NetworkResult.Failure(NetworkError.Validation(field = "code", message = "Code expired or already used.")),
                result,
            )
        }

    /** The request body as parsed JSON, so key order and whitespace don't matter. */
    private fun HttpRequestData.jsonBody(): JsonElement {
        val content = body as OutgoingContent.ByteArrayContent
        return Json.parseToJsonElement(content.bytes().decodeToString())
    }
}
