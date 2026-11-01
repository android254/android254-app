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
import ke.kotlinke.android254.core.network.auth.TokenStore
import ke.kotlinke.android254.core.network.createHttpClient

/** A client on `https://api.test` whose engine answers with [handler]. */
fun mockClient(
    tokenStore: TokenStore = InMemoryTokenStore(),
    handler: MockRequestHandler,
): HttpClient = createHttpClient(NetworkConfig("https://api.test"), tokenStore, MockEngine(handler))

/** Replies with a JSON body. */
fun MockRequestHandleScope.respondJson(
    body: String,
    status: HttpStatusCode = HttpStatusCode.OK,
): HttpResponseData =
    respond(
        content = body,
        status = status,
        headers = headersOf(HttpHeaders.ContentType, "application/json"),
    )
