package ke.kotlinke.android254.feature.events.impl.ticket.viewmodel

import ke.kotlinke.android254.core.domain.attendance.Ticket
import ke.kotlinke.android254.core.domain.events.Event
import ke.kotlinke.android254.core.domain.ids.EventId
import ke.kotlinke.android254.core.domain.people.firstName
import ke.kotlinke.android254.core.domain.repository.EventRepository
import ke.kotlinke.android254.core.domain.repository.RsvpRepository
import ke.kotlinke.android254.core.domain.result.DomainError
import ke.kotlinke.android254.core.domain.result.DomainResult
import ke.kotlinke.android254.core.platform.vibration.VibrationPattern
import ke.kotlinke.android254.core.platform.vibration.VibrationService
import ke.kotlinke.android254.core.testing.conditions.FakeConditions
import ke.kotlinke.android254.core.testing.conditions.FakeConditionsState
import ke.kotlinke.android254.core.testing.connectivity.FakeConnectivityMonitor
import ke.kotlinke.android254.core.testing.fakes.FakeEventRepository
import ke.kotlinke.android254.core.testing.fakes.FakeRsvpRepository
import ke.kotlinke.android254.core.testing.fakes.FakeVibrationService
import ke.kotlinke.android254.core.testing.fixtures.Fixtures
import ke.kotlinke.android254.core.testing.session.FakeSession
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.time.Clock
import kotlin.time.Duration.Companion.seconds
import kotlin.time.Instant

