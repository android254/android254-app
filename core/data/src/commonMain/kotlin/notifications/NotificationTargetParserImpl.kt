package ke.kotlinke.android254.core.data.notifications

import ke.kotlinke.android254.core.data.error.toDomainResult
import ke.kotlinke.android254.core.domain.notifications.NotificationTarget
import ke.kotlinke.android254.core.domain.notifications.NotificationTargetParser
import ke.kotlinke.android254.core.domain.result.DomainResult
import ke.kotlinke.android254.core.network.notifications.DecodeNotificationTarget
import ke.kotlinke.android254.core.network.notifications.NotificationTargetDto

private val ID_PATTERN = Regex("[A-Za-z0-9_-]{1,64}")

internal class NotificationTargetParserImpl(
    private val decodeNotificationTarget: DecodeNotificationTarget,
) : NotificationTargetParser {
    // Any app can send the text, and the IDs end up in request paths, so anything that isn't a plain ID opens nothing.
    override fun parse(text: String): DomainResult<NotificationTarget> =
        decodeNotificationTarget(text).toDomainResult { target ->
            when {
                target.ids().all(ID_PATTERN::matches) -> target.toDomain()
                else -> NotificationTarget.None
            }
        }
}

private fun NotificationTargetDto.ids(): List<String> =
    when (this) {
        is NotificationTargetDto.Event -> listOf(id)
        is NotificationTargetDto.Session -> listOf(eventId, sessionId)
        is NotificationTargetDto.TalkSubmission -> listOf(id)
        is NotificationTargetDto.Job -> listOf(id)
        is NotificationTargetDto.Member -> listOf(id)
        is NotificationTargetDto.Topic -> listOf(id)
        is NotificationTargetDto.Rating -> listOf(id)
        is NotificationTargetDto.RunDay -> listOf(id)
        NotificationTargetDto.None -> emptyList()
    }
