package ke.kotlinke.android254.feature.organise.impl.agenda.viewmodel

import ke.kotlinke.android254.core.domain.events.Session
import ke.kotlinke.android254.core.domain.ids.EventId
import ke.kotlinke.android254.core.domain.organiser.models.TimesFormDomain
import ke.kotlinke.android254.core.domain.result.DomainError
import ke.kotlinke.android254.core.testing.conditions.FakeConditions
import ke.kotlinke.android254.core.testing.conditions.FakeConditionsState
import ke.kotlinke.android254.core.testing.fakes.FakeAgendaRepository
import ke.kotlinke.android254.core.testing.fakes.FakeManagedEventRepository
import ke.kotlinke.android254.core.testing.fixtures.Fixtures
import ke.kotlinke.android254.core.testing.fixtures.OrganiserFixtures
import ke.kotlinke.android254.feature.organise.api.SessionFormKey
import ke.kotlinke.android254.feature.organise.impl.timeRangeLabel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlinx.datetime.LocalTime
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Clock
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds
import kotlin.time.Instant

class AgendaViewModelTest {
    private val eventId = OrganiserFixtures.upcoming.id
    private val opening = Fixtures.openingTalk
    private val tea = Fixtures.teaBreak
    private val panel = Fixtures.testingPanel
    private val closing = Fixtures.onDeviceTalk
    private val conditions = FakeConditions()
    private val viewModels = mutableListOf<AgendaViewModel>()
    private var now = Instant.parse("2027-01-20T09:00:00Z")
    private val clock =
        object : Clock {
            override fun now(): Instant = now
        }
    private val agenda = FakeAgendaRepository(conditions = conditions, clock = clock)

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
        agendaTest {
            val state = opened().state.value

            assertEquals(listOf(opening, tea, panel, closing).map { it.title }, state.items.map { it.title })
            assertEquals("9:15 AM – 9:45 AM EAT", state.items.first().time)
            assertTrue(state.open)
        }

    @Test
    fun `the first can't move up and the last can't move down`() =
        agendaTest {
            val items = opened().state.value.items

            assertFalse(items.first().canMoveUp)
            assertTrue(items.first().canMoveDown)
            assertTrue(items.last().canMoveUp)
            assertFalse(items.last().canMoveDown)
        }

    @Test
    fun `what already started stays where it is`() =
        agendaTest {
            now = panel.startsAt
            val items = opened().state.value.items

            assertEquals(listOf(false, false, false, false), items.map { it.canMoveDown })
            assertEquals(listOf(false, false, false, false), items.map { it.canMoveUp })
        }

    @Test
    fun `a session moves up`() =
        agendaTest {
            val viewModel = opened()

            viewModel.onEvent(AgendaEvent.MoveUpClicked(closing.id.value))

            assertEquals(listOf(opening, tea, closing, panel).map { it.title }, viewModel.titles())
            assertNull(viewModel.state.value.changingId)
        }

    @Test
    fun `a session moves down`() =
        agendaTest {
            val viewModel = opened()

            viewModel.onEvent(AgendaEvent.MoveDownClicked(opening.id.value))

            assertEquals(listOf(tea, opening, panel, closing).map { it.title }, viewModel.titles())
        }

    @Test
    fun `removing asks first`() =
        agendaTest {
            val viewModel = opened()

            viewModel.onEvent(AgendaEvent.RemoveClicked(panel.id.value))
            assertEquals(4, viewModel.titles().size)
            viewModel.onEvent(AgendaEvent.RemoveConfirmed)

            assertEquals(AgendaEffect.Removed, viewModel.effects.flow.first())
            assertEquals(listOf(opening, tea, closing).map { it.title }, viewModel.titles())
        }

    @Test
    fun `a session opens its form`() =
        agendaTest {
            val viewModel = opened()

            viewModel.onEvent(AgendaEvent.ItemClicked(panel.id.value))

            assertEquals(AgendaEffect.Navigate(SessionFormKey(eventId.value, panel.id.value)), viewModel.effects.flow.first())
        }

