package ke.kotlinke.android254.feature.organise.impl.agenda.viewmodel

import ke.kotlinke.android254.core.domain.ids.EventId
import ke.kotlinke.android254.core.domain.result.DomainError
import ke.kotlinke.android254.core.testing.conditions.FakeConditions
import ke.kotlinke.android254.core.testing.conditions.FakeConditionsState
import ke.kotlinke.android254.core.testing.fakes.FakeAgendaRepository
import ke.kotlinke.android254.core.testing.fakes.FakeManagedEventRepository
import ke.kotlinke.android254.core.testing.fixtures.Fixtures
import ke.kotlinke.android254.core.testing.fixtures.OrganiserFixtures
import ke.kotlinke.android254.feature.organise.api.SessionFormKey
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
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
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Instant

class AgendaViewModelTest {
    private val eventId = OrganiserFixtures.upcoming.id
    private val opening = Fixtures.openingTalk
    private val tea = Fixtures.teaBreak
    private val panel = Fixtures.testingPanel
    private val closing = Fixtures.onDeviceTalk
    private val conditions = FakeConditions()
    private val agenda = FakeAgendaRepository(conditions = conditions)
    private var now = Instant.parse("2027-01-20T09:00:00Z")
    private val clock =
        object : Clock {
            override fun now(): Instant = now
        }

