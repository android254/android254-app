package ke.kotlinke.android254.feature.events.impl.list.viewmodel

import ke.kotlinke.android254.core.domain.attendance.Rsvp
import ke.kotlinke.android254.core.domain.attendance.RsvpStatus
import ke.kotlinke.android254.core.domain.auth.models.AuthDomain
import ke.kotlinke.android254.core.domain.events.Event
import ke.kotlinke.android254.core.domain.events.EventLocation
import ke.kotlinke.android254.core.domain.events.EventStatus
import ke.kotlinke.android254.core.domain.events.Session
import ke.kotlinke.android254.core.domain.events.SessionFormat
import ke.kotlinke.android254.core.domain.ids.ChapterId
import ke.kotlinke.android254.core.domain.ids.EventId
import ke.kotlinke.android254.core.domain.people.Chapter
import ke.kotlinke.android254.core.domain.people.Member
import ke.kotlinke.android254.core.domain.ratings.RatingRepository
import ke.kotlinke.android254.core.domain.ratings.models.MeetupRatingDomain
import ke.kotlinke.android254.core.domain.ratings.models.RatingFormDomain
import ke.kotlinke.android254.core.domain.ratings.models.prompt
import ke.kotlinke.android254.core.domain.repository.ChapterRepository
import ke.kotlinke.android254.core.domain.repository.EventRepository
import ke.kotlinke.android254.core.domain.repository.MemberRepository
import ke.kotlinke.android254.core.domain.result.DomainError
import ke.kotlinke.android254.core.domain.result.DomainResult
import ke.kotlinke.android254.core.domain.time.toEatDate
import ke.kotlinke.android254.core.testing.conditions.EventDayScenario
import ke.kotlinke.android254.core.testing.conditions.FakeConditions
import ke.kotlinke.android254.core.testing.conditions.FakeConditionsState
import ke.kotlinke.android254.core.testing.fakes.FakeChapterRepository
import ke.kotlinke.android254.core.testing.fakes.FakeEventRepository
import ke.kotlinke.android254.core.testing.fakes.FakeMemberRepository
import ke.kotlinke.android254.core.testing.fakes.FakeRatingRepository
import ke.kotlinke.android254.core.testing.fakes.FakeRsvpRepository
import ke.kotlinke.android254.core.testing.fixtures.Fixtures
import ke.kotlinke.android254.core.testing.session.FakeSession
import ke.kotlinke.android254.feature.events.impl.calendar.EventsCalendarMode
import ke.kotlinke.android254.feature.events.impl.calendar.EventsTimeFilter
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlinx.datetime.LocalDate
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Clock
import kotlin.time.Duration.Companion.seconds
import kotlin.time.Instant

