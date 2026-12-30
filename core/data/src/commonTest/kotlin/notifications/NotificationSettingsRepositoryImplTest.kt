package ke.kotlinke.android254.core.data.notifications

import ke.kotlinke.android254.core.domain.notifications.models.NotificationSettingsDomain
import ke.kotlinke.android254.core.domain.result.DomainError
import ke.kotlinke.android254.core.domain.result.DomainResult
import ke.kotlinke.android254.core.network.auth.InMemoryTokenStore
import ke.kotlinke.android254.core.network.auth.models.AuthTokensDto
import ke.kotlinke.android254.core.network.notifications.GetNotificationSettings
import ke.kotlinke.android254.core.network.notifications.UpdateNotificationSettings
import ke.kotlinke.android254.core.network.notifications.models.NotificationSettingsDto
import ke.kotlinke.android254.core.network.result.NetworkError
import ke.kotlinke.android254.core.network.result.NetworkResult
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Instant

class NotificationSettingsRepositoryImplTest {
    private var server = NotificationSettingsDto(meetupReminders = true, events = true, rsvps = true, savedSessions = true)
    private var offline = false
    private val tokenStore = InMemoryTokenStore(tokensOf("member-1"))
    private val repository =
        NotificationSettingsRepositoryImpl(
            getNotificationSettings = GetNotificationSettings { respond() },
            updateNotificationSettings =
                UpdateNotificationSettings { settings ->
                    if (!offline) {
                        server = settings
                    }
                    respond()
                },
            tokenStore = tokenStore,
        )

    @Test
    fun `a saved change is what the settings show next`() =
        runTest {
            val changed = NotificationSettingsDomain(meetupReminders = false, events = true, rsvps = false, savedSessions = false)

            assertEquals(DomainResult.Success(true), repository.updateSettings(changed))

            assertEquals(DomainResult.Success(changed), repository.observeSettings().first())
        }

    @Test
    fun `offline with nothing loaded reports Network`() =
        runTest {
            offline = true

            assertEquals(DomainResult.Failure(DomainError.Network), repository.observeSettings().first())
        }

    @Test
    fun `another member never sees the last member's settings`() =
        runTest {
            repository.updateSettings(NotificationSettingsDomain(meetupReminders = false, events = false))
            tokenStore.save(tokensOf("member-2"))
            offline = true

            assertEquals(DomainResult.Failure(DomainError.Network), repository.observeSettings().first())
        }

    private fun respond(): NetworkResult<NotificationSettingsDto> =
        if (offline) {
            NetworkResult.Failure(NetworkError.Unreachable)
        } else {
            NetworkResult.Success(server)
        }

    private fun tokensOf(memberId: String) = AuthTokensDto(accessToken = "access", refreshToken = "refresh", expiresAt = Instant.parse("2027-01-01T00:00:00Z"), memberId = memberId)
}
