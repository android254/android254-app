package ke.kotlinke.android254.core.network.notifications

import io.ktor.client.call.body
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import ke.kotlinke.android254.core.network.client.BackendClient
import ke.kotlinke.android254.core.network.notifications.models.DeviceDto
import ke.kotlinke.android254.core.network.notifications.models.RegisterDeviceRequestDto
import ke.kotlinke.android254.core.network.result.NetworkResult
import ke.kotlinke.android254.core.network.result.safeRequest

fun interface RegisterDevice {
    suspend operator fun invoke(token: String): NetworkResult<DeviceDto>
}

internal class RegisterDeviceImpl(
    private val client: BackendClient,
) : RegisterDevice {
    override suspend fun invoke(token: String): NetworkResult<DeviceDto> =
        safeRequest(
            block = {
                client.httpClient.post("devices") {
                    setBody(RegisterDeviceRequestDto(token, devicePlatform()))
                }
            },
            decode = { response -> response.body<DeviceDto>() },
        )
}
