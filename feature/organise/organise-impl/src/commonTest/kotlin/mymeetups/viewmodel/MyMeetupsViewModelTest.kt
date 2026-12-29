package ke.kotlinke.android254.feature.organise.impl.mymeetups.viewmodel

import ke.kotlinke.android254.core.domain.result.DomainError
import ke.kotlinke.android254.core.testing.conditions.FakeConditions
import ke.kotlinke.android254.core.testing.conditions.FakeConditionsState
import ke.kotlinke.android254.core.testing.fakes.FakeClipboardService
import ke.kotlinke.android254.core.testing.fakes.FakeManagedEventRepository
import ke.kotlinke.android254.core.testing.fixtures.OrganiserFixtures
import ke.kotlinke.android254.feature.organise.api.ManageMeetupKey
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
import kotlin.test.assertTrue
import kotlin.time.Clock
import kotlin.time.Instant

class MyMeetupsViewModelTest {
    @BeforeTest
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
    }

    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `meetups are grouped into drafts, upcoming and earlier`() =
        runTest {
            val state = opened().state.value

            assertEquals(listOf(OrganiserFixtures.draft.id.value), state.drafts.map { it.id })
            assertEquals(listOf(OrganiserFixtures.upcoming.id.value), state.upcoming.map { it.id })
            assertEquals(
                setOf(OrganiserFixtures.past.id.value, OrganiserFixtures.cancelled.id.value),
                state.earlier.map { it.id }.toSet(),
            )
        }

    @Test
    fun `meetups to come show their time, and earlier ones their year`() =
        runTest {
            val state = opened().state.value

            assertEquals(Triple("JAN", "23", "9:00 AM"), state.upcoming.single().date())
            assertEquals(Triple("MAR", "20", "9:00 AM"), state.drafts.single().date())
            assertEquals(
                mapOf(OrganiserFixtures.past.id.value to "2026", OrganiserFixtures.cancelled.id.value to "2027"),
                state.earlier.associate { it.id to it.timeOrYear },
            )
        }

    @Test
    fun `a meetup opens its own page`() =
        runTest {
            val viewModel = opened()

            viewModel.onEvent(MyMeetupsEvent.MeetupClicked("event-1"))

            assertEquals(MyMeetupsEffect.Navigate(ManageMeetupKey("event-1")), viewModel.effects.flow.first())
        }

    @Test
    fun `the calendar link is copied`() =
        runTest {
            val clipboard = FakeClipboardService()
            val viewModel = opened(clipboard = clipboard)
            assertTrue(viewModel.state.value.hasCalendar)

            viewModel.onEvent(MyMeetupsEvent.CopyCalendarClicked)

            assertEquals(MyMeetupsEffect.CalendarCopied, viewModel.effects.flow.first())
            assertEquals(listOf("https://example.com/calendar.ics"), clipboard.copied)
        }

    @Test
    fun `a first load that fails offers a retry`() =
        runTest {
            val conditions = FakeConditions(FakeConditionsState(writeFailure = DomainError.Network))
            val viewModel = opened(FakeManagedEventRepository(conditions = conditions))
            assertTrue(viewModel.state.value.failed)
            assertTrue(viewModel.state.value.offline)

            conditions.set(FakeConditionsState())
            viewModel.onEvent(MyMeetupsEvent.RetryClicked)

            assertFalse(viewModel.state.value.failed)
            assertEquals(1, viewModel.state.value.upcoming.size)
        }

    @Test
    fun `a problem on the backend is not blamed on the connection`() =
        runTest {
            val conditions = FakeConditions(FakeConditionsState(writeFailure = DomainError.NotFound))
            val viewModel = opened(FakeManagedEventRepository(conditions = conditions))

            assertTrue(viewModel.state.value.failed)
            assertFalse(viewModel.state.value.offline)
        }

    @Test
    fun `a later load that fails keeps the list and says so`() =
        runTest {
            val conditions = FakeConditions()
            val viewModel = opened(FakeManagedEventRepository(conditions = conditions))
            conditions.set(FakeConditionsState(offline = true))

            viewModel.onEvent(MyMeetupsEvent.Opened)

            assertEquals(MyMeetupsEffect.RefreshFailed(offline = true), viewModel.effects.flow.first())
            assertFalse(viewModel.state.value.failed)
            assertEquals(1, viewModel.state.value.upcoming.size)
        }

    private fun MeetupRow.date() = Triple(month, day, timeOrYear)

    private fun opened(
        repository: FakeManagedEventRepository = FakeManagedEventRepository(),
        clipboard: FakeClipboardService = FakeClipboardService(),
    ): MyMeetupsViewModel =
        MyMeetupsViewModel(
            repository = repository,
            clipboard = clipboard,
            clock =
                object : Clock {
                    override fun now(): Instant = Instant.parse("2027-01-10T09:00:00Z")
                },
        ).apply { onEvent(MyMeetupsEvent.Opened) }
}
