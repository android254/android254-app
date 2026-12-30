package ke.kotlinke.android254.debug

import ke.kotlinke.android254.core.domain.result.DomainError
import ke.kotlinke.android254.core.testing.conditions.EventDayScenario
import ke.kotlinke.android254.core.testing.conditions.FakeConditions
import ke.kotlinke.android254.core.testing.conditions.FakeConditionsState
import ke.kotlinke.android254.core.testing.conditions.RsvpScenario
import ke.kotlinke.android254.core.testing.conditions.ViewerRole
import ke.kotlinke.android254.core.testing.fakes.FakeCheckInTimes
import ke.kotlinke.android254.core.testing.fixtures.Fixtures
import ke.kotlinke.android254.core.ui.mvi.Android254ViewModel
import kotlin.time.Clock
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds

/** How long every read, write and page load waits before it answers. */
enum class DebugLatency(
    val duration: Duration,
) {
    None(Duration.ZERO),
    Short(500.milliseconds),
    Long(3.seconds),
}

/** The failure a read, page load or write reports, or [None] for no failure. */
enum class DebugFailure(
    val error: DomainError?,
) {
    None(null),
    Network(DomainError.Network),
    Forbidden(DomainError.Forbidden),
    Unknown(DomainError.Unknown(null)),
}

/** What the debug menu shows: the current conditions, as the menu can set them. */
data class DebugMenuUiState(
    val latency: DebugLatency,
    val readFailure: DebugFailure,
    val writeFailure: DebugFailure,
    val offline: Boolean,
    val smallPages: Boolean,
    val rsvpScenario: RsvpScenario,
    val eventDay: EventDayScenario?,
    val viewerRole: ViewerRole,
)

/** What the debug menu sends in. */
sealed interface DebugMenuEvent {
    data class LatencySelected(
        val latency: DebugLatency,
    ) : DebugMenuEvent

    data class ReadFailureSelected(
        val failure: DebugFailure,
    ) : DebugMenuEvent

    data class WriteFailureSelected(
        val failure: DebugFailure,
    ) : DebugMenuEvent

    data class OfflineChanged(
        val offline: Boolean,
    ) : DebugMenuEvent

    data class SmallPagesChanged(
        val enabled: Boolean,
    ) : DebugMenuEvent

    data class RsvpScenarioSelected(
        val scenario: RsvpScenario,
    ) : DebugMenuEvent

    data class EventDaySelected(
        val scenario: EventDayScenario?,
    ) : DebugMenuEvent

    data class ViewerRoleSelected(
        val role: ViewerRole,
    ) : DebugMenuEvent

    data object CheckMeInClicked : DebugMenuEvent

    data object ResetClicked : DebugMenuEvent
}

private const val SMALL_PAGE_SIZE = 2
private val DEFAULT_PAGE_SIZE = FakeConditionsState().pageSize

private fun pageSizeFor(smallPages: Boolean): Int =
    when (smallPages) {
        true -> SMALL_PAGE_SIZE
        false -> DEFAULT_PAGE_SIZE
    }

/**
 * Drives the debug menu over the one [FakeConditions] the fakes share. Each event rewrites the conditions, and the state
 * is read back from them, so the menu always shows what the fakes do.
 *
 * @param conditions the switchboard the menu changes.
 * @param checkInTimes where "Check me in" records the member's check-in, shared with the fake ticket.
 * @param clock the time a check-in is recorded at.
 */
class DebugMenuViewModel(
    private val conditions: FakeConditions,
    private val checkInTimes: FakeCheckInTimes = FakeCheckInTimes(),
    private val clock: Clock = Clock.System,
) : Android254ViewModel<DebugMenuUiState, DebugMenuEvent, Nothing>(conditions.state.value.toMenuState()) {
    override fun onEvent(event: DebugMenuEvent) {
        when (event) {
            is DebugMenuEvent.LatencySelected -> {
                change { copy(latency = event.latency.duration) }
            }

            is DebugMenuEvent.ReadFailureSelected -> {
                change { copy(readFailure = event.failure.error) }
            }

            is DebugMenuEvent.WriteFailureSelected -> {
                change { copy(writeFailure = event.failure.error) }
            }

            is DebugMenuEvent.OfflineChanged -> {
                change { copy(offline = event.offline) }
            }

            is DebugMenuEvent.SmallPagesChanged -> {
                change { copy(pageSize = pageSizeFor(event.enabled)) }
            }

            is DebugMenuEvent.RsvpScenarioSelected -> {
                change { copy(rsvpScenario = event.scenario) }
            }

            is DebugMenuEvent.EventDaySelected -> {
                change { copy(eventDay = event.scenario) }
            }

            is DebugMenuEvent.ViewerRoleSelected -> {
                change { copy(viewerRole = event.role) }
            }

            DebugMenuEvent.CheckMeInClicked -> {
                checkInTimes.record(Fixtures.meTicket.id, clock.now())
            }

            DebugMenuEvent.ResetClicked -> {
                checkInTimes.remove(Fixtures.meTicket.id)
                change { FakeConditionsState() }
            }
        }
    }

    private fun change(reduce: FakeConditionsState.() -> FakeConditionsState) {
        conditions.set(conditions.state.value.reduce())
        setState { conditions.state.value.toMenuState() }
    }
}

/**
 * Maps the conditions onto the menu. A value the menu can't show, such as a latency it doesn't offer, shows as its
 * default option.
 */
private fun FakeConditionsState.toMenuState(): DebugMenuUiState =
    DebugMenuUiState(
        latency = DebugLatency.entries.firstOrNull { it.duration == latency } ?: DebugLatency.None,
        readFailure = DebugFailure.entries.firstOrNull { it.error == readFailure } ?: DebugFailure.None,
        writeFailure = DebugFailure.entries.firstOrNull { it.error == writeFailure } ?: DebugFailure.None,
        offline = offline,
        smallPages = pageSize == SMALL_PAGE_SIZE,
        rsvpScenario = rsvpScenario ?: RsvpScenario.Going,
        eventDay = eventDay,
        viewerRole = viewerRole,
    )
