package ke.kotlinke.android254.core.network.events

import io.ktor.client.request.delete
import io.ktor.client.request.put
import ke.kotlinke.android254.core.network.client.BackendClient
import ke.kotlinke.android254.core.network.result.NetworkResult
import ke.kotlinke.android254.core.network.result.safeRequest

fun interface ChangeSavedSession {
    suspend operator fun invoke(
        id: String,
        saved: Boolean,
    ): NetworkResult<Unit>
}

internal class ChangeSavedSessionImpl(
    private val client: BackendClient,
) : ChangeSavedSession {
    override suspend fun invoke(
        id: String,
        saved: Boolean,
    ): NetworkResult<Unit> {
        val path = "me/saved-sessions/$id"
        return safeRequest(
            block = {
                if (saved) {
                    client.httpClient.put(path)
                } else {
                    client.httpClient.delete(path)
                }
            },
        )
    }
}
