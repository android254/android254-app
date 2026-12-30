package ke.kotlinke.android254.feature.home.impl.home.viewmodel

import ke.kotlinke.android254.core.domain.attendance.CheckInSummary
import ke.kotlinke.android254.core.domain.attendance.Rsvp
import ke.kotlinke.android254.core.domain.attendance.RsvpStatus
import ke.kotlinke.android254.core.domain.attendance.Ticket
import ke.kotlinke.android254.core.domain.auth.models.AuthDomain
import ke.kotlinke.android254.core.domain.events.Event
import ke.kotlinke.android254.core.domain.events.EventUpdateRepository
import ke.kotlinke.android254.core.domain.events.Session
import ke.kotlinke.android254.core.domain.ids.ChapterId
import ke.kotlinke.android254.core.domain.ids.EventId
import ke.kotlinke.android254.core.domain.people.Chapter
import ke.kotlinke.android254.core.domain.people.ChapterKind
import ke.kotlinke.android254.core.domain.people.Member
import ke.kotlinke.android254.core.domain.people.firstName
import ke.kotlinke.android254.core.domain.ratings.RatingRepository
import ke.kotlinke.android254.core.domain.ratings.models.prompt
import ke.kotlinke.android254.core.domain.repository.CheckInRepository
import ke.kotlinke.android254.core.domain.repository.EventRepository
import ke.kotlinke.android254.core.domain.repository.JobFilters
import ke.kotlinke.android254.core.domain.repository.MemberRepository
import ke.kotlinke.android254.core.domain.repository.RsvpRepository
import ke.kotlinke.android254.core.domain.result.DomainError
import ke.kotlinke.android254.core.domain.result.DomainResult
import ke.kotlinke.android254.core.domain.rules.CheckInPhase
import ke.kotlinke.android254.core.domain.time.Eat
import ke.kotlinke.android254.core.navigation.TopLevelDestination
import ke.kotlinke.android254.core.testing.conditions.EventDayScenario
import ke.kotlinke.android254.core.testing.conditions.FakeConditions
import ke.kotlinke.android254.core.testing.conditions.FakeConditionsState
import ke.kotlinke.android254.core.testing.connectivity.FakeConnectivityMonitor
import ke.kotlinke.android254.core.testing.fakes.FakeChapterRepository
import ke.kotlinke.android254.core.testing.fakes.FakeCheckInRepository
import ke.kotlinke.android254.core.testing.fakes.FakeClipboardService
import ke.kotlinke.android254.core.testing.fakes.FakeEventRepository
import ke.kotlinke.android254.core.testing.fakes.FakeEventUpdateRepository
import ke.kotlinke.android254.core.testing.fakes.FakeJobRepository
import ke.kotlinke.android254.core.testing.fakes.FakeMemberRepository
import ke.kotlinke.android254.core.testing.fakes.FakeRatingRepository
import ke.kotlinke.android254.core.testing.fakes.FakeRsvpRepository
import ke.kotlinke.android254.core.testing.fakes.FakeTopicRepository
import ke.kotlinke.android254.core.testing.fixtures.Fixtures
import ke.kotlinke.android254.core.testing.session.FakeSession
import ke.kotlinke.android254.feature.checkin.api.CheckInKey
import ke.kotlinke.android254.feature.community.api.CommunityTabOrder
import ke.kotlinke.android254.feature.community.api.OpenCommunityTab
import ke.kotlinke.android254.feature.events.api.EventDetailKey
import ke.kotlinke.android254.feature.events.api.SessionDetailKey
import ke.kotlinke.android254.feature.events.api.TicketKey
import ke.kotlinke.android254.feature.ratings.api.RateMeetupKey
import ke.kotlinke.android254.feature.talks.api.MyTalksKey
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.take
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestCoroutineScheduler
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.atStartOfDayIn
import kotlinx.datetime.toInstant
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Clock
import kotlin.time.Duration.Companion.days
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds
import kotlin.time.Instant

private val MORNING_IN_NAIROBI = Instant.parse("2026-12-01T05:00:00Z")
private val EVENING_IN_NAIROBI = Instant.parse("2026-12-01T15:00:00Z")
private val NEXT_MORNING_IN_NAIROBI = Instant.parse("2026-12-02T05:00:00Z")

