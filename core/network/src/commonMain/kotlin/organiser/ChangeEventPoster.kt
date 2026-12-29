package ke.kotlinke.android254.core.network.organiser

import io.ktor.client.call.body
import io.ktor.client.request.delete
import io.ktor.client.request.put
import io.ktor.client.request.setBody
import io.ktor.http.ContentType
import io.ktor.http.content.ByteArrayContent
import ke.kotlinke.android254.core.network.client.BackendClient
import ke.kotlinke.android254.core.network.organiser.models.ManagedEventDto
import ke.kotlinke.android254.core.network.result.NetworkResult
import ke.kotlinke.android254.core.network.result.safeRequest

interface ChangeEventPoster {
    suspend fun set(
        id: String,
        jpeg: ByteArray,
    ): NetworkResult<ManagedEventDto>

    suspend fun remove(id: String): NetworkResult<ManagedEventDto>
}

internal class ChangeEventPosterImpl(
    private val client: BackendClient,
) : ChangeEventPoster {
    override suspend fun set(
        id: String,
        jpeg: ByteArray,
    ): NetworkResult<ManagedEventDto> =
        safeRequest(
            block = {
                client.httpClient.put("organiser/events/$id/poster") {
                    setBody(ByteArrayContent(jpeg, ContentType.Image.JPEG))
                }
            },
            decode = { response -> response.body<ManagedEventDto>() },
        )

    override suspend fun remove(id: String): NetworkResult<ManagedEventDto> =
        safeRequest(
            block = { client.httpClient.delete("organiser/events/$id/poster") },
            decode = { response -> response.body<ManagedEventDto>() },
        )
}
