package ke.kotlinke.android254.core.data.notifications

import ke.kotlinke.android254.core.data.error.toDomainResult
import ke.kotlinke.android254.core.domain.notifications.NotificationSettingsRepository
import ke.kotlinke.android254.core.domain.notifications.models.NotificationSettingsDomain
import ke.kotlinke.android254.core.domain.result.DomainResult
import ke.kotlinke.android254.core.network.auth.TokenStore
import ke.kotlinke.android254.core.network.notifications.GetNotificationSettings
import ke.kotlinke.android254.core.network.notifications.UpdateNotificationSettings
import ke.kotlinke.android254.core.network.notifications.models.NotificationSettingsDto
import ke.kotlinke.android254.core.network.result.NetworkResult
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.channelFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

internal class NotificationSettingsRepositoryImpl(
    private val getNotificationSettings: GetNotificationSettings,
    private val updateNotificationSettings: UpdateNotificationSettings,
    private val tokenStore: TokenStore,
) : NotificationSettingsRepository {
    private data class Saved(
        val memberId: String?,
        val settings: NotificationSettingsDomain,
    )

    private val saved = MutableStateFlow<Saved?>(null)

    // One call at a time, so a slow read can't overwrite a newer save.
    private val calls = Mutex()

    override fun observeSettings(): Flow<DomainResult<NotificationSettingsDomain>> =
        channelFlow {
            val memberId = currentMemberId()
            launch {
                val result = calls.withLock { getNotificationSettings().store(memberId) }
                if (result is DomainResult.Failure) {
                    send(result)
                }
            }
            saved.collect { current ->
                if (current != null && current.memberId == memberId) {
                    send(DomainResult.Success(current.settings))
                }
            }
        }

    override suspend fun updateSettings(settings: NotificationSettingsDomain): DomainResult<Boolean> {
        val memberId = currentMemberId()
        return calls.withLock { updateNotificationSettings(settings.toDto()).store(memberId) }
    }

    private fun NetworkResult<NotificationSettingsDto>.store(memberId: String?): DomainResult<Boolean> =
        toDomainResult { settings ->
            saved.value = Saved(memberId, settings.toDomain())
            true
        }

    private suspend fun currentMemberId(): String? {
        tokenStore.awaitLoaded()
        return tokenStore.tokens.value?.memberId
    }
}
