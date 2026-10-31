package ke.kotlinke.android254.core.testing.fakes

import ke.kotlinke.android254.core.domain.repository.AuthState
import ke.kotlinke.android254.core.domain.result.DomainError
import ke.kotlinke.android254.core.domain.result.DomainResult
import ke.kotlinke.android254.core.testing.fixtures.Fixtures
import ke.kotlinke.android254.core.testing.session.FakeSession
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

class FakeNotificationRepositoryTest {
    @Test
    fun `observeUnreadCount starts at the fixture's unread count`() =
        runTest {
            val repository = FakeNotificationRepository(FakeSession())

            assertEquals(Fixtures.notifications.count { !it.isRead }, repository.observeUnreadCount().first())
        }

    @Test
    fun `markRead on one unread notification lowers the count by one`() =
        runTest {
            val repository = FakeNotificationRepository(FakeSession())
            val before = repository.observeUnreadCount().first()

            repository.markRead(Fixtures.meetupReminder.id)

            assertEquals(before - 1, repository.observeUnreadCount().first())
        }

    @Test
    fun `markAllRead makes the unread count zero`() =
        runTest {
            val repository = FakeNotificationRepository(FakeSession())

            repository.markAllRead()

            assertEquals(0, repository.observeUnreadCount().first())
        }

    @Test
    fun `observeUnreadCount is zero for a guest`() =
        runTest {
            val repository = FakeNotificationRepository(FakeSession(AuthState.Guest))

            assertEquals(0, repository.observeUnreadCount().first())
        }

    @Test
    fun `markRead fails with Unauthorized for a guest`() =
        runTest {
            val repository = FakeNotificationRepository(FakeSession(AuthState.Guest))

            assertEquals(
                DomainResult.Failure(DomainError.Unauthorized),
                repository.markRead(Fixtures.meetupReminder.id),
            )
        }
}
