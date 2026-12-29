package ke.kotlinke.android254.feature.notifications.impl.inbox.viewmodel

import androidx.navigation3.runtime.NavKey
import androidx.paging.testing.asSnapshot
import ke.kotlinke.android254.core.domain.auth.models.AuthDomain
import ke.kotlinke.android254.core.domain.ids.NotificationId
import ke.kotlinke.android254.core.domain.notifications.Notification
import ke.kotlinke.android254.core.domain.notifications.NotificationTarget
import ke.kotlinke.android254.core.domain.notifications.NotificationType
import ke.kotlinke.android254.core.domain.notifications.models.NotificationCategoryDomain
import ke.kotlinke.android254.core.domain.result.DomainError
import ke.kotlinke.android254.core.testing.conditions.FakeConditions
import ke.kotlinke.android254.core.testing.conditions.FakeConditionsState
import ke.kotlinke.android254.core.testing.fakes.FakeAuthRepository
import ke.kotlinke.android254.core.testing.fakes.FakeNotificationRepository
import ke.kotlinke.android254.core.testing.fixtures.Fixtures
import ke.kotlinke.android254.core.testing.session.FakeSession
import ke.kotlinke.android254.feature.notifications.api.NotificationDestinations
import ke.kotlinke.android254.feature.notifications.impl.inbox.NotificationRow
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlin.time.Clock
import kotlin.time.Duration
import kotlin.time.Duration.Companion.days
import kotlin.time.Duration.Companion.hours
import kotlin.time.Instant

class NotificationsViewModelTest {
    private val session = FakeSession()
    private val conditions = FakeConditions()
    private val reminder = notification("reminder", NotificationType.MeetupReminder, age = 2.hours)
    private val cancelled = notification("cancelled", NotificationType.EventCancelled, age = 2.days, isRead = true)
    private val talk = notification("talk", NotificationType.TalkAccepted, age = 3.days, target = NotificationTarget.None)
    private val old = notification("old", NotificationType.General, age = 30.days, isRead = true, target = NotificationTarget.None)

