package ke.kotlinke.android254.feature.events.impl.detail.viewmodel

import ke.kotlinke.android254.core.domain.attendance.CheckInSummary
import ke.kotlinke.android254.core.domain.attendance.Rsvp
import ke.kotlinke.android254.core.domain.attendance.RsvpStatus
import ke.kotlinke.android254.core.domain.auth.models.AuthDomain
import ke.kotlinke.android254.core.domain.events.Event
import ke.kotlinke.android254.core.domain.events.EventLocation
import ke.kotlinke.android254.core.domain.events.EventStatus
import ke.kotlinke.android254.core.domain.events.Session
import ke.kotlinke.android254.core.domain.ids.ChapterId
import ke.kotlinke.android254.core.domain.ids.EventId
import ke.kotlinke.android254.core.domain.ids.SessionId
import ke.kotlinke.android254.core.domain.people.Member
import ke.kotlinke.android254.core.domain.repository.CheckInRepository
import ke.kotlinke.android254.core.domain.repository.EventRepository
import ke.kotlinke.android254.core.domain.repository.MemberRepository
import ke.kotlinke.android254.core.domain.repository.RsvpRepository
import ke.kotlinke.android254.core.domain.result.DomainError
import ke.kotlinke.android254.core.domain.result.DomainResult
import ke.kotlinke.android254.core.domain.rules.CheckInPhase
import ke.kotlinke.android254.core.domain.rules.Phase
import ke.kotlinke.android254.core.domain.rules.SeatStatus
import ke.kotlinke.android254.core.testing.conditions.FakeConditions
import ke.kotlinke.android254.core.testing.conditions.FakeConditionsState
import ke.kotlinke.android254.core.testing.conditions.RsvpScenario
import ke.kotlinke.android254.core.testing.conditions.ViewerRole
import ke.kotlinke.android254.core.testing.fakes.FakeCalendarService
import ke.kotlinke.android254.core.testing.fakes.FakeCheckInRepository
import ke.kotlinke.android254.core.testing.fakes.FakeEventRepository
import ke.kotlinke.android254.core.testing.fakes.FakeMemberRepository
import ke.kotlinke.android254.core.testing.fakes.FakeNotificationPromptRepository
import ke.kotlinke.android254.core.testing.fakes.FakeRsvpRepository
import ke.kotlinke.android254.core.testing.fakes.FakeShareService
import ke.kotlinke.android254.core.testing.fixtures.Fixtures
import ke.kotlinke.android254.core.testing.session.FakeSession
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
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
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Clock
import kotlin.time.Duration.Companion.days
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds
import kotlin.time.Instant

private const val JOIN_LINK = "https://meet.example.com/compose-testing-clinic"

