package ke.kotlinke.android254.core.network.notifications

import io.ktor.client.request.delete
import ke.kotlinke.android254.core.network.client.BackendClient
import ke.kotlinke.android254.core.network.result.NetworkResult
import ke.kotlinke.android254.core.network.result.safeRequest

fun interface RemoveDevice {
    suspend operator fun invoke(id: String): NetworkResult<Boolean>
}

internal class RemoveDeviceImpl(
    private val client: BackendClient,
) : RemoveDevice {
    override suspend fun invoke(id: String): NetworkResult<Boolean> =
        safeRequest(
            block = { client.httpClient.delete("devices/$id") },
            decode = { true },
        )
}
