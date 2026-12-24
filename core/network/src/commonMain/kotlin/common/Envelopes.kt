package ke.kotlinke.android254.core.network.common

import io.ktor.client.request.HttpRequestBuilder
import io.ktor.client.request.header
import io.ktor.client.request.parameter
import kotlinx.serialization.Serializable

/** A list reply: `{ "items": [...] }`. */
@Serializable
data class ItemsDto<T>(
    val items: List<T>,
)

/**
 * A paged reply: `{ "items": [...], "nextCursor": ... }`. [nextCursor] is null on the last page. [totalCount] is the number of matches across all pages, sent by endpoints that
 * report it (`GET /v1/jobs`), and null elsewhere.
 */
@Serializable
data class PageDto<T>(
    val items: List<T>,
    val nextCursor: String?,
    val totalCount: Int? = null,
)

/** The error body the backend returns with a non-2xx reply. [code] is parsed but not used for mapping. */
@Serializable
internal data class ApiErrorDto(
    val code: String? = null,
    val message: String? = null,
    val field: String? = null,
)

/** Adds the `cursor` and `limit` query parameters, each only when it isn't null. */
internal fun HttpRequestBuilder.page(
    cursor: String?,
    limit: Int?,
) {
    cursor?.let { parameter("cursor", it) }
    limit?.let { parameter("limit", it) }
}

/** Sets the `Idempotency-Key` header. The caller creates [key] once per user action and reuses it on retries. */
internal fun HttpRequestBuilder.idempotencyKey(key: String) {
    header("Idempotency-Key", key)
}