@OptIn(ExperimentalCoroutinesApi::class)
@Suppress("LargeClass")
class EventDetailViewModelTest {
    @BeforeTest
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
    }

    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `seeded event loads ordered sessions and populated content`() =
        runTest {
            val viewModel = viewModel(FakeEventRepository(), Fixtures.meetup.id)
            runCurrent()

            val content = assertIs<EventDetailUiState.Content>(viewModel.state.value)
            assertEquals(Fixtures.meetup, content.event)
            assertEquals(Fixtures.meetupSessions.sortedBy { it.startsAt }, content.sessions)
        }

    @Test
    fun `organiser before doors open sees the opening time card with no count`() =
        runTest {
            val viewModel = organiserViewModel(now = Fixtures.meetup.doorsOpenAt - 30.minutes)
            runCurrent()
            val content = assertIs<EventDetailUiState.Content>(viewModel.state.value)
            assertEquals(EventCheckIn(CheckInPhase.BeforeDoors, checkedIn = 0), content.checkIn)
            assertEquals(true, content.canCheckIn)
        }

    @Test
    fun `organiser after doors open sees the check in count`() =
        runTest {
            val checkIns = FakeCheckInRepository(FakeSession())
            checkIns.checkIn(Fixtures.meetup.id, Fixtures.meTicket.shortCode)
            val viewModel = organiserViewModel(now = Fixtures.meetup.doorsOpenAt + 5.minutes, checkIns = checkIns)
            runCurrent()
            val content = assertIs<EventDetailUiState.Content>(viewModel.state.value)
            assertEquals(EventCheckIn(CheckInPhase.Open, checkedIn = 1), content.checkIn)
            assertEquals(true, content.canCheckIn)
        }

    @Test
    fun `organiser sees a closed card with no scanner once the event has ended`() =
        runTest {
            val viewModel = organiserViewModel(now = Fixtures.meetup.endsAt + 1.seconds)
            runCurrent()
            val content = assertIs<EventDetailUiState.Content>(viewModel.state.value)
            assertEquals(CheckInPhase.Closed, content.checkIn?.phase)
            assertEquals(false, content.canCheckIn)
        }

    @Test
    fun `an organiser sees no card on another day`() =
        runTest {
            val viewModel = organiserViewModel(now = Fixtures.meetup.startsAt - 2.days)
            runCurrent()
            assertEquals(null, assertIs<EventDetailUiState.Content>(viewModel.state.value).checkIn)
        }

    @Test
    fun `a member who is not an organiser sees no card`() =
        runTest {
            val viewModel =
                viewModel(
                    FakeEventRepository(),
                    Fixtures.meetup.id,
                    me = Fixtures.me.copy(isOrganiser = false),
                    now = Fixtures.meetup.doorsOpenAt + 5.minutes,
                )
            runCurrent()
            assertEquals(null, assertIs<EventDetailUiState.Content>(viewModel.state.value).checkIn)
        }

    @Test
    fun `an organiser of an online event gets the link to join and no check in`() =
        runTest {
            val viewModel = viewModel(FakeEventRepository(), Fixtures.onlineEvent.id, me = Fixtures.me.copy(isOrganiser = true), now = Fixtures.onlineEvent.startsAt)
            runCurrent()
            val content = assertIs<EventDetailUiState.Content>(viewModel.state.value)
            assertNull(content.checkIn)
            assertEquals(JOIN_LINK, content.joinUrl)
        }

    @Test
    fun `check in clicked opens check in`() =
        runTest {
            val viewModel = organiserViewModel(now = Fixtures.meetup.doorsOpenAt + 5.minutes)
            runCurrent()
            val effects = mutableListOf<EventDetailEffect>()
            backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.effects.flow.toList(effects) }
            viewModel.onEvent(EventDetailEvent.CheckInClicked)
            runCurrent()
            assertEquals(listOf<EventDetailEffect>(EventDetailEffect.OpenCheckIn), effects)
        }

    @Test
    fun `no sessions is successful content`() =
        runTest {
            val viewModel = viewModel(FakeEventRepository(events = listOf(Fixtures.openEvent), sessions = emptyList()), Fixtures.openEvent.id)
            runCurrent()
            val content = assertIs<EventDetailUiState.Content>(viewModel.state.value)
            assertEquals(emptyList(), content.sessions)
        }

    @Test
    fun `a member gets the link to an online event only after they RSVP`() =
        runTest {
            val viewModel = viewModel(FakeEventRepository(), Fixtures.onlineEvent.id)
            val effects = mutableListOf<EventDetailEffect>()
            backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.effects.flow.toList(effects) }
            runCurrent()
            assertNull(assertIs<EventDetailUiState.Content>(viewModel.state.value).joinUrl)
            viewModel.onEvent(EventDetailEvent.JoinClicked)

            viewModel.onEvent(EventDetailEvent.RsvpClicked)
            runCurrent()
            assertEquals(JOIN_LINK, assertIs<EventDetailUiState.Content>(viewModel.state.value).joinUrl)
            viewModel.onEvent(EventDetailEvent.JoinClicked)
            runCurrent()

            assertEquals(listOf(EventDetailEffect.OpenLink(JOIN_LINK)), effects.filterIsInstance<EventDetailEffect.OpenLink>())
        }

    @Test
    fun `tapping join after an online event ends opens nothing`() =
        runTest {
            var now = Fixtures.onlineEvent.endsAt - 1.minutes
            val viewModel = onlineGoingViewModel(Fixtures.onlineEvent) { now }
            val effects = mutableListOf<EventDetailEffect>()
            backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.effects.flow.toList(effects) }
            runCurrent()
            assertEquals(JOIN_LINK, assertIs<EventDetailUiState.Content>(viewModel.state.value).joinUrl)

            now = Fixtures.onlineEvent.endsAt + 1.minutes
            viewModel.onEvent(EventDetailEvent.JoinClicked)
            runCurrent()

            assertNull(assertIs<EventDetailUiState.Content>(viewModel.state.value).joinUrl)
            assertEquals(emptyList(), effects.filterIsInstance<EventDetailEffect.OpenLink>())
        }

    @Test
    fun `the link to an online event goes when it ends on a page left open`() =
        runTest {
            var now = Fixtures.onlineEvent.endsAt - 1.minutes
            val viewModel = onlineGoingViewModel(Fixtures.onlineEvent) { now }
            viewModel.onEvent(EventDetailEvent.Resumed)
            runCurrent()
            assertEquals(JOIN_LINK, assertIs<EventDetailUiState.Content>(viewModel.state.value).joinUrl)

            now = Fixtures.onlineEvent.endsAt + 1.minutes
            advanceTimeBy(11.seconds)
            runCurrent()

            val content = assertIs<EventDetailUiState.Content>(viewModel.state.value)
            assertNull(content.joinUrl)
            assertTrue(content.hasEnded)
            viewModel.onEvent(EventDetailEvent.Paused)
        }

    @Test
    fun `a cancelled online event has no link to join`() =
        runTest {
            val viewModel = onlineGoingViewModel(Fixtures.onlineEvent.copy(status = EventStatus.Cancelled)) { Fixtures.onlineEvent.startsAt }
            runCurrent()
            assertNull(assertIs<EventDetailUiState.Content>(viewModel.state.value).joinUrl)
        }

    private fun onlineGoingViewModel(
        event: Event,
        now: () -> Instant,
    ): EventDetailViewModel {
        val going = Rsvp(event.id, RsvpStatus.Going, Instant.parse("2027-01-01T00:00:00Z"))
        return viewModel(
            FakeEventRepository(events = listOf(event)),
            event.id,
            rsvps = FakeRsvpRepository(FakeSession(), rsvps = mapOf(event.id to going), tickets = emptyMap()),
            clock =
                object : Clock {
                    override fun now(): Instant = now()
                },
        )
    }

    @Test
    fun `no cache failure reaches recoverable error and retry remains recoverable`() =
        runTest {
            val missingId = EventId("missing")
            val viewModel = viewModel(FakeEventRepository(), missingId)
            runCurrent()
            assertEquals(EventDetailUiState.Error(offline = false), viewModel.state.value)

            viewModel.onEvent(EventDetailEvent.Retry)
            runCurrent()
            assertEquals(EventDetailUiState.Error(offline = false), viewModel.state.value)
        }

    @Test
    fun `retry can recover from an error`() =
        runTest {
            var succeeds = false
            val repository =
                object : EventRepository by FakeEventRepository() {
                    override fun observeEvent(id: EventId): Flow<DomainResult<ke.kotlinke.android254.core.domain.events.Event>> =
                        flowOf(
                            if (succeeds) {
                                DomainResult.Success(Fixtures.meetup)
                            } else {
                                DomainResult.Failure(DomainError.Network)
                            },
                        )
                }
            val viewModel = viewModel(repository, Fixtures.meetup.id)
            runCurrent()
            assertEquals(EventDetailUiState.Error(offline = true), viewModel.state.value)

            succeeds = true
            viewModel.onEvent(EventDetailEvent.Retry)
            runCurrent()
            assertEquals(Fixtures.meetup, assertIs<EventDetailUiState.Content>(viewModel.state.value).event)
        }

    @Test
    fun `cached event stays visible after refresh failure`() =
        runTest {
            val repository =
                object : EventRepository by FakeEventRepository(events = listOf(Fixtures.meetup)) {
                    override fun observeEvent(id: EventId): Flow<DomainResult<ke.kotlinke.android254.core.domain.events.Event>> = flowOf(DomainResult.Success(Fixtures.meetup), DomainResult.Failure(DomainError.Network))
                }
            val viewModel = viewModel(repository, Fixtures.meetup.id)
            runCurrent()

            assertEquals(Fixtures.meetup, assertIs<EventDetailUiState.Content>(viewModel.state.value).event)
        }

    @Test
    fun `successful refresh replaces the cached event content`() =
        runTest {
            val refreshedEvent = Fixtures.meetup.copy(title = "Refreshed meetup title")
            val refreshes = MutableSharedFlow<DomainResult<ke.kotlinke.android254.core.domain.events.Event>>()
            val repository =
                object : EventRepository by FakeEventRepository(events = listOf(Fixtures.meetup)) {
                    override fun observeEvent(id: EventId): Flow<DomainResult<ke.kotlinke.android254.core.domain.events.Event>> =
                        flow {
                            emit(DomainResult.Success(Fixtures.meetup))
                            refreshes.collect { emit(it) }
                        }
                }
            val viewModel = viewModel(repository, Fixtures.meetup.id)
            runCurrent()
            assertEquals(Fixtures.meetup.title, assertIs<EventDetailUiState.Content>(viewModel.state.value).event.title)

            refreshes.emit(DomainResult.Success(refreshedEvent))
            runCurrent()

            assertEquals(refreshedEvent, assertIs<EventDetailUiState.Content>(viewModel.state.value).event)
        }

    @Test
    fun `changing event identity clears old content while the next event loads`() =
        runTest {
            val secondEvent = MutableSharedFlow<DomainResult<ke.kotlinke.android254.core.domain.events.Event>>()
            val repository =
                object : EventRepository by FakeEventRepository(events = listOf(Fixtures.meetup, Fixtures.openEvent)) {
                    override fun observeEvent(id: EventId): Flow<DomainResult<ke.kotlinke.android254.core.domain.events.Event>> =
                        if (id == Fixtures.meetup.id) {
                            flowOf(DomainResult.Success(Fixtures.meetup))
                        } else {
                            secondEvent
                        }
                }
            val viewModel = viewModel(repository, Fixtures.meetup.id)
            runCurrent()
            assertEquals(Fixtures.meetup, assertIs<EventDetailUiState.Content>(viewModel.state.value).event)

            viewModel.onEvent(EventDetailEvent.EventChanged(Fixtures.openEvent.id))
            runCurrent()
            assertEquals(EventDetailUiState.Loading, viewModel.state.value)
            secondEvent.emit(DomainResult.Success(Fixtures.openEvent))
            runCurrent()
            assertEquals(Fixtures.openEvent, assertIs<EventDetailUiState.Content>(viewModel.state.value).event)
        }

    @Test
    fun `late emission from the previous event cannot replace the selected event`() =
        runTest {
            val lateEventA = MutableSharedFlow<DomainResult<ke.kotlinke.android254.core.domain.events.Event>>()
            val eventB = MutableSharedFlow<DomainResult<ke.kotlinke.android254.core.domain.events.Event>>()
            val repository =
                object : EventRepository by FakeEventRepository(events = listOf(Fixtures.meetup, Fixtures.openEvent)) {
                    override fun observeEvent(id: EventId): Flow<DomainResult<ke.kotlinke.android254.core.domain.events.Event>> =
                        when (id) {
                            Fixtures.meetup.id -> {
                                flow {
                                    emit(DomainResult.Success(Fixtures.meetup))
                                    lateEventA.collect { emit(it) }
                                }
                            }

                            Fixtures.openEvent.id -> {
                                eventB
                            }

                            else -> {
                                emptyFlow()
                            }
                        }
                }
            val viewModel = viewModel(repository, Fixtures.meetup.id)
            runCurrent()
            assertEquals(Fixtures.meetup, assertIs<EventDetailUiState.Content>(viewModel.state.value).event)

            viewModel.onEvent(EventDetailEvent.EventChanged(Fixtures.openEvent.id))
            runCurrent()
            eventB.emit(DomainResult.Success(Fixtures.openEvent))
            runCurrent()
            lateEventA.emit(DomainResult.Success(Fixtures.meetup.copy(title = "Late event A")))
            runCurrent()

            assertEquals(Fixtures.openEvent, assertIs<EventDetailUiState.Content>(viewModel.state.value).event)
        }

    @Test
    fun `unexpected empty or throwing event flows reach error instead of remaining loading`() =
        runTest {
            val emptyRepository =
                object : EventRepository by FakeEventRepository() {
                    override fun observeEvent(id: EventId): Flow<DomainResult<ke.kotlinke.android254.core.domain.events.Event>> = emptyFlow()
                }
            val emptyViewModel = viewModel(emptyRepository, Fixtures.meetup.id)
            runCurrent()
            assertEquals(EventDetailUiState.Error(offline = false), emptyViewModel.state.value)

            val throwingRepository =
                object : EventRepository by FakeEventRepository() {
                    override fun observeEvent(id: EventId): Flow<DomainResult<ke.kotlinke.android254.core.domain.events.Event>> = flow { throw IllegalStateException("not exposed") }
                }
            val throwingViewModel = viewModel(throwingRepository, Fixtures.meetup.id)
            runCurrent()
            assertEquals(EventDetailUiState.Error(offline = false), throwingViewModel.state.value)
        }

    @Test
    fun `confirmed going opens the confirmation sheet`() =
        runTest {
            val conditions = FakeConditions()
            val repository = FakeRsvpRepository(FakeSession(), events = listOf(Fixtures.openEvent), rsvps = emptyMap(), tickets = emptyMap(), conditions = conditions)
            val viewModel = viewModel(FakeEventRepository(events = listOf(Fixtures.openEvent)), Fixtures.openEvent.id, repository)
            runCurrent()

            viewModel.onEvent(EventDetailEvent.RsvpClicked)
            runCurrent()

            val content = assertIs<EventDetailUiState.Content>(viewModel.state.value)
            assertEquals(ke.kotlinke.android254.core.domain.attendance.RsvpStatus.Going, content.rsvp)
            assertEquals(true, content.confirmationSheet)
        }

    @Test
    fun `the wifi shows once the member is going`() =
        runTest {
            val hidden = Fixtures.openEvent.copy(location = EventLocation.InPerson(Fixtures.techHub.copy(wifi = null)))
            val shown = Fixtures.openEvent.copy(location = EventLocation.InPerson(Fixtures.techHub))
            val stored = MutableStateFlow(hidden)
            val events =
                object : EventRepository by FakeEventRepository(events = listOf(hidden)) {
                    override fun observeEvent(id: EventId): Flow<DomainResult<Event>> = stored.map { DomainResult.Success(it) }

                    override suspend fun refreshEvent(id: EventId): DomainResult<Boolean> {
                        stored.value = shown
                        return DomainResult.Success(true)
                    }
                }
            val rsvps = FakeRsvpRepository(FakeSession(), events = listOf(hidden), rsvps = emptyMap(), tickets = emptyMap())
            val viewModel = viewModel(events, hidden.id, rsvps)
            runCurrent()
            assertEquals(hidden, assertIs<EventDetailUiState.Content>(viewModel.state.value).event)

            viewModel.onEvent(EventDetailEvent.RsvpClicked)
            runCurrent()

            assertEquals(shown, assertIs<EventDetailUiState.Content>(viewModel.state.value).event)
        }

    @Test
    fun `confirmed going celebrates once and refresh does not replay it`() =
        runTest {
            val repository = FakeRsvpRepository(FakeSession(), events = listOf(Fixtures.openEvent), rsvps = emptyMap(), tickets = emptyMap())
            val viewModel = viewModel(FakeEventRepository(events = listOf(Fixtures.openEvent)), Fixtures.openEvent.id, repository)
            val effects = mutableListOf<EventDetailEffect>()
            backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.effects.flow.toList(effects) }
            runCurrent()

            viewModel.onEvent(EventDetailEvent.RsvpClicked)
            runCurrent()
            assertEquals(listOf<EventDetailEffect>(EventDetailEffect.PlayCelebration(1L)), effects)

            viewModel.onEvent(EventDetailEvent.RefreshPulled)
            runCurrent()
            assertEquals(listOf<EventDetailEffect>(EventDetailEffect.PlayCelebration(1L)), effects)
        }

    @Test
    fun `waitlisted RSVP does not open the going confirmation`() =
        runTest {
            val conditions = FakeConditions(FakeConditionsState(rsvpScenario = RsvpScenario.Waitlisted))
            val repository = FakeRsvpRepository(FakeSession(), events = listOf(Fixtures.openEvent), rsvps = emptyMap(), tickets = emptyMap(), conditions = conditions)
            val viewModel = viewModel(FakeEventRepository(events = listOf(Fixtures.openEvent)), Fixtures.openEvent.id, repository)
            val effects = mutableListOf<EventDetailEffect>()
            backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.effects.flow.toList(effects) }
            runCurrent()

            viewModel.onEvent(EventDetailEvent.RsvpClicked)
            runCurrent()

            val content = assertIs<EventDetailUiState.Content>(viewModel.state.value)
            assertEquals(
                ke.kotlinke.android254.core.domain.attendance.RsvpStatus
                    .Waitlisted(1),
                content.rsvp,
            )
            assertEquals(false, content.confirmationSheet)
            assertEquals(emptyList<EventDetailEffect>(), effects)
        }

    @Test
    fun `an event with few seats left emits that seat status`() =
        runTest {
            val viewModel = viewModel(FakeEventRepository(), Fixtures.meetup.id)
            runCurrent()

            val content = assertIs<EventDetailUiState.Content>(viewModel.state.value)
            assertEquals(SeatStatus.FewLeft(10), content.seatStatus)
        }

    @Test
    fun `a full event emits the full seat status`() =
        runTest {
            val viewModel = viewModel(FakeEventRepository(events = listOf(Fixtures.fullEvent)), Fixtures.fullEvent.id)
            runCurrent()

            val content = assertIs<EventDetailUiState.Content>(viewModel.state.value)
            assertEquals(SeatStatus.Full, content.seatStatus)
        }

    @Test
    fun `RSVP on a full event ends waitlisted without a sheet or effects`() =
        runTest {
            val repository = FakeRsvpRepository(FakeSession(), events = listOf(Fixtures.fullEvent), rsvps = emptyMap(), tickets = emptyMap())
            val viewModel = viewModel(FakeEventRepository(events = listOf(Fixtures.fullEvent)), Fixtures.fullEvent.id, repository)
            val effects = mutableListOf<EventDetailEffect>()
            backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.effects.flow.toList(effects) }
            runCurrent()

            viewModel.onEvent(EventDetailEvent.RsvpClicked)
            runCurrent()

            val content = assertIs<EventDetailUiState.Content>(viewModel.state.value)
            assertEquals(RsvpStatus.Waitlisted(1), content.rsvp)
            assertEquals(false, content.confirmationSheet)
            assertEquals(emptyList<EventDetailEffect>(), effects)
        }

    @Test
    fun `known RSVP failure leaves the confirmed not responded state and shows an error`() =
        runTest {
            val conditions = FakeConditions(FakeConditionsState(rsvpScenario = RsvpScenario.Failure))
            val repository = FakeRsvpRepository(FakeSession(), events = listOf(Fixtures.openEvent), rsvps = emptyMap(), tickets = emptyMap(), conditions = conditions)
            val viewModel = viewModel(FakeEventRepository(events = listOf(Fixtures.openEvent)), Fixtures.openEvent.id, repository)
            runCurrent()

            viewModel.onEvent(EventDetailEvent.RsvpClicked)
            runCurrent()

            val content = assertIs<EventDetailUiState.Content>(viewModel.state.value)
            assertEquals(ke.kotlinke.android254.core.domain.attendance.RsvpStatus.NotResponded, content.rsvp)
            assertEquals(true, content.actionError)
        }

    @Test
    fun `a guest who taps RSVP is asked to sign in and sees no error`() =
        runTest {
            val guest = FakeSession(AuthDomain.Guest)
            val viewModel =
                viewModel(
                    FakeEventRepository(events = listOf(Fixtures.openEvent)),
                    Fixtures.openEvent.id,
                    FakeRsvpRepository(guest, events = listOf(Fixtures.openEvent), rsvps = emptyMap(), tickets = emptyMap()),
                    members = FakeMemberRepository(guest),
                )
            val effects = mutableListOf<EventDetailEffect>()
            backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.effects.flow.toList(effects) }
            runCurrent()

            viewModel.onEvent(EventDetailEvent.RsvpClicked)
            runCurrent()

            assertEquals(listOf<EventDetailEffect>(EventDetailEffect.SignInToRsvp), effects)
            val content = assertIs<EventDetailUiState.Content>(viewModel.state.value)
            assertFalse(content.actionError)
            assertEquals(null, content.pendingAction)
        }

    @Test
    fun `a guest whose RSVP times out is asked to sign in`() =
        runTest {
            val guest = FakeSession(AuthDomain.Guest)
            val rsvps =
                object : RsvpRepository by FakeRsvpRepository(guest, rsvps = emptyMap(), tickets = emptyMap()) {
                    override suspend fun rsvp(eventId: EventId): DomainResult<Rsvp> = awaitCancellation()

                    override suspend fun refreshRsvp(eventId: EventId): DomainResult<Rsvp> = DomainResult.Failure(DomainError.Unauthorized)
                }
            val viewModel = viewModel(FakeEventRepository(events = listOf(Fixtures.openEvent)), Fixtures.openEvent.id, rsvps, members = FakeMemberRepository(guest))
            val effects = mutableListOf<EventDetailEffect>()
            backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.effects.flow.toList(effects) }
            runCurrent()

            viewModel.onEvent(EventDetailEvent.RsvpClicked)
            advanceTimeBy(11_000)
            runCurrent()

            assertEquals(listOf<EventDetailEffect>(EventDetailEffect.SignInToRsvp), effects)
            assertFalse(assertIs<EventDetailUiState.Content>(viewModel.state.value).unresolved)
        }

    @Test
    fun `a guest's refresh fails only when the event can't refresh`() =
        runTest {
            val guest = FakeSession(AuthDomain.Guest)
            var eventRefresh: DomainResult<Boolean> = DomainResult.Success(true)
            val events =
                object : EventRepository by FakeEventRepository(events = listOf(Fixtures.openEvent)) {
                    override suspend fun refreshEvent(id: EventId): DomainResult<Boolean> = eventRefresh
                }
            val rsvps =
                object : RsvpRepository by FakeRsvpRepository(guest, rsvps = emptyMap(), tickets = emptyMap()) {
                    override suspend fun refreshRsvp(eventId: EventId): DomainResult<Rsvp> = DomainResult.Failure(DomainError.Unauthorized)
                }
            val viewModel = viewModel(events, Fixtures.openEvent.id, rsvps, members = FakeMemberRepository(guest))
            val effects = mutableListOf<EventDetailEffect>()
            backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.effects.flow.toList(effects) }
            runCurrent()

            viewModel.onEvent(EventDetailEvent.RefreshPulled)
            runCurrent()
            assertEquals(emptyList<EventDetailEffect>(), effects)

            eventRefresh = DomainResult.Failure(DomainError.Network)
            viewModel.onEvent(EventDetailEvent.RefreshPulled)
            runCurrent()
            assertEquals(listOf<EventDetailEffect>(EventDetailEffect.RefreshFailed), effects)
        }

    @Test
    fun `timeout reconciliation confirms a committed going RSVP`() =
        runTest {
            val conditions = FakeConditions(FakeConditionsState(latency = 1.seconds, rsvpScenario = RsvpScenario.TimeoutWithSuccess))
            val repository = FakeRsvpRepository(FakeSession(), events = listOf(Fixtures.openEvent), rsvps = emptyMap(), tickets = emptyMap(), conditions = conditions)
            val viewModel = viewModel(FakeEventRepository(events = listOf(Fixtures.openEvent)), Fixtures.openEvent.id, repository)
            val effects = mutableListOf<EventDetailEffect>()
            backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.effects.flow.toList(effects) }
            runCurrent()

            viewModel.onEvent(EventDetailEvent.RsvpClicked)
            runCurrent()
            advanceTimeBy(10_001)
            runCurrent()

            val checking = assertIs<EventDetailUiState.Content>(viewModel.state.value)
            assertEquals(ke.kotlinke.android254.core.domain.attendance.RsvpStatus.NotResponded, checking.rsvp)
            assertEquals(PendingAction.Rsvp, checking.pendingAction)
            assertEquals(true, checking.checkingStatus)
            assertEquals(false, checking.confirmationSheet)

            advanceTimeBy(1_001)
            runCurrent()
            val content = assertIs<EventDetailUiState.Content>(viewModel.state.value)
            assertEquals(ke.kotlinke.android254.core.domain.attendance.RsvpStatus.Going, content.rsvp)
            assertEquals(null, content.pendingAction)
            assertEquals(false, content.checkingStatus)
            assertEquals(true, content.confirmationSheet)
            assertEquals(listOf<EventDetailEffect>(EventDetailEffect.PlayCelebration(1L)), effects)

            viewModel.onEvent(EventDetailEvent.RefreshPulled)
            runCurrent()
            assertEquals(listOf<EventDetailEffect>(EventDetailEffect.PlayCelebration(1L)), effects)
        }

    @Test
    fun `timeout without server RSVP settles to not responded`() =
        runTest {
            val conditions = FakeConditions(FakeConditionsState(latency = 1.seconds, rsvpScenario = RsvpScenario.TimeoutWithoutSuccess))
            val repository = FakeRsvpRepository(FakeSession(), events = listOf(Fixtures.openEvent), rsvps = emptyMap(), tickets = emptyMap(), conditions = conditions)
            val viewModel = viewModel(FakeEventRepository(events = listOf(Fixtures.openEvent)), Fixtures.openEvent.id, repository)
            runCurrent()

            viewModel.onEvent(EventDetailEvent.RsvpClicked)
            runCurrent()
            advanceTimeBy(10_001)
            runCurrent()

            val checking = assertIs<EventDetailUiState.Content>(viewModel.state.value)
            assertEquals(ke.kotlinke.android254.core.domain.attendance.RsvpStatus.NotResponded, checking.rsvp)
            assertEquals(PendingAction.Rsvp, checking.pendingAction)
            assertEquals(true, checking.checkingStatus)
            assertEquals(false, checking.actionError)

            advanceTimeBy(1_001)
            runCurrent()
            val content = assertIs<EventDetailUiState.Content>(viewModel.state.value)
            assertEquals(ke.kotlinke.android254.core.domain.attendance.RsvpStatus.NotResponded, content.rsvp)
            assertEquals(null, content.pendingAction)
            assertEquals(false, content.checkingStatus)
            assertEquals(false, content.unresolved)
            assertEquals(false, content.confirmationSheet)
            assertEquals(true, content.actionError)
        }

    @Test
    fun `timeout with failed status check exits progress as unresolved`() =
        runTest {
            val conditions = FakeConditions(FakeConditionsState(rsvpScenario = RsvpScenario.UnresolvedStatus))
            val repository = FakeRsvpRepository(FakeSession(), events = listOf(Fixtures.openEvent), rsvps = emptyMap(), tickets = emptyMap(), conditions = conditions)
            val viewModel = viewModel(FakeEventRepository(events = listOf(Fixtures.openEvent)), Fixtures.openEvent.id, repository)
            val effects = mutableListOf<EventDetailEffect>()
            backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.effects.flow.toList(effects) }
            runCurrent()

            viewModel.onEvent(EventDetailEvent.RsvpClicked)
            advanceTimeBy(10_001)
            runCurrent()

            val content = assertIs<EventDetailUiState.Content>(viewModel.state.value)
            assertEquals(false, content.checkingStatus)
            assertEquals(true, content.unresolved)
            assertEquals(emptyList<EventDetailEffect>(), effects)
        }

    @Test
    fun `cancel followed by a new going RSVP celebrates each new action once`() =
        runTest {
            val repository = FakeRsvpRepository(FakeSession(), events = listOf(Fixtures.openEvent), rsvps = emptyMap(), tickets = emptyMap())
            val viewModel = viewModel(FakeEventRepository(events = listOf(Fixtures.openEvent)), Fixtures.openEvent.id, repository)
            val effects = mutableListOf<EventDetailEffect>()
            backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.effects.flow.toList(effects) }
            runCurrent()

            viewModel.onEvent(EventDetailEvent.RsvpClicked)
            runCurrent()
            assertEquals(listOf<EventDetailEffect>(EventDetailEffect.PlayCelebration(1L)), effects)
            viewModel.onEvent(EventDetailEvent.ConfirmationDismissed)
            viewModel.onEvent(EventDetailEvent.CancelClicked)
            viewModel.onEvent(EventDetailEvent.ConfirmCancelClicked)
            runCurrent()
            viewModel.onEvent(EventDetailEvent.RsvpClicked)
            runCurrent()

            assertEquals(listOf<EventDetailEffect>(EventDetailEffect.PlayCelebration(1L), EventDetailEffect.PlayCelebration(2L)), effects)
            viewModel.onEvent(EventDetailEvent.ConfirmationDismissed)
            viewModel.onEvent(EventDetailEvent.CancelClicked)
            viewModel.onEvent(EventDetailEvent.KeepRsvpClicked)
            viewModel.onEvent(EventDetailEvent.RefreshPulled)
            runCurrent()
            assertEquals(listOf<EventDetailEffect>(EventDetailEffect.PlayCelebration(1L), EventDetailEffect.PlayCelebration(2L)), effects)
        }

    @Test
    fun `event cancellation during RSVP write settles to the cancelled event state`() =
        runTest {
            val conditions = FakeConditions(FakeConditionsState(rsvpScenario = RsvpScenario.CancelledEventRace))
            val events = FakeEventRepository(events = listOf(Fixtures.openEvent), conditions = conditions)
            val rsvps = FakeRsvpRepository(FakeSession(), events = listOf(Fixtures.openEvent), rsvps = emptyMap(), tickets = emptyMap(), conditions = conditions)
            val viewModel = viewModel(events, Fixtures.openEvent.id, rsvps)
            runCurrent()

            viewModel.onEvent(EventDetailEvent.RsvpClicked)
            runCurrent()
            advanceTimeBy(500)
            runCurrent()

            val content = assertIs<EventDetailUiState.Content>(viewModel.state.value)
            assertEquals(ke.kotlinke.android254.core.domain.events.EventStatus.Cancelled, content.event.status)
            assertEquals(null, content.pendingAction)
            assertEquals(false, content.actionError)
        }

    @Test
    fun `keeping RSVP closes cancellation dialog and preserves going`() =
        runTest {
            val repository = FakeRsvpRepository(FakeSession())
            val viewModel = viewModel(FakeEventRepository(), Fixtures.meetup.id, repository)
            runCurrent()

            viewModel.onEvent(EventDetailEvent.CancelClicked)
            viewModel.onEvent(EventDetailEvent.KeepRsvpClicked)

            val content = assertIs<EventDetailUiState.Content>(viewModel.state.value)
            assertEquals(false, content.cancelDialog)
            assertEquals(ke.kotlinke.android254.core.domain.attendance.RsvpStatus.Going, content.rsvp)
        }

    @Test
    fun `confirmed cancellation returns to RSVP action`() =
        runTest {
            val repository = FakeRsvpRepository(FakeSession())
            val viewModel = viewModel(FakeEventRepository(), Fixtures.meetup.id, repository)
            runCurrent()

            viewModel.onEvent(EventDetailEvent.CancelClicked)
            viewModel.onEvent(EventDetailEvent.ConfirmCancelClicked)
            runCurrent()

            assertEquals(
                ke.kotlinke.android254.core.domain.attendance.RsvpStatus.Cancelled,
                assertIs<EventDetailUiState.Content>(viewModel.state.value).rsvp,
            )
        }

    @Test
    fun `known cancellation failure restores going and shows an error`() =
        runTest {
            val conditions = FakeConditions(FakeConditionsState(writeFailure = DomainError.Network))
            val repository = FakeRsvpRepository(FakeSession(), conditions = conditions)
            val viewModel = viewModel(FakeEventRepository(), Fixtures.meetup.id, repository)
            runCurrent()

            viewModel.onEvent(EventDetailEvent.CancelClicked)
            viewModel.onEvent(EventDetailEvent.ConfirmCancelClicked)
            runCurrent()

            val content = assertIs<EventDetailUiState.Content>(viewModel.state.value)
            assertEquals(ke.kotlinke.android254.core.domain.attendance.RsvpStatus.Going, content.rsvp)
            assertEquals(true, content.actionError)
        }

    @Test
    fun `refresh requested during a write runs after timeout reconciliation`() =
        runTest {
            val conditions = FakeConditions(FakeConditionsState(rsvpScenario = RsvpScenario.TimeoutWithSuccess))
            val repository = FakeRsvpRepository(FakeSession(), events = listOf(Fixtures.openEvent), rsvps = emptyMap(), tickets = emptyMap(), conditions = conditions)
            val viewModel = viewModel(FakeEventRepository(events = listOf(Fixtures.openEvent)), Fixtures.openEvent.id, repository)
            runCurrent()

            viewModel.onEvent(EventDetailEvent.RsvpClicked)
            viewModel.onEvent(EventDetailEvent.RefreshPulled)
            advanceTimeBy(10_001)
            runCurrent()

            val content = assertIs<EventDetailUiState.Content>(viewModel.state.value)
            assertEquals(ke.kotlinke.android254.core.domain.attendance.RsvpStatus.Going, content.rsvp)
            assertEquals(false, content.refreshing)
        }

    @Test
    fun `failed event refresh sends one refresh failure and ends not refreshing`() =
        runTest {
            val repository =
                object : EventRepository by FakeEventRepository(events = listOf(Fixtures.meetup)) {
                    override suspend fun refreshEvent(id: EventId): DomainResult<Boolean> = DomainResult.Failure(DomainError.Network)
                }
            val viewModel = viewModel(repository, Fixtures.meetup.id)
            val effects = mutableListOf<EventDetailEffect>()
            backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.effects.flow.toList(effects) }
            runCurrent()

            viewModel.onEvent(EventDetailEvent.RefreshPulled)
            runCurrent()

            assertEquals(listOf<EventDetailEffect>(EventDetailEffect.RefreshFailed), effects)
            val content = assertIs<EventDetailUiState.Content>(viewModel.state.value)
            assertEquals(false, content.refreshing)
            assertEquals(Fixtures.meetup, content.event)
        }

    @Test
    fun `successful event refresh shows the refreshed event and sends no refresh failure`() =
        runTest {
            val repository =
                object : EventRepository by FakeEventRepository(events = listOf(Fixtures.meetup)) {
                    override suspend fun refresh(chapterId: ChapterId): DomainResult<Unit> = DomainResult.Failure(DomainError.Network)

                    override suspend fun refreshEvent(id: EventId): DomainResult<Boolean> = DomainResult.Success(true)
                }
            val viewModel = viewModel(repository, Fixtures.meetup.id)
            val effects = mutableListOf<EventDetailEffect>()
            backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.effects.flow.toList(effects) }
            runCurrent()

            viewModel.onEvent(EventDetailEvent.RefreshPulled)
            runCurrent()

            assertEquals(emptyList<EventDetailEffect>(), effects)
            val content = assertIs<EventDetailUiState.Content>(viewModel.state.value)
            assertEquals(false, content.refreshing)
            assertEquals(Fixtures.meetup, content.event)
        }

    @Test
    fun `refresh of an event the organisers deleted shows the error state and sends no refresh failure`() =
        runTest {
            val repository = FakeEventRepository(events = listOf(Fixtures.meetup))
            val viewModel = viewModel(repository, Fixtures.meetup.id)
            val effects = mutableListOf<EventDetailEffect>()
            backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.effects.flow.toList(effects) }
            runCurrent()
            assertIs<EventDetailUiState.Content>(viewModel.state.value)

            repository.removeEvent(Fixtures.meetup.id)
            viewModel.onEvent(EventDetailEvent.RefreshPulled)
            runCurrent()

            assertEquals(EventDetailUiState.Error(offline = false), viewModel.state.value)
            assertEquals(emptyList<EventDetailEffect>(), effects)
        }

    @Test
    fun `add to calendar adds the shown event and emits no effect`() =
        runTest {
            val calendar = FakeCalendarService()
            val viewModel = viewModel(FakeEventRepository(), Fixtures.meetup.id, calendar = calendar)
            val effects = mutableListOf<EventDetailEffect>()
            backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.effects.flow.toList(effects) }
            runCurrent()

            viewModel.onEvent(EventDetailEvent.AddToCalendarClicked)
            runCurrent()

            assertEquals(listOf(Fixtures.meetup), calendar.added)
            assertEquals(emptyList<EventDetailEffect>(), effects)
        }

    @Test
    fun `add to calendar failure emits one failure effect`() =
        runTest {
            val calendar = FakeCalendarService().apply { failWith = DomainError.NotFound }
            val viewModel = viewModel(FakeEventRepository(), Fixtures.meetup.id, calendar = calendar)
            val effects = mutableListOf<EventDetailEffect>()
            backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.effects.flow.toList(effects) }
            runCurrent()

            viewModel.onEvent(EventDetailEvent.AddToCalendarClicked)
            runCurrent()

            assertEquals(listOf<EventDetailEffect>(EventDetailEffect.AddToCalendarFailed), effects)
        }

    @Test
    fun `add to calendar before content loads adds nothing`() =
        runTest {
            val calendar = FakeCalendarService()
            val viewModel = viewModel(FakeEventRepository(), EventId("missing"), calendar = calendar)

            viewModel.onEvent(EventDetailEvent.AddToCalendarClicked)
            runCurrent()

            assertEquals(emptyList(), calendar.added)
        }

    @Test
    fun `promotion after a refresh sends one toast and no confirmation sheet`() =
        runTest {
            val conditions = FakeConditions(FakeConditionsState(rsvpScenario = RsvpScenario.WaitlistPromoted))
            val repository = FakeRsvpRepository(FakeSession(), events = listOf(Fixtures.fullEvent), rsvps = emptyMap(), tickets = emptyMap(), conditions = conditions)
            val viewModel = viewModel(FakeEventRepository(events = listOf(Fixtures.fullEvent)), Fixtures.fullEvent.id, repository)
            val effects = mutableListOf<EventDetailEffect>()
            backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.effects.flow.toList(effects) }
            runCurrent()

            viewModel.onEvent(EventDetailEvent.RsvpClicked)
            runCurrent()
            viewModel.onEvent(EventDetailEvent.RefreshPulled)
            runCurrent()

            assertEquals(listOf<EventDetailEffect>(EventDetailEffect.WaitlistPromoted), effects)
            val content = assertIs<EventDetailUiState.Content>(viewModel.state.value)
            assertEquals(RsvpStatus.Going, content.rsvp)
            assertEquals(false, content.confirmationSheet)

            viewModel.onEvent(EventDetailEvent.RefreshPulled)
            runCurrent()
            assertEquals(listOf<EventDetailEffect>(EventDetailEffect.WaitlistPromoted), effects)
        }

    @Test
    fun `promotion arriving on its own sends one toast`() =
        runTest {
            val observed = MutableSharedFlow<Rsvp>()
            val repository =
                object : RsvpRepository by FakeRsvpRepository(FakeSession(), rsvps = emptyMap(), tickets = emptyMap()) {
                    override fun observeRsvp(eventId: EventId): Flow<Rsvp> = observed
                }
            val viewModel = viewModel(FakeEventRepository(events = listOf(Fixtures.fullEvent)), Fixtures.fullEvent.id, repository)
            val effects = mutableListOf<EventDetailEffect>()
            backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.effects.flow.toList(effects) }
            runCurrent()

            observed.emit(Rsvp(Fixtures.fullEvent.id, RsvpStatus.Waitlisted(position = 1), Instant.parse("2027-01-01T00:00:00Z")))
            runCurrent()
            assertEquals(emptyList(), effects)
            observed.emit(Rsvp(Fixtures.fullEvent.id, RsvpStatus.Going, Instant.parse("2027-01-01T00:00:01Z")))
            runCurrent()

            assertEquals(listOf<EventDetailEffect>(EventDetailEffect.WaitlistPromoted), effects)
            assertEquals(RsvpStatus.Going, assertIs<EventDetailUiState.Content>(viewModel.state.value).rsvp)
        }

    @Test
    fun `an RSVP that is going when first read sends no toast`() =
        runTest {
            val repository =
                object : RsvpRepository by FakeRsvpRepository(FakeSession(), rsvps = emptyMap(), tickets = emptyMap()) {
                    override fun observeRsvp(eventId: EventId): Flow<Rsvp> = flowOf(Rsvp(eventId, RsvpStatus.Going, Instant.parse("2027-01-01T00:00:00Z")))
                }
            val viewModel = viewModel(FakeEventRepository(events = listOf(Fixtures.fullEvent)), Fixtures.fullEvent.id, repository)
            val effects = mutableListOf<EventDetailEffect>()
            backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.effects.flow.toList(effects) }
            runCurrent()

            assertEquals(emptyList(), effects)
            assertEquals(RsvpStatus.Going, assertIs<EventDetailUiState.Content>(viewModel.state.value).rsvp)
        }

    @Test
    fun `a normal RSVP on an open event only celebrates`() =
        runTest {
            val repository = FakeRsvpRepository(FakeSession(), events = listOf(Fixtures.openEvent), rsvps = emptyMap(), tickets = emptyMap())
            val viewModel = viewModel(FakeEventRepository(events = listOf(Fixtures.openEvent)), Fixtures.openEvent.id, repository)
            val effects = mutableListOf<EventDetailEffect>()
            backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.effects.flow.toList(effects) }
            runCurrent()

            viewModel.onEvent(EventDetailEvent.RsvpClicked)
            runCurrent()

            assertEquals(listOf<EventDetailEffect>(EventDetailEffect.PlayCelebration(1L)), effects)
        }

    @Test
    fun `changing to an event the viewer is going to sends no promotion toast`() =
        runTest {
            val observed =
                mapOf(
                    Fixtures.fullEvent.id to RsvpStatus.Waitlisted(position = 1),
                    Fixtures.openEvent.id to RsvpStatus.Going,
                )
            val repository =
                object : RsvpRepository by FakeRsvpRepository(FakeSession(), rsvps = emptyMap(), tickets = emptyMap()) {
                    override fun observeRsvp(eventId: EventId): Flow<Rsvp> = flowOf(Rsvp(eventId, observed.getValue(eventId), Instant.parse("2027-01-01T00:00:00Z")))
                }
            val viewModel =
                viewModel(FakeEventRepository(events = listOf(Fixtures.fullEvent, Fixtures.openEvent)), Fixtures.fullEvent.id, repository)
            val effects = mutableListOf<EventDetailEffect>()
            backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.effects.flow.toList(effects) }
            runCurrent()
            assertEquals(RsvpStatus.Waitlisted(position = 1), assertIs<EventDetailUiState.Content>(viewModel.state.value).rsvp)

            viewModel.onEvent(EventDetailEvent.EventChanged(Fixtures.openEvent.id))
            runCurrent()

            assertEquals(emptyList(), effects)
            assertEquals(RsvpStatus.Going, assertIs<EventDetailUiState.Content>(viewModel.state.value).rsvp)
        }

    @Test
    fun `going arriving while a cancel from the waitlist is pending sends no toast`() =
        runTest {
            val observed = MutableSharedFlow<Rsvp>()
            val repository =
                object : RsvpRepository by FakeRsvpRepository(FakeSession(), rsvps = emptyMap(), tickets = emptyMap()) {
                    override fun observeRsvp(eventId: EventId): Flow<Rsvp> = observed

                    override suspend fun cancelRsvp(eventId: EventId): DomainResult<Rsvp> {
                        delay(5_000)
                        return DomainResult.Failure(DomainError.Network)
                    }
                }
            val viewModel = viewModel(FakeEventRepository(events = listOf(Fixtures.fullEvent)), Fixtures.fullEvent.id, repository)
            val effects = mutableListOf<EventDetailEffect>()
            backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.effects.flow.toList(effects) }
            runCurrent()
            observed.emit(Rsvp(Fixtures.fullEvent.id, RsvpStatus.Waitlisted(position = 1), Instant.parse("2027-01-01T00:00:00Z")))
            runCurrent()

            viewModel.onEvent(EventDetailEvent.CancelClicked)
            viewModel.onEvent(EventDetailEvent.ConfirmCancelClicked)
            runCurrent()
            assertEquals(PendingAction.Cancel, assertIs<EventDetailUiState.Content>(viewModel.state.value).pendingAction)
            observed.emit(Rsvp(Fixtures.fullEvent.id, RsvpStatus.Going, Instant.parse("2027-01-01T00:00:01Z")))
            runCurrent()

            assertEquals(emptyList(), effects)
        }

    @Test
    fun `closing the first confirmation asks for notifications`() =
        runTest {
            val viewModel = viewModel(FakeEventRepository(), Fixtures.openEvent.id, prompt = FakeNotificationPromptRepository())
            val effects = mutableListOf<EventDetailEffect>()
            backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.effects.flow.toList(effects) }
            runCurrent()

            viewModel.onEvent(EventDetailEvent.RsvpClicked)
            runCurrent()
            assertFalse(EventDetailEffect.AskForNotifications in effects)
            viewModel.onEvent(EventDetailEvent.ConfirmationDismissed)
            runCurrent()

            assertEquals(EventDetailEffect.AskForNotifications, effects.last())
        }

    @Test
    fun `joining a waitlist asks for notifications`() =
        runTest {
            val rsvps = FakeRsvpRepository(FakeSession(), events = listOf(Fixtures.fullEvent), rsvps = emptyMap(), tickets = emptyMap())
            val events = FakeEventRepository(events = listOf(Fixtures.fullEvent))
            val viewModel = viewModel(events, Fixtures.fullEvent.id, rsvps, prompt = FakeNotificationPromptRepository())
            val effects = mutableListOf<EventDetailEffect>()
            backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.effects.flow.toList(effects) }
            runCurrent()

            viewModel.onEvent(EventDetailEvent.RsvpClicked)
            runCurrent()

            assertEquals(listOf<EventDetailEffect>(EventDetailEffect.AskForNotifications), effects)
        }

    @Test
    fun `notifications are asked for only once`() =
        runTest {
            val prompt = FakeNotificationPromptRepository()
            val first = viewModel(FakeEventRepository(), Fixtures.openEvent.id, prompt = prompt)
            first.onEvent(EventDetailEvent.NotificationPromptShown)
            runCurrent()
            val viewModel = viewModel(FakeEventRepository(), Fixtures.openEvent.id, prompt = prompt)
            val effects = mutableListOf<EventDetailEffect>()
            backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.effects.flow.toList(effects) }
            runCurrent()

            viewModel.onEvent(EventDetailEvent.RsvpClicked)
            runCurrent()
            viewModel.onEvent(EventDetailEvent.ConfirmationDismissed)
            runCurrent()

            assertFalse(EventDetailEffect.AskForNotifications in effects)
        }

    @Test
    fun `any organiser can manage a meetup nobody organises`() =
        runTest {
            val events = FakeEventRepository(events = listOf(Fixtures.meetup.copy(organisers = emptyList())))
            val organiser = viewModel(events, Fixtures.meetup.id, me = Fixtures.me.copy(isOrganiser = true))
            val member = viewModel(events, Fixtures.meetup.id)

            assertTrue(assertIs<EventDetailUiState.Content>(organiser.state.value).canManage)
            assertFalse(assertIs<EventDetailUiState.Content>(member.state.value).canManage)
        }

    @Test
    fun `only a meetup's own organisers can manage it`() =
        runTest {
            val organiser = Fixtures.me.copy(isOrganiser = true)
            val own = viewModel(FakeEventRepository(), Fixtures.meetup.id, me = organiser)
            val someoneElses = viewModel(FakeEventRepository(), Fixtures.fullEvent.id, me = organiser)
            val member = viewModel(FakeEventRepository(), Fixtures.meetup.id)

            assertTrue(assertIs<EventDetailUiState.Content>(own.state.value).canManage)
            assertFalse(assertIs<EventDetailUiState.Content>(someoneElses.state.value).canManage)
            assertFalse(assertIs<EventDetailUiState.Content>(member.state.value).canManage)
        }

    @Test
    fun `organiser state is organising whether going or not responded`() =
        runTest {
            val going = FakeRsvpRepository(FakeSession())
            val notResponded = FakeRsvpRepository(FakeSession(), rsvps = emptyMap(), tickets = emptyMap())
            listOf(going to RsvpStatus.Going, notResponded to RsvpStatus.NotResponded).forEach { (rsvps, status) ->
                val viewModel = viewModel(FakeEventRepository(), Fixtures.meetup.id, rsvps = rsvps, me = Fixtures.me.copy(isOrganiser = true))
                runCurrent()

                val content = assertIs<EventDetailUiState.Content>(viewModel.state.value)
                assertEquals(status, content.rsvp)
                assertTrue(content.isOrganiser)
            }
        }

    @Test
    fun `an organiser's rsvp and cancel events change nothing`() =
        runTest {
            val rsvps = FakeRsvpRepository(FakeSession(), rsvps = emptyMap(), tickets = emptyMap())
            val viewModel = viewModel(FakeEventRepository(), Fixtures.meetup.id, rsvps = rsvps, me = Fixtures.me.copy(isOrganiser = true))
            runCurrent()
            val before = viewModel.state.value

            viewModel.onEvent(EventDetailEvent.RsvpClicked)
            viewModel.onEvent(EventDetailEvent.CancelClicked)
            viewModel.onEvent(EventDetailEvent.ConfirmCancelClicked)
            runCurrent()

            assertEquals(before, viewModel.state.value)
        }

    @Test
    fun `switching the viewer role updates the content live`() =
        runTest {
            val conditions = FakeConditions()
            val viewModel =
                viewModel(
                    FakeEventRepository(),
                    Fixtures.meetup.id,
                    now = Fixtures.meetup.doorsOpenAt + 5.minutes,
                    members = FakeMemberRepository(FakeSession(), conditions = conditions),
                )
            runCurrent()
            assertTrue(assertIs<EventDetailUiState.Content>(viewModel.state.value).isOrganiser)

            conditions.set(FakeConditionsState(viewerRole = ViewerRole.Member))
            runCurrent()

            val content = assertIs<EventDetailUiState.Content>(viewModel.state.value)
            assertFalse(content.isOrganiser)
            assertEquals(null, content.checkIn)
        }

    @Test
    fun `an RSVP that lands after the viewer becomes an organiser is not celebrated`() =
        runTest {
            val conditions = FakeConditions(FakeConditionsState(viewerRole = ViewerRole.Member))
            val writes = FakeConditions()
            val repository = FakeRsvpRepository(FakeSession(), events = listOf(Fixtures.openEvent), rsvps = emptyMap(), tickets = emptyMap(), conditions = writes)
            val viewModel =
                viewModel(
                    FakeEventRepository(events = listOf(Fixtures.openEvent)),
                    Fixtures.openEvent.id,
                    repository,
                    members = FakeMemberRepository(FakeSession(), conditions = conditions),
                )
            val effects = mutableListOf<EventDetailEffect>()
            backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.effects.flow.toList(effects) }
            runCurrent()
            writes.set(FakeConditionsState(latency = 1.seconds))
            viewModel.onEvent(EventDetailEvent.RsvpClicked)
            runCurrent()

            conditions.set(FakeConditionsState(viewerRole = ViewerRole.Organiser))
            advanceTimeBy(5.seconds)
            runCurrent()

            val content = assertIs<EventDetailUiState.Content>(viewModel.state.value)
            assertEquals(RsvpStatus.Going, content.rsvp)
            assertFalse(content.confirmationSheet)
            assertEquals(emptyList(), effects)
        }

    @Test
    fun `a count that fails says so and recovers on pull to refresh`() =
        runTest {
            val flaky = FlakyCheckInRepository(FakeCheckInRepository(FakeSession()))
            flaky.summaries.value = null
            val viewModel = organiserViewModel(now = Fixtures.meetup.doorsOpenAt + 5.minutes, checkIns = flaky)
            runCurrent()
            assertEquals(
                EventCheckIn(CheckInPhase.Open, countFailed = true),
                assertIs<EventDetailUiState.Content>(viewModel.state.value).checkIn,
            )

            flaky.summaries.value = 3
            viewModel.onEvent(EventDetailEvent.RefreshPulled)
            runCurrent()

            assertEquals(
                EventCheckIn(CheckInPhase.Open, checkedIn = 3),
                assertIs<EventDetailUiState.Content>(viewModel.state.value).checkIn,
            )
        }

    @Test
    fun `a count flow that throws keeps the last count and later updates still arrive`() =
        runTest {
            val flaky = FlakyCheckInRepository(FakeCheckInRepository(FakeSession()))
            flaky.summaries.value = 2
            val viewModel = organiserViewModel(now = Fixtures.meetup.doorsOpenAt + 5.minutes, checkIns = flaky)
            runCurrent()

            flaky.summaries.value = FlakyCheckInRepository.THROW
            runCurrent()
            assertEquals(2, assertIs<EventDetailUiState.Content>(viewModel.state.value).checkIn?.checkedIn)

            flaky.summaries.value = 5
            viewModel.onEvent(EventDetailEvent.Resumed)
            runCurrent()

            assertEquals(5, assertIs<EventDetailUiState.Content>(viewModel.state.value).checkIn?.checkedIn)
            viewModel.onEvent(EventDetailEvent.Paused)
        }

    @Test
    fun `the session on now follows the plan until an organiser picks another`() =
        runTest {
            fun liveIn(sessions: List<Session>): SessionId? {
                val viewModel = viewModel(FakeEventRepository(sessions = sessions), Fixtures.meetup.id, now = Fixtures.openingTalk.startsAt + 5.minutes)
                runCurrent()
                return assertIs<EventDetailUiState.Content>(viewModel.state.value).liveSessionId
            }
            val picked = Fixtures.meetupSessions.map { session -> session.copy(pickedPhase = Phase.Live.takeIf { session.id == Fixtures.testingPanel.id } ?: Phase.Ended) }

            assertEquals(Fixtures.openingTalk.id, liveIn(Fixtures.meetupSessions))
            assertEquals(Fixtures.testingPanel.id, liveIn(picked))
        }

    @Test
    fun `an unknown role offers no RSVP or scanner until it is known`() =
        runTest {
            val members = SwitchableMemberRepository(FakeMemberRepository(FakeSession()))
            val viewModel = viewModel(FakeEventRepository(), Fixtures.meetup.id, members = members, now = Fixtures.meetup.doorsOpenAt + 5.minutes)
            runCurrent()

            viewModel.onEvent(EventDetailEvent.RsvpClicked)
            viewModel.onEvent(EventDetailEvent.CancelClicked)
            runCurrent()

            val unknown = assertIs<EventDetailUiState.Content>(viewModel.state.value)
            assertFalse(unknown.roleKnown)
            assertNull(unknown.checkIn)
            assertFalse(unknown.canCheckIn)
            assertEquals(RsvpStatus.NotResponded, unknown.rsvp)
            assertFalse(unknown.cancelDialog)

            members.me.value = DomainResult.Failure(DomainError.Unauthorized)
            runCurrent()

            val guest = assertIs<EventDetailUiState.Content>(viewModel.state.value)
            assertTrue(guest.roleKnown)
            assertFalse(guest.isOrganiser)
        }

    @Test
    fun `an organiser stays one when the profile read fails later`() =
        runTest {
            val members = SwitchableMemberRepository(FakeMemberRepository(FakeSession()))
            members.me.value = DomainResult.Success(Fixtures.me.copy(isOrganiser = true))
            val viewModel = viewModel(FakeEventRepository(), Fixtures.meetup.id, members = members, now = Fixtures.meetup.doorsOpenAt + 5.minutes)
            runCurrent()

            members.me.value = DomainResult.Failure(DomainError.Network)
            runCurrent()

            val content = assertIs<EventDetailUiState.Content>(viewModel.state.value)
            assertTrue(content.isOrganiser)
            assertTrue(content.canCheckIn)
        }

    @Test
    fun `an unauthorised read shows the member view`() =
        runTest {
            val members = SwitchableMemberRepository(FakeMemberRepository(FakeSession()))
            members.me.value = DomainResult.Success(Fixtures.me.copy(isOrganiser = true))
            val viewModel = viewModel(FakeEventRepository(), Fixtures.meetup.id, members = members, now = Fixtures.meetup.doorsOpenAt + 5.minutes)
            runCurrent()

            members.me.value = DomainResult.Failure(DomainError.Unauthorized)
            runCurrent()

            val content = assertIs<EventDetailUiState.Content>(viewModel.state.value)
            assertFalse(content.isOrganiser)
            assertFalse(content.canCheckIn)
            assertNull(content.checkIn)
        }

    @Test
    fun `resuming as a guest does not read the profile again`() =
        runTest {
            val members = CountingMemberRepository(FakeMemberRepository(FakeSession(AuthDomain.Guest)))
            val viewModel = viewModel(FakeEventRepository(), Fixtures.meetup.id, members = members)
            runCurrent()

            viewModel.onEvent(EventDetailEvent.Resumed)
            runCurrent()

            assertEquals(1, members.reads)
        }

    @Test
    fun `a promotion while the role is unknown is announced once the viewer is a member`() =
        runTest {
            val members = SwitchableMemberRepository(FakeMemberRepository(FakeSession()))
            val observed = MutableSharedFlow<Rsvp>()
            val repository =
                object : RsvpRepository by FakeRsvpRepository(FakeSession(), rsvps = emptyMap(), tickets = emptyMap()) {
                    override fun observeRsvp(eventId: EventId): Flow<Rsvp> = observed
                }
            val viewModel = viewModel(FakeEventRepository(events = listOf(Fixtures.fullEvent)), Fixtures.fullEvent.id, repository, members = members)
            val effects = mutableListOf<EventDetailEffect>()
            backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.effects.flow.toList(effects) }
            runCurrent()

            observed.emit(Rsvp(Fixtures.fullEvent.id, RsvpStatus.Waitlisted(position = 1), Instant.parse("2027-01-01T00:00:00Z")))
            observed.emit(Rsvp(Fixtures.fullEvent.id, RsvpStatus.Going, Instant.parse("2027-01-01T00:00:01Z")))
            runCurrent()
            assertEquals(emptyList(), effects)

            members.me.value = DomainResult.Success(Fixtures.me.copy(isOrganiser = false))
            runCurrent()
            members.me.value = DomainResult.Failure(DomainError.Network)
            runCurrent()

            assertEquals(listOf<EventDetailEffect>(EventDetailEffect.WaitlistPromoted), effects)
        }

    @Test
    fun `resuming after the end closes check in and does not open the scanner`() =
        runTest {
            var now = Fixtures.meetup.doorsOpenAt + 5.minutes
            val viewModel =
                EventDetailViewModel(
                    FakeEventRepository(),
                    FakeRsvpRepository(FakeSession()),
                    FakeCalendarService(),
                    FakeMemberRepository(FakeSession(), members = listOf(Fixtures.me.copy(isOrganiser = true))),
                    FakeNotificationPromptRepository(shown = true),
                    FakeCheckInRepository(FakeSession()),
                    FakeShareService(),
                    Fixtures.meetup.id,
                    object : Clock {
                        override fun now(): Instant = now
                    },
                )
            val effects = mutableListOf<EventDetailEffect>()
            backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.effects.flow.toList(effects) }
            runCurrent()

            now = Fixtures.meetup.endsAt + 1.seconds
            viewModel.onEvent(EventDetailEvent.Resumed)
            viewModel.onEvent(EventDetailEvent.CheckInClicked)
            runCurrent()

            val content = assertIs<EventDetailUiState.Content>(viewModel.state.value)
            assertTrue(content.hasEnded)
            assertEquals(CheckInPhase.Closed, content.checkIn?.phase)
            assertEquals(emptyList<EventDetailEffect>(), effects)
            viewModel.onEvent(EventDetailEvent.Paused)
        }

    @Test
    fun `sharing passes the event's title, date, time and venue`() =
        runTest {
            val share = FakeShareService()
            val viewModel = viewModel(FakeEventRepository(), Fixtures.meetup.id, share = share)
            runCurrent()

            viewModel.onEvent(EventDetailEvent.ShareClicked)

            assertEquals(listOf("${Fixtures.meetup.title} · Sat, 23 Jan 2027, 9:00 AM EAT · Westlands Tech Hub · Android254"), share.shared)
        }

    @Test
    fun `tapping the venue opens its map`() =
        runTest {
            assertEquals(listOf<EventDetailEffect>(EventDetailEffect.OpenLink("https://maps.example.com/westlands-tech-hub")), effectsOfMapClick(Fixtures.meetup))
        }

    @Test
    fun `a venue with no map link opens nothing`() =
        runTest {
            val noMap = Fixtures.meetup.copy(location = EventLocation.InPerson(Fixtures.techHub.copy(mapUrl = null)))
            assertEquals(emptyList<EventDetailEffect>(), effectsOfMapClick(noMap))
        }

    private fun TestScope.effectsOfMapClick(event: Event): List<EventDetailEffect> {
        val viewModel = viewModel(FakeEventRepository(events = listOf(event)), event.id)
        val effects = mutableListOf<EventDetailEffect>()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.effects.flow.toList(effects) }
        runCurrent()
        viewModel.onEvent(EventDetailEvent.MapClicked)
        runCurrent()
        return effects
    }

    @Test
    fun `an agenda that can't load says so and trying again loads it`() =
        runTest {
            val events = FlakyAgendaRepository()
            val viewModel = viewModel(events, Fixtures.meetup.id)
            runCurrent()
            assertEquals(AgendaStatus.Failed, assertIs<EventDetailUiState.Content>(viewModel.state.value).agenda)

            viewModel.onEvent(EventDetailEvent.AgendaRetryClicked)
            runCurrent()
            assertEquals(AgendaStatus.Retrying, assertIs<EventDetailUiState.Content>(viewModel.state.value).agenda)
            advanceTimeBy(1_001)
            runCurrent()
            assertEquals(AgendaStatus.Failed, assertIs<EventDetailUiState.Content>(viewModel.state.value).agenda)

            events.sessions = Fixtures.meetupSessions
            viewModel.onEvent(EventDetailEvent.AgendaRetryClicked)
            advanceTimeBy(1_001)
            runCurrent()
            val content = assertIs<EventDetailUiState.Content>(viewModel.state.value)
            assertEquals(AgendaStatus.Ready, content.agenda)
            assertEquals(Fixtures.meetupSessions.map { it.id }.toSet(), content.sessions.map { it.id }.toSet())
        }

    @Test
    fun `an event with no sessions planned shows no agenda error`() =
        runTest {
            val viewModel = viewModel(FakeEventRepository(events = listOf(Fixtures.openEvent)), Fixtures.openEvent.id)
            runCurrent()

            assertEquals(AgendaStatus.Ready, assertIs<EventDetailUiState.Content>(viewModel.state.value).agenda)
        }

    private class FlakyAgendaRepository(
        private val events: EventRepository = FakeEventRepository(),
    ) : EventRepository by events {
        var sessions = emptyList<Session>()
        private var reads = 0

        override fun observeSessions(eventId: EventId): Flow<List<Session>> =
            flow {
                if (reads++ > 0) {
                    delay(1.seconds)
                }
                emit(sessions)
            }
    }

    private class SwitchableMemberRepository(
        private val delegate: MemberRepository,
    ) : MemberRepository by delegate {
        val me = MutableStateFlow<DomainResult<Member>?>(null)

        override fun observeMe(): Flow<DomainResult<Member>> = me.filterNotNull()
    }

    private class CountingMemberRepository(
        private val delegate: MemberRepository,
    ) : MemberRepository by delegate {
        var reads = 0

        override fun observeMe(): Flow<DomainResult<Member>> {
            reads += 1
            return delegate.observeMe()
        }
    }

    private class FlakyCheckInRepository(
        private val delegate: CheckInRepository,
    ) : CheckInRepository by delegate {
        val summaries = MutableStateFlow<Int?>(0)

        override fun observeSummary(eventId: EventId): Flow<DomainResult<CheckInSummary>> =
            summaries.map { count ->
                check(count != THROW)
                if (count == null) {
                    DomainResult.Failure(DomainError.Network)
                } else {
                    DomainResult.Success(CheckInSummary(eventId, count, null))
                }
            }

        companion object {
            const val THROW = -1
        }
    }

    private fun organiserViewModel(
        now: Instant,
        checkIns: CheckInRepository = FakeCheckInRepository(FakeSession()),
    ) = viewModel(FakeEventRepository(), Fixtures.meetup.id, me = Fixtures.me.copy(isOrganiser = true), now = now, checkIns = checkIns)

    private fun viewModel(
        events: EventRepository,
        eventId: EventId,
        rsvps: RsvpRepository = FakeRsvpRepository(FakeSession(), rsvps = emptyMap(), tickets = emptyMap()),
        calendar: FakeCalendarService = FakeCalendarService(),
        me: Member = Fixtures.me.copy(isOrganiser = false),
        now: Instant = Instant.parse("2027-01-01T00:00:00Z"),
        prompt: FakeNotificationPromptRepository = FakeNotificationPromptRepository(shown = true),
        checkIns: CheckInRepository = FakeCheckInRepository(FakeSession()),
        members: MemberRepository = FakeMemberRepository(FakeSession(), members = listOf(me)),
        share: FakeShareService = FakeShareService(),
        clock: Clock =
            object : Clock {
                override fun now(): Instant = now
            },
    ) = EventDetailViewModel(
        events,
        rsvps,
        calendar,
        members,
        prompt,
        checkIns,
        share,
        eventId,
        clock,
    )
}
