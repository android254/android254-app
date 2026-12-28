package ke.kotlinke.android254.core.network.notifications

import io.ktor.client.call.body
import io.ktor.client.request.put
import io.ktor.client.request.setBody
import ke.kotlinke.android254.core.network.client.BackendClient
import ke.kotlinke.android254.core.network.notifications.models.NotificationSettingsDto
import ke.kotlinke.android254.core.network.result.NetworkResult
import ke.kotlinke.android254.core.network.result.safeRequest

fun interface UpdateNotificationSettings {
    suspend operator fun invoke(settings: NotificationSettingsDto): NetworkResult<NotificationSettingsDto>
}

internal class UpdateNotificationSettingsImpl(
    private val client: BackendClient,
) : UpdateNotificationSettings {
    override suspend fun invoke(settings: NotificationSettingsDto): NetworkResult<NotificationSettingsDto> =
        safeRequest(
            block = {
                client.httpClient.put("me/notification-settings") {
                    setBody(settings)
                }
            },
            decode = { response -> response.body<NotificationSettingsDto>() },
        )
}
