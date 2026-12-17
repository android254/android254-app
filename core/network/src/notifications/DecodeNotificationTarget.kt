package ke.kotlinke.android254.core.network.notifications

import ke.kotlinke.android254.core.network.NetworkJson
import ke.kotlinke.android254.core.network.result.NetworkError
import ke.kotlinke.android254.core.network.result.NetworkResult
import kotlinx.serialization.SerializationException

fun interface DecodeNotificationTarget {
    operator fun invoke(text: String): NetworkResult<NotificationTargetDto>
}

internal class DecodeNotificationTargetImpl : DecodeNotificationTarget {
    override fun invoke(text: String): NetworkResult<NotificationTargetDto> =
        try {
            NetworkResult.Success(NetworkJson.decodeFromString(NotificationTargetDto.serializer(), text))
        } catch (e: SerializationException) {
            NetworkResult.Failure(NetworkError.Unknown(status = null, message = e.message))
        }
}
