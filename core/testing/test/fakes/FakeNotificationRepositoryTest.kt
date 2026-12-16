package ke.kotlinke.android254.core.testing.fakes

import androidx.paging.testing.asSnapshot
import ke.kotlinke.android254.core.domain.auth.models.AuthDomain
import ke.kotlinke.android254.core.domain.notifications.models.NotificationCategoryDomain
import ke.kotlinke.android254.core.domain.result.DomainError
import ke.kotlinke.android254.core.domain.result.DomainResult
import ke.kotlinke.android254.core.testing.conditions.FakeConditions
import ke.kotlinke.android254.core.testing.conditions.FakeConditionsState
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
            val repository = FakeNotificationRepository(FakeSession(AuthDomain.Guest))

            assertEquals(0, repository.observeUnreadCount().first())
        }

    @Test
    fun `markRead fails with Unauthorized for a guest`() =
        runTest {
            val repository = FakeNotificationRepository(FakeSession(AuthDomain.Guest))

            assertEquals(
                DomainResult.Failure(DomainError.Unauthorized),
                repository.markRead(Fixtures.meetupReminder.id),
            )
        }

    @Test
    fun `observeUnreadCount is zero under a read failure`() =
        runTest {
            val conditions = FakeConditions(FakeConditionsState(readFailure = DomainError.Network))
            val repository = FakeNotificationRepository(FakeSession(), conditions = conditions)

            assertEquals(0, repository.observeUnreadCount().first())
        }

    @Test
    fun `markRead fails with the write failure and leaves the unread count unchanged`() =
        runTest {
            val conditions = FakeConditions(FakeConditionsState(writeFailure = DomainError.Forbidden))
            val repository = FakeNotificationRepository(FakeSession(), conditions = conditions)
            val unread = Fixtures.notifications.count { !it.isRead }

            assertEquals(DomainResult.Failure(DomainError.Forbidden), repository.markRead(Fixtures.meetupReminder.id))
            assertEquals(unread, repository.observeUnreadCount().first())
        }

    @Test
    fun `markAllRead fails with Network while offline and leaves the unread count unchanged`() =
        runTest {
            val conditions = FakeConditions(FakeConditionsState(offline = true))
            val repository = FakeNotificationRepository(FakeSession(), conditions = conditions)
            val unread = Fixtures.notifications.count { !it.isRead }

            assertEquals(DomainResult.Failure(DomainError.Network), repository.markAllRead())
            assertEquals(unread, repository.observeUnreadCount().first())
        }

    @Test
    fun `observeNotifications with a category gives only that category`() =
        runTest {
            val repository = FakeNotificationRepository(FakeSession())

            val results = repository.observeNotifications(NotificationCategoryDomain.Events).asSnapshot()

            assertEquals(listOf(Fixtures.meetupReminder, Fixtures.waitlistPromoted), results)
        }

    @Test
    fun `observeNotifications split across pages gives the same notifications as one page`() =
        runTest {
            val conditions = FakeConditions(FakeConditionsState(pageSize = 2))
            val repository = FakeNotificationRepository(FakeSession(), conditions = conditions)
            val expected = Fixtures.notifications.sortedByDescending { it.createdAt }

            val results = repository.observeNotifications().asSnapshot { scrollTo(Fixtures.notifications.lastIndex) }

            assertEquals(expected, results)
        }
}
