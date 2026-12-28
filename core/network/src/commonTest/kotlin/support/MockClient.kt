package ke.kotlinke.android254.core.network.support

import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.MockRequestHandleScope
import io.ktor.client.engine.mock.MockRequestHandler
import io.ktor.client.engine.mock.respond
import io.ktor.client.request.HttpResponseData
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.headersOf
import ke.kotlinke.android254.core.network.NetworkConfig
import ke.kotlinke.android254.core.network.auth.InMemoryTokenStore
import ke.kotlinke.android254.core.network.auth.RefreshSessionImpl
import ke.kotlinke.android254.core.network.auth.TokenStore
import ke.kotlinke.android254.core.network.auth.models.SupabaseConfig
import ke.kotlinke.android254.core.network.client.AuthClient
import ke.kotlinke.android254.core.network.client.AuthClientImpl
import ke.kotlinke.android254.core.network.client.BackendClientImpl
import ke.kotlinke.android254.core.network.client.HttpClientBuilderImpl

val testSupabaseConfig = SupabaseConfig(url = "https://auth.test", publishableKey = "test-publishable-key")

// Backend client on https://api.test; its token refreshes go to https://auth.test. Both answer with [handler].
fun mockClient(
    tokenStore: TokenStore = InMemoryTokenStore(),
    handler: MockRequestHandler,
): HttpClient {
    val builder = HttpClientBuilderImpl(MockEngine(handler))
    val authClient = AuthClientImpl(testSupabaseConfig, builder)
    return BackendClientImpl(
        config = NetworkConfig("https://api.test"),
        tokenStore = tokenStore,
        refreshSession = RefreshSessionImpl(authClient),
        builder = builder,
    ).httpClient
}

internal fun mockAuthClient(handler: MockRequestHandler): AuthClient = AuthClientImpl(testSupabaseConfig, HttpClientBuilderImpl(MockEngine(handler)))

fun MockRequestHandleScope.respondJson(
    body: String,
    status: HttpStatusCode = HttpStatusCode.OK,
): HttpResponseData =
    respond(
        content = body,
        status = status,
        headers = headersOf(HttpHeaders.ContentType, "application/json"),
    )
