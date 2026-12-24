package ke.kotlinke.android254.core.network

import io.ktor.client.request.get
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import ke.kotlinke.android254.core.network.auth.InMemoryTokenStore
import ke.kotlinke.android254.core.network.auth.models.AuthTokensDto
import ke.kotlinke.android254.core.network.result.NetworkError
import ke.kotlinke.android254.core.network.result.NetworkResult
import ke.kotlinke.android254.core.network.result.safeRequest
import ke.kotlinke.android254.core.network.support.mockClient
import ke.kotlinke.android254.core.network.support.respondJson
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.async
import kotlinx.coroutines.test.runTest
import kotlinx.io.IOException
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.time.Instant

class TokenRefreshTest {
    private val expired =
        AuthTokensDto(
            accessToken = "access-1",
            refreshToken = "refresh-1",
            expiresAt = Instant.parse("2027-01-22T18:15:00Z"),
            memberId = "mem_01",
        )

    private val rotated =
        AuthTokensDto(
            accessToken = "access-2",
            refreshToken = "refresh-2",
            expiresAt = Instant.fromEpochSeconds(1_800_000_000),
            memberId = "mem_01",
        )

    /** A Supabase refresh reply: the rotated session. */
    private val refreshedBody =
        """{"access_token":"access-2","refresh_token":"refresh-2","expires_in":3600,"expires_at":1800000000,""" +
            """"user":{"id":"mem_01","is_anonymous":false}}"""

    private val me = "/v1/me"
    private val refresh = "/auth/v1/token"

    @Test
    fun `a 401 refreshes once and retries with the new access token`() =
        runTest {
            val calls = mutableMapOf<String, Int>()
            val retriedWith = mutableListOf<String?>()
            val store = InMemoryTokenStore(expired)
            val client =
                mockClient(store) { request ->
                    val path = request.url.encodedPath
                    calls[path] = (calls[path] ?: 0) + 1
                    when (path) {
                        refresh -> {
                            respondJson(refreshedBody)
                        }

                        me -> {
                            val auth = request.headers[HttpHeaders.Authorization]
                            if (auth == "Bearer access-1") {
                                respondJson("{}", HttpStatusCode.Unauthorized)
                            } else {
                                retriedWith += auth
                                respondJson("{}")
                            }
                        }

                        else -> {
                            error("unexpected path $path")
                        }
                    }
                }

            val result = safeRequest { client.get("me") }

            assertEquals(NetworkResult.Success(Unit), result)
            assertEquals(1, calls[refresh])
            assertEquals(2, calls[me])
            assertEquals(listOf<String?>("Bearer access-2"), retriedWith)
            assertEquals(rotated, store.tokens.value)
        }

    @Test
    fun `two concurrent 401s share a single refresh`() =
        runTest {
            val calls = mutableMapOf<String, Int>()
            val bothRejected = CompletableDeferred<Unit>()
            var rejected = 0
            val store = InMemoryTokenStore(expired)
            val client =
                mockClient(store) { request ->
                    val path = request.url.encodedPath
                    calls[path] = (calls[path] ?: 0) + 1
                    when (path) {
                        refresh -> {
                            bothRejected.await()
                            respondJson(refreshedBody)
                        }

                        me -> {
                            if (request.headers[HttpHeaders.Authorization] == "Bearer access-1") {
                                rejected++
                                if (rejected == 2) {
                                    bothRejected.complete(Unit)
                                }
                                respondJson("{}", HttpStatusCode.Unauthorized)
                            } else {
                                respondJson("{}")
                            }
                        }

                        else -> {
                            error("unexpected path $path")
                        }
                    }
                }

            val first = async { safeRequest { client.get("me") } }
            val second = async { safeRequest { client.get("me") } }

            assertEquals(NetworkResult.Success(Unit), first.await())
            assertEquals(NetworkResult.Success(Unit), second.await())
            assertEquals(1, calls[refresh])
            assertEquals(rotated, store.tokens.value)
        }