@OptIn(ExperimentalCoroutinesApi::class)
class TicketViewModelTest {
    @BeforeTest
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
    }

    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `meetup gives content with the ticket`() =
        runTest {
            val viewModel = viewModel(now = "2027-01-23T06:00:00Z")
            runCurrent()

            val content = assertIs<TicketUiState.Content>(viewModel.state.value)
            assertEquals(Fixtures.meTicket, content.ticket)
            assertEquals(Fixtures.meetup, content.event)
        }

    @Test
    fun `today is true on the event day in EAT`() =
        runTest {
            val viewModel = viewModel(now = "2027-01-22T21:00:00Z")
            runCurrent()

            assertEquals(true, assertIs<TicketUiState.Content>(viewModel.state.value).today)
        }

    @Test
    fun `today is false the day before in EAT`() =
        runTest {
            val viewModel = viewModel(now = "2027-01-22T20:59:00Z")
            runCurrent()

            assertEquals(false, assertIs<TicketUiState.Content>(viewModel.state.value).today)
        }

    @Test
    fun `event with no ticket gives no ticket`() =
        runTest {
            val viewModel = viewModel(eventId = Fixtures.fullEvent.id)
            runCurrent()

            assertEquals(TicketUiState.NoTicket, viewModel.state.value)
        }

    @Test
    fun `read failure gives error`() =
        runTest {
            val conditions = FakeConditions(FakeConditionsState(readFailure = DomainError.Network))
            val viewModel = viewModel(conditions = conditions)
            runCurrent()

            assertEquals(TicketUiState.Error(offline = true), viewModel.state.value)

            conditions.set(FakeConditionsState(readFailure = DomainError.Unknown(null)))
            runCurrent()

            assertEquals(TicketUiState.Error(offline = false), viewModel.state.value)
        }

    @Test
    fun `retry after the failure clears gives content`() =
        runTest {
            val conditions = FakeConditions(FakeConditionsState(readFailure = DomainError.Network))
            val viewModel = viewModel(conditions = conditions)
            runCurrent()

            conditions.set(FakeConditionsState())
            viewModel.onEvent(TicketEvent.Retry)
            runCurrent()

            assertIs<TicketUiState.Content>(viewModel.state.value)
        }

    @Test
    fun `content stays when a later read fails`() =
        runTest {
            val conditions = FakeConditions()
            val viewModel = viewModel(conditions = conditions)
            runCurrent()

            conditions.set(FakeConditionsState(readFailure = DomainError.Network))
            runCurrent()

            assertIs<TicketUiState.Content>(viewModel.state.value)
        }

    @Test
    fun `ticket not found while the event never answers gives no ticket`() =
        runTest {
            val viewModel =
                viewModel(
                    ticketFlow = flowOf(DomainResult.Failure(DomainError.NotFound)),
                    eventFlow = neverAnswering(),
                )
            runCurrent()

            assertEquals(TicketUiState.NoTicket, viewModel.state.value)
        }

    @Test
    fun `ticket failure while the event never answers gives error`() =
        runTest {
            val viewModel =
                viewModel(
                    ticketFlow = flowOf(DomainResult.Failure(DomainError.Network)),
                    eventFlow = neverAnswering(),
                )
            runCurrent()

            assertEquals(TicketUiState.Error(offline = true), viewModel.state.value)
        }

    @Test
    fun `event failure while the ticket never answers gives error`() =
        runTest {
            val viewModel =
                viewModel(
                    ticketFlow = neverAnswering(),
                    eventFlow = flowOf(DomainResult.Failure(DomainError.Network)),
                )
            runCurrent()

            assertEquals(TicketUiState.Error(offline = true), viewModel.state.value)
        }

    @Test
    fun `ticket not found after content gives no ticket`() =
        runTest {
            val ticket = MutableStateFlow<DomainResult<Ticket>>(DomainResult.Success(Fixtures.meTicket))
            val viewModel = viewModel(ticketFlow = ticket)
            runCurrent()
            assertIs<TicketUiState.Content>(viewModel.state.value)

            ticket.value = DomainResult.Failure(DomainError.NotFound)
            runCurrent()

            assertEquals(TicketUiState.NoTicket, viewModel.state.value)
        }

    @Test
    fun `going offline sets the flag and keeps the same ticket`() =
        runTest {
            val connectivity = FakeConnectivityMonitor()
            val viewModel = viewModel(connectivity = connectivity)
            runCurrent()

            connectivity.set(false)
            runCurrent()

            val content = assertIs<TicketUiState.Content>(viewModel.state.value)
            assertEquals(true, content.offline)
            assertEquals(Fixtures.meTicket, content.ticket)
            assertEquals(Fixtures.meetup, content.event)
        }

    @Test
    fun `coming back online clears the flag`() =
        runTest {
            val connectivity = FakeConnectivityMonitor()
            val viewModel = viewModel(connectivity = connectivity)
            runCurrent()
            connectivity.set(false)
            runCurrent()

            connectivity.set(true)
            runCurrent()

            val content = assertIs<TicketUiState.Content>(viewModel.state.value)
            assertEquals(false, content.offline)
            assertEquals(Fixtures.meTicket, content.ticket)
        }

    @Test
    fun `opening while offline starts with the flag set`() =
        runTest {
            val viewModel = viewModel(connectivity = FakeConnectivityMonitor(initial = false))
            runCurrent()

            assertEquals(true, assertIs<TicketUiState.Content>(viewModel.state.value).offline)
        }

    @Test
    fun `coming back to the ticket shows the check-in time`() =
        runTest {
            val checkedInAt = Instant.parse("2027-01-23T06:41:00Z")
            var served = Fixtures.meTicket
            val viewModel = viewModel(ticketFlow = flow { emit(DomainResult.Success(served)) })
            viewModel.onEvent(TicketEvent.Resumed)
            runCurrent()
            assertEquals(null, assertIs<TicketUiState.Content>(viewModel.state.value).ticket.checkedInAt)

            served = Fixtures.meTicket.copy(checkedInAt = checkedInAt)
            viewModel.onEvent(TicketEvent.Resumed)
            runCurrent()
            viewModel.onEvent(TicketEvent.Paused)

            assertEquals(checkedInAt, assertIs<TicketUiState.Content>(viewModel.state.value).ticket.checkedInAt)
        }

    @Test
    fun `coming back while the ticket can't be fetched keeps it on screen`() =
        runTest {
            var served: DomainResult<Ticket> = DomainResult.Success(Fixtures.meTicket)
            val viewModel = viewModel(ticketFlow = flow { emit(served) })
            viewModel.onEvent(TicketEvent.Resumed)
            runCurrent()

            served = DomainResult.Failure(DomainError.Network)
            viewModel.onEvent(TicketEvent.Resumed)
            runCurrent()
            viewModel.onEvent(TicketEvent.Paused)

            assertEquals(Fixtures.meTicket, assertIs<TicketUiState.Content>(viewModel.state.value).ticket)
        }

    @Test
    fun `a scan while the ticket is open shows the check-in time`() =
        runTest {
            assertEquals(checkInTime, checkInTimeAfterAScan { onEvent(TicketEvent.Resumed) })
        }

    @Test
    fun `an open ticket keeps checking after a check fails`() =
        runTest {
            assertEquals(checkInTime, checkInTimeAfterAScan(failures = 2) { onEvent(TicketEvent.Resumed) })
        }

    @Test
    fun `a ticket that left the screen stops checking`() =
        runTest {
            val shown =
                checkInTimeAfterAScan {
                    onEvent(TicketEvent.Resumed)
                    onEvent(TicketEvent.Paused)
                }

            assertEquals(null, shown)
        }

    @Test
    fun `a ticket for another day doesn't check`() =
        runTest {
            assertEquals(null, checkInTimeAfterAScan(now = "2027-01-22T20:00:00Z") { onEvent(TicketEvent.Resumed) })
        }

    @Test
    fun `an offline ticket doesn't check`() =
        runTest {
            val offline = FakeConnectivityMonitor(initial = false)

            assertEquals(null, checkInTimeAfterAScan(connectivity = offline) { onEvent(TicketEvent.Resumed) })
        }

    @Test
    fun `a check-in while the ticket is open welcomes the attendee once`() =
        runTest {
            val vibrations = FakeVibrationService()
            val ticket = MutableStateFlow(unchecked)
            val viewModel = viewModel(now = "2027-01-23T06:41:30Z", ticketFlow = ticket, vibrationService = vibrations)
            val effects = effectsOf(viewModel)
            viewModel.onEvent(TicketEvent.Resumed)
            runCurrent()

            ticket.value = checkedIn
            runCurrent()
            viewModel.onEvent(TicketEvent.Paused)
            viewModel.onEvent(TicketEvent.Resumed)
            runCurrent()

            assertEquals(listOf<TicketEffect>(welcome), effects)
            assertEquals(listOf(VibrationPattern.Accepted), vibrations.played)
        }

    @Test
    fun `a check-in while the ticket is off screen welcomes the attendee when they come back`() =
        runTest {
            val vibrations = FakeVibrationService()
            val ticket = MutableStateFlow(unchecked)
            val viewModel = viewModel(now = "2027-01-23T06:42:00Z", ticketFlow = ticket, vibrationService = vibrations)
            val effects = effectsOf(viewModel)
            viewModel.onEvent(TicketEvent.Resumed)
            runCurrent()
            viewModel.onEvent(TicketEvent.Paused)

            ticket.value = checkedIn
            runCurrent()
            assertEquals(emptyList(), effects)
            assertEquals(emptyList(), vibrations.played)

            viewModel.onEvent(TicketEvent.Resumed)
            runCurrent()

            assertEquals(listOf<TicketEffect>(welcome), effects)
            assertEquals(listOf(VibrationPattern.Accepted), vibrations.played)
        }

    @Test
    fun `a check-in found out about late gives no welcome`() =
        runTest {
            val vibrations = FakeVibrationService()
            val ticket = MutableStateFlow(unchecked)
            val viewModel = viewModel(now = "2027-01-23T06:43:01Z", ticketFlow = ticket, vibrationService = vibrations)
            val effects = effectsOf(viewModel)
            viewModel.onEvent(TicketEvent.Resumed)
            runCurrent()

            ticket.value = checkedIn
            runCurrent()

            assertEquals(checkInTime, assertIs<TicketUiState.Content>(viewModel.state.value).ticket.checkedInAt)
            assertEquals(emptyList(), effects)
            assertEquals(emptyList(), vibrations.played)
        }

    @Test
    fun `opening a ticket that is already checked in gives no welcome`() =
        runTest {
            val viewModel = viewModel(now = "2027-01-23T06:41:30Z", ticketFlow = flowOf(checkedIn))
            val effects = effectsOf(viewModel)

            viewModel.onEvent(TicketEvent.Resumed)
            runCurrent()

            assertEquals(emptyList(), effects)
        }

    private val checkInTime = Instant.parse("2027-01-23T06:41:00Z")
    private val unchecked: DomainResult<Ticket> = DomainResult.Success(Fixtures.meTicket)
    private val checkedIn: DomainResult<Ticket> = DomainResult.Success(Fixtures.meTicket.copy(checkedInAt = checkInTime))
    private val welcome =
        TicketEffect.Welcome(
            firstName = Fixtures.me.firstName,
            eventTitle = Fixtures.meetup.title,
        )

    private fun TestScope.effectsOf(viewModel: TicketViewModel): List<TicketEffect> {
        val effects = mutableListOf<TicketEffect>()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.effects.flow.toList(effects) }
        return effects
    }

    private fun TestScope.checkInTimeAfterAScan(
        now: String = "2027-01-23T06:00:00Z",
        connectivity: FakeConnectivityMonitor = FakeConnectivityMonitor(),
        failures: Int = 0,
        open: TicketViewModel.() -> Unit,
    ): Instant? {
        val scanned = DomainResult.Success(Fixtures.meTicket.copy(checkedInAt = checkInTime))
        val ticket = MutableStateFlow<DomainResult<Ticket>>(DomainResult.Success(Fixtures.meTicket))
        var failuresLeft = failures
        val viewModel =
            viewModel(
                now = now,
                connectivity = connectivity,
                ticketFlow = ticket,
                onRefresh = {
                    if (failuresLeft-- > 0) {
                        DomainResult.Failure(DomainError.Network)
                    } else {
                        scanned.also { ticket.value = it }
                    }
                },
            )
        viewModel.open()
        advanceTimeBy(10.seconds)
        viewModel.onEvent(TicketEvent.Paused)
        return assertIs<TicketUiState.Content>(viewModel.state.value).ticket.checkedInAt
    }

    private fun viewModel(
        now: String = "2027-01-23T06:00:00Z",
        eventId: EventId = Fixtures.meetup.id,
        conditions: FakeConditions = FakeConditions(),
        connectivity: FakeConnectivityMonitor = FakeConnectivityMonitor(),
        ticketFlow: Flow<DomainResult<Ticket>>? = null,
        eventFlow: Flow<DomainResult<Event>>? = null,
        vibrationService: VibrationService = FakeVibrationService(),
        onRefresh: () -> DomainResult<Ticket> = { DomainResult.Failure(DomainError.Network) },
    ): TicketViewModel {
        val clock =
            object : Clock {
                override fun now(): Instant = Instant.parse(now)
            }
        val fakeRsvp = FakeRsvpRepository(session = FakeSession(), conditions = conditions)
        val fakeEvents = FakeEventRepository(conditions = conditions)
        val rsvpRepository = ticketFlow?.let { TicketStub(fakeRsvp, it, onRefresh) } ?: fakeRsvp
        val eventRepository = eventFlow?.let { EventStub(fakeEvents, it) } ?: fakeEvents
        return TicketViewModel(
            rsvpRepository = rsvpRepository,
            eventRepository = eventRepository,
            clock = clock,
            connectivityMonitor = connectivity,
            vibrationService = vibrationService,
            eventId = eventId,
        )
    }

    private fun <T> neverAnswering(): Flow<DomainResult<T>> = flow { awaitCancellation() }

    private class TicketStub(
        delegate: RsvpRepository,
        private val ticket: Flow<DomainResult<Ticket>>,
        private val onRefresh: () -> DomainResult<Ticket>,
    ) : RsvpRepository by delegate {
        override fun observeTicket(eventId: EventId): Flow<DomainResult<Ticket>> = ticket

        override suspend fun refreshTicket(eventId: EventId): DomainResult<Ticket> = onRefresh()
    }

    private class EventStub(
        delegate: EventRepository,
        private val event: Flow<DomainResult<Event>>,
    ) : EventRepository by delegate {
        override fun observeEvent(id: EventId): Flow<DomainResult<Event>> = event
    }
}
