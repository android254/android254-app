package ke.kotlinke.android254.core.domain.notifications

import ke.kotlinke.android254.core.domain.result.DomainResult

interface NotificationTargetParser {
    fun parse(text: String): DomainResult<NotificationTarget>
}
