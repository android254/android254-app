package ke.kotlinke.android254.feature.home.impl.home.viewmodel

import ke.kotlinke.android254.core.domain.attendance.RsvpStatus
import ke.kotlinke.android254.core.domain.auth.models.AuthDomain
import ke.kotlinke.android254.core.domain.events.Event
import ke.kotlinke.android254.core.domain.people.Chapter
import ke.kotlinke.android254.core.domain.people.ChapterKind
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
import kotlinx.datetime.LocalDate
import kotlinx.datetime.atStartOfDayIn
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
        val cities = Fixtures.chapters.filter { it.kind == ChapterKind.City }.sortedBy { it.name }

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
        val others = Fixtures.chapters.filter { it.id != Fixtures.nairobi.id }.sortedBy { it.name }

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
            val viewModel = viewModel(session = FakeSession(AuthDomain.Guest))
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
            val viewModel = viewModel()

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

    private fun viewModel(
        session: FakeSession = FakeSession(),
        events: List<Event> = Fixtures.events,
        chapters: List<Chapter> = Fixtures.chapters,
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
            chapterRepository = FakeChapterRepository(session, chapters = chapters, conditions = conditions),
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
