package ke.kotlinke.android254.feature.events.impl.session.viewmodel

import ke.kotlinke.android254.core.domain.ids.MemberId
import ke.kotlinke.android254.core.domain.ids.SessionId
import ke.kotlinke.android254.core.domain.result.DomainError
import ke.kotlinke.android254.core.domain.rules.Phase
import ke.kotlinke.android254.core.testing.conditions.FakeConditions
import ke.kotlinke.android254.core.testing.conditions.FakeConditionsState
import ke.kotlinke.android254.core.testing.fakes.FakeEventRepository
import ke.kotlinke.android254.core.testing.fakes.FakeMemberRepository
import ke.kotlinke.android254.core.testing.fakes.FakeSavedSessionRepository
import ke.kotlinke.android254.core.testing.fakes.FakeShareService
import ke.kotlinke.android254.core.testing.fixtures.Fixtures
import ke.kotlinke.android254.core.testing.session.FakeSession
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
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
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Instant

@OptIn(ExperimentalCoroutinesApi::class)
class SessionDetailViewModelTest {
    private val start = Instant.parse("2027-01-23T06:00:00Z")

    @BeforeTest
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
    }

    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `opening talk shows content numbered one`() =
        runTest {
            val viewModel = viewModel(Fixtures.openingTalk.id)
            runCurrent()

            val content = assertIs<SessionDetailUiState.Content>(viewModel.state.value)
            assertEquals(Fixtures.openingTalk, content.session)
            assertEquals(1, content.number)
            assertEquals(Phase.Upcoming, content.phase)
            assertEquals(false, content.eventCancelled)
            assertEquals(false, content.saved)
        }

    @Test
    fun `testing panel is numbered two after the break is skipped`() =
        runTest {
            val viewModel = viewModel(Fixtures.testingPanel.id)
            runCurrent()

            assertEquals(2, assertIs<SessionDetailUiState.Content>(viewModel.state.value).number)
        }

    @Test
    fun `phase moves from upcoming to live to ended as time advances`() =
        runTest {
            val viewModel = viewModel(Fixtures.openingTalk.id)
            runCurrent()
            assertEquals(Phase.Upcoming, phaseOf(viewModel))

            advanceTimeBy(15.minutes + 1.milliseconds)
            assertEquals(Phase.Live, phaseOf(viewModel))

            advanceTimeBy(30.minutes)
            assertEquals(Phase.Ended, phaseOf(viewModel))
        }

    @Test
    fun `a session an organiser started is live before its planned time and past its planned end`() =
        runTest {
            val events = FakeEventRepository(sessions = listOf(Fixtures.openingTalk.copy(pickedPhase = Phase.Live)))
            val viewModel = viewModel(Fixtures.openingTalk.id, events = events)
            runCurrent()
            assertEquals(Phase.Live, phaseOf(viewModel))

            advanceTimeBy(2.hours)
            assertEquals(Phase.Live, phaseOf(viewModel))
        }

    @Test
    fun `unknown session gives error`() =
        runTest {
            val viewModel = viewModel(SessionId("missing"))
            runCurrent()

            assertEquals(SessionDetailUiState.Error(offline = false), viewModel.state.value)
        }

    @Test
    fun `read failure gives error and retry after it clears gives content`() =
        runTest {
            val conditions = FakeConditions(FakeConditionsState(readFailure = DomainError.Network))
            val viewModel = viewModel(Fixtures.openingTalk.id, conditions = conditions)
            runCurrent()
            assertEquals(SessionDetailUiState.Error(offline = true), viewModel.state.value)

            conditions.set(FakeConditionsState())
            viewModel.onEvent(SessionDetailEvent.Retry)
            runCurrent()

            assertIs<SessionDetailUiState.Content>(viewModel.state.value)
        }

    @Test
    fun `cached content stays when a later read fails`() =
        runTest {
            val conditions = FakeConditions()
            val viewModel = viewModel(Fixtures.openingTalk.id, conditions = conditions)
            runCurrent()

            conditions.set(FakeConditionsState(readFailure = DomainError.Network))
            runCurrent()

            assertIs<SessionDetailUiState.Content>(viewModel.state.value)
        }

    @Test
    fun `session of a cancelled event is flagged`() =
        runTest {
            val session = Fixtures.openingTalk.copy(eventId = Fixtures.cancelledEvent.id)
            val viewModel =
                viewModel(session.id, events = FakeEventRepository(events = listOf(Fixtures.cancelledEvent), sessions = listOf(session)))
            runCurrent()

            assertEquals(true, assertIs<SessionDetailUiState.Content>(viewModel.state.value).eventCancelled)
        }

    @Test
    fun `saving toggles saved both ways`() =
        runTest {
            val viewModel = viewModel(Fixtures.openingTalk.id)
            runCurrent()

            viewModel.onEvent(SessionDetailEvent.SaveToggled)
            runCurrent()
            assertEquals(true, assertIs<SessionDetailUiState.Content>(viewModel.state.value).saved)

            viewModel.onEvent(SessionDetailEvent.SaveToggled)
            runCurrent()
            assertEquals(false, assertIs<SessionDetailUiState.Content>(viewModel.state.value).saved)
        }

    @Test
    fun `failed save keeps saved and sends SaveFailed`() =
        runTest {
            val saveConditions = FakeConditions(FakeConditionsState(writeFailure = DomainError.Unknown("disk")))
            val viewModel = viewModel(Fixtures.openingTalk.id, saved = FakeSavedSessionRepository(conditions = saveConditions))
            val effects = mutableListOf<SessionDetailEffect>()
            backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.effects.flow.toList(effects) }
            runCurrent()

            viewModel.onEvent(SessionDetailEvent.SaveToggled)
            runCurrent()

            assertEquals(false, assertIs<SessionDetailUiState.Content>(viewModel.state.value).saved)
            assertEquals(listOf<SessionDetailEffect>(SessionDetailEffect.SaveFailed), effects)
        }

    @Test
    fun `a speaker sees how many people saved their session, up to date each time they come back`() =
        runTest {
            val mine = Fixtures.openingTalk.copy(speakers = listOf(Fixtures.faithSpeaker.copy(memberId = Fixtures.me.id)))
            val counts = mutableMapOf(mine.id to 12)
            val viewModel =
                viewModel(
                    mine.id,
                    events = FakeEventRepository(sessions = listOf(mine)),
                    saved = FakeSavedSessionRepository(saveCounts = counts),
                )
            viewModel.onEvent(SessionDetailEvent.Shown)
            runCurrent()
            assertEquals(12, assertIs<SessionDetailUiState.Content>(viewModel.state.value).saveCount)

            viewModel.onEvent(SessionDetailEvent.Hidden)
            counts[mine.id] = 13
            runCurrent()
            viewModel.onEvent(SessionDetailEvent.Shown)
            runCurrent()
            assertEquals(13, assertIs<SessionDetailUiState.Content>(viewModel.state.value).saveCount)
            viewModel.onEvent(SessionDetailEvent.Hidden)
        }

    @Test
    fun `someone else's session shows no save count`() =
        runTest {
            val talk = Fixtures.openingTalk
            val viewModel = viewModel(talk.id, saved = FakeSavedSessionRepository(saveCounts = mapOf(talk.id to 12)))
            viewModel.onEvent(SessionDetailEvent.Shown)
            runCurrent()

            assertEquals(0, assertIs<SessionDetailUiState.Content>(viewModel.state.value).saveCount)
            viewModel.onEvent(SessionDetailEvent.Hidden)
        }

    @Test
    fun `share passes the share text`() =
        runTest {
            val share = FakeShareService()
            val viewModel = viewModel(Fixtures.openingTalk.id, share = share)
            runCurrent()

            viewModel.onEvent(SessionDetailEvent.ShareClicked)

            assertEquals(
                listOf("Compose previews that earn their place · Sat, 23 Jan 2027, 9:15 AM EAT · Hall A · Android254"),
                share.shared,
            )
        }

    @Test
    fun `speaker and resource clicks send their effects`() =
        runTest {
            val viewModel = viewModel(Fixtures.openingTalk.id)
            val effects = mutableListOf<SessionDetailEffect>()
            backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.effects.flow.toList(effects) }
            runCurrent()

            viewModel.onEvent(SessionDetailEvent.SpeakerClicked(MemberId("member-1")))
            viewModel.onEvent(SessionDetailEvent.ResourceClicked("https://example.com/slides"))
            runCurrent()

            assertEquals(
                listOf(
                    SessionDetailEffect.OpenMember(MemberId("member-1")),
                    SessionDetailEffect.OpenLink("https://example.com/slides"),
                ),
                effects,
            )
        }

    private fun phaseOf(viewModel: SessionDetailViewModel): Phase = assertIs<SessionDetailUiState.Content>(viewModel.state.value).phase

    private fun TestScope.viewModel(
        id: SessionId,
        conditions: FakeConditions = FakeConditions(),
        events: FakeEventRepository = FakeEventRepository(conditions = conditions),
        saved: FakeSavedSessionRepository = FakeSavedSessionRepository(),
        share: FakeShareService = FakeShareService(),
    ): SessionDetailViewModel {
        val scheduler = testScheduler
        val clock =
            object : Clock {
                override fun now(): Instant = start + scheduler.currentTime.milliseconds
            }
        return SessionDetailViewModel(events, saved, FakeMemberRepository(FakeSession()), share, clock, id)
    }
}