class EventsViewModelTest {
    private val homeChapter = checkNotNull(Fixtures.me.homeChapter)
    private val otherChapter = Fixtures.chapters.first { it.id != homeChapter.id }
    private val januaryEvent = Fixtures.meetup.copy(chapterId = homeChapter.id)
    private val marchEvent =
        Fixtures.meetup.copy(
            id = EventId("event-home-2027-03"),
            chapterId = homeChapter.id,
            startsAt = Instant.parse("2027-03-10T06:00:00Z"),
            endsAt = Instant.parse("2027-03-10T09:00:00Z"),
            doorsOpenAt = Instant.parse("2027-03-10T05:30:00Z"),
        )
    private val otherChapterEvent =
        Fixtures.openEvent.copy(
            id = EventId("event-other-2027-03"),
            chapterId = otherChapter.id,
            startsAt = Instant.parse("2027-03-11T06:00:00Z"),
            endsAt = Instant.parse("2027-03-11T09:00:00Z"),
            doorsOpenAt = Instant.parse("2027-03-11T05:30:00Z"),
        )
    private val laterJanuaryEvent =
        Fixtures.meetup.copy(
            id = EventId("event-home-2027-01-27"),
            chapterId = homeChapter.id,
            startsAt = Instant.parse("2027-01-27T06:00:00Z"),
            endsAt = Instant.parse("2027-01-27T09:00:00Z"),
            doorsOpenAt = Instant.parse("2027-01-27T05:30:00Z"),
        )
    private val todayEvent =
        Fixtures.meetup.copy(
            id = EventId("event-home-2027-01-24"),
            chapterId = homeChapter.id,
            startsAt = Instant.parse("2027-01-24T06:00:00Z"),
            endsAt = Instant.parse("2027-01-24T09:00:00Z"),
            doorsOpenAt = Instant.parse("2027-01-24T05:30:00Z"),
        )
    private val fourDaysOutEvent =
        laterJanuaryEvent.copy(
            id = EventId("event-home-2027-01-28"),
            startsAt = Instant.parse("2027-01-28T06:00:00Z"),
            endsAt = Instant.parse("2027-01-28T09:00:00Z"),
            doorsOpenAt = Instant.parse("2027-01-28T05:30:00Z"),
        )
    private val otherChapterFebruaryEvent =
        Fixtures.openEvent.copy(
            id = EventId("event-other-2027-02"),
            chapterId = otherChapter.id,
            startsAt = Instant.parse("2027-02-02T06:00:00Z"),
            endsAt = Instant.parse("2027-02-02T09:00:00Z"),
            doorsOpenAt = Instant.parse("2027-02-02T05:30:00Z"),
        )
    private val outsideWindowEvent =
        Fixtures.pastEvent.copy(
            chapterId = homeChapter.id,
            startsAt = Instant.parse("2026-11-21T06:00:00Z"),
            endsAt = Instant.parse("2026-11-21T09:00:00Z"),
            doorsOpenAt = Instant.parse("2026-11-21T05:30:00Z"),
        )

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
            assertEquals(homeChapter, viewModel.state.value.homeChapter)
        }

    @Test
    fun `date navigation preserves mode and selected date through month boundaries`() =
        runTest {
            val viewModel = viewModel()
            viewModel.onEvent(EventsEvent.SelectDate(LocalDate(2027, 1, 31)))
            viewModel.onEvent(EventsEvent.SetCalendarMode(EventsCalendarMode.Month))
            viewModel.onEvent(EventsEvent.Next)

            assertEquals(LocalDate(2027, 2, 28), viewModel.state.value.selectedDate)
            assertEquals(EventsCalendarMode.Month, viewModel.state.value.calendarMode)
            assertEquals(EventsTimeFilter.Upcoming, viewModel.state.value.timeFilter)
        }

    @Test
    fun `shows loading while the first refresh runs and the window is empty, then the events`() =
        runTest {
            val conditions = FakeConditions(FakeConditionsState(latency = 1.seconds))
            val viewModel = viewModel(FakeEventRepository(events = listOf(januaryEvent), sessions = emptyList(), conditions = conditions))

            runCurrent()
            assertTrue(viewModel.state.value.isLoading)
            assertFalse(viewModel.state.value.isError)

            advanceUntilIdle()
            assertFalse(viewModel.state.value.isLoading)
            assertFalse(viewModel.state.value.isError)
            assertEquals(listOf(januaryEvent), viewModel.state.value.windowEvents)
        }

    @Test
    fun `moving to March shows March events`() =
        runTest {
            val viewModel = viewModel(FakeEventRepository(events = listOf(januaryEvent, marchEvent), sessions = emptyList()))
            runCurrent()
            assertEquals(listOf(januaryEvent), viewModel.state.value.windowEvents)

            viewModel.onEvent(EventsEvent.SelectDate(LocalDate(2027, 3, 10)))
            runCurrent()

            assertEquals(listOf(marchEvent), viewModel.state.value.windowEvents)
            assertEquals(listOf(marchEvent), viewModel.state.value.selectedEvents)
        }

    @Test
    fun `a failed refresh with cached window events shows the offline note`() =
        runTest {
            val conditions = FakeConditions(FakeConditionsState(offline = true))
            val viewModel = viewModel(FakeEventRepository(events = listOf(januaryEvent), sessions = emptyList(), conditions = conditions))

            runCurrent()

            assertTrue(viewModel.state.value.isStale)
            assertTrue(viewModel.state.value.offline)
            assertFalse(viewModel.state.value.isError)
            assertFalse(viewModel.state.value.isLoading)
            assertEquals(listOf(januaryEvent), viewModel.state.value.windowEvents)
        }

    @Test
    fun `a failed refresh with no cached window events shows the error`() =
        runTest {
            val conditions = FakeConditions(FakeConditionsState(offline = true))
            val viewModel = viewModel(FakeEventRepository(events = emptyList(), sessions = emptyList(), conditions = conditions))

            runCurrent()

            assertTrue(viewModel.state.value.isError)
            assertTrue(viewModel.state.value.offline)
            assertFalse(viewModel.state.value.isStale)
            assertFalse(viewModel.state.value.isEmptyDay)
        }

    @Test
    fun `a refresh the server refuses is not blamed on the connection`() =
        runTest {
            val conditions = FakeConditions(FakeConditionsState(writeFailure = DomainError.Unknown(null)))
            val withoutCache = viewModel(FakeEventRepository(events = emptyList(), sessions = emptyList(), conditions = conditions))
            val withCache = viewModel(FakeEventRepository(events = listOf(januaryEvent), sessions = emptyList(), conditions = conditions))

            runCurrent()

            assertTrue(withoutCache.state.value.isError)
            assertFalse(withoutCache.state.value.offline)
            assertTrue(withCache.state.value.isStale)
            assertFalse(withCache.state.value.offline)
        }

    @Test
    fun `retry after a failed refresh clears the failure`() =
        runTest {
            val conditions = FakeConditions(FakeConditionsState(offline = true))
            val viewModel = viewModel(FakeEventRepository(events = emptyList(), sessions = emptyList(), conditions = conditions))
            runCurrent()
            assertTrue(viewModel.state.value.isError)

            conditions.set(FakeConditionsState())
            viewModel.onEvent(EventsEvent.Retry)
            runCurrent()

            assertFalse(viewModel.state.value.isError)
            assertFalse(viewModel.state.value.isLoading)
            assertTrue(viewModel.state.value.isEmptyDay)
        }

    @Test
    fun `offline with window events and none on the selected day is an empty day`() =
        runTest {
            val conditions = FakeConditions(FakeConditionsState(offline = true))
            val viewModel = viewModel(FakeEventRepository(events = listOf(laterJanuaryEvent), sessions = emptyList(), conditions = conditions))

            runCurrent()
            viewModel.onEvent(EventsEvent.SelectDate(LocalDate(2027, 1, 24)))

            assertTrue(viewModel.state.value.isStale)
            assertTrue(viewModel.state.value.isEmptyDay)
            assertEquals(LocalDate(2027, 1, 27), viewModel.state.value.nextEventDate)
        }

    @Test
    fun `selecting the next event date from an offline empty day shows that day's events`() =
        runTest {
            val conditions = FakeConditions(FakeConditionsState(offline = true))
            val viewModel = viewModel(FakeEventRepository(events = listOf(laterJanuaryEvent), sessions = emptyList(), conditions = conditions))
            runCurrent()
            viewModel.onEvent(EventsEvent.SelectDate(LocalDate(2027, 1, 24)))

            viewModel.onEvent(EventsEvent.SelectDate(viewModel.state.value.nextEventDate!!))
            runCurrent()

            assertEquals(listOf(laterJanuaryEvent), viewModel.state.value.selectedEvents)
            assertFalse(viewModel.state.value.isEmptyDay)
        }

    @Test
    fun `a guest sees Nairobi's events`() =
        runTest {
            val viewModel = viewModel(session = FakeSession(AuthDomain.Guest))

            runCurrent()

            assertFalse(viewModel.state.value.isError)
            assertEquals(Fixtures.nairobi, viewModel.state.value.homeChapter)
            assertEquals(listOf(januaryEvent), viewModel.state.value.windowEvents)
        }

    @Test
    fun `a home chapter that fails to load shows the error`() =
        runTest {
            val conditions = FakeConditions(FakeConditionsState(readFailure = DomainError.Network))
            val viewModel = viewModel(chapterConditions = conditions)

            runCurrent()

            assertTrue(viewModel.state.value.isError)
            assertTrue(
                viewModel.state.value.windowEvents
                    .isEmpty(),
            )
        }

    @Test
    fun `trying again after the home chapter fails loads it and its events`() =
        runTest {
            val chapters = FlakyChapterRepository()
            val viewModel = viewModel(chapterRepository = chapters)
            runCurrent()
            assertTrue(viewModel.state.value.isError)

            viewModel.onEvent(EventsEvent.Retry)
            runCurrent()
            assertTrue(viewModel.state.value.isError)
            assertFalse(viewModel.state.value.isLoading)

            chapters.online = true
            viewModel.onEvent(EventsEvent.Retry)
            runCurrent()
            assertFalse(viewModel.state.value.isError)
            assertEquals(listOf(januaryEvent), viewModel.state.value.windowEvents)
        }

    private class FlakyChapterRepository(
        private val chapters: ChapterRepository = FakeChapterRepository(FakeSession()),
    ) : ChapterRepository by chapters {
        var online = false

        override fun observeHomeChapter(): Flow<DomainResult<Chapter>> =
            flow {
                if (online) {
                    emitAll(chapters.observeHomeChapter())
                } else {
                    emit(DomainResult.Failure(DomainError.Network))
                }
            }

        override fun observeChapters(): Flow<List<Chapter>> =
            flow {
                if (online) {
                    emitAll(chapters.observeChapters())
                } else {
                    emit(emptyList())
                }
            }
    }

    @Test
    fun `rsvp and workshop marks appear for an in-window event`() =
        runTest {
            val workshop = Fixtures.openingTalk.copy(eventId = januaryEvent.id, format = SessionFormat.Workshop)
            val viewModel = viewModel(FakeEventRepository(events = listOf(januaryEvent), sessions = listOf(workshop)), rsvps = mapOf(januaryEvent.id to going(januaryEvent)))

            runCurrent()

            assertEquals(setOf(januaryEvent.id), viewModel.state.value.rsvpedEventIds)
            assertEquals(setOf(januaryEvent.id), viewModel.state.value.workshopEventIds)
        }

    @Test
    fun `an event without a workshop session has no workshop mark`() =
        runTest {
            val talk: Session = Fixtures.openingTalk.copy(eventId = januaryEvent.id, format = SessionFormat.Talk)
            val viewModel = viewModel(FakeEventRepository(events = listOf(januaryEvent), sessions = listOf(talk)))

            runCurrent()

            assertTrue(
                viewModel.state.value.workshopEventIds
                    .isEmpty(),
            )
        }

    @Test
    fun `an rsvp to an event outside the window does not appear`() =
        runTest {
            val viewModel =
                viewModel(
                    FakeEventRepository(events = listOf(januaryEvent, outsideWindowEvent), sessions = emptyList()),
                    rsvps = mapOf(outsideWindowEvent.id to going(outsideWindowEvent)),
                )

            runCurrent()

            assertEquals(listOf(januaryEvent), viewModel.state.value.windowEvents)
            assertTrue(
                viewModel.state.value.rsvpedEventIds
                    .isEmpty(),
            )
        }

    @Test
    fun `changing the home chapter replaces the events`() =
        runTest {
            val session = FakeSession()
            val chapterRepository = FakeChapterRepository(session)
            val viewModel =
                viewModel(
                    FakeEventRepository(events = listOf(marchEvent, otherChapterEvent), sessions = emptyList()),
                    session = session,
                    chapterRepository = chapterRepository,
                )
            viewModel.onEvent(EventsEvent.SelectDate(LocalDate(2027, 3, 10)))
            runCurrent()
            assertEquals(listOf(marchEvent), viewModel.state.value.windowEvents)

            chapterRepository.setHomeChapter(otherChapter.id)
            runCurrent()

            assertEquals(otherChapter, viewModel.state.value.homeChapter)
            assertEquals(listOf(otherChapterEvent), viewModel.state.value.windowEvents)
        }

    @Test
    fun `an event today keeps the selected date on today`() =
        runTest {
            val viewModel = viewModel(FakeEventRepository(events = listOf(todayEvent, laterJanuaryEvent), sessions = emptyList()))

            runCurrent()

            assertEquals(LocalDate(2027, 1, 24), viewModel.state.value.selectedDate)
        }

    @Test
    fun `with no event today and one four days out the selected date moves to that day`() =
        runTest {
            val viewModel = viewModel(FakeEventRepository(events = listOf(fourDaysOutEvent), sessions = emptyList()))

            runCurrent()

            assertEquals(LocalDate(2027, 1, 28), viewModel.state.value.selectedDate)
        }

    @Test
    fun `a cancelled next event is skipped and the selected date moves to the next scheduled event`() =
        runTest {
            val cancelledSoon = fourDaysOutEvent.copy(id = EventId("event-home-cancelled"), status = EventStatus.Cancelled)
            val viewModel = viewModel(FakeEventRepository(events = listOf(cancelledSoon, laterJanuaryEvent.copy(startsAt = Instant.parse("2027-01-30T06:00:00Z"), endsAt = Instant.parse("2027-01-30T09:00:00Z"))), sessions = emptyList()))

            runCurrent()

            assertEquals(LocalDate(2027, 1, 30), viewModel.state.value.selectedDate)
        }

    @Test
    fun `with no upcoming event the selected date stays on today and shows the empty day`() =
        runTest {
            val viewModel = viewModel(FakeEventRepository(events = listOf(januaryEvent), sessions = emptyList()))

            runCurrent()

            assertEquals(LocalDate(2027, 1, 24), viewModel.state.value.selectedDate)
            assertTrue(viewModel.state.value.isEmptyDay)
        }

    @Test
    fun `a date chosen by the user is kept when a later window emission arrives`() =
        runTest {
            val repository = FakeEventRepository(events = listOf(laterJanuaryEvent), sessions = emptyList())
            val viewModel = viewModel(repository)
            runCurrent()
            viewModel.onEvent(EventsEvent.SelectDate(LocalDate(2027, 1, 25)))

            repository.addEvent(todayEvent)
            runCurrent()

            assertEquals(LocalDate(2027, 1, 25), viewModel.state.value.selectedDate)
        }

    @Test
    fun `a cached past-only window waits for the refresh and then picks the upcoming event`() =
        runTest {
            val conditions = FakeConditions(FakeConditionsState(latency = 1.seconds))
            val repository = FakeEventRepository(events = listOf(januaryEvent), sessions = emptyList(), conditions = conditions)
            val viewModel = viewModel(repository)
            runCurrent()

            conditions.set(FakeConditionsState())
            runCurrent()
            assertFalse(viewModel.state.value.dateChosen)

            repository.addEvent(fourDaysOutEvent)
            runCurrent()

            assertEquals(LocalDate(2027, 1, 28), viewModel.state.value.selectedDate)
        }

    @Test
    fun `a cached window with only a cancelled event waits for the refresh and then picks the scheduled event`() =
        runTest {
            val cancelledSoon = laterJanuaryEvent.copy(id = EventId("event-home-cancelled"), status = EventStatus.Cancelled)
            val conditions = FakeConditions(FakeConditionsState(latency = 1.seconds))
            val repository = FakeEventRepository(events = listOf(cancelledSoon), sessions = emptyList(), conditions = conditions)
            val viewModel = viewModel(repository)
            runCurrent()

            conditions.set(FakeConditionsState())
            runCurrent()
            assertFalse(viewModel.state.value.dateChosen)

            repository.addEvent(fourDaysOutEvent)
            runCurrent()

            assertEquals(LocalDate(2027, 1, 28), viewModel.state.value.selectedDate)
        }

    @Test
    fun `a cancelled event today keeps the selected date on today`() =
        runTest {
            val viewModel = viewModel(FakeEventRepository(events = listOf(todayEvent.copy(status = EventStatus.Cancelled), laterJanuaryEvent), sessions = emptyList()))

            runCurrent()

            assertEquals(LocalDate(2027, 1, 24), viewModel.state.value.selectedDate)
        }

    @Test
    fun `a home chapter change picks the date of that chapter's next event`() =
        runTest {
            val session = FakeSession()
            val chapterRepository = FakeChapterRepository(session)
            val viewModel =
                viewModel(
                    FakeEventRepository(events = listOf(laterJanuaryEvent, otherChapterFebruaryEvent), sessions = emptyList()),
                    session = session,
                    chapterRepository = chapterRepository,
                )
            runCurrent()
            assertEquals(LocalDate(2027, 1, 27), viewModel.state.value.selectedDate)

            chapterRepository.setHomeChapter(otherChapter.id)
            runCurrent()

            assertEquals(LocalDate(2027, 2, 2), viewModel.state.value.selectedDate)
        }

    @Test
    fun `today with two events features the first one and carries the rsvp`() =
        runTest {
            val workshopEvent =
                todayEvent.copy(
                    id = EventId("event-home-2027-01-24-workshop"),
                    startsAt = Instant.parse("2027-01-24T11:30:00Z"),
                    endsAt = Instant.parse("2027-01-24T14:00:00Z"),
                    doorsOpenAt = Instant.parse("2027-01-24T11:00:00Z"),
                )
            val workshop = Fixtures.openingTalk.copy(eventId = workshopEvent.id, format = SessionFormat.Workshop)
            val viewModel =
                viewModel(
                    FakeEventRepository(events = listOf(workshopEvent, todayEvent), sessions = listOf(workshop)),
                    rsvps = mapOf(todayEvent.id to going(todayEvent)),
                )

            runCurrent()

            val featured = viewModel.state.value.featuredEvent
            assertEquals(todayEvent.id, featured?.eventId)
            assertEquals(FeaturedDayEventKind.Meetup, featured?.kind)
            assertEquals(true, featured?.going)
            assertEquals(todayEvent.attendees.remaining, featured?.extraAttendees)
        }

    @Test
    fun `a workshop event today is featured as a workshop`() =
        runTest {
            val workshop = Fixtures.openingTalk.copy(eventId = todayEvent.id, format = SessionFormat.Workshop)
            val viewModel = viewModel(FakeEventRepository(events = listOf(todayEvent), sessions = listOf(workshop)))

            runCurrent()

            assertEquals(
                FeaturedDayEventKind.Workshop,
                viewModel.state.value.featuredEvent
                    ?.kind,
            )
        }

    @Test
    fun `selecting tomorrow has no featured event`() =
        runTest {
            val tomorrowEvent =
                laterJanuaryEvent.copy(
                    id = EventId("event-home-2027-01-25"),
                    startsAt = Instant.parse("2027-01-25T06:00:00Z"),
                    endsAt = Instant.parse("2027-01-25T09:00:00Z"),
                    doorsOpenAt = Instant.parse("2027-01-25T05:30:00Z"),
                )
            val viewModel = viewModel(FakeEventRepository(events = listOf(todayEvent, tomorrowEvent), sessions = emptyList()))
            runCurrent()

            viewModel.onEvent(EventsEvent.SelectDate(LocalDate(2027, 1, 25)))

            assertNull(viewModel.state.value.featuredEvent)
        }

    @Test
    fun `today under the past filter has no featured event`() =
        runTest {
            val pastToday =
                todayEvent.copy(
                    id = EventId("event-home-2027-01-24-past"),
                    startsAt = Instant.parse("2027-01-24T02:00:00Z"),
                    endsAt = Instant.parse("2027-01-24T04:00:00Z"),
                    doorsOpenAt = Instant.parse("2027-01-24T01:30:00Z"),
                )
            val viewModel = viewModel(FakeEventRepository(events = listOf(pastToday), sessions = emptyList()))
            runCurrent()

            viewModel.onEvent(EventsEvent.SetTimeFilter(EventsTimeFilter.Past))

            assertEquals(listOf(pastToday), viewModel.state.value.selectedEvents)
            assertNull(viewModel.state.value.featuredEvent)
        }

    @Test
    fun `an online event today is featured as online`() =
        runTest {
            val onlineToday = todayEvent.copy(location = EventLocation.Online("https://example.org"))
            val viewModel = viewModel(FakeEventRepository(events = listOf(onlineToday), sessions = emptyList()))

            runCurrent()

            assertEquals(
                true,
                viewModel.state.value.featuredEvent
                    ?.isOnline,
            )
        }

    @Test
    fun `show ticket emits OpenTicket with the event's id`() =
        runTest {
            val viewModel = viewModel()
            val effects = mutableListOf<EventsEffect>()
            backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.effects.flow.toList(effects) }
            runCurrent()

            viewModel.onEvent(EventsEvent.ShowTicketClicked(januaryEvent.id))
            runCurrent()

            assertEquals(listOf<EventsEffect>(EventsEffect.OpenTicket(januaryEvent.id)), effects)
        }

    private fun going(event: Event) = Rsvp(eventId = event.id, status = RsvpStatus.Going, updatedAt = FixedClock.now())

    private fun featuredAt(
        time: String,
        organiser: Boolean,
    ): EventsViewModel =
        viewModel(
            repository = FakeEventRepository(events = listOf(todayEvent), sessions = emptyList()),
            organiser = organiser,
            now = Instant.parse(time),
        ).also { it.onEvent(EventsEvent.SelectDate(LocalDate(2027, 1, 24))) }

    @Test
    fun `an organiser's card opens the scanner before doors and while open`() =
        runTest {
            listOf("2027-01-24T04:00:00Z", "2027-01-24T07:00:00Z").forEach { time ->
                val viewModel = featuredAt(time, organiser = true)
                runCurrent()

                assertEquals(
                    true,
                    viewModel.state.value.featuredEvent
                        ?.organising,
                )
                assertEquals(
                    true,
                    viewModel.state.value.featuredEvent
                        ?.opensScanner,
                )
            }
        }

    @Test
    fun `after the end the event leaves the upcoming list and is listed under past`() =
        runTest {
            val viewModel = featuredAt("2027-01-24T10:00:00Z", organiser = true)
            runCurrent()

            assertEquals(null, viewModel.state.value.featuredEvent)

            viewModel.onEvent(EventsEvent.SetTimeFilter(EventsTimeFilter.Past))

            assertEquals(listOf(todayEvent), viewModel.state.value.selectedEvents)
        }

    @Test
    fun `an organiser's cancelled event is listed but never featured`() =
        runTest {
            val viewModel =
                viewModel(
                    repository = FakeEventRepository(events = listOf(todayEvent.copy(status = EventStatus.Cancelled)), sessions = emptyList()),
                    organiser = true,
                    now = Instant.parse("2027-01-24T07:00:00Z"),
                )
            viewModel.onEvent(EventsEvent.SelectDate(LocalDate(2027, 1, 24)))
            runCurrent()

            assertNull(viewModel.state.value.featuredEvent)
            assertEquals(
                listOf(EventStatus.Cancelled),
                viewModel.state.value.selectedEvents
                    .map { it.status },
            )
        }

    @Test
    fun `a member's card never organises or opens the scanner`() =
        runTest {
            val viewModel = featuredAt("2027-01-24T07:00:00Z", organiser = false)
            runCurrent()

            assertEquals(
                false,
                viewModel.state.value.featuredEvent
                    ?.organising,
            )
            assertEquals(
                false,
                viewModel.state.value.featuredEvent
                    ?.opensScanner,
            )
        }

    @Test
    fun `before the day there is no featured card for either role`() =
        runTest {
            listOf(true, false).forEach { organiser ->
                val viewModel = featuredAt("2027-01-23T07:00:00Z", organiser = organiser)
                runCurrent()

                assertNull(viewModel.state.value.featuredEvent)
                assertEquals(organiser, viewModel.state.value.isOrganiser)
            }
        }

    @Test
    fun `the scanner button opens check in`() =
        runTest {
            val viewModel = featuredAt("2027-01-24T07:00:00Z", organiser = true)
            runCurrent()
            val effects = mutableListOf<EventsEffect>()
            backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.effects.flow.toList(effects) }

            viewModel.onEvent(EventsEvent.OpenScannerClicked(todayEvent.id))
            runCurrent()

            assertEquals(listOf<EventsEffect>(EventsEffect.OpenCheckIn(todayEvent.id)), effects)
        }

    @Test
    fun `an unknown role shows no ticket or scanner until it is known`() =
        runTest {
            val members = SwitchableMemberRepository(FakeMemberRepository(FakeSession()))
            val viewModel =
                EventsViewModel(
                    eventsRepository = FakeEventRepository(events = listOf(todayEvent), sessions = emptyList()),
                    rsvpRepository = FakeRsvpRepository(FakeSession(), rsvps = mapOf(todayEvent.id to going(todayEvent))),
                    chapters = FakeChapterRepository(FakeSession()),
                    memberRepository = members,
                    ratingRepository = FakeRatingRepository(),
                    clock = FixedClock,
                )
            val effects = mutableListOf<EventsEffect>()
            backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.effects.flow.toList(effects) }
            viewModel.onEvent(EventsEvent.SelectDate(LocalDate(2027, 1, 24)))
            runCurrent()

            viewModel.onEvent(EventsEvent.ShowTicketClicked(todayEvent.id))
            viewModel.onEvent(EventsEvent.OpenScannerClicked(todayEvent.id))
            runCurrent()

            val unknown = assertNotNull(viewModel.state.value.featuredEvent)
            assertFalse(unknown.roleKnown)
            assertFalse(unknown.going)
            assertFalse(unknown.opensScanner)
            assertEquals(emptyList<EventsEffect>(), effects)

            members.me.value = DomainResult.Success(Fixtures.me.copy(isOrganiser = true))
            runCurrent()
            members.me.value = DomainResult.Failure(DomainError.Network)
            runCurrent()

            val known = assertNotNull(viewModel.state.value.featuredEvent)
            assertTrue(known.organising)
            assertTrue(known.opensScanner)
        }

    @Test
    fun `an unauthorised read shows the member view`() =
        runTest {
            val members = SwitchableMemberRepository(FakeMemberRepository(FakeSession()))
            members.me.value = DomainResult.Success(Fixtures.me.copy(isOrganiser = true))
            val viewModel = viewModel(members = members)
            runCurrent()
            assertTrue(viewModel.state.value.isOrganiser)

            members.me.value = DomainResult.Failure(DomainError.Unauthorized)
            runCurrent()

            assertFalse(viewModel.state.value.isOrganiser)
            assertTrue(viewModel.state.value.roleKnown)
        }

    private class PublishedLaterRepository(
        private val delegate: FakeEventRepository,
    ) : EventRepository by delegate {
        var published: Event? = null

        override suspend fun refresh(chapterId: ChapterId): DomainResult<Unit> {
            published?.let(delegate::addEvent)
            published = null
            return delegate.refresh(chapterId)
        }
    }

    @Test
    fun `coming back shows a meetup published for today meanwhile`() =
        runTest {
            val repository = PublishedLaterRepository(FakeEventRepository(events = listOf(fourDaysOutEvent), sessions = emptyList()))
            val viewModel = viewModel(repository)
            runCurrent()
            assertEquals(LocalDate(2027, 1, 28), viewModel.state.value.selectedDate)

            repository.published = todayEvent
            viewModel.onEvent(EventsEvent.Resumed)
            runCurrent()

            assertEquals(LocalDate(2027, 1, 24), viewModel.state.value.selectedDate)
            assertTrue(
                viewModel.state.value.windowEvents
                    .any { it.id == todayEvent.id },
            )
        }

    @Test
    fun `coming back keeps the date the member chose`() =
        runTest {
            val repository = PublishedLaterRepository(FakeEventRepository(events = listOf(fourDaysOutEvent), sessions = emptyList()))
            val viewModel = viewModel(repository)
            runCurrent()
            viewModel.onEvent(EventsEvent.SelectDate(LocalDate(2027, 1, 28)))

            repository.published = todayEvent
            viewModel.onEvent(EventsEvent.Resumed)
            runCurrent()

            assertEquals(LocalDate(2027, 1, 28), viewModel.state.value.selectedDate)
            assertTrue(
                viewModel.state.value.windowEvents
                    .any { it.id == todayEvent.id },
            )
        }

    @Test
    fun `coming back offline keeps the list and shows no error`() =
        runTest {
            val conditions = FakeConditions()
            val viewModel = viewModel(FakeEventRepository(events = listOf(fourDaysOutEvent), sessions = emptyList(), conditions = conditions))
            runCurrent()

            conditions.set(FakeConditionsState(offline = true))
            viewModel.onEvent(EventsEvent.Resumed)
            runCurrent()

            assertFalse(viewModel.state.value.refreshFailed)
            assertFalse(viewModel.state.value.refreshing)
        }

    @Test
    fun `resuming as a guest does not read the profile again`() =
        runTest {
            val members = CountingMemberRepository(FakeMemberRepository(FakeSession(AuthDomain.Guest)))
            val viewModel = viewModel(members = members)
            runCurrent()

            viewModel.onEvent(EventsEvent.Resumed)
            runCurrent()

            assertEquals(1, members.reads)
        }

    @Test
    fun `resuming after the end moves the card to the ended state and blocks the scanner`() =
        runTest {
            var now = Instant.parse("2027-01-24T07:00:00Z")
            val viewModel =
                EventsViewModel(
                    eventsRepository = FakeEventRepository(events = listOf(todayEvent), sessions = emptyList()),
                    rsvpRepository = FakeRsvpRepository(FakeSession()),
                    chapters = FakeChapterRepository(FakeSession()),
                    memberRepository = FakeMemberRepository(FakeSession(), members = listOf(Fixtures.me.copy(isOrganiser = true))),
                    ratingRepository = FakeRatingRepository(),
                    clock =
                        object : Clock {
                            override fun now(): Instant = now
                        },
                )
            val effects = mutableListOf<EventsEffect>()
            backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.effects.flow.toList(effects) }
            runCurrent()
            assertTrue(assertNotNull(viewModel.state.value.featuredEvent).opensScanner)

            now = todayEvent.endsAt + 1.seconds
            viewModel.onEvent(EventsEvent.OpenScannerClicked(todayEvent.id))
            viewModel.onEvent(EventsEvent.Resumed)
            runCurrent()

            assertNull(viewModel.state.value.featuredEvent)
            assertEquals(emptyList<EventsEffect>(), effects)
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

    @Test
    fun `a meetup waiting to be rated is shown and opens the form, even after Skip`() =
        runTest {
            val ratings = FakeRatingRepository(conditions = FakeConditions(FakeConditionsState(eventDay = EventDayScenario.CheckInClosed)))
            ratings.skip(ratings.ratings.eventId)
            val viewModel = viewModel(ratings = ratings)

            viewModel.onEvent(EventsEvent.Resumed)
            assertEquals(ratings.ratings.prompt(), viewModel.state.value.ratePrompt)

            viewModel.onEvent(EventsEvent.RateClicked)
            assertEquals(EventsEffect.OpenRating(ratings.ratings.eventId), viewModel.effects.flow.first())

            ratings.save(ratings.ratings.eventId, RatingFormDomain(MeetupRatingDomain(stars = 5)))
            viewModel.onEvent(EventsEvent.Resumed)
            assertEquals(null, viewModel.state.value.ratePrompt)
        }

    private fun viewModel(
        repository: EventRepository = FakeEventRepository(events = listOf(januaryEvent), sessions = emptyList()),
        rsvps: Map<EventId, Rsvp> = emptyMap(),
        session: FakeSession = FakeSession(),
        chapterConditions: FakeConditions = FakeConditions(),
        chapterRepository: ChapterRepository = FakeChapterRepository(session, conditions = chapterConditions),
        organiser: Boolean = false,
        now: Instant? = null,
        members: MemberRepository = FakeMemberRepository(session, members = listOf(Fixtures.me.copy(isOrganiser = organiser))),
        ratings: RatingRepository = FakeRatingRepository(),
    ): EventsViewModel =
        EventsViewModel(
            eventsRepository = repository,
            rsvpRepository = FakeRsvpRepository(session, rsvps = rsvps),
            chapters = chapterRepository,
            memberRepository = members,
            ratingRepository = ratings,
            clock =
                now?.let {
                    object : Clock {
                        override fun now(): Instant = it
                    }
                } ?: FixedClock,
        )
}

private object FixedClock : Clock {
    override fun now(): Instant = Instant.parse("2027-01-24T08:00:00Z")
}