@Suppress("LargeClass")
class HomeViewModelTest {
    @BeforeTest
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
    }

    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `the greeting names the member for the time of day`() {
        val state = viewModel().state.value

        assertEquals(HomeGreeting(TimeOfDay.Morning, Fixtures.me.firstName), state.greeting)
    }

    @Test
    fun `a member in their first week is greeted as new`() {
        val twoDaysIn = Fixtures.me.joinedOn.atStartOfDayIn(Eat) + 2.days

        assertTrue(
            viewModel(now = twoDaysIn)
                .state.value.greeting.newMember,
        )
        assertFalse(
            viewModel()
                .state.value.greeting.newMember,
        )
    }

    @Test
    fun `new means joined within the last seven days`() {
        val joined = LocalDate(2026, 12, 1)

        assertTrue(isNewMember(joined, LocalDate(2026, 12, 1)))
        assertTrue(isNewMember(joined, LocalDate(2026, 12, 7)))
        assertFalse(isNewMember(joined, LocalDate(2026, 12, 8)))
    }

    @Test
    fun `the greeting turns to evening after five`() {
        val state = viewModel(now = EVENING_IN_NAIROBI).state.value

        assertEquals(TimeOfDay.Evening, state.greeting.timeOfDay)
    }

    @Test
    fun `a guest is greeted without a name and sees Nairobi`() {
        val state = viewModel(session = FakeSession(AuthDomain.Guest)).state.value

        assertNull(state.greeting.firstName)
        assertEquals(Fixtures.nairobi.name, state.chapterName)
    }

    @Test
    fun `the next meetup is the home chapter's with the member's rsvp`() {
        val state = viewModel().state.value

        assertFalse(state.loading)
        assertFalse(state.failed)
        assertEquals(Fixtures.nairobi.name, state.chapterName)
        assertEquals(Fixtures.meetup.id.value, state.nextMeetup?.eventId)
        assertEquals(RsvpStatus.Going, state.nextMeetup?.rsvp)
        assertEquals(Fixtures.meetup.attendees.remaining, state.nextMeetup?.extraAttendees)
        assertEquals(Fixtures.meetup.sessionCount, state.nextMeetup?.sessionCount)
    }

    @Test
    fun `the opening session is the meetup's earliest session`() {
        val earliest = Fixtures.meetupSessions.filter { it.eventId == Fixtures.meetup.id }.minBy { it.startsAt }

        val state = viewModel().state.value

        assertEquals(earliest.title, state.openingSession?.title)
    }

    @Test
    fun `a chapter with no upcoming meetup shows none`() {
        val state = viewModel(events = emptyList()).state.value

        assertFalse(state.loading)
        assertFalse(state.failed)
        assertNull(state.nextMeetup)
    }

    @Test
    fun `trending topics are the chapter's in order`() {
        val state = viewModel().state.value

        assertEquals(Fixtures.trendingTopics.map { HomeTopic(it.topic.name, it.count) }, state.trendingTopics)
    }

    @Test
    fun `the jobs shortcut shows the open roles count`() =
        runTest {
            val expected = FakeJobRepository(FakeSession()).observeJobCount("", JobFilters()).first()

            val state = viewModel(clock = movingClock(MORNING_IN_NAIROBI)).state.value

            assertEquals(expected, state.openRoles)
        }

    @Test
    fun `a failed read with nothing to show is an error`() {
        val conditions = FakeConditions(FakeConditionsState(readFailure = DomainError.Network))

        val state = viewModel(conditions = conditions).state.value

        assertFalse(state.loading)
        assertTrue(state.failed)
        assertTrue(state.unreachable)
    }

    @Test
    fun `a read the server refuses is not blamed on the connection`() {
        val conditions = FakeConditions(FakeConditionsState(readFailure = DomainError.Unknown(null)))

        val state = viewModel(conditions = conditions).state.value

        assertTrue(state.failed)
        assertFalse(state.unreachable)
    }

    @Test
    fun `try again reloads the feed once reads recover`() {
        val conditions = FakeConditions(FakeConditionsState(readFailure = DomainError.Network))
        val viewModel = viewModel(conditions = conditions)

        conditions.set(FakeConditionsState())
        viewModel.onEvent(HomeEvent.RetryClicked)

        assertFalse(viewModel.state.value.failed)
        assertEquals(
            Fixtures.meetup.id.value,
            viewModel.state.value.nextMeetup
                ?.eventId,
        )
    }

    @Test
    fun `the jobs shortcut opens community on the jobs tab`() =
        runTest {
            val opened = mutableListOf<Int>()
            val viewModel = viewModel(clock = movingClock(MORNING_IN_NAIROBI), openCommunityTab = { opened += it })

            viewModel.onEvent(HomeEvent.JobsClicked)

            assertEquals(listOf(CommunityTabOrder.JOBS), opened)
            assertEquals(HomeEffect.OpenTab(TopLevelDestination.Community), viewModel.effects.flow.first())
        }

    @Test
    fun `the people shortcut opens community on the people tab`() =
        runTest {
            val opened = mutableListOf<Int>()
            val viewModel = viewModel(clock = movingClock(MORNING_IN_NAIROBI), openCommunityTab = { opened += it })

            viewModel.onEvent(HomeEvent.PeopleClicked)

            assertEquals(listOf(CommunityTabOrder.PEOPLE), opened)
            assertEquals(HomeEffect.OpenTab(TopLevelDestination.Community), viewModel.effects.flow.first())
        }

    @Test
    fun `submit a talk opens My talks and the meetup opens events`() =
        runTest {
            val viewModel = viewModel(clock = movingClock(MORNING_IN_NAIROBI))

            viewModel.onEvent(HomeEvent.SubmitTalkClicked)
            viewModel.onEvent(HomeEvent.MeetupClicked)

            assertEquals(
                listOf(HomeEffect.Navigate(MyTalksKey), HomeEffect.OpenTab(TopLevelDestination.Events)),
                viewModel.effects.flow
                    .take(2)
                    .toList(),
            )
        }

    @Test
    fun `the chapter sheet stays closed until the switcher is tapped`() {
        val viewModel = viewModel()

        assertNull(viewModel.state.value.chapterSheet)

        viewModel.onEvent(HomeEvent.ChapterSwitcherClicked)

        assertNotNull(viewModel.state.value.chapterSheet)
    }

    @Test
    fun `the sheet lists city chapters by name with the home chapter selected`() {
        val sheet = openSheet(viewModel())
        val cities = Fixtures.severalChapters.filter { it.kind == ChapterKind.City }.sortedBy { it.name }

        assertEquals(cities.map { it.name }, sheet.homeChapters.map { it.name })
        assertEquals(listOf(Fixtures.nairobi.name), sheet.homeChapters.filter { it.selected }.map { it.name })
        assertEquals(cities.map { it.memberCount }, sheet.homeChapters.map { it.memberCount })
        assertFalse(sheet.single)
    }

    @Test
    fun `each home chapter shows its next meetup, or none`() {
        val sheet = openSheet(viewModel())

        assertEquals(Fixtures.meetup.startsAt, sheet.homeChapters.first { it.id == Fixtures.nairobi.id.value }.nextMeetupAt)
        assertNull(openSheet(viewModel(events = emptyList())).homeChapters.first().nextMeetupAt)
    }

    @Test
    fun `also follow lists every chapter but the home chapter, marking the followed ones`() {
        val sheet = openSheet(viewModel())
        val followed =
            Fixtures.me.followedChapters.items
                .map { it.id.value }
                .toSet()
        val others = Fixtures.severalChapters.filter { it.id != Fixtures.nairobi.id }.sortedBy { it.name }

        assertEquals(others.map { it.id.value }, sheet.followChapters.map { it.id })
        assertEquals(others.map { it.id.value in followed }, sheet.followChapters.map { it.following })
    }

    @Test
    fun `picking a chapter makes it home, and Home moves to it`() {
        val viewModel = viewModel()
        openSheet(viewModel)

        viewModel.onEvent(HomeEvent.HomeChapterPicked(Fixtures.mombasa.id.value))

        val state = viewModel.state.value
        assertEquals(Fixtures.mombasa.name, state.chapterName)
        assertEquals(
            listOf(Fixtures.mombasa.id.value),
            state.chapterSheet
                ?.homeChapters
                ?.filter { it.selected }
                ?.map { it.id },
        )
    }

    @Test
    fun `follow and unfollow flip the button`() {
        val viewModel = viewModel()
        openSheet(viewModel)
        val kampala = Fixtures.kampala.id.value

        viewModel.onEvent(HomeEvent.FollowToggled(kampala))
        assertTrue(followingOf(viewModel, kampala))

        viewModel.onEvent(HomeEvent.FollowToggled(kampala))
        assertFalse(followingOf(viewModel, kampala))
    }

    @Test
    fun `a failed chapter change keeps the choice and shows a toast`() =
        runTest {
            val viewModel = viewModel(session = FakeSession(AuthDomain.Guest), clock = movingClock(MORNING_IN_NAIROBI))
            openSheet(viewModel)

            viewModel.onEvent(HomeEvent.FollowToggled(Fixtures.kampala.id.value))

            assertEquals(HomeEffect.ShowToast(HomeMessage.ChaptersFailed), viewModel.effects.flow.first())
            assertFalse(followingOf(viewModel, Fixtures.kampala.id.value))
        }

    @Test
    fun `one city chapter shows the single variant`() {
        val sheet = openSheet(viewModel(chapters = listOf(Fixtures.nairobi, Fixtures.online)))

        assertTrue(sheet.single)
        assertEquals(listOf(Fixtures.nairobi.name), sheet.homeChapters.map { it.name })
    }

    @Test
    fun `start a chapter opens the new chapter form`() =
        runTest {
            val viewModel = viewModel(clock = movingClock(MORNING_IN_NAIROBI))

            viewModel.onEvent(HomeEvent.StartChapterClicked)

            assertEquals(HomeEffect.OpenUrl(START_CHAPTER_URL), viewModel.effects.flow.first())
        }

    @Test
    fun `dismissing the sheet closes it`() {
        val viewModel = viewModel()
        openSheet(viewModel)

        viewModel.onEvent(HomeEvent.ChapterSheetDismissed)

        assertNull(viewModel.state.value.chapterSheet)
    }

    private fun openSheet(viewModel: HomeViewModel): HomeChapterSheet {
        viewModel.onEvent(HomeEvent.ChapterSwitcherClicked)
        return assertNotNull(viewModel.state.value.chapterSheet)
    }

    private fun followingOf(
        viewModel: HomeViewModel,
        chapterId: String,
    ): Boolean =
        viewModel.state.value.chapterSheet
            ?.followChapters
            ?.first { it.id == chapterId }
            ?.following == true

    @Test
    fun `going offline on the event day sets the flag and leaves the event day unchanged`() =
        runTest {
            val connectivity = FakeConnectivityMonitor()
            val viewModel = eventDayViewModel(eat(23, 8, 30), connectivity = connectivity)
            runCurrent()
            val before = viewModel.state.value.eventDay

            connectivity.set(false)
            runCurrent()

            assertEquals(true, viewModel.state.value.offline)
            assertEquals(before, viewModel.state.value.eventDay)
        }

    @Test
    fun `coming back online clears the flag`() =
        runTest {
            val connectivity = FakeConnectivityMonitor(initial = false)
            val viewModel = eventDayViewModel(eat(23, 8, 30), connectivity = connectivity)
            runCurrent()
            assertEquals(true, viewModel.state.value.offline)

            connectivity.set(true)
            runCurrent()

            assertEquals(false, viewModel.state.value.offline)
            assertEquals(
                Fixtures.meetup.id.value,
                viewModel.state.value.eventDay
                    ?.eventId,
            )
        }

    @Test
    fun `going on the day shows event-day mode with the ticket`() =
        runTest {
            val state = eventDayViewModel(eat(23, 8, 30)).also { runCurrent() }.state.value

            assertEquals(Fixtures.meetup.id.value, state.eventDay?.eventId)
            assertEquals(Fixtures.meTicket.qrPayload, state.eventDay?.ticket?.qrPayload)
        }

    @Test
    fun `waitlisted on the day leaves event-day mode off`() =
        runTest {
            val viewModel = eventDayViewModel(eat(23, 8, 30), rsvps = waitlistedRsvps())
            runCurrent()

            assertNull(viewModel.state.value.eventDay)
        }

    @Test
    fun `the next-meetup card goes when the meetup ends`() =
        runTest {
            val events = StubEventRepository(FakeEventRepository(clock = movingClock(eat(23, 11, 0))), nextEvent = flowOf(DomainResult.Success(Fixtures.meetup)))
            val viewModel = eventDayViewModel(eat(23, 11, 0), eventRepository = events, rsvps = waitlistedRsvps())
            runCurrent()
            assertNotNull(viewModel.state.value.nextMeetup)

            advanceTimeBy(1.hours + 1.milliseconds)

            assertNull(viewModel.state.value.nextMeetup)
        }

    @Test
    fun `a later meetup takes over once the next one ends`() =
        runTest {
            val later =
                Fixtures.meetup.copy(
                    id = EventId("evt_later"),
                    title = "Later meetup",
                    startsAt = Fixtures.meetup.startsAt + 30.days,
                    endsAt = Fixtures.meetup.endsAt + 30.days,
                    doorsOpenAt = Fixtures.meetup.doorsOpenAt + 30.days,
                )
            val clock = movingClock(eat(23, 11, 0))
            val events = FakeEventRepository(events = listOf(Fixtures.meetup, later), clock = clock)
            val viewModel = viewModel(clock = clock, eventRepository = events, rsvps = waitlistedRsvps())
            runCurrent()
            assertEquals(
                Fixtures.meetup.title,
                viewModel.state.value.nextMeetup
                    ?.title,
            )

            advanceTimeBy(1.hours + 1.milliseconds)

            assertEquals(
                later.title,
                viewModel.state.value.nextMeetup
                    ?.title,
            )
        }

    @Test
    fun `with no later meetup the ended one leaves the empty state`() =
        runTest {
            val clock = movingClock(eat(23, 11, 0))
            val events = FakeEventRepository(events = listOf(Fixtures.meetup), clock = clock)
            val viewModel = viewModel(clock = clock, eventRepository = events, rsvps = waitlistedRsvps())
            runCurrent()

            advanceTimeBy(1.hours + 1.milliseconds)

            val state = viewModel.state.value
            assertNull(state.nextMeetup)
            assertNull(state.openingSession)
            assertFalse(state.loading)
            assertFalse(state.failed)
        }

    @Test
    fun `the day before leaves event-day mode off`() =
        runTest {
            val viewModel = eventDayViewModel(eat(22, 12, 0))
            runCurrent()

            assertNull(viewModel.state.value.eventDay)
        }

    @Test
    fun `event-day mode starts at midnight and the opening talk moves from next to now`() =
        runTest {
            val viewModel = eventDayViewModel(eat(22, 23, 0))
            runCurrent()
            assertNull(viewModel.state.value.eventDay)

            advanceTimeBy(1.hours + 1.milliseconds)
            val atMidnight = assertNotNull(viewModel.state.value.eventDay)
            assertNull(atMidnight.now)
            assertEquals(Fixtures.openingTalk.id.value, atMidnight.next?.sessionId)

            advanceTimeBy(9.hours + 15.minutes)
            val atNineFifteen = assertNotNull(viewModel.state.value.eventDay)
            assertEquals(Fixtures.openingTalk.id.value, atNineFifteen.now?.sessionId)
            assertEquals(Fixtures.teaBreak.id.value, atNineFifteen.next?.sessionId)
        }

    @Test
    fun `event-day mode ends when the day ends`() =
        runTest {
            val events = StubEventRepository(FakeEventRepository(clock = movingClock(eat(23, 23, 0))), nextEvent = flowOf(DomainResult.Success(Fixtures.meetup)))
            val viewModel = eventDayViewModel(eat(23, 23, 0), eventRepository = events)
            runCurrent()
            assertNotNull(viewModel.state.value.eventDay)

            advanceTimeBy(1.hours + 1.milliseconds)

            assertNull(viewModel.state.value.eventDay)
        }

    @Test
    fun `a ticket that has not answered does not hold back event-day mode`() =
        runTest {
            val neverAnswers = MutableSharedFlow<DomainResult<Ticket>>()
            val rsvps = StubRsvpRepository(FakeRsvpRepository(FakeSession()), neverAnswers)
            val viewModel = eventDayViewModel(eat(23, 8, 30), rsvps = rsvps)
            runCurrent()

            val day = assertNotNull(viewModel.state.value.eventDay)
            assertNull(day.ticket)
            assertEquals(Fixtures.openingTalk.id.value, day.next?.sessionId)

            neverAnswers.emit(DomainResult.Success(Fixtures.meTicket))
            assertEquals(
                Fixtures.meTicket.qrPayload,
                viewModel.state.value.eventDay
                    ?.ticket
                    ?.qrPayload,
            )
        }

    @Test
    fun `sessions that have not answered do not hold back event-day mode`() =
        runTest {
            val neverAnswers = MutableSharedFlow<List<Session>>()
            val events = StubEventRepository(FakeEventRepository(clock = movingClock(eat(23, 8, 30))), sessions = neverAnswers)
            val viewModel = eventDayViewModel(eat(23, 8, 30), eventRepository = events)
            runCurrent()

            val day = assertNotNull(viewModel.state.value.eventDay)
            assertNull(day.next)
            assertEquals(
                Fixtures.meetup.title,
                viewModel.state.value.nextMeetup
                    ?.title,
            )
        }

    @Test
    fun `a scan shows on Home while it is open`() =
        runTest {
            assertEquals(eat(23, 9, 41), checkInTimeAfterAScan { onEvent(HomeEvent.Resumed) })
        }

    @Test
    fun `a scan shows on Home after a refresh that failed`() =
        runTest {
            assertEquals(eat(23, 9, 41), checkInTimeAfterAScan(failures = 1) { onEvent(HomeEvent.Resumed) })
        }

    @Test
    fun `Home does not look for a scan while it is closed or offline`() =
        runTest {
            assertNull(
                checkInTimeAfterAScan {
                    onEvent(HomeEvent.Resumed)
                    onEvent(HomeEvent.Paused)
                },
            )
            assertNull(checkInTimeAfterAScan(connectivity = FakeConnectivityMonitor(initial = false)) { onEvent(HomeEvent.Resumed) })
        }

    private fun TestScope.checkInTimeAfterAScan(
        connectivity: FakeConnectivityMonitor = FakeConnectivityMonitor(),
        failures: Int = 0,
        open: HomeViewModel.() -> Unit,
    ): Instant? {
        val ticket = MutableStateFlow<DomainResult<Ticket>>(DomainResult.Success(Fixtures.meTicket))
        val scanned = DomainResult.Success(Fixtures.meTicket.copy(checkedInAt = eat(23, 9, 41)))
        var scannedYet = false
        var failuresLeft = failures
        val rsvps =
            StubRsvpRepository(FakeRsvpRepository(FakeSession()), ticket) {
                when {
                    !scannedYet -> ticket.value
                    failuresLeft-- > 0 -> DomainResult.Failure(DomainError.Network)
                    else -> scanned.also { ticket.value = it }
                }
            }
        val viewModel = eventDayViewModel(eat(23, 9, 41), connectivity = connectivity, rsvps = rsvps)
        runCurrent()
        viewModel.open()
        runCurrent()
        scannedYet = true
        advanceTimeBy(11.seconds)
        viewModel.onEvent(HomeEvent.Paused)
        val day = assertNotNull(viewModel.state.value.eventDay)
        return assertNotNull(day.ticket).checkedInAt
    }

    @Test
    fun `a failed ticket read keeps the ticket shown and a missing ticket clears it`() =
        runTest {
            val answers = MutableSharedFlow<DomainResult<Ticket>>()
            val rsvps = StubRsvpRepository(FakeRsvpRepository(FakeSession()), answers)
            val viewModel = eventDayViewModel(eat(23, 8, 30), rsvps = rsvps)
            runCurrent()
            answers.emit(DomainResult.Success(Fixtures.meTicket))

            answers.emit(DomainResult.Failure(DomainError.Network))
            assertEquals(
                Fixtures.meTicket.qrPayload,
                viewModel.state.value.eventDay
                    ?.ticket
                    ?.qrPayload,
            )

            answers.emit(DomainResult.Failure(DomainError.NotFound))
            assertNull(
                viewModel.state.value.eventDay
                    ?.ticket,
            )
        }

    @Test
    fun `a ticket flow that throws keeps the ticket and the rest of Home`() =
        runTest {
            val failing =
                flow<DomainResult<Ticket>> {
                    emit(DomainResult.Success(Fixtures.meTicket))
                    error("boom")
                }
            val rsvps = StubRsvpRepository(FakeRsvpRepository(FakeSession()), failing)
            val viewModel = eventDayViewModel(eat(23, 8, 30), rsvps = rsvps)
            runCurrent()

            val state = viewModel.state.value
            assertEquals(Fixtures.meTicket.qrPayload, state.eventDay?.ticket?.qrPayload)
            assertEquals(Fixtures.openingTalk.id.value, state.eventDay?.next?.sessionId)
            assertEquals(Fixtures.meetup.title, state.nextMeetup?.title)
            assertEquals(Fixtures.openingTalk.title, state.openingSession?.title)
        }

    @Test
    fun `the same event emitted again never drops event-day mode or what it shows`() =
        runTest {
            val nextEvent = MutableStateFlow<DomainResult<Event?>>(DomainResult.Success(Fixtures.meetup))
            val events = StubEventRepository(FakeEventRepository(clock = movingClock(eat(23, 8, 30))), nextEvent = nextEvent)
            val viewModel = eventDayViewModel(eat(23, 8, 30), eventRepository = events)
            runCurrent()
            val seen = mutableListOf<HomeEventDay?>()
            backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
                viewModel.state.collect { seen += it.eventDay }
            }
            runCurrent()

            nextEvent.value = DomainResult.Success(Fixtures.meetup.copy(title = "Renamed"))
            runCurrent()
            nextEvent.value = DomainResult.Success(Fixtures.meetup.copy(title = "Renamed again"))
            runCurrent()

            assertTrue(seen.isNotEmpty())
            seen.forEach { day ->
                val shown = assertNotNull(day)
                assertEquals(Fixtures.meTicket.qrPayload, shown.ticket?.qrPayload)
                assertEquals(Fixtures.openingTalk.id.value, shown.next?.sessionId)
            }
        }

    @Test
    fun `the wait loop starts again when the sessions change`() =
        runTest {
            val sessions = MutableStateFlow<List<Session>>(emptyList())
            val events = StubEventRepository(FakeEventRepository(clock = movingClock(eat(23, 8, 30))), sessions = sessions)
            val viewModel = eventDayViewModel(eat(23, 8, 30), eventRepository = events)
            runCurrent()
            assertNull(
                viewModel.state.value.eventDay
                    ?.next,
            )

            sessions.value = Fixtures.meetupSessions
            runCurrent()
            assertEquals(
                Fixtures.openingTalk.id.value,
                viewModel.state.value.eventDay
                    ?.next
                    ?.sessionId,
            )

            advanceTimeBy(45.minutes + 1.milliseconds)
            assertEquals(
                Fixtures.openingTalk.id.value,
                viewModel.state.value.eventDay
                    ?.now
                    ?.sessionId,
            )
        }

    @Test
    fun `the wait loop starts again when the event changes`() =
        runTest {
            val nextEvent = MutableStateFlow<DomainResult<Event?>>(DomainResult.Success(Fixtures.meetup))
            val events = StubEventRepository(FakeEventRepository(clock = movingClock(eat(21, 12, 0))), nextEvent = nextEvent)
            val viewModel = eventDayViewModel(eat(21, 12, 0), eventRepository = events)
            runCurrent()
            assertNull(viewModel.state.value.eventDay)

            nextEvent.value = DomainResult.Success(Fixtures.meetup.copy(startsAt = Fixtures.meetup.startsAt - 1.days, endsAt = Fixtures.meetup.endsAt - 1.days, doorsOpenAt = Fixtures.meetup.doorsOpenAt - 1.days))
            runCurrent()
            advanceTimeBy(12.hours + 1.milliseconds)

            assertNotNull(viewModel.state.value.eventDay)
        }

    @Test
    fun `event-day mode clears when the next meetup goes`() =
        runTest {
            val nextEvent = MutableStateFlow<DomainResult<Event?>>(DomainResult.Success(Fixtures.meetup))
            val events = StubEventRepository(FakeEventRepository(clock = movingClock(eat(23, 8, 30))), nextEvent = nextEvent)
            val viewModel = eventDayViewModel(eat(23, 8, 30), eventRepository = events)
            runCurrent()
            assertNotNull(viewModel.state.value.eventDay)

            nextEvent.value = DomainResult.Success(null)

            assertNull(viewModel.state.value.eventDay)
        }

    @Test
    fun `the ticket card opens the ticket`() =
        runTest {
            val viewModel = eventDayViewModel(eat(23, 8, 30))
            runCurrent()

            viewModel.onEvent(HomeEvent.TicketClicked)

            assertEquals(HomeEffect.Navigate(TicketKey(Fixtures.meetup.id.value)), viewModel.effects.flow.first())
        }

    @Test
    fun `see all opens event detail and a session opens its detail`() =
        runTest {
            val viewModel = eventDayViewModel(eat(23, 8, 30))
            runCurrent()

            viewModel.onEvent(HomeEvent.AgendaSeeAllClicked)
            viewModel.onEvent(HomeEvent.AgendaItemClicked(Fixtures.openingTalk.id.value))

            assertEquals(
                listOf(
                    HomeEffect.Navigate(EventDetailKey(Fixtures.meetup.id.value)),
                    HomeEffect.Navigate(SessionDetailKey(Fixtures.openingTalk.id.value)),
                ),
                viewModel.effects.flow
                    .take(2)
                    .toList(),
            )
        }

    @Test
    fun `directions open the map`() =
        runTest {
            val viewModel = eventDayViewModel(eat(23, 8, 30))
            runCurrent()

            viewModel.onEvent(HomeEvent.DirectionsClicked)

            assertEquals(HomeEffect.OpenUrl("https://maps.example.com/westlands-tech-hub"), viewModel.effects.flow.first())
        }

    @Test
    fun `the host opens its website`() =
        runTest {
            val viewModel = eventDayViewModel(eat(23, 8, 30))
            runCurrent()

            viewModel.onEvent(HomeEvent.HostClicked)

            assertEquals(HomeEffect.OpenUrl("https://savanna.example.com"), viewModel.effects.flow.first())
        }

    @Test
    fun `a host with no website opens event detail`() =
        runTest {
            val noWebsite =
                Fixtures.meetup.copy(
                    sponsors = Fixtures.meetup.sponsors.map { it.copy(sponsor = it.sponsor.copy(websiteUrl = null)) },
                )
            val events = StubEventRepository(FakeEventRepository(clock = movingClock(eat(23, 8, 30))), nextEvent = flowOf(DomainResult.Success(noWebsite)))
            val viewModel = eventDayViewModel(eat(23, 8, 30), eventRepository = events)
            runCurrent()

            viewModel.onEvent(HomeEvent.HostClicked)

            assertEquals(HomeEffect.Navigate(EventDetailKey(Fixtures.meetup.id.value)), viewModel.effects.flow.first())
        }

    @Test
    fun `an update shows on the event day while Home is on screen`() =
        runTest {
            val updates = FakeEventUpdateRepository()
            val viewModel = eventDayViewModel(eat(23, 8, 30), updates = updates)
            viewModel.onEvent(HomeEvent.Resumed)
            runCurrent()

            updates.send(Fixtures.meetup.id, "We moved to Hall B", "key-1")
            runCurrent()
            viewModel.onEvent(HomeEvent.Paused)

            assertEquals(
                listOf("We moved to Hall B"),
                viewModel.state.value.updates
                    .map { it.text },
            )
        }

    @Test
    fun `copying the wifi password records it and says so`() =
        runTest {
            val clipboard = FakeClipboardService()
            val viewModel = eventDayViewModel(eat(23, 8, 30), clipboard = clipboard)
            runCurrent()

            viewModel.onEvent(HomeEvent.WifiCopyClicked)

            assertEquals(listOf("welcome-254"), clipboard.copied)
            assertEquals(HomeEffect.ShowToast(HomeMessage.WifiCopied), viewModel.effects.flow.first())
        }

    @Test
    fun `a failing clipboard says the copy failed`() =
        runTest {
            val clipboard = FakeClipboardService().apply { failWith = DomainError.Unknown(null) }
            val viewModel = eventDayViewModel(eat(23, 8, 30), clipboard = clipboard)
            runCurrent()

            viewModel.onEvent(HomeEvent.WifiCopyClicked)

            assertEquals(HomeEffect.ShowToast(HomeMessage.WifiCopyFailed), viewModel.effects.flow.first())
        }

    @Test
    fun `an organiser on the day with no ticket sees the check in card and count without an rsvp`() =
        runTest {
            val checkIns = FakeCheckInRepository(FakeSession())
            checkIns.checkIn(Fixtures.meetup.id, Fixtures.meTicket.shortCode)
            val viewModel =
                viewModel(
                    clock = movingClock(eat(23, 10, 0)),
                    organiser = true,
                    checkIns = checkIns,
                    rsvps = FakeRsvpRepository(FakeSession(), rsvps = emptyMap(), tickets = emptyMap()),
                )
            runCurrent()

            val state = viewModel.state.value
            assertTrue(state.isOrganiser)
            assertNull(state.eventDay?.ticket)
            assertEquals(HomeCheckIn(CheckInPhase.Open, checkedIn = 1, expected = Fixtures.meetup.attendees.totalCount), state.eventDay?.checkIn)
        }

    @Test
    fun `an organiser on the day with a ticket sees it beside the check in card and can open it`() =
        runTest {
            val viewModel = viewModel(clock = movingClock(eat(23, 10, 0)), organiser = true)
            runCurrent()
            val effects = mutableListOf<HomeEffect>()
            backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.effects.flow.toList(effects) }

            viewModel.onEvent(HomeEvent.TicketClicked)
            runCurrent()

            val day = viewModel.state.value.eventDay
            assertEquals(Fixtures.meTicket.qrPayload, day?.ticket?.qrPayload)
            assertNotNull(day?.checkIn)
            assertEquals(listOf<HomeEffect>(HomeEffect.Navigate(TicketKey(Fixtures.meetup.id.value))), effects)
        }

    @Test
    fun `the scanner button opens check in for an organiser`() =
        runTest {
            val viewModel = viewModel(clock = movingClock(eat(23, 10, 0)), organiser = true)
            runCurrent()
            val effects = mutableListOf<HomeEffect>()
            backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.effects.flow.toList(effects) }

            viewModel.onEvent(HomeEvent.OpenScannerClicked)
            runCurrent()

            assertEquals(listOf<HomeEffect>(HomeEffect.Navigate(CheckInKey(Fixtures.meetup.id.value))), effects)
        }

    @Test
    fun `a member on the day keeps the ticket and has no check in card`() =
        runTest {
            val state = eventDayViewModel(eat(23, 10, 0)).also { runCurrent() }.state.value

            assertFalse(state.isOrganiser)
            assertNotNull(state.eventDay?.ticket)
            assertNull(state.eventDay?.checkIn)
        }

    @Test
    fun `the greeting follows the clock on resume`() =
        runTest {
            val clock = JumpingClock(testScheduler, MORNING_IN_NAIROBI)
            val viewModel = viewModel(clock = clock)
            runCurrent()

            clock.jumpTo(EVENING_IN_NAIROBI)
            viewModel.onEvent(HomeEvent.Resumed)

            assertEquals(HomeGreeting(TimeOfDay.Evening, Fixtures.me.firstName), viewModel.state.value.greeting)

            clock.jumpTo(NEXT_MORNING_IN_NAIROBI)
            viewModel.onEvent(HomeEvent.Resumed)

            assertEquals(TimeOfDay.Morning, viewModel.state.value.greeting.timeOfDay)
        }

    @Test
    fun `a meetup waiting to be rated opens the form and goes away once skipped`() =
        runTest {
            val ratings = FakeRatingRepository(conditions = FakeConditions(FakeConditionsState(eventDay = EventDayScenario.CheckInClosed)))
            val viewModel = viewModel(ratings = ratings, clock = movingClock(MORNING_IN_NAIROBI))

            viewModel.onEvent(HomeEvent.Resumed)
            runCurrent()
            assertEquals(ratings.ratings.prompt(), viewModel.state.value.ratePrompt)

            viewModel.onEvent(HomeEvent.RateClicked)
            assertEquals(HomeEffect.Navigate(RateMeetupKey(ratings.ratings.eventId.value)), viewModel.effects.flow.first())

            ratings.skip(ratings.ratings.eventId)
            viewModel.onEvent(HomeEvent.Resumed)
            runCurrent()
            assertNull(viewModel.state.value.ratePrompt)
        }

    @Test
    fun `event-day mode follows a clock that jumps forwards and backwards`() =
        runTest {
            val clock = JumpingClock(testScheduler, MORNING_IN_NAIROBI)
            val viewModel = viewModel(clock = clock, organiser = true)
            runCurrent()
            assertNull(viewModel.state.value.eventDay)

            fun resumeAt(at: Instant): HomeUiState {
                clock.jumpTo(at)
                viewModel.onEvent(HomeEvent.Resumed)
                runCurrent()
                return viewModel.state.value
            }

            fun assertDay(
                state: HomeUiState,
                phase: CheckInPhase,
                ticket: String?,
            ) {
                assertEquals(phase, state.eventDay?.checkIn?.phase)
                assertEquals(ticket, state.eventDay?.ticket?.qrPayload)
                assertEquals(phase == CheckInPhase.Closed, state.eventDay?.ended)
            }

            val qr = Fixtures.meTicket.qrPayload
            assertDay(resumeAt(eat(23, 8, 0)), CheckInPhase.BeforeDoors, qr)
            assertDay(resumeAt(eat(23, 9, 20)), CheckInPhase.Open, qr)
            assertDay(resumeAt(eat(23, 12, 30)), CheckInPhase.Closed, null)

            val rewound = resumeAt(eat(23, 8, 0))
            assertDay(rewound, CheckInPhase.BeforeDoors, qr)
            assertEquals(Fixtures.meetup.title, rewound.nextMeetup?.title)
            assertEquals(Fixtures.openingTalk.title, rewound.openingSession?.title)

            assertDay(resumeAt(eat(23, 12, 30)), CheckInPhase.Closed, null)
            assertDay(resumeAt(eat(23, 9, 20)), CheckInPhase.Open, qr)
        }

    @Test
    fun `a meetup dropped as over returns when the clock moves back`() =
        runTest {
            val later =
                Fixtures.meetup.copy(
                    id = EventId("evt_later"),
                    title = "Later meetup",
                    startsAt = Fixtures.meetup.startsAt + 30.days,
                    endsAt = Fixtures.meetup.endsAt + 30.days,
                    doorsOpenAt = Fixtures.meetup.doorsOpenAt + 30.days,
                )
            val clock = JumpingClock(testScheduler, MORNING_IN_NAIROBI)
            val viewModel = viewModel(clock = clock, events = listOf(Fixtures.meetup, later), rsvps = waitlistedRsvps())
            runCurrent()

            fun titleAt(at: Instant): String? {
                clock.jumpTo(at)
                viewModel.onEvent(HomeEvent.Resumed)
                runCurrent()
                return viewModel.state.value.nextMeetup
                    ?.title
            }

            assertEquals(later.title, titleAt(eat(24, 9, 0)))
            assertEquals(Fixtures.meetup.title, titleAt(eat(22, 9, 0)))
            assertEquals(later.title, titleAt(eat(24, 9, 0)))
        }

    @Test
    fun `resuming with nothing changed leaves the state as it was`() =
        runTest {
            val viewModel = eventDayViewModel(eat(23, 8, 30))
            runCurrent()
            val seen = mutableListOf<HomeUiState>()
            backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.state.toList(seen) }
            val before = viewModel.state.value

            viewModel.onEvent(HomeEvent.Resumed)
            runCurrent()

            assertEquals(listOf(before), seen)
        }

    @Test
    fun `a count that fails says so and recovers when Home is shown again`() =
        runTest {
            val flaky = FlakyCheckInRepository(FakeCheckInRepository(FakeSession()))
            flaky.summaries.value = null
            val viewModel = viewModel(clock = movingClock(eat(23, 10, 0)), organiser = true, checkIns = flaky)
            runCurrent()
            assertEquals(
                true,
                viewModel.state.value.eventDay
                    ?.checkIn
                    ?.countFailed,
            )
            assertNull(
                viewModel.state.value.eventDay
                    ?.checkIn
                    ?.checkedIn,
            )

            flaky.summaries.value = 3
            viewModel.onEvent(HomeEvent.Resumed)
            runCurrent()

            assertEquals(
                3,
                viewModel.state.value.eventDay
                    ?.checkIn
                    ?.checkedIn,
            )
            assertEquals(
                false,
                viewModel.state.value.eventDay
                    ?.checkIn
                    ?.countFailed,
            )
        }

    @Test
    fun `a count flow that throws keeps the last count and reads again on resume`() =
        runTest {
            val flaky = FlakyCheckInRepository(FakeCheckInRepository(FakeSession()))
            flaky.summaries.value = 2
            val viewModel = viewModel(clock = movingClock(eat(23, 10, 0)), organiser = true, checkIns = flaky)
            runCurrent()

            flaky.summaries.value = FlakyCheckInRepository.THROW
            runCurrent()
            assertEquals(
                2,
                viewModel.state.value.eventDay
                    ?.checkIn
                    ?.checkedIn,
            )

            flaky.summaries.value = 5
            viewModel.onEvent(HomeEvent.Resumed)
            runCurrent()

            assertEquals(
                5,
                viewModel.state.value.eventDay
                    ?.checkIn
                    ?.checkedIn,
            )
        }

    @Test
    fun `event-day mode waits for the role while check in is available`() =
        runTest {
            val members = SwitchableMemberRepository(FakeMemberRepository(FakeSession()))
            val viewModel = viewModel(clock = movingClock(eat(23, 10, 0)), members = members)
            runCurrent()
            assertNull(viewModel.state.value.eventDay)

            members.me.value = DomainResult.Success(Fixtures.me.copy(isOrganiser = false))
            runCurrent()

            assertNotNull(viewModel.state.value.eventDay)
        }

    @Test
    fun `an organiser stays one when the profile read fails later`() =
        runTest {
            val members = SwitchableMemberRepository(FakeMemberRepository(FakeSession()))
            members.me.value = DomainResult.Success(Fixtures.me.copy(isOrganiser = true))
            val viewModel = viewModel(clock = movingClock(eat(23, 10, 0)), members = members)
            runCurrent()

            members.me.value = DomainResult.Failure(DomainError.Network)
            runCurrent()

            assertTrue(viewModel.state.value.isOrganiser)
            assertNotNull(
                viewModel.state.value.eventDay
                    ?.checkIn,
            )
        }

    @Test
    fun `an unauthorised read shows the member view`() =
        runTest {
            val members = SwitchableMemberRepository(FakeMemberRepository(FakeSession()))
            members.me.value = DomainResult.Success(Fixtures.me.copy(isOrganiser = true))
            val viewModel = viewModel(clock = movingClock(eat(23, 10, 0)), members = members)
            runCurrent()

            members.me.value = DomainResult.Failure(DomainError.Unauthorized)
            runCurrent()

            assertFalse(viewModel.state.value.isOrganiser)
            assertNull(
                viewModel.state.value.eventDay
                    ?.checkIn,
            )
        }

    @Test
    fun `the role is unknown until the profile is read while check in is available`() =
        runTest {
            val members = SwitchableMemberRepository(FakeMemberRepository(FakeSession()))
            val viewModel = viewModel(clock = movingClock(MORNING_IN_NAIROBI), members = members)
            runCurrent()
            assertFalse(viewModel.state.value.roleKnown)

            members.me.value = DomainResult.Failure(DomainError.Network)
            runCurrent()

            assertTrue(viewModel.state.value.roleKnown)
        }

    @Test
    fun `resuming as a guest does not read the profile again`() =
        runTest {
            val members = CountingMemberRepository(FakeMemberRepository(FakeSession(AuthDomain.Guest)))
            val viewModel = viewModel(clock = movingClock(MORNING_IN_NAIROBI), session = FakeSession(AuthDomain.Guest), members = members)
            runCurrent()

            viewModel.onEvent(HomeEvent.Resumed)
            runCurrent()

            assertEquals(1, members.reads)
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

    private class JumpingClock(
        private val scheduler: TestCoroutineScheduler,
        start: Instant,
    ) : Clock {
        private var base = start - scheduler.currentTime.milliseconds

        override fun now(): Instant = base + scheduler.currentTime.milliseconds

        fun jumpTo(at: Instant) {
            base = at - scheduler.currentTime.milliseconds
        }
    }

    private fun TestScope.movingClock(start: Instant): Clock {
        val scheduler = testScheduler
        return object : Clock {
            override fun now(): Instant = start + scheduler.currentTime.milliseconds
        }
    }

    private fun viewModel(
        session: FakeSession = FakeSession(),
        events: List<Event> = Fixtures.events,
        chapters: List<Chapter> = Fixtures.severalChapters,
        conditions: FakeConditions = FakeConditions(),
        openCommunityTab: OpenCommunityTab = OpenCommunityTab {},
        now: Instant = MORNING_IN_NAIROBI,
        clock: Clock =
            object : Clock {
                override fun now(): Instant = now
            },
        clipboard: FakeClipboardService = FakeClipboardService(),
        connectivity: FakeConnectivityMonitor = FakeConnectivityMonitor(),
        rsvps: RsvpRepository? = null,
        eventRepository: EventRepository? = null,
        organiser: Boolean = false,
        checkIns: CheckInRepository = FakeCheckInRepository(session),
        ratings: RatingRepository = FakeRatingRepository(),
        updates: EventUpdateRepository = FakeEventUpdateRepository(),
        members: MemberRepository = FakeMemberRepository(session, members = listOf(Fixtures.me.copy(isOrganiser = organiser)), conditions = conditions),
    ): HomeViewModel =
        HomeViewModel(
            memberRepository = members,
            chapterRepository = FakeChapterRepository(session, chapters = chapters, conditions = conditions),
            eventRepository = eventRepository ?: FakeEventRepository(events = events, conditions = conditions, clock = clock),
            rsvpRepository = rsvps ?: FakeRsvpRepository(session, conditions = conditions),
            topicRepository = FakeTopicRepository(session, conditions = conditions),
            jobRepository = FakeJobRepository(session, conditions = conditions),
            openCommunityTab = openCommunityTab,
            clipboardService = clipboard,
            connectivityMonitor = connectivity,
            checkInRepository = checkIns,
            ratingRepository = ratings,
            eventUpdateRepository = updates,
            clock = clock,
            timeZone = Eat,
        )

    private fun eat(
        day: Int,
        hour: Int,
        minute: Int,
    ) = LocalDateTime(2027, 1, day, hour, minute).toInstant(Eat)

    private fun TestScope.eventDayViewModel(
        at: Instant,
        clipboard: FakeClipboardService = FakeClipboardService(),
        connectivity: FakeConnectivityMonitor = FakeConnectivityMonitor(),
        rsvps: RsvpRepository? = null,
        eventRepository: EventRepository? = null,
        updates: EventUpdateRepository = FakeEventUpdateRepository(),
    ) = viewModel(clock = movingClock(at), clipboard = clipboard, connectivity = connectivity, rsvps = rsvps, eventRepository = eventRepository, updates = updates)

    private fun waitlistedRsvps() =
        FakeRsvpRepository(
            FakeSession(),
            rsvps = mapOf(Fixtures.meetup.id to Rsvp(Fixtures.meetup.id, RsvpStatus.Waitlisted(position = 1), eat(1, 0, 0))),
        )

    private class SwitchableMemberRepository(
        private val delegate: MemberRepository,
    ) : MemberRepository by delegate {
        val me = MutableStateFlow<DomainResult<Member>?>(null)

        override fun observeMe(): Flow<DomainResult<Member>> = me.filterNotNull()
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

    private class StubRsvpRepository(
        private val delegate: RsvpRepository,
        private val ticket: Flow<DomainResult<Ticket>>,
        private val onRefresh: () -> DomainResult<Ticket> = { DomainResult.Failure(DomainError.Network) },
    ) : RsvpRepository by delegate {
        override fun observeTicket(eventId: EventId): Flow<DomainResult<Ticket>> = ticket

        override suspend fun refreshTicket(eventId: EventId): DomainResult<Ticket> = onRefresh()
    }

    private class StubEventRepository(
        private val delegate: EventRepository,
        private val sessions: Flow<List<Session>>? = null,
        private val nextEvent: Flow<DomainResult<Event?>>? = null,
    ) : EventRepository by delegate {
        override fun observeSessions(eventId: EventId): Flow<List<Session>> = sessions ?: delegate.observeSessions(eventId)

        override fun observeNextEvent(chapterId: ChapterId): Flow<DomainResult<Event?>> = nextEvent ?: delegate.observeNextEvent(chapterId)
    }
}
