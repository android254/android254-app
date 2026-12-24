package ke.kotlinke.android254.core.domain.notifications

import ke.kotlinke.android254.core.domain.notifications.models.NotificationSettingsDomain
import ke.kotlinke.android254.core.domain.result.DomainResult
import kotlinx.coroutines.flow.Flow

interface NotificationSettingsRepository {
    fun observeSettings(): Flow<DomainResult<NotificationSettingsDomain>>

    suspend fun updateSettings(settings: NotificationSettingsDomain): DomainResult<Boolean>
}
