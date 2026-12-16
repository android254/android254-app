package ke.kotlinke.android254.core.network.auth

import io.ktor.client.engine.mock.MockRequestHandler
import io.ktor.client.engine.mock.respond
import io.ktor.client.request.HttpRequestData
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.content.OutgoingContent
import ke.kotlinke.android254.core.network.auth.models.AuthTokensDto
import ke.kotlinke.android254.core.network.auth.models.SupabaseSessionDto
import ke.kotlinke.android254.core.network.client.BackendClient
import ke.kotlinke.android254.core.network.fixtures.ANONYMOUS_SESSION_JSON
import ke.kotlinke.android254.core.network.fixtures.GITHUB_SESSION_JSON
import ke.kotlinke.android254.core.network.result.NetworkError
import ke.kotlinke.android254.core.network.result.NetworkResult
import ke.kotlinke.android254.core.network.support.mockAuthClient
import ke.kotlinke.android254.core.network.support.mockClient
import ke.kotlinke.android254.core.network.support.respondJson
import ke.kotlinke.android254.core.network.support.testSupabaseConfig
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.time.Instant

class AuthApiContractTest {
    private val sent = mutableListOf<HttpRequestData>()
    private val json = Json { ignoreUnknownKeys = true }

    private fun recording(reply: MockRequestHandler): MockRequestHandler =
        { request ->
            sent += request
            reply(request)
        }

    @Test
    fun `the GitHub sign-in URL names the provider, redirect and S256 challenge`() {
        val url =
            GetGithubSignInUrlImpl(testSupabaseConfig)(
                redirectTo = "android254://auth/callback",
                codeChallenge = "chal-123",
            )

        assertEquals(
            NetworkResult.Success(
                "https://auth.test/auth/v1/authorize?provider=github&redirect_to=android254%3A%2F%2Fauth%2Fcallback" +
                    "&code_challenge=chal-123&code_challenge_method=s256",
            ),
            url,
        )
    }

    private val guestTokens =
        AuthTokensDto(
            accessToken = "guest-access",
            refreshToken = "guest-refresh",
            expiresAt = Instant.fromEpochSeconds(1_700_000_000),
            memberId = "guest-1",
            isAnonymous = true,
        )

    private fun getGithubLinkUrl(reply: MockRequestHandler): GetGithubLinkUrl =
        GetGithubLinkUrlImpl(
            testSupabaseConfig,
            object : BackendClient {
                override val httpClient = mockClient(InMemoryTokenStore(guestTokens), recording(reply))
            },
        )

    @Test
    fun `the GitHub link URL is asked for with the guest's session`() =
        runTest {
            val getLinkUrl = getGithubLinkUrl { respondJson("""{"url":"https://github.test/login"}""") }

            val result = getLinkUrl(redirectTo = "android254://auth/callback", codeChallenge = "chal-123")

            assertEquals(NetworkResult.Success("https://github.test/login"), result)
            val request = sent.single()
            assertEquals("auth.test", request.url.host)
            assertEquals("/auth/v1/user/identities/authorize", request.url.encodedPath)
            assertEquals("Bearer guest-access", request.headers[HttpHeaders.Authorization])
            assertEquals("test-publishable-key", request.headers["apikey"])
            assertEquals("github", request.url.parameters["provider"])
            assertEquals("android254://auth/callback", request.url.parameters["redirect_to"])
            assertEquals("chal-123", request.url.parameters["code_challenge"])
            assertEquals("s256", request.url.parameters["code_challenge_method"])
            assertEquals("true", request.url.parameters["skip_http_redirect"])
        }

    @Test
    fun `an expired guest session is refreshed before linking`() =
        runTest {
            val getLinkUrl =
                getGithubLinkUrl { request ->
                    when {
                        request.url.encodedPath == "/auth/v1/token" -> {
                            respondJson(ANONYMOUS_SESSION_JSON)
                        }

                        request.headers[HttpHeaders.Authorization] == "Bearer guest-access" -> {
                            respondJson("""{"code":403,"error_code":"bad_jwt","msg":"token is expired"}""", HttpStatusCode.Forbidden)
                        }

                        else -> {
                            respondJson("""{"url":"https://github.test/login"}""")
                        }
                    }
                }

            val result = getLinkUrl(redirectTo = "android254://auth/callback", codeChallenge = "chal-123")

            assertEquals(NetworkResult.Success("https://github.test/login"), result)
        }

