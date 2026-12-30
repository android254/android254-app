package ke.kotlinke.android254.debug

import ke.kotlinke.android254.core.domain.result.DomainError
import ke.kotlinke.android254.core.testing.conditions.EventDayScenario
import ke.kotlinke.android254.core.testing.conditions.FakeConditions
import ke.kotlinke.android254.core.testing.conditions.FakeConditionsState
import ke.kotlinke.android254.core.testing.conditions.RsvpScenario
import ke.kotlinke.android254.core.testing.conditions.ViewerRole
import ke.kotlinke.android254.core.testing.fakes.FakeCheckInTimes
import ke.kotlinke.android254.core.testing.fixtures.Fixtures
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Clock
import kotlin.time.Duration.Companion.seconds
import kotlin.time.Instant

class DebugMenuViewModelTest {
    private val defaults =
        DebugMenuUiState(
            latency = DebugLatency.None,
            readFailure = DebugFailure.None,
            writeFailure = DebugFailure.None,
            offline = false,
            smallPages = false,
            rsvpScenario = RsvpScenario.Going,
            eventDay = null,
            viewerRole = ViewerRole.Organiser,
        )

    @Test
    fun `latency selection applies to the state and the conditions`() {
        val conditions = FakeConditions()
        val viewModel = DebugMenuViewModel(conditions)

        viewModel.onEvent(DebugMenuEvent.LatencySelected(DebugLatency.Long))

        assertEquals(DebugLatency.Long, viewModel.state.value.latency)
        assertEquals(3.seconds, conditions.state.value.latency)
    }

    @Test
    fun `read failure selection applies to the state and the conditions`() {
        val conditions = FakeConditions()
        val viewModel = DebugMenuViewModel(conditions)

        viewModel.onEvent(DebugMenuEvent.ReadFailureSelected(DebugFailure.Network))

        assertEquals(DebugFailure.Network, viewModel.state.value.readFailure)
        assertEquals(DomainError.Network, conditions.state.value.readFailure)
    }

    @Test
    fun `write failure selection applies to the state and the conditions`() {
        val conditions = FakeConditions()
        val viewModel = DebugMenuViewModel(conditions)

        viewModel.onEvent(DebugMenuEvent.WriteFailureSelected(DebugFailure.Forbidden))

        assertEquals(DebugFailure.Forbidden, viewModel.state.value.writeFailure)
        assertEquals(DomainError.Forbidden, conditions.state.value.writeFailure)
    }

    @Test
    fun `offline change applies to the state and the conditions`() {
        val conditions = FakeConditions()
        val viewModel = DebugMenuViewModel(conditions)

        viewModel.onEvent(DebugMenuEvent.OfflineChanged(true))

        assertEquals(true, viewModel.state.value.offline)
        assertEquals(true, conditions.state.value.offline)
    }

    @Test
    fun `small pages change gives a page size of 2 and back to the default`() {
        val conditions = FakeConditions()
        val viewModel = DebugMenuViewModel(conditions)

        viewModel.onEvent(DebugMenuEvent.SmallPagesChanged(true))

        assertEquals(true, viewModel.state.value.smallPages)
        assertEquals(2, conditions.state.value.pageSize)

        viewModel.onEvent(DebugMenuEvent.SmallPagesChanged(false))

        assertEquals(false, viewModel.state.value.smallPages)
        assertEquals(FakeConditionsState().pageSize, conditions.state.value.pageSize)
    }

    @Test
    fun `reset restores the default conditions and state`() {
        val conditions = FakeConditions()
        val viewModel = DebugMenuViewModel(conditions)
        viewModel.onEvent(DebugMenuEvent.LatencySelected(DebugLatency.Short))
        viewModel.onEvent(DebugMenuEvent.ReadFailureSelected(DebugFailure.Unknown))
        viewModel.onEvent(DebugMenuEvent.WriteFailureSelected(DebugFailure.Network))
        viewModel.onEvent(DebugMenuEvent.OfflineChanged(true))
        viewModel.onEvent(DebugMenuEvent.SmallPagesChanged(true))

        viewModel.onEvent(DebugMenuEvent.ResetClicked)

        assertEquals(defaults, viewModel.state.value)
        assertEquals(FakeConditionsState(), conditions.state.value)
    }