    @BeforeTest
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
    }

    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `each group has one header above its items`() =
        runTest {
            assertEquals(
                listOf("Today", "reminder", "EarlierThisWeek", "cancelled", "talk", "Earlier", "old"),
                viewModel().labels(),
            )
        }

    @Test
    fun `a group with no items has no header`() =
        runTest {
            assertEquals(listOf("EarlierThisWeek", "talk"), viewModel(listOf(talk)).labels())
        }

    @Test
    fun `a filter shows only its own category`() =
        runTest {
            val viewModel = viewModel()

            viewModel.onEvent(NotificationsEvent.FilterPicked(NotificationsFilter.Events))

            assertEquals(listOf("Today", "reminder", "EarlierThisWeek", "cancelled"), viewModel.labels())
            viewModel.onEvent(NotificationsEvent.FilterPicked(NotificationsFilter.Mentors))
            assertEquals(emptyList(), viewModel.labels())
        }

    @Test
    fun `mark all read shows only under All while something is unread`() =
        runTest {
            val viewModel = viewModel()
            assertEquals(2, viewModel.state.value.unreadCount)
            assertTrue(viewModel.state.value.showsMarkAllRead)

            viewModel.onEvent(NotificationsEvent.FilterPicked(NotificationsFilter.Events))
            assertFalse(viewModel.state.value.showsMarkAllRead)

            viewModel.onEvent(NotificationsEvent.FilterPicked(NotificationsFilter.All))
            viewModel.onEvent(NotificationsEvent.MarkAllReadClicked)
            assertEquals(0, viewModel.state.value.unreadCount)
            assertFalse(viewModel.state.value.showsMarkAllRead)
            assertTrue(viewModel.items().none { it.unread })
        }

    @Test
    fun `a failed mark all read changes nothing and says so`() =
        runTest {
            val viewModel = viewModel()
            conditions.set(FakeConditionsState(offline = true))

            viewModel.onEvent(NotificationsEvent.MarkAllReadClicked)

            assertEquals(
                NotificationsEffect.ShowMessage(NotificationsMessage.MarkAllReadFailed),
                viewModel.effects.flow.first(),
            )
            assertEquals(2, viewModel.state.value.unreadCount)

            conditions.set(FakeConditionsState(writeFailure = DomainError.Unknown(null)))
            viewModel.onEvent(NotificationsEvent.MarkAllReadClicked)
            assertEquals(NotificationsEffect.ShowMessage(NotificationsMessage.ServerFailed), viewModel.effects.flow.first())
            assertFalse(viewModel.state.value.markingAllRead)
        }

    @Test
    fun `tapping an item opens its screen and marks it as read`() =
        runTest {
            val viewModel = viewModel()

            viewModel.onEvent(NotificationsEvent.NotificationClicked(viewModel.item(reminder)))

            assertEquals(NotificationsEffect.Navigate(TargetKey), viewModel.effects.flow.first())
            assertFalse(viewModel.item(reminder).unread)
            assertEquals(1, viewModel.state.value.unreadCount)
        }

    @Test
    fun `offline an item still opens and stays unread with no message`() =
        runTest {
            val viewModel = viewModel()
            val item = viewModel.item(reminder)
            conditions.set(FakeConditionsState(offline = true))

            viewModel.onEvent(NotificationsEvent.NotificationClicked(item))
            viewModel.onEvent(NotificationsEvent.SignInClicked)

            assertEquals(NotificationsEffect.Navigate(TargetKey), viewModel.effects.flow.first())
            assertEquals(NotificationsEffect.OpenSignIn, viewModel.effects.flow.first())
            assertEquals(2, viewModel.state.value.unreadCount)
        }

    @Test
    fun `an item that leads nowhere is only marked as read`() =
        runTest {
            val viewModel = viewModel()

            viewModel.onEvent(NotificationsEvent.NotificationClicked(viewModel.item(talk)))
            viewModel.onEvent(NotificationsEvent.SignInClicked)

            assertEquals(NotificationsEffect.OpenSignIn, viewModel.effects.flow.first())
            assertFalse(viewModel.item(talk).unread)
        }

    @Test
    fun `a guest is asked to sign in and sees the inbox after signing in`() =
        runTest {
            session.set(AuthDomain.Guest)
            val viewModel = viewModel()
            assertTrue(viewModel.state.value.guest)
            assertEquals(0, viewModel.state.value.unreadCount)

            session.set(AuthDomain.SignedIn(Fixtures.me.id))

            assertFalse(viewModel.state.value.guest)
            assertEquals(2, viewModel.state.value.unreadCount)
            assertEquals(4, viewModel.items().size)
        }

    @Test
    fun `a failed pull to refresh says so`() =
        runTest {
            val viewModel = viewModel()

            viewModel.onEvent(NotificationsEvent.PullRefreshFailed(offline = true))
            assertEquals(NotificationsEffect.ShowMessage(NotificationsMessage.RefreshFailed), viewModel.effects.flow.first())

            viewModel.onEvent(NotificationsEvent.PullRefreshFailed(offline = false))
            assertEquals(NotificationsEffect.ShowMessage(NotificationsMessage.ServerFailed), viewModel.effects.flow.first())
        }

    @Test
    fun `an item carries its category`() =
        runTest {
            val viewModel = viewModel()

            assertEquals(NotificationCategoryDomain.Events, viewModel.item(cancelled).category)
            assertEquals(NotificationCategoryDomain.Community, viewModel.item(old).category)
        }

    private suspend fun NotificationsViewModel.labels(): List<String> =
        notifications.asSnapshot().map { row ->
            when (row) {
                is NotificationRow.Header -> row.group.name
                is NotificationRow.Item -> row.id.value
            }
        }

    private suspend fun NotificationsViewModel.items(): List<NotificationRow.Item> = notifications.asSnapshot().filterIsInstance<NotificationRow.Item>()

    private suspend fun NotificationsViewModel.item(notification: Notification): NotificationRow.Item = items().single { it.id == notification.id }

    private fun viewModel(notifications: List<Notification> = listOf(reminder, cancelled, talk, old)): NotificationsViewModel =
        NotificationsViewModel(
            notificationRepository = FakeNotificationRepository(session, notifications, conditions),
            destinations = FakeDestinations,
            clock = FixedClock,
            authRepository = FakeAuthRepository(session, conditions),
        )

    private fun notification(
        id: String,
        type: NotificationType,
        age: Duration,
        isRead: Boolean = false,
        target: NotificationTarget = NotificationTarget.Event(Fixtures.meetup.id),
    ) = Notification(
        id = NotificationId(id),
        type = type,
        title = id,
        body = "",
        createdAt = FixedClock.now() - age,
        isRead = isRead,
        target = target,
    )
}

private data object TargetKey : NavKey

private object FakeDestinations : NotificationDestinations {
    override fun keyFor(target: NotificationTarget): NavKey? =
        when (target) {
            NotificationTarget.None -> null
            else -> TargetKey
        }
}

private object FixedClock : Clock {
    override fun now(): Instant = Instant.parse("2027-01-20T09:00:00Z")
}
