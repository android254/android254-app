package ke.kotlinke.android254.core.data.notifications

import ke.kotlinke.android254.core.domain.notifications.NotificationPromptRepository
import ke.kotlinke.android254.core.domain.result.DomainError
import ke.kotlinke.android254.core.domain.result.DomainResult
import ke.kotlinke.android254.core.local.preferences.AppPreferences
import kotlinx.coroutines.flow.first
import okio.IOException

internal class NotificationPromptRepositoryImpl(
    private val appPreferences: AppPreferences,
) : NotificationPromptRepository {
    override suspend fun wasShown(): DomainResult<Boolean> = storageResult { appPreferences.notificationPromptShown.first() }

    override suspend fun markShown(): DomainResult<Boolean> =
        storageResult {
            appPreferences.setNotificationPromptShown()
            true
        }

    private suspend fun storageResult(block: suspend () -> Boolean): DomainResult<Boolean> =
        try {
            DomainResult.Success(block())
        } catch (e: IOException) {
            DomainResult.Failure(DomainError.Unknown(e.message))
        }
}
