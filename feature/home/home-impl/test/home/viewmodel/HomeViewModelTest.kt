package ke.kotlinke.android254.feature.home.impl.home.viewmodel

import ke.kotlinke.android254.core.domain.attendance.RsvpStatus
import ke.kotlinke.android254.core.domain.auth.models.AuthDomain
import ke.kotlinke.android254.core.domain.events.Event
import ke.kotlinke.android254.core.domain.people.firstName
import ke.kotlinke.android254.core.domain.repository.JobFilters
import ke.kotlinke.android254.core.domain.result.DomainError
import ke.kotlinke.android254.core.domain.talks.CallForSpeakers
import ke.kotlinke.android254.core.domain.time.Eat
import ke.kotlinke.android254.core.navigation.TopLevelDestination
import ke.kotlinke.android254.core.testing.conditions.FakeConditions
import ke.kotlinke.android254.core.testing.conditions.FakeConditionsState
import ke.kotlinke.android254.core.testing.fakes.FakeChapterRepository
import ke.kotlinke.android254.core.testing.fakes.FakeEventRepository
import ke.kotlinke.android254.core.testing.fakes.FakeJobRepository
import ke.kotlinke.android254.core.testing.fakes.FakeMemberRepository
import ke.kotlinke.android254.core.testing.fakes.FakeRsvpRepository
import ke.kotlinke.android254.core.testing.fakes.FakeTopicRepository
import ke.kotlinke.android254.core.testing.fixtures.Fixtures
import ke.kotlinke.android254.core.testing.session.FakeSession
import ke.kotlinke.android254.feature.community.api.CommunityTabOrder
import ke.kotlinke.android254.feature.community.api.OpenCommunityTab
import ke.kotlinke.android254.feature.talks.api.SubmitTalkKey
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.take
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Clock
import kotlin.time.Instant

private val MORNING_IN_NAIROBI = Instant.parse("2026-12-01T05:00:00Z")
private val EVENING_IN_NAIROBI = Instant.parse("2026-12-01T15:00:00Z")
private val AFTER_CALL_CLOSES = Instant.parse("2027-02-11T05:00:00Z")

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
    fun `the greeting turns to evening after five`() {
        val state = viewModel(now = EVENING_IN_NAIROBI).state.value

        assertEquals(TimeOfDay.Evening, state.greeting.timeOfDay)
    }

    @Test
    fun `a guest is greeted without a name and sees the first chapter by name`() {
        val state = viewModel(session = FakeSession(AuthDomain.Guest)).state.value

        assertNull(state.greeting.firstName)
        assertEquals(Fixtures.chapters.minBy { it.name }.name, state.chapterName)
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

            val state = viewModel().state.value

            assertEquals(expected, state.openRoles)
        }

    @Test
    fun `the submit a talk shortcut shows the close date only while the call is open`() {
        assertEquals(CallForSpeakers.closesAt, viewModel().state.value.callForSpeakersClosesAt)
        assertNull(viewModel(now = AFTER_CALL_CLOSES).state.value.callForSpeakersClosesAt)
    }

    @Test
    fun `a failed read with nothing to show is an error`() {
        val conditions = FakeConditions(FakeConditionsState(readFailure = DomainError.Network))

        val state = viewModel(conditions = conditions).state.value

        assertFalse(state.loading)
        assertTrue(state.failed)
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
            val viewModel = viewModel(openCommunityTab = { opened += it })

            viewModel.onEvent(HomeEvent.JobsClicked)

            assertEquals(listOf(CommunityTabOrder.JOBS), opened)
            assertEquals(HomeEffect.OpenTab(TopLevelDestination.Community), viewModel.effects.flow.first())
        }

    @Test
    fun `the people shortcut opens community on the people tab`() =
        runTest {
            val opened = mutableListOf<Int>()
            val viewModel = viewModel(openCommunityTab = { opened += it })

            viewModel.onEvent(HomeEvent.PeopleClicked)

            assertEquals(listOf(CommunityTabOrder.PEOPLE), opened)
            assertEquals(HomeEffect.OpenTab(TopLevelDestination.Community), viewModel.effects.flow.first())
        }

    @Test
    fun `submit a talk opens the talk form and the meetup opens events`() =
        runTest {
            val viewModel = viewModel()

            viewModel.onEvent(HomeEvent.SubmitTalkClicked)
            viewModel.onEvent(HomeEvent.MeetupClicked)

            assertEquals(
                listOf(HomeEffect.Navigate(SubmitTalkKey), HomeEffect.OpenTab(TopLevelDestination.Events)),
                viewModel.effects.flow
                    .take(2)
                    .toList(),
            )
        }

    private fun viewModel(
        session: FakeSession = FakeSession(),
        events: List<Event> = Fixtures.events,
        conditions: FakeConditions = FakeConditions(),
        openCommunityTab: OpenCommunityTab = OpenCommunityTab {},
        now: Instant = MORNING_IN_NAIROBI,
    ): HomeViewModel {
        val clock =
            object : Clock {
                override fun now(): Instant = now
            }
        return HomeViewModel(
            memberRepository = FakeMemberRepository(session, conditions = conditions),
            chapterRepository = FakeChapterRepository(session, conditions = conditions),
            eventRepository = FakeEventRepository(events = events, conditions = conditions, clock = clock),
            rsvpRepository = FakeRsvpRepository(session, conditions = conditions),
            topicRepository = FakeTopicRepository(session, conditions = conditions),
            jobRepository = FakeJobRepository(session, conditions = conditions),
            openCommunityTab = openCommunityTab,
            clock = clock,
            timeZone = Eat,
        )
    }
}
