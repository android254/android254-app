package ke.kotlinke.android254.feature.events.impl.list.viewmodel

import ke.kotlinke.android254.core.domain.events.SessionFormat
import ke.kotlinke.android254.core.domain.time.toEatDate
import ke.kotlinke.android254.core.testing.fakes.FakeChapterRepository
import ke.kotlinke.android254.core.testing.fakes.FakeEventRepository
import ke.kotlinke.android254.core.testing.fakes.FakeRsvpRepository
import ke.kotlinke.android254.core.testing.fixtures.Fixtures
import ke.kotlinke.android254.core.testing.session.FakeSession
import ke.kotlinke.android254.feature.events.impl.calendar.EventsCalendarMode
import ke.kotlinke.android254.feature.events.impl.calendar.EventsTimeFilter
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlinx.datetime.plus
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlin.time.Clock
import kotlin.time.Instant

class EventsViewModelTest {
    @BeforeTest
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
    }

    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `starts on the current EAT date in week mode for the home chapter`() =
        runTest {
            val viewModel = viewModel()

            runCurrent()

            assertEquals(FixedClock.now().toEatDate(), viewModel.state.value.selectedDate)
            assertEquals(EventsCalendarMode.Week, viewModel.state.value.calendarMode)
            assertEquals(Fixtures.me.homeChapter, viewModel.state.value.homeChapter)
        }

    @Test
    fun `date navigation preserves mode and selected date through month boundaries`() =
        runTest {
            val viewModel = viewModel()
            viewModel.onEvent(EventsEvent.SelectDate(kotlinx.datetime.LocalDate(2027, 1, 31)))
            viewModel.onEvent(EventsEvent.SetCalendarMode(EventsCalendarMode.Month))
            viewModel.onEvent(EventsEvent.Next)

            assertEquals(kotlinx.datetime.LocalDate(2027, 2, 28), viewModel.state.value.selectedDate)
            assertEquals(EventsCalendarMode.Month, viewModel.state.value.calendarMode)
            assertEquals(EventsTimeFilter.Upcoming, viewModel.state.value.timeFilter)
        }

    @Test
    fun `filter selection updates selected day immediately without stale events`() =
        runTest {
            val viewModel = viewModel()
            val firstDate = Fixtures.meetup.startsAt.toEatDate()
            viewModel.onEvent(EventsEvent.PagesChanged(listOf(Fixtures.meetup), false, false, false, false, true))
            viewModel.onEvent(EventsEvent.SelectDate(firstDate.plus(kotlinx.datetime.DatePeriod(days = 1))))
            viewModel.onEvent(EventsEvent.SetTimeFilter(EventsTimeFilter.Past))

            assertTrue(
                viewModel.state.value.selectedEvents
                    .isEmpty(),
            )
            assertEquals(EventsTimeFilter.Past, viewModel.state.value.timeFilter)
        }

    @Test
    fun `successful end of pagination makes an event-free day empty`() =
        runTest {
            val viewModel = viewModel()
            viewModel.onEvent(EventsEvent.PagesChanged(emptyList(), false, false, false, false, false))
            assertFalse(viewModel.state.value.isEmptyDay)

            viewModel.onEvent(EventsEvent.PagesChanged(emptyList(), false, false, false, false, true))

            assertTrue(viewModel.state.value.rangeCovered)
            assertTrue(viewModel.state.value.isEmptyDay)
        }

    @Test
    fun `refresh failure retains cached items and no cache failure shows error`() =
        runTest {
            val viewModel = viewModel()
            viewModel.onEvent(EventsEvent.PagesChanged(listOf(Fixtures.meetup), false, true, false, false, false))
            assertTrue(viewModel.state.value.isOffline)
            assertFalse(viewModel.state.value.isError)
            assertEquals(listOf(Fixtures.meetup), viewModel.state.value.events)

            viewModel.onEvent(EventsEvent.PagesChanged(emptyList(), false, true, false, false, false))
            assertTrue(viewModel.state.value.isError)
            assertFalse(viewModel.state.value.isEmptyDay)
        }

    @Test
    fun `page failure does not claim an empty selected day and a later successful page recovers`() =
        runTest {
            val viewModel = viewModel()
            viewModel.onEvent(EventsEvent.PagesChanged(emptyList(), false, false, false, true, false))

            assertFalse(viewModel.state.value.isEmptyDay)
            assertTrue(viewModel.state.value.isError)

            viewModel.onEvent(EventsEvent.PagesChanged(listOf(Fixtures.meetup), false, false, false, false, true))

            assertFalse(viewModel.state.value.isError)
            assertTrue(viewModel.state.value.rangeCovered)
        }

    @Test
    fun `workshop marker appears only when repository emits workshop session`() =
        runTest {
            val workshop = Fixtures.openingTalk.copy(format = SessionFormat.Workshop)
            val repository = FakeEventRepository(events = listOf(Fixtures.meetup), sessions = listOf(workshop))
            val viewModel = viewModel(repository)
            viewModel.onEvent(EventsEvent.PagesChanged(listOf(Fixtures.meetup), false, false, false, false, true))
            viewModel.onEvent(EventsEvent.SelectDate(Fixtures.meetup.startsAt.toEatDate()))

            runCurrent()

            assertEquals(setOf(Fixtures.meetup.id), viewModel.state.value.workshopEventIds)
            assertTrue(viewModel.state.value.sessionsReady)
        }

    @Test
    fun `event without workshop sessions keeps only the meetup marker`() =
        runTest {
            val repository = FakeEventRepository(events = listOf(Fixtures.meetup), sessions = emptyList())
            val viewModel = viewModel(repository)
            viewModel.onEvent(EventsEvent.PagesChanged(listOf(Fixtures.meetup), false, false, false, false, true))
            viewModel.onEvent(EventsEvent.SelectDate(Fixtures.meetup.startsAt.toEatDate()))

            runCurrent()

            assertTrue(
                viewModel.state.value.workshopEventIds
                    .isEmpty(),
            )
            assertTrue(viewModel.state.value.sessionsReady)
            assertEquals(listOf(Fixtures.meetup), viewModel.state.value.events)
        }

    private fun viewModel(repository: FakeEventRepository = FakeEventRepository()): EventsViewModel {
        val session = FakeSession()
        return EventsViewModel(
            eventsRepository = repository,
            rsvpRepository = FakeRsvpRepository(session),
            chapters = FakeChapterRepository(session),
            clock = FixedClock,
        )
    }
}

private object FixedClock : Clock {
    override fun now(): Instant = Instant.parse("2027-01-24T08:00:00Z")
}
