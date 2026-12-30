package ke.kotlinke.android254.feature.events.impl.detail.viewmodel

import ke.kotlinke.android254.core.domain.attendance.RsvpStatus
import ke.kotlinke.android254.core.domain.ids.EventId
import ke.kotlinke.android254.core.domain.repository.RsvpRepository
import ke.kotlinke.android254.core.testing.fakes.FakeCalendarService
import ke.kotlinke.android254.core.testing.fakes.FakeCheckInRepository
import ke.kotlinke.android254.core.testing.fakes.FakeEventRepository
import ke.kotlinke.android254.core.testing.fakes.FakeMemberRepository
import ke.kotlinke.android254.core.testing.fakes.FakeNotificationPromptRepository
import ke.kotlinke.android254.core.testing.fakes.FakeRsvpRepository
import ke.kotlinke.android254.core.testing.fakes.FakeSavedSessionRepository
import ke.kotlinke.android254.core.testing.fakes.FakeShareService
import ke.kotlinke.android254.core.testing.fixtures.Fixtures
import ke.kotlinke.android254.core.testing.session.FakeSession
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertTrue
import kotlin.time.Clock
import kotlin.time.Duration.Companion.seconds
import kotlin.time.Instant

@OptIn(ExperimentalCoroutinesApi::class)
class EventDetailEndedEventTest {
    @BeforeTest
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
    }

    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `an ended event says so and ignores a new RSVP`() =
        runTest {
            val viewModel = viewModel { Fixtures.meetup.endsAt + 1.seconds }
            runCurrent()

            viewModel.onEvent(EventDetailEvent.RsvpClicked)
            runCurrent()

            val content = assertIs<EventDetailUiState.Content>(viewModel.state.value)
            assertTrue(content.hasEnded)
            assertEquals(RsvpStatus.NotResponded, content.rsvp)
            assertFalse(content.confirmationSheet)
        }

    @Test
    fun `an event that ends while open ignores cancelling and closes the dialog`() =
        runTest {
            var now = Fixtures.meetup.startsAt
            val rsvps = FakeRsvpRepository(FakeSession(), rsvps = emptyMap(), tickets = emptyMap())
            rsvps.rsvp(Fixtures.meetup.id)
            val viewModel = viewModel(rsvps) { now }
            runCurrent()
            viewModel.onEvent(EventDetailEvent.CancelClicked)
            assertTrue(assertIs<EventDetailUiState.Content>(viewModel.state.value).cancelDialog)

            now = Fixtures.meetup.endsAt + 1.seconds
            viewModel.onEvent(EventDetailEvent.ConfirmCancelClicked)
            runCurrent()

            val content = assertIs<EventDetailUiState.Content>(viewModel.state.value)
            assertTrue(content.hasEnded)
            assertFalse(content.cancelDialog)
            assertEquals(RsvpStatus.Going, content.rsvp)
        }

    @Test
    fun `an RSVP that lands after the end is not celebrated`() =
        runTest {
            var now = Fixtures.meetup.startsAt
            val fake = FakeRsvpRepository(FakeSession(), rsvps = emptyMap(), tickets = emptyMap())
            val slow =
                object : RsvpRepository by fake {
                    override suspend fun rsvp(eventId: EventId) = fake.rsvp(eventId).also { now = Fixtures.meetup.endsAt + 1.seconds }
                }
            val viewModel = viewModel(slow, promptShown = false) { now }
            runCurrent()
            val effects = mutableListOf<EventDetailEffect>()
            backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.effects.flow.toList(effects) }

            viewModel.onEvent(EventDetailEvent.RsvpClicked)
            runCurrent()

            val content = assertIs<EventDetailUiState.Content>(viewModel.state.value)
            assertTrue(content.hasEnded)
            assertEquals(RsvpStatus.Going, content.rsvp)
            assertFalse(content.confirmationSheet)
            assertEquals(emptyList<EventDetailEffect>(), effects)
        }

    @Test
    fun `pulling to refresh after the end says the event has ended`() =
        runTest {
            var now = Fixtures.meetup.startsAt
            val viewModel = viewModel { now }
            runCurrent()
            assertFalse(assertIs<EventDetailUiState.Content>(viewModel.state.value).hasEnded)

            now = Fixtures.meetup.endsAt + 1.seconds
            viewModel.onEvent(EventDetailEvent.RefreshPulled)
            runCurrent()

            assertTrue(assertIs<EventDetailUiState.Content>(viewModel.state.value).hasEnded)
        }

    private fun viewModel(
        rsvps: RsvpRepository = FakeRsvpRepository(FakeSession(), rsvps = emptyMap(), tickets = emptyMap()),
        promptShown: Boolean = true,
        now: () -> Instant,
    ) = EventDetailViewModel(
        FakeEventRepository(),
        rsvps,
        FakeCalendarService(),
        FakeMemberRepository(FakeSession(), members = listOf(Fixtures.me.copy(isOrganiser = false))),
        FakeNotificationPromptRepository(shown = promptShown),
        FakeCheckInRepository(FakeSession()),
        FakeSavedSessionRepository(),
        FakeShareService(),
        Fixtures.meetup.id,
        object : Clock {
            override fun now(): Instant = now()
        },
    )
}
