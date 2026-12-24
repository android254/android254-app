package ke.kotlinke.android254.core.network.notifications

import io.ktor.client.call.body
import io.ktor.client.request.get
import ke.kotlinke.android254.core.network.client.BackendClient
import ke.kotlinke.android254.core.network.notifications.models.NotificationSettingsDto
import ke.kotlinke.android254.core.network.result.NetworkResult
import ke.kotlinke.android254.core.network.result.safeRequest

fun interface GetNotificationSettings {
    suspend operator fun invoke(): NetworkResult<NotificationSettingsDto>
}

internal class GetNotificationSettingsImpl(
    private val client: BackendClient,
) : GetNotificationSettings {
    override suspend fun invoke(): NetworkResult<NotificationSettingsDto> =
        safeRequest(
            block = { client.httpClient.get("me/notification-settings") },
            decode = { response -> response.body<NotificationSettingsDto>() },
        )
}
