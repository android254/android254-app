package ke.kotlinke.android254.core.testing.fakes

import ke.kotlinke.android254.core.domain.notifications.NotificationSettingsRepository
import ke.kotlinke.android254.core.domain.notifications.models.NotificationSettingsDomain
import ke.kotlinke.android254.core.domain.result.DomainResult
import ke.kotlinke.android254.core.testing.conditions.FakeConditions
import ke.kotlinke.android254.core.testing.conditions.call
import ke.kotlinke.android254.core.testing.conditions.read
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map

class FakeNotificationSettingsRepository(
    settings: NotificationSettingsDomain = NotificationSettingsDomain(meetupReminders = true, events = true),
    private val conditions: FakeConditions = FakeConditions(),
) : NotificationSettingsRepository {
    private val saved = MutableStateFlow(settings)

    val settings: NotificationSettingsDomain
        get() = saved.value

    override fun observeSettings(): Flow<DomainResult<NotificationSettingsDomain>> =
        conditions.read(
            whenFailed = { DomainResult.Failure(it) },
            source = saved.map { DomainResult.Success(it) },
        )

    override suspend fun updateSettings(settings: NotificationSettingsDomain): DomainResult<Boolean> =
        conditions.call {
            saved.value = settings
            DomainResult.Success(true)
        }
}
