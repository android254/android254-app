package ke.kotlinke.android254.core.network

/**
 * Where the backend lives.
 *
 * @property baseUrl the backend origin without `/v1`, for example `https://api.example.com`. Every request path is
 * resolved under `/v1/` by [createHttpClient].
 */
data class NetworkConfig(
    val baseUrl: String,
)
