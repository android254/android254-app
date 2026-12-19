package ke.kotlinke.android254.core.network.client

import io.ktor.client.HttpClient
import io.ktor.client.plugins.defaultRequest
import io.ktor.client.request.header
import ke.kotlinke.android254.core.network.auth.models.SupabaseConfig

internal interface AuthClient {
    val httpClient: HttpClient
}

internal class AuthClientImpl(
    config: SupabaseConfig,
    builder: HttpClientBuilder,
) : AuthClient {
    override val httpClient: HttpClient =
        builder.build("${config.url.trimEnd('/')}/auth/v1/") {
            defaultRequest {
                header("apikey", config.publishableKey)
            }
        }
}