    @BeforeTest
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
    }

    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `the agenda is listed in order`() =
        runTest {
            val state = opened().state.value

            assertEquals(listOf(opening, tea, panel, closing).map { it.title }, state.items.map { it.title })
            assertEquals("9:15 AM – 9:45 AM EAT", state.items.first().time)
            assertTrue(state.open)
        }

    @Test
    fun `the first can't move up and the last can't move down`() =
        runTest {
            val items = opened().state.value.items

            assertFalse(items.first().canMoveUp)
            assertTrue(items.first().canMoveDown)
            assertTrue(items.last().canMoveUp)
            assertFalse(items.last().canMoveDown)
        }

    @Test
    fun `what already started stays where it is`() =
        runTest {
            now = panel.startsAt
            val items = opened().state.value.items

            assertEquals(listOf(false, false, false, false), items.map { it.canMoveDown })
            assertEquals(listOf(false, false, false, false), items.map { it.canMoveUp })
        }

    @Test
    fun `a session moves up`() =
        runTest {
            val viewModel = opened()

            viewModel.onEvent(AgendaEvent.MoveUpClicked(closing.id.value))

            assertEquals(listOf(opening, tea, closing, panel).map { it.title }, viewModel.titles())
            assertNull(viewModel.state.value.changingId)
        }

    @Test
    fun `a session moves down`() =
        runTest {
            val viewModel = opened()

            viewModel.onEvent(AgendaEvent.MoveDownClicked(opening.id.value))

            assertEquals(listOf(tea, opening, panel, closing).map { it.title }, viewModel.titles())
        }

    @Test
    fun `removing asks first`() =
        runTest {
            val viewModel = opened()

            viewModel.onEvent(AgendaEvent.RemoveClicked(panel.id.value))
            assertEquals(4, viewModel.titles().size)
            viewModel.onEvent(AgendaEvent.RemoveConfirmed)

            assertEquals(AgendaEffect.Removed, viewModel.effects.flow.first())
            assertEquals(listOf(opening, tea, closing).map { it.title }, viewModel.titles())
        }

    @Test
    fun `a session opens its form`() =
        runTest {
            val viewModel = opened()

            viewModel.onEvent(AgendaEvent.ItemClicked(panel.id.value))

            assertEquals(AgendaEffect.Navigate(SessionFormKey(eventId.value, panel.id.value)), viewModel.effects.flow.first())
        }

    @Test
    fun `a break is added after what was picked and the rest moves`() =
        runTest {
            val viewModel = opened()
            viewModel.onEvent(AgendaEvent.AddBreakClicked("Lunch"))
            viewModel.editBreak { copy(minutes = 30, after = panel.id.value) }

            viewModel.onEvent(AgendaEvent.BreakSaveClicked)

            assertEquals(AgendaEffect.BreakSaved, viewModel.effects.flow.first())
            assertNull(viewModel.state.value.breakForm)
            assertEquals(listOf(opening.title, tea.title, panel.title, "Lunch", closing.title), viewModel.titles())
            assertEquals(closing.startsAt + 30.minutes, agenda.sessionsOf(eventId).last().startsAt)
        }

    @Test
    fun `a break can go anywhere before the meetup and only later during it`() =
        runTest {
            assertEquals(listOf(null, opening.title, tea.title, panel.title, closing.title), places())
            now = panel.startsAt

            assertEquals(listOf<String?>(panel.title, closing.title), places())
        }

    @Test
    fun `changing a break moves what comes after it`() =
        runTest {
            val viewModel = opened()
            viewModel.onEvent(AgendaEvent.ItemClicked(tea.id.value))
            assertEquals(
                15,
                viewModel.state.value.breakForm
                    ?.minutes,
            )

            viewModel.editBreak { copy(minutes = 20) }
            viewModel.onEvent(AgendaEvent.BreakSaveClicked)

            assertEquals(panel.startsAt + 5.minutes, agenda.sessionsOf(eventId).first { it.id == panel.id }.startsAt)
        }

    @Test
    fun `removing a break closes its gap`() =
        runTest {
            val viewModel = opened()

            viewModel.onEvent(AgendaEvent.RemoveClicked(tea.id.value))
            viewModel.onEvent(AgendaEvent.RemoveConfirmed)

            assertEquals(opening.endsAt, agenda.sessionsOf(eventId).first { it.id == panel.id }.startsAt)
        }

    @Test
    fun `a break that is over can't be changed`() =
        runTest {
            now = panel.startsAt
            val viewModel = opened()

            viewModel.onEvent(AgendaEvent.ItemClicked(tea.id.value))

            assertNull(viewModel.state.value.breakForm)
        }

    @Test
    fun `a break that couldn't be saved stays open`() =
        runTest {
            val viewModel = opened()
            viewModel.onEvent(AgendaEvent.AddBreakClicked("Lunch"))
            conditions.set(FakeConditionsState(offline = true))

            viewModel.onEvent(AgendaEvent.BreakSaveClicked)

            val form = viewModel.state.value.breakForm
            assertEquals(BreakProblem.Offline, form?.problem)
            assertEquals("Lunch", form?.title)
            assertEquals(true, form?.canSave)
        }

    private fun places(): List<String?> =
        opened()
            .apply { onEvent(AgendaEvent.AddBreakClicked("Lunch")) }
            .state.value.breakForm
            ?.places
            .orEmpty()
            .map { it.title }

    private fun AgendaViewModel.editBreak(change: BreakForm.() -> BreakForm) {
        onEvent(AgendaEvent.BreakChanged(checkNotNull(state.value.breakForm).change()))
    }

    @Test
    fun `an ended meetup's agenda can't be changed`() =
        runTest {
            now = OrganiserFixtures.upcoming.endsAt

            assertFalse(opened().state.value.open)
        }

    @Test
    fun `a draft starts empty`() =
        runTest {
            val state = opened(OrganiserFixtures.draft.id).state.value

            assertTrue(state.open)
            assertEquals(emptyList(), state.items)
        }

    @Test
    fun `offline says so and keeps the order`() =
        runTest {
            val viewModel = opened()
            conditions.set(FakeConditionsState(offline = true))

            viewModel.onEvent(AgendaEvent.MoveUpClicked(closing.id.value))

            assertEquals(AgendaEffect.ChangeFailed(offline = true), viewModel.effects.flow.first())
            assertEquals(listOf(opening, tea, panel, closing).map { it.title }, viewModel.titles())
            assertNull(viewModel.state.value.changingId)
        }

    @Test
    fun `a refused change shows the latest agenda`() =
        runTest {
            val viewModel = opened()
            conditions.set(FakeConditionsState(writeFailure = DomainError.Conflict("started")))

            viewModel.onEvent(AgendaEvent.MoveUpClicked(closing.id.value))

            assertEquals(AgendaEffect.ChangeRefused, viewModel.effects.flow.first())
        }

    @Test
    fun `it can be loaded again after a failure`() =
        runTest {
            conditions.set(FakeConditionsState(offline = true))
            val viewModel = opened()
            assertTrue(viewModel.state.value.failed)
            conditions.set(FakeConditionsState())

            viewModel.onEvent(AgendaEvent.RetryClicked)

            assertFalse(viewModel.state.value.failed)
            assertEquals(4, viewModel.titles().size)
        }

    private fun opened(id: EventId = eventId): AgendaViewModel = AgendaViewModel(id, agenda, FakeManagedEventRepository(conditions = conditions, clock = clock), clock).apply { onEvent(AgendaEvent.Opened) }

    private fun AgendaViewModel.titles(): List<String> = state.value.items.map { it.title }
}
