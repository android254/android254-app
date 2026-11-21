package ke.kotlinke.android254.core.network.client

import io.ktor.client.HttpClient
import io.ktor.client.HttpClientConfig
import io.ktor.client.engine.HttpClientEngine
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.client.plugins.defaultRequest
import io.ktor.http.ContentType
import io.ktor.http.contentType
import io.ktor.serialization.kotlinx.json.json
import ke.kotlinke.android254.core.network.NetworkJson

internal interface HttpClientBuilder {
    fun build(
        baseUrl: String,
        configure: HttpClientConfig<*>.() -> Unit = {},
    ): HttpClient
}

internal class HttpClientBuilderImpl(
    private val engine: HttpClientEngine,
) : HttpClientBuilder {
    override fun build(
        baseUrl: String,
        configure: HttpClientConfig<*>.() -> Unit,
    ): HttpClient =
        HttpClient(engine) {
            install(ContentNegotiation) {
                json(NetworkJson)
            }

            defaultRequest {
                url(baseUrl)
                contentType(ContentType.Application.Json)
            }

            configure()
        }
}