    @Test
    fun `a failed refresh clears the store and fails the call as unauthorized without a retry`() =
        runTest {
            val calls = mutableMapOf<String, Int>()
            val store = InMemoryTokenStore(expired)
            val client =
                mockClient(store) { request ->
                    val path = request.url.encodedPath
                    calls[path] = (calls[path] ?: 0) + 1
                    when (path) {
                        refresh -> {
                            respondJson("{}", HttpStatusCode.Unauthorized)
                        }

                        me -> {
                            respondJson("{}", HttpStatusCode.Unauthorized)
                        }

                        else -> {
                            error("unexpected path $path")
                        }
                    }
                }

            val result = safeRequest { client.get("me") }

            assertEquals(NetworkResult.Failure(NetworkError.Unauthorized), result)
            assertNull(store.tokens.value)
            assertEquals(1, calls[me])
            assertEquals(1, calls[refresh])
        }

    @Test
    fun `a refresh that cannot reach the server fails as unreachable and keeps the tokens`() =
        runTest {
            val store = InMemoryTokenStore(expired)
            val client =
                mockClient(store) { request ->
                    when (request.url.encodedPath) {
                        refresh -> throw IOException("no route to host")
                        me -> respondJson("{}", HttpStatusCode.Unauthorized)
                        else -> error("unexpected path ${request.url.encodedPath}")
                    }
                }

            val result = safeRequest { client.get("me") }

            assertEquals(NetworkResult.Failure(NetworkError.Unreachable), result)
            assertEquals(expired, store.tokens.value)
        }

    @Test
    fun `a 503 from the refresh fails as server error and keeps the tokens`() =
        runTest {
            val store = InMemoryTokenStore(expired)
            val client =
                mockClient(store) { request ->
                    when (request.url.encodedPath) {
                        refresh -> respondJson("{}", HttpStatusCode.ServiceUnavailable)
                        me -> respondJson("{}", HttpStatusCode.Unauthorized)
                        else -> error("unexpected path ${request.url.encodedPath}")
                    }
                }

            val result = safeRequest { client.get("me") }

            assertEquals(NetworkResult.Failure(NetworkError.Server(503, null)), result)
            assertEquals(expired, store.tokens.value)
        }

    @Test
    fun `a 401 from the refresh fails as unauthorized and clears the tokens`() =
        runTest {
            val store = InMemoryTokenStore(expired)
            val client =
                mockClient(store) { request ->
                    when (request.url.encodedPath) {
                        refresh -> respondJson("{}", HttpStatusCode.Unauthorized)
                        me -> respondJson("{}", HttpStatusCode.Unauthorized)
                        else -> error("unexpected path ${request.url.encodedPath}")
                    }
                }

            val result = safeRequest { client.get("me") }

            assertEquals(NetworkResult.Failure(NetworkError.Unauthorized), result)
            assertNull(store.tokens.value)
        }

    @Test
    fun `a 400 from the refresh fails as unauthorized and clears the tokens`() =
        runTest {
            val store = InMemoryTokenStore(expired)
            val client =
                mockClient(store) { request ->
                    when (request.url.encodedPath) {
                        refresh -> respondJson("{}", HttpStatusCode.BadRequest)
                        me -> respondJson("{}", HttpStatusCode.Unauthorized)
                        else -> error("unexpected path ${request.url.encodedPath}")
                    }
                }

            val result = safeRequest { client.get("me") }

            assertEquals(NetworkResult.Failure(NetworkError.Unauthorized), result)
            assertNull(store.tokens.value)
        }

    @Test
    fun `after a transient refresh failure a later refresh succeeds and stores the rotated tokens`() =
        runTest {
            var refreshReachable = false
            val store = InMemoryTokenStore(expired)
            val client =
                mockClient(store) { request ->
                    when (request.url.encodedPath) {
                        refresh -> {
                            if (!refreshReachable) {
                                throw IOException("no route to host")
                            }
                            respondJson(refreshedBody)
                        }

                        me -> {
                            if (request.headers[HttpHeaders.Authorization] == "Bearer access-2") {
                                respondJson("{}")
                            } else {
                                respondJson("{}", HttpStatusCode.Unauthorized)
                            }
                        }

                        else -> {
                            error("unexpected path ${request.url.encodedPath}")
                        }
                    }
                }

            val first = safeRequest { client.get("me") }
            refreshReachable = true
            val second = safeRequest { client.get("me") }

            assertEquals(NetworkResult.Failure(NetworkError.Unreachable), first)
            assertEquals(NetworkResult.Success(Unit), second)
            assertEquals(rotated, store.tokens.value)
        }
}
