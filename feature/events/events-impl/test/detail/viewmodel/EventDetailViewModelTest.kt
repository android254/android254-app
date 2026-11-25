package ke.kotlinke.android254.feature.events.impl.detail.viewmodel

import ke.kotlinke.android254.core.domain.ids.EventId
import ke.kotlinke.android254.core.domain.repository.EventRepository
import ke.kotlinke.android254.core.domain.result.DomainError
import ke.kotlinke.android254.core.domain.result.DomainResult
import ke.kotlinke.android254.core.testing.fakes.FakeEventRepository
import ke.kotlinke.android254.core.testing.fixtures.Fixtures
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs

@OptIn(ExperimentalCoroutinesApi::class)
class EventDetailViewModelTest {
    @BeforeTest
    fun setUp() { Dispatchers.setMain(UnconfinedTestDispatcher()) }

    @AfterTest
    fun tearDown() { Dispatchers.resetMain() }

    @Test
    fun `seeded event loads ordered sessions and populated content`() = runTest {
        val viewModel = EventDetailViewModel(FakeEventRepository(), Fixtures.meetup.id)
        runCurrent()

        val content = assertIs<EventDetailUiState.Content>(viewModel.state.value)
        assertEquals(Fixtures.meetup, content.event)
        assertEquals(Fixtures.meetupSessions.sortedBy { it.startsAt }, content.sessions)
    }

    @Test
    fun `no sessions is successful content`() = runTest {
        val viewModel = EventDetailViewModel(FakeEventRepository(events = listOf(Fixtures.openEvent), sessions = emptyList()), Fixtures.openEvent.id)
        runCurrent()
        val content = assertIs<EventDetailUiState.Content>(viewModel.state.value)
        assertEquals(emptyList(), content.sessions)
    }

    @Test
    fun `online event reaches its distinct unsupported state`() = runTest {
        val viewModel = EventDetailViewModel(FakeEventRepository(), Fixtures.onlineEvent.id)
        runCurrent()
        assertEquals(EventDetailUiState.UnsupportedOnline, viewModel.state.value)
    }

    @Test
    fun `no cache failure reaches recoverable error and retry remains recoverable`() = runTest {
        val missingId = EventId("missing")
        val viewModel = EventDetailViewModel(FakeEventRepository(), missingId)
        runCurrent()
        assertEquals(EventDetailUiState.Error, viewModel.state.value)

        viewModel.onEvent(EventDetailEvent.Retry)
        runCurrent()
        assertEquals(EventDetailUiState.Error, viewModel.state.value)
    }

    @Test
    fun `retry can recover from an error`() = runTest {
        var succeeds = false
        val repository = object : EventRepository by FakeEventRepository() {
            override fun observeEvent(id: EventId): Flow<DomainResult<ke.kotlinke.android254.core.domain.events.Event>> =
                flowOf(if (succeeds) DomainResult.Success(Fixtures.meetup) else DomainResult.Failure(DomainError.Network))
        }
        val viewModel = EventDetailViewModel(repository, Fixtures.meetup.id)
        runCurrent()
        assertEquals(EventDetailUiState.Error, viewModel.state.value)

        succeeds = true
        viewModel.onEvent(EventDetailEvent.Retry)
        runCurrent()
        assertEquals(Fixtures.meetup, assertIs<EventDetailUiState.Content>(viewModel.state.value).event)
    }

    @Test
    fun `cached event stays visible after refresh failure`() = runTest {
        val repository = object : EventRepository by FakeEventRepository(events = listOf(Fixtures.meetup)) {
            override fun observeEvent(id: EventId): Flow<DomainResult<ke.kotlinke.android254.core.domain.events.Event>> =
                flowOf(DomainResult.Success(Fixtures.meetup), DomainResult.Failure(DomainError.Network))
        }
        val viewModel = EventDetailViewModel(repository, Fixtures.meetup.id)
        runCurrent()

        assertEquals(Fixtures.meetup, assertIs<EventDetailUiState.Content>(viewModel.state.value).event)
    }

    @Test
    fun `successful refresh replaces the cached event content`() = runTest {
        val refreshedEvent = Fixtures.meetup.copy(title = "Refreshed meetup title")
        val refreshes = MutableSharedFlow<DomainResult<ke.kotlinke.android254.core.domain.events.Event>>()
        val repository = object : EventRepository by FakeEventRepository(events = listOf(Fixtures.meetup)) {
            override fun observeEvent(id: EventId): Flow<DomainResult<ke.kotlinke.android254.core.domain.events.Event>> =
                flow {
                    emit(DomainResult.Success(Fixtures.meetup))
                    refreshes.collect { emit(it) }
                }
        }
        val viewModel = EventDetailViewModel(repository, Fixtures.meetup.id)
        runCurrent()
        assertEquals(Fixtures.meetup.title, assertIs<EventDetailUiState.Content>(viewModel.state.value).event.title)

        refreshes.emit(DomainResult.Success(refreshedEvent))
        runCurrent()

        assertEquals(refreshedEvent, assertIs<EventDetailUiState.Content>(viewModel.state.value).event)
    }

    @Test
    fun `changing event identity clears old content while the next event loads`() = runTest {
        val secondEvent = MutableSharedFlow<DomainResult<ke.kotlinke.android254.core.domain.events.Event>>()
        val repository = object : EventRepository by FakeEventRepository(events = listOf(Fixtures.meetup, Fixtures.openEvent)) {
            override fun observeEvent(id: EventId): Flow<DomainResult<ke.kotlinke.android254.core.domain.events.Event>> =
                if (id == Fixtures.meetup.id) flowOf(DomainResult.Success(Fixtures.meetup)) else secondEvent
        }
        val viewModel = EventDetailViewModel(repository, Fixtures.meetup.id)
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
    fun `late emission from the previous event cannot replace the selected event`() = runTest {
        val lateEventA = MutableSharedFlow<DomainResult<ke.kotlinke.android254.core.domain.events.Event>>()
        val eventB = MutableSharedFlow<DomainResult<ke.kotlinke.android254.core.domain.events.Event>>()
        val repository = object : EventRepository by FakeEventRepository(events = listOf(Fixtures.meetup, Fixtures.openEvent)) {
            override fun observeEvent(id: EventId): Flow<DomainResult<ke.kotlinke.android254.core.domain.events.Event>> =
                when (id) {
                    Fixtures.meetup.id -> flow {
                        emit(DomainResult.Success(Fixtures.meetup))
                        lateEventA.collect { emit(it) }
                    }
                    Fixtures.openEvent.id -> eventB
                    else -> emptyFlow()
                }
        }
        val viewModel = EventDetailViewModel(repository, Fixtures.meetup.id)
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
    fun `unexpected empty or throwing event flows reach error instead of remaining loading`() = runTest {
        val emptyRepository = object : EventRepository by FakeEventRepository() {
            override fun observeEvent(id: EventId): Flow<DomainResult<ke.kotlinke.android254.core.domain.events.Event>> = emptyFlow()
        }
        val emptyViewModel = EventDetailViewModel(emptyRepository, Fixtures.meetup.id)
        runCurrent()
        assertEquals(EventDetailUiState.Error, emptyViewModel.state.value)

        val throwingRepository = object : EventRepository by FakeEventRepository() {
            override fun observeEvent(id: EventId): Flow<DomainResult<ke.kotlinke.android254.core.domain.events.Event>> =
                flow { throw IllegalStateException("not exposed") }
        }
        val throwingViewModel = EventDetailViewModel(throwingRepository, Fixtures.meetup.id)
        runCurrent()
        assertEquals(EventDetailUiState.Error, throwingViewModel.state.value)
    }
}
