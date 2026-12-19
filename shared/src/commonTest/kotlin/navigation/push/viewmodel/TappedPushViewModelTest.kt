package ke.kotlinke.android254.navigation.push.viewmodel

import ke.kotlinke.android254.core.domain.ids.EventId
import ke.kotlinke.android254.core.domain.notifications.NotificationTarget
import ke.kotlinke.android254.core.domain.notifications.NotificationTargetParser
import ke.kotlinke.android254.core.domain.result.DomainError
import ke.kotlinke.android254.core.domain.result.DomainResult
import ke.kotlinke.android254.core.testing.fakes.FakeNotificationRepository
import ke.kotlinke.android254.core.testing.fixtures.Fixtures
import ke.kotlinke.android254.core.testing.session.FakeSession
import ke.kotlinke.android254.feature.events.api.EventDetailKey
import ke.kotlinke.android254.feature.notifications.api.NotificationsKey
import ke.kotlinke.android254.navigation.notifications.NotificationDestinationsImpl
import ke.kotlinke.android254.navigation.push.PushInbox
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.time.Duration.Companion.seconds

class TappedPushViewModelTest {
    private val inbox = PushInbox()
    private val repository = FakeNotificationRepository(FakeSession())
    private val unread = Fixtures.notifications.first { !it.isRead }

    @BeforeTest
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
    }

    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `tapping a push opens its event and marks it read`() =
        runTest {
            val before = repository.observeUnreadCount().first()
            val viewModel = viewModel(DomainResult.Success(NotificationTarget.Event(EventId("evt_01"))))

            inbox.send(unread.id.value, "target")

            assertEquals(TappedPushEffect.Navigate(EventDetailKey("evt_01")), viewModel.effects.flow.first())
            assertEquals(before - 1, repository.observeUnreadCount().first())
        }

    @Test
    fun `a push that opens nothing goes to the inbox`() =
        runTest {
            val viewModel = viewModel(DomainResult.Failure(DomainError.Unknown(null)))

            inbox.send(unread.id.value, null)

            assertEquals(TappedPushEffect.Navigate(NotificationsKey), viewModel.effects.flow.first())
        }

    @Test
    fun `an ID that is not a plain ID is ignored`() =
        runTest {
            val viewModel = viewModel(DomainResult.Success(NotificationTarget.None))

            inbox.send("../me", "target")
            inbox.send(null, "target")

            assertNull(withTimeoutOrNull(1.seconds) { viewModel.effects.flow.first() })
        }

    private fun viewModel(parsed: DomainResult<NotificationTarget>) =
        TappedPushViewModel(
            targetParser =
                object : NotificationTargetParser {
                    override fun parse(text: String): DomainResult<NotificationTarget> = parsed
                },
            destinations = NotificationDestinationsImpl(),
            notificationRepository = repository,
            inbox = inbox,
        )
}