    @Test
    fun `rsvp scenario selection is exposed and reset restores going`() {
        val conditions = FakeConditions()
        val viewModel = DebugMenuViewModel(conditions)

        viewModel.onEvent(DebugMenuEvent.RsvpScenarioSelected(RsvpScenario.TimeoutWithSuccess))

        assertEquals(RsvpScenario.TimeoutWithSuccess, viewModel.state.value.rsvpScenario)
        assertEquals(RsvpScenario.TimeoutWithSuccess, conditions.state.value.rsvpScenario)

        viewModel.onEvent(DebugMenuEvent.ResetClicked)

        assertEquals(RsvpScenario.Going, viewModel.state.value.rsvpScenario)
        assertEquals(null, conditions.state.value.rsvpScenario)
    }

    @Test
    fun `viewer role selection is exposed and reset restores organiser`() {
        val conditions = FakeConditions()
        val viewModel = DebugMenuViewModel(conditions)

        viewModel.onEvent(DebugMenuEvent.ViewerRoleSelected(ViewerRole.Member))

        assertEquals(ViewerRole.Member, viewModel.state.value.viewerRole)
        assertEquals(ViewerRole.Member, conditions.state.value.viewerRole)

        viewModel.onEvent(DebugMenuEvent.ResetClicked)

        assertEquals(ViewerRole.Organiser, viewModel.state.value.viewerRole)
        assertEquals(ViewerRole.Organiser, conditions.state.value.viewerRole)
    }

    @Test
    fun `event day selection is exposed and reset turns it off`() {
        val conditions = FakeConditions()
        val viewModel = DebugMenuViewModel(conditions)

        viewModel.onEvent(DebugMenuEvent.EventDaySelected(EventDayScenario.CheckInOpen))

        assertEquals(EventDayScenario.CheckInOpen, viewModel.state.value.eventDay)
        assertEquals(EventDayScenario.CheckInOpen, conditions.state.value.eventDay)

        viewModel.onEvent(DebugMenuEvent.ResetClicked)

        assertEquals(null, viewModel.state.value.eventDay)
        assertEquals(null, conditions.state.value.eventDay)
    }

    @Test
    fun `check me in checks the member's ticket in and reset undoes it`() {
        val now = Instant.parse("2027-01-23T06:41:00Z")
        val checkInTimes = FakeCheckInTimes()
        val viewModel =
            DebugMenuViewModel(
                conditions = FakeConditions(),
                checkInTimes = checkInTimes,
                clock =
                    object : Clock {
                        override fun now(): Instant = now
                    },
            )

        viewModel.onEvent(DebugMenuEvent.CheckMeInClicked)

        assertEquals(mapOf(Fixtures.meTicket.id to now), checkInTimes.state.value)

        viewModel.onEvent(DebugMenuEvent.ResetClicked)

        assertEquals(emptyMap(), checkInTimes.state.value)
    }

    @Test
    fun `cancelled event race scenario is selectable and reset clears its event`() {
        val conditions = FakeConditions()
        val viewModel = DebugMenuViewModel(conditions)

        viewModel.onEvent(DebugMenuEvent.RsvpScenarioSelected(RsvpScenario.CancelledEventRace))

        assertEquals(RsvpScenario.CancelledEventRace, viewModel.state.value.rsvpScenario)
        assertEquals(RsvpScenario.CancelledEventRace, conditions.state.value.rsvpScenario)

        viewModel.onEvent(DebugMenuEvent.ResetClicked)

        assertEquals(null, conditions.state.value.eventCancelledDuringWrite)
        assertEquals(null, conditions.state.value.rsvpScenario)
    }

    @Test
    fun `a view model built on changed conditions shows them`() {
        val conditions =
            FakeConditions(
                FakeConditionsState(
                    latency = 3.seconds,
                    readFailure = DomainError.Forbidden,
                    writeFailure = DomainError.Unknown(null),
                    offline = true,
                    pageSize = 2,
                    rsvpScenario = RsvpScenario.Waitlisted,
                ),
            )

        val viewModel = DebugMenuViewModel(conditions)

        assertEquals(
            DebugMenuUiState(
                latency = DebugLatency.Long,
                readFailure = DebugFailure.Forbidden,
                writeFailure = DebugFailure.Unknown,
                offline = true,
                smallPages = true,
                rsvpScenario = RsvpScenario.Waitlisted,
                eventDay = null,
                viewerRole = ViewerRole.Organiser,
            ),
            viewModel.state.value,
        )
    }
}
