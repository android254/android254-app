package ke.kotlinke.android254.core.domain.notifications

import ke.kotlinke.android254.core.domain.result.DomainResult

interface NotificationPromptRepository {
    suspend fun wasShown(): DomainResult<Boolean>

    suspend fun markShown(): DomainResult<Boolean>
}
