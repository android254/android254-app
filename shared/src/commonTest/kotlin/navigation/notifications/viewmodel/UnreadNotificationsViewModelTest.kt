package ke.kotlinke.android254.navigation.notifications.viewmodel

import ke.kotlinke.android254.core.domain.auth.models.AuthDomain
import ke.kotlinke.android254.core.domain.repository.NotificationRepository
import ke.kotlinke.android254.core.domain.result.DomainResult
import ke.kotlinke.android254.core.platform.push.PushArrivals
import ke.kotlinke.android254.core.testing.fakes.FakeAuthRepository
import ke.kotlinke.android254.core.testing.fakes.FakeNotificationRepository
import ke.kotlinke.android254.core.testing.fixtures.Fixtures
import ke.kotlinke.android254.core.testing.session.FakeSession
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class UnreadNotificationsViewModelTest {
    private val session = FakeSession()
    private val pushArrivals = PushArrivals()

    @BeforeTest
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
    }

    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `the dot goes away once everything is read`() =
        runTest {
            val repository = FakeNotificationRepository(session)
            val viewModel = viewModel(repository)
            assertTrue(viewModel.state.value.hasUnread)

            repository.markAllRead()

            assertFalse(viewModel.state.value.hasUnread)
        }

    @Test
    fun `a guest never sees the dot`() {
        session.set(AuthDomain.Guest)
        val viewModel = viewModel(RefreshedNotifications(unreadInCache = 3))

        viewModel.onEvent(UnreadNotificationsEvent.AppForegrounded)

        assertFalse(viewModel.state.value.hasUnread)
    }

    @Test
    fun `coming to the foreground shows notifications that arrived meanwhile`() {
        val viewModel = viewModel(RefreshedNotifications())
        assertFalse(viewModel.state.value.hasUnread)

        viewModel.onEvent(UnreadNotificationsEvent.AppForegrounded)

        assertTrue(viewModel.state.value.hasUnread)
    }

    @Test
    fun `signing in while the app is open loads the notifications`() {
        session.set(AuthDomain.Guest)
        val viewModel = viewModel(RefreshedNotifications())
        viewModel.onEvent(UnreadNotificationsEvent.AppForegrounded)

        session.set(AuthDomain.SignedIn(Fixtures.me.id))

        assertTrue(viewModel.state.value.hasUnread)
    }

    @Test
    fun `a push that arrives while the app is open shows the dot`() {
        val viewModel = viewModel(RefreshedNotifications())
        assertFalse(viewModel.state.value.hasUnread)

        pushArrivals.publish()

        assertTrue(viewModel.state.value.hasUnread)
    }

    private fun viewModel(repository: NotificationRepository) = UnreadNotificationsViewModel(repository, FakeAuthRepository(session), pushArrivals)
}

private class RefreshedNotifications(
    unreadInCache: Int = 0,
) : NotificationRepository by FakeNotificationRepository(FakeSession()) {
    private val unread = MutableStateFlow(unreadInCache)

    override fun observeUnreadCount(): Flow<Int> = unread

    override suspend fun refresh(): DomainResult<Boolean> {
        unread.value = 1
        return DomainResult.Success(true)
    }
}