    @Test
    fun `a break is added after what was picked and the rest moves`() =
        agendaTest {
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
        agendaTest {
            assertEquals(listOf(null, opening.title, tea.title, panel.title, closing.title), places())
            now = panel.startsAt

            assertEquals(listOf<String?>(panel.title, closing.title), places())
        }

    @Test
    fun `changing a break moves what comes after it`() =
        agendaTest {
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
        agendaTest {
            val viewModel = opened()

            viewModel.onEvent(AgendaEvent.RemoveClicked(tea.id.value))
            viewModel.onEvent(AgendaEvent.RemoveConfirmed)

            assertEquals(opening.endsAt, agenda.sessionsOf(eventId).first { it.id == panel.id }.startsAt)
        }

    @Test
    fun `a break that is over can't be changed`() =
        agendaTest {
            now = panel.startsAt
            val viewModel = opened()

            viewModel.onEvent(AgendaEvent.ItemClicked(tea.id.value))

            assertNull(viewModel.state.value.breakForm)
        }

    @Test
    fun `a break that couldn't be saved stays open`() =
        agendaTest {
            val viewModel = opened()
            viewModel.onEvent(AgendaEvent.AddBreakClicked("Lunch"))
            conditions.set(FakeConditionsState(offline = true))

            viewModel.onEvent(AgendaEvent.BreakSaveClicked)

            val form = viewModel.state.value.breakForm
            assertEquals(BreakProblem.Offline, form?.problem)
            assertEquals("Lunch", form?.title)
            assertEquals(true, form?.canSave)
        }

    @Test
    fun `nothing can be started before the day`() =
        agendaTest {
            val state = opened().state.value

            assertFalse(state.running)
            assertNull(state.nextUp)
            assertFalse(state.items.any { it.canStart })
        }

    @Test
    fun `on the day the next one to start is offered`() =
        agendaTest {
            now = opening.startsAt
            val state = opened().state.value

            assertTrue(state.running)
            assertFalse(state.picked)
            assertEquals(tea.title, state.nextUp?.title)
            assertEquals(listOf(opening.title), state.items.filter { it.live }.map { it.title })
        }

    @Test
    fun `what is started is live until the next one starts`() =
        agendaTest {
            now = opening.startsAt
            val viewModel = opened()

            startAndSave(viewModel, panel.id.value)

            assertEquals(AgendaEffect.Started(panel.title), viewModel.effects.flow.first())
            assertNull(viewModel.state.value.timesForm)
            val state = viewModel.state.value
            assertEquals(listOf(panel.title), state.items.filter { it.live }.map { it.title })
            assertEquals(tea.title, state.nextUp?.title)
            assertFalse(state.items.first { it.live }.canStart)
        }

    @Test
    fun `the planned times can be followed again`() =
        agendaTest {
            now = opening.startsAt
            val viewModel = opened()
            startAndSave(viewModel, panel.id.value, moveLater = false)

            viewModel.onEvent(AgendaEvent.PlannedTimesClicked)

            val state = viewModel.state.value
            assertFalse(state.picked)
            assertEquals(listOf(opening.title), state.items.filter { it.live }.map { it.title })
        }

    @Test
    fun `starting late shows the new times first and then moves everything after it`() =
        agendaTest {
            now = opening.startsAt + 20.minutes
            val viewModel = opened()

            viewModel.onEvent(AgendaEvent.StartClicked(opening.id.value))
            assertEquals(
                true,
                viewModel.state.value.timesForm
                    ?.loading,
            )
            previewed()

            val form = viewModel.state.value.timesForm
            assertEquals(listOf(opening, tea, panel, closing).map { it.title }, form?.changes?.map { it.title })
            assertEquals(TimeChange(opening.title, "9:15 AM – 9:45 AM EAT", "9:35 AM – 10:05 AM EAT"), form?.changes?.first())
            assertEquals(closing.startsAt, savedClosing().startsAt)

            viewModel.onEvent(AgendaEvent.TimesSaveClicked)

            assertEquals(closing.startsAt + 20.minutes, savedClosing().startsAt)
        }

    @Test
    fun `the times can stay as they are when something starts`() =
        agendaTest {
            now = opening.startsAt + 20.minutes
            val viewModel = opened()

            startAndSave(viewModel, opening.id.value, moveLater = false)

            assertEquals(AgendaEffect.Started(opening.title), viewModel.effects.flow.first())
            assertEquals(closing.startsAt, savedClosing().startsAt)
        }

    @Test
    fun `a session that runs over moves the rest`() =
        agendaTest {
            now = opening.startsAt + 20.minutes
            val viewModel = opened()

            viewModel.onEvent(AgendaEvent.TimesClicked(opening.id.value))
            assertEquals(
                false,
                viewModel.state.value.timesForm
                    ?.canSave,
            )
            viewModel.editTimes { copy(endsAt = endsAt + 5.minutes) }
            previewed()
            viewModel.onEvent(AgendaEvent.TimesSaveClicked)

            assertEquals(AgendaEffect.TimesSaved, viewModel.effects.flow.first())
            assertEquals(closing.startsAt + 5.minutes, savedClosing().startsAt)
        }

    @Test
    fun `what is planned for now waits to be started and its start can still move`() =
        agendaTest {
            now = opening.startsAt + 1.minutes
            val viewModel = opened()
            assertEquals(
                opening.title,
                viewModel.state.value.waitingToStart
                    ?.title,
            )
            assertEquals(
                listOf(opening.title),
                viewModel.state.value.items
                    .filter { it.plannedForNow }
                    .map { it.title },
            )

            viewModel.onEvent(AgendaEvent.TimesClicked(opening.id.value))
            viewModel.pick(TimesPicker.Start, LocalTime(9, 25))
            previewed()
            viewModel.onEvent(AgendaEvent.TimesSaveClicked)

            assertEquals(AgendaEffect.TimesSaved, viewModel.effects.flow.first())
            val moved = agenda.sessionsOf(eventId).first { it.id == opening.id }
            assertEquals(opening.startsAt + 10.minutes to opening.endsAt + 10.minutes, moved.startsAt to moved.endsAt)
            assertEquals(closing.startsAt + 10.minutes, savedClosing().startsAt)
        }

    @Test
    fun `only the end of what was started can change`() =
        agendaTest {
            now = opening.startsAt
            val viewModel = opened()
            startAndSave(viewModel, opening.id.value)

            viewModel.onEvent(AgendaEvent.TimesClicked(opening.id.value))

            assertNull(viewModel.state.value.waitingToStart)
            assertFalse(
                viewModel.state.value.items
                    .any { it.plannedForNow },
            )
            assertEquals(
                false,
                viewModel.state.value.timesForm
                    ?.canMoveStart,
            )
        }

    @Test
    fun `an exact end can be picked`() =
        agendaTest {
            val viewModel = opened()
            viewModel.onEvent(AgendaEvent.TimesClicked(opening.id.value))

            viewModel.pick(TimesPicker.End, LocalTime(9, 52))
            previewed()

            val form = viewModel.state.value.timesForm
            assertNull(form?.picker)
            assertEquals("9:15 AM – 9:52 AM EAT", form?.changes?.first()?.after)
        }

    @Test
    fun `an end before the start says it is too short`() =
        agendaTest {
            val viewModel = opened()
            viewModel.onEvent(AgendaEvent.TimesClicked(opening.id.value))

            viewModel.pick(TimesPicker.End, LocalTime(9, 0))
            previewed()

            val form = viewModel.state.value.timesForm
            assertEquals(TimesProblem.TooShort, form?.problem)
            assertEquals(false, form?.canSave)
        }

    private fun AgendaViewModel.pick(
        picker: TimesPicker,
        time: LocalTime,
    ) {
        onEvent(AgendaEvent.TimesPickerOpened(picker))
        onEvent(AgendaEvent.TimePicked(time))
    }

    @Test
    fun `only the latest times asked for are shown`() =
        agendaTest {
            val viewModel = opened()
            viewModel.onEvent(AgendaEvent.TimesClicked(closing.id.value))

            viewModel.editTimes { copy(endsAt = endsAt + 5.minutes) }
            viewModel.editTimes { copy(endsAt = endsAt + 5.minutes) }
            previewed()

            val form = viewModel.state.value.timesForm
            assertEquals(timeRangeLabel(closing.startsAt, closing.endsAt + 10.minutes), form?.changes?.single()?.after)
        }

    @Test
    fun `times that overlap can't be saved`() =
        agendaTest {
            val viewModel = opened()
            viewModel.onEvent(AgendaEvent.TimesClicked(opening.id.value))

            viewModel.editTimes { copy(endsAt = endsAt + 5.minutes, moveLater = false) }
            previewed()

            assertEquals(
                TimesProblem.Overlap,
                viewModel.state.value.timesForm
                    ?.problem,
            )
            assertEquals(
                false,
                viewModel.state.value.timesForm
                    ?.canSave,
            )
        }

    @Test
    fun `new times can be worked out again after being offline`() =
        agendaTest {
            val viewModel = opened()
            viewModel.onEvent(AgendaEvent.TimesClicked(opening.id.value))
            conditions.set(FakeConditionsState(offline = true))
            viewModel.editTimes { copy(endsAt = endsAt + 5.minutes) }
            previewed()
            assertEquals(
                TimesProblem.Offline,
                viewModel.state.value.timesForm
                    ?.problem,
            )

            conditions.set(FakeConditionsState())
            viewModel.editTimes { this }
            previewed()

            assertEquals(
                true,
                viewModel.state.value.timesForm
                    ?.canSave,
            )
        }

    @Test
    fun `times another organiser changed first are not moved again`() =
        agendaTest {
            val viewModel = opened()
            viewModel.onEvent(AgendaEvent.TimesClicked(opening.id.value))
            viewModel.editTimes { copy(endsAt = endsAt + 5.minutes) }
            previewed()
            agenda.changeTimes(eventId, opening.id, TimesFormDomain(opening.startsAt, opening.endsAt + 5.minutes, opening.startsAt, opening.endsAt, moveLater = true))

            viewModel.onEvent(AgendaEvent.TimesSaveClicked)

            assertEquals(AgendaEffect.ChangeRefused, viewModel.effects.flow.first())
            assertNull(viewModel.state.value.timesForm)
            assertEquals(closing.startsAt + 5.minutes, savedClosing().startsAt)
        }

    private fun TestScope.startAndSave(
        viewModel: AgendaViewModel,
        id: String,
        moveLater: Boolean = true,
    ) {
        viewModel.onEvent(AgendaEvent.StartClicked(id))
        viewModel.editTimes { copy(moveLater = moveLater) }
        previewed()
        viewModel.onEvent(AgendaEvent.TimesSaveClicked)
    }

    private fun TestScope.previewed() {
        advanceTimeBy(1.seconds)
    }

    private fun AgendaViewModel.editTimes(change: TimesForm.() -> TimesForm) {
        onEvent(AgendaEvent.TimesChanged(checkNotNull(state.value.timesForm).change()))
    }

    private fun savedClosing(): Session = agenda.sessionsOf(eventId).first { it.id == closing.id }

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
        agendaTest {
            now = OrganiserFixtures.upcoming.endsAt

            assertFalse(opened().state.value.open)
        }

    @Test
    fun `a draft starts empty`() =
        agendaTest {
            val state = opened(OrganiserFixtures.draft.id).state.value

            assertTrue(state.open)
            assertEquals(emptyList(), state.items)
        }

    @Test
    fun `offline says so and keeps the order`() =
        agendaTest {
            val viewModel = opened()
            conditions.set(FakeConditionsState(offline = true))

            viewModel.onEvent(AgendaEvent.MoveUpClicked(closing.id.value))

            assertEquals(AgendaEffect.ChangeFailed(offline = true), viewModel.effects.flow.first())
            assertEquals(listOf(opening, tea, panel, closing).map { it.title }, viewModel.titles())
            assertNull(viewModel.state.value.changingId)
        }

    @Test
    fun `a refused change shows the latest agenda`() =
        agendaTest {
            val viewModel = opened()
            conditions.set(FakeConditionsState(writeFailure = DomainError.Conflict("started")))

            viewModel.onEvent(AgendaEvent.MoveUpClicked(closing.id.value))

            assertEquals(AgendaEffect.ChangeRefused, viewModel.effects.flow.first())
        }

    @Test
    fun `it can be loaded again after a failure`() =
        agendaTest {
            conditions.set(FakeConditionsState(offline = true))
            val viewModel = opened()
            assertTrue(viewModel.state.value.failed)
            conditions.set(FakeConditionsState())

            viewModel.onEvent(AgendaEvent.RetryClicked)

            assertFalse(viewModel.state.value.failed)
            assertEquals(4, viewModel.titles().size)
        }

    private fun agendaTest(body: suspend TestScope.() -> Unit) =
        runTest {
            try {
                body()
            } finally {
                viewModels.forEach { it.onEvent(AgendaEvent.Paused) }
            }
        }

    private fun opened(id: EventId = eventId): AgendaViewModel =
        AgendaViewModel(id, agenda, FakeManagedEventRepository(conditions = conditions, clock = clock), clock).apply {
            viewModels += this
            onEvent(AgendaEvent.Opened)
        }

    private fun AgendaViewModel.titles(): List<String> = state.value.items.map { it.title }
}
