package ke.kotlinke.android254.core.network

import io.ktor.client.request.HttpRequestData
import io.ktor.client.request.get
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.http.HttpHeaders
import ke.kotlinke.android254.core.network.auth.AuthTokensDto
import ke.kotlinke.android254.core.network.auth.InMemoryTokenStore
import ke.kotlinke.android254.core.network.auth.TokenStore
import ke.kotlinke.android254.core.network.support.mockClient
import ke.kotlinke.android254.core.network.support.respondJson
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Instant

/** A store that holds no tokens until [gate] completes, then loads [loaded], as a persistent store does. */
private class GatedTokenStore(
    private val loaded: AuthTokensDto,
    private val gate: CompletableDeferred<Unit>,
) : TokenStore {
    private val state = MutableStateFlow<AuthTokensDto?>(null)

    override val tokens: StateFlow<AuthTokensDto?> = state.asStateFlow()

    override suspend fun awaitLoaded() {
        gate.await()
        state.value = loaded
    }

    override suspend fun save(tokens: AuthTokensDto) {
        state.value = tokens
    }

    override suspend fun clear() {
        state.value = null
    }
}

class HttpClientTest {
    private val tokens =
        AuthTokensDto(
            accessToken = "access-1",
            refreshToken = "refresh-1",
            expiresAt = Instant.parse("2027-01-22T18:15:00Z"),
            memberId = "mem_01",
        )

    @Test
    fun `a member call with tokens carries the bearer header and the v1 URL`() =
        runTest {
            val sent = mutableListOf<HttpRequestData>()
            val client =
                mockClient(InMemoryTokenStore(tokens)) { request ->
                    sent += request
                    respondJson("{}")
                }

            client.get("me")

            assertEquals("Bearer access-1", sent.single().headers[HttpHeaders.Authorization])
            assertEquals("https://api.test/v1/me", sent.single().url.toString())
        }

    @Test
    fun `tokens saved after the client was built are sent on the next call`() =
        runTest {
            val sent = mutableListOf<HttpRequestData>()
            val store = InMemoryTokenStore()
            val client =
                mockClient(store) { request ->
                    sent += request
                    respondJson("{}")
                }

            client.get("me")
            store.save(tokens)
            client.get("me")

            assertNull(sent[0].headers[HttpHeaders.Authorization])
            assertEquals("Bearer access-1", sent[1].headers[HttpHeaders.Authorization])
        }

    @Test
    fun `a member call with no tokens sends no authorization header`() =
        runTest {
            val sent = mutableListOf<HttpRequestData>()
            val client =
                mockClient(InMemoryTokenStore()) { request ->
                    sent += request
                    respondJson("{}")
                }

            client.get("me")

            assertNull(sent.single().headers[HttpHeaders.Authorization])
        }

    @Test
    fun `an auth-flow call never carries the bearer header, even with tokens`() =
        runTest {
            val sent = mutableListOf<HttpRequestData>()
            val client =
                mockClient(InMemoryTokenStore(tokens)) { request ->
                    sent += request
                    respondJson("{}")
                }

            client.post("auth/github/token") {
                setBody("{}")
            }

            assertNull(sent.single().headers[HttpHeaders.Authorization])
            assertEquals("https://api.test/v1/auth/github/token", sent.single().url.toString())
        }

    @Test
    fun `a request waits for the store to load and then carries the stored bearer token`() =
        runTest {
            val sent = mutableListOf<HttpRequestData>()
            val gate = CompletableDeferred<Unit>()
            val client =
                mockClient(GatedTokenStore(tokens, gate)) { request ->
                    sent += request
                    respondJson("{}")
                }

            val pending = async { client.get("me") }
            runCurrent()
            assertTrue(sent.isEmpty())

            gate.complete(Unit)
            pending.await()

            assertEquals("Bearer access-1", sent.single().headers[HttpHeaders.Authorization])
        }
}