    @Test
    fun `the PKCE exchange posts the code and verifier and maps the session`() =
        runTest {
            val exchangeCode =
                ExchangeCodeImpl(mockAuthClient(recording { respondJson(GITHUB_SESSION_JSON) }))

            val result = exchangeCode(authCode = "gh-code", codeVerifier = "verifier-1")

            assertEquals(
                NetworkResult.Success(
                    AuthTokensDto(
                        accessToken = "eyJhbGciOi...",
                        refreshToken = "rt_8f2c",
                        expiresAt = Instant.fromEpochSeconds(1_800_000_000),
                        memberId = "6f1c2a9e-0b7d-4c1e-9a52-3e0d5b8f7a11",
                        isAnonymous = false,
                    ),
                ),
                result,
            )
            val request = sent.single()
            assertEquals("POST", request.method.value)
            assertEquals("/auth/v1/token", request.url.encodedPath)
            assertEquals("pkce", request.url.parameters["grant_type"])
            assertEquals("test-publishable-key", request.headers["apikey"])
            assertNull(request.headers[HttpHeaders.Authorization])
            assertEquals(
                buildJsonObject {
                    put("auth_code", "gh-code")
                    put("code_verifier", "verifier-1")
                },
                request.jsonBody(),
            )
        }

    @Test
    fun `anonymous sign-in posts an empty sign-up and gives an anonymous session`() =
        runTest {
            val signIn =
                SignInAnonymouslyImpl(mockAuthClient(recording { respondJson(ANONYMOUS_SESSION_JSON) }))

            val tokens = assertIs<NetworkResult.Success<AuthTokensDto>>(signIn()).value

            assertEquals("0b9e7d3c-5a41-4f2e-8c6d-1a2b3c4d5e6f", tokens.memberId)
            assertEquals(true, tokens.isAnonymous)
            val request = sent.single()
            assertEquals("/auth/v1/signup", request.url.encodedPath)
            assertEquals(buildJsonObject { }, request.jsonBody())
        }

    @Test
    fun `refresh posts the refresh token with the refresh grant`() =
        runTest {
            val refresh =
                RefreshSessionImpl(mockAuthClient(recording { respondJson(GITHUB_SESSION_JSON) }))

            assertIs<NetworkResult.Success<AuthTokensDto>>(refresh("rt_old"))

            val request = sent.single()
            assertEquals("/auth/v1/token", request.url.encodedPath)
            assertEquals("refresh_token", request.url.parameters["grant_type"])
            assertEquals(buildJsonObject { put("refresh_token", "rt_old") }, request.jsonBody())
        }

    @Test
    fun `sign-out posts logout with the access token and a 204 gives Success true`() =
        runTest {
            val signOut =
                SignOutImpl(mockAuthClient(recording { respond("", HttpStatusCode.NoContent) }))

            val result = signOut(accessToken = "access-1")

            assertEquals(NetworkResult.Success(true), result)
            val request = sent.single()
            assertEquals("/auth/v1/logout", request.url.encodedPath)
            assertEquals("Bearer access-1", request.headers[HttpHeaders.Authorization])
        }

    @Test
    fun `a rejected exchange fails without throwing`() =
        runTest {
            val exchangeCode =
                ExchangeCodeImpl(
                    mockAuthClient {
                        respondJson(
                            """{"code":400,"error_code":"bad_code_verifier","msg":"code challenge does not match"}""",
                            HttpStatusCode.BadRequest,
                        )
                    },
                )

            val result = exchangeCode(authCode = "gh-code", codeVerifier = "wrong")

            assertEquals(NetworkResult.Failure(NetworkError.Unknown(status = 400, message = null)), result)
        }

    @Test
    fun `a session without expires_at expires expires_in seconds from now`() {
        val session =
            json.decodeFromString<SupabaseSessionDto>(
                """{"access_token":"a","refresh_token":"r","expires_in":3600,"user":{"id":"u1"}}""",
            )

        val tokens = session.toAuthTokens(now = Instant.fromEpochSeconds(1_000))

        assertEquals(Instant.fromEpochSeconds(4_600), tokens.expiresAt)
        assertEquals(false, tokens.isAnonymous)
    }

    private fun HttpRequestData.jsonBody(): JsonElement {
        val content = body as OutgoingContent.ByteArrayContent
        return Json.parseToJsonElement(content.bytes().decodeToString())
    }
}
