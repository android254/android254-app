package ke.kotlinke.android254.core.network.events

import io.ktor.client.call.body
import io.ktor.client.request.get
import ke.kotlinke.android254.core.network.client.BackendClient
import ke.kotlinke.android254.core.network.common.ItemsDto
import ke.kotlinke.android254.core.network.result.NetworkResult
import ke.kotlinke.android254.core.network.result.safeRequest

fun interface GetSavedSessions {
    suspend operator fun invoke(): NetworkResult<List<String>>
}

internal class GetSavedSessionsImpl(
    private val client: BackendClient,
) : GetSavedSessions {
    override suspend fun invoke(): NetworkResult<List<String>> =
        safeRequest(
            block = { client.httpClient.get("me/saved-sessions") },
            decode = { response -> response.body<ItemsDto<String>>().items },
        )
}
