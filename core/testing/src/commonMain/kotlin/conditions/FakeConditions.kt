package ke.kotlinke.android254.core.testing.conditions

import ke.kotlinke.android254.core.domain.ids.EventId
import ke.kotlinke.android254.core.domain.result.DomainError
import ke.kotlinke.android254.core.domain.result.DomainResult
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.transformLatest
import kotlin.time.Duration

/**
 * The conditions the fake repositories simulate: how slow they are, which failures they report and whether the device
 * is offline.
 *
 * The defaults match a fast, healthy, online server with the usual page size, so a fake built without conditions
 * behaves as it does without them.
 *
 * @property latency how long each read, write or page load waits before it answers.
 * @property readFailure the failure every read and page load reports, or null for none.
 * @property writeFailure the failure every write reports, or null for none.
 * @property offline when true, writes fail with [DomainError.Network] and reads keep serving what they already hold.
 * @property pageSize how many items each page load serves.
 */
data class FakeConditionsState(
    val latency: Duration = Duration.ZERO,
    val readFailure: DomainError? = null,
    val writeFailure: DomainError? = null,
    val offline: Boolean = false,
    val pageSize: Int = 50,
    val rsvpScenario: RsvpScenario? = null,
    val eventCancelledDuringWrite: EventId? = null,
    val eventDay: EventDayScenario? = null,
    val viewerRole: ViewerRole = ViewerRole.Organiser,
)

enum class RsvpScenario {
    Going,
    Waitlisted,
    WaitlistPromoted,
    Failure,
    TimeoutWithSuccess,
    TimeoutWithoutSuccess,
    UnresolvedStatus,
    CancelledEventRace,
}

enum class ViewerRole {
    Organiser,
    Member,
}

enum class EventDayScenario {
    BeforeDoors,
    CheckInOpen,
    CheckInClosed,
}

/**
 * The shared switchboard for the fake repositories. Every fake reads its [state] on each call, so one instance can
 * slow down, break or take offline all of them at once.
 *
 * Seed it through [initial] to start with conditions already set, such as
 * `FakeConditions(FakeConditionsState(offline = true))`.
 *
 * @param initial the conditions the switchboard starts in. Defaults to a fast, healthy, online server.
 */
class FakeConditions(
    initial: FakeConditionsState = FakeConditionsState(),
) {
    private val mutableState = MutableStateFlow(initial)

    /** The current conditions. Emits the latest value on every [set]. */
    val state: StateFlow<FakeConditionsState> = mutableState.asStateFlow()

    /**
     * Replaces the conditions. Open reads pick up the change right away, and paged lists on their next page load.
     *
     * @param state the new conditions, such as `FakeConditionsState(readFailure = DomainError.Network)`.
     */
    fun set(state: FakeConditionsState) {
        mutableState.value = state
    }
}

/**
 * Runs a write under the conditions: waits for the latency, then fails with [DomainError.Network] while offline, fails
 * with the injected write failure when one is set, and otherwise returns the result of [block]. [block] doesn't run
 * when a failure is injected, so the fake's state stays unchanged.
 */
internal suspend fun <T> FakeConditions.call(block: suspend () -> DomainResult<T>): DomainResult<T> {
    delay(state.value.latency)
    val current = state.value
    return when {
        current.offline -> DomainResult.Failure(DomainError.Network)
        current.writeFailure != null -> DomainResult.Failure(current.writeFailure)
        else -> block()
    }
}

/**
 * Serves a read under the conditions. Each time the latency or the read failure changes, the read restarts: it waits
 * for the latency, then emits [whenFailed] of the failure when one is set, and otherwise emits everything in [source].
 *
 * @param whenFailed the value a read emits in place of [source] when a read failure is set.
 * @param source the fake's own data flow, used while no read failure is set.
 */
@OptIn(ExperimentalCoroutinesApi::class)
internal fun <T> FakeConditions.read(
    whenFailed: (DomainError) -> T,
    source: Flow<T>,
): Flow<T> =
    state
        .map { it.latency to it.readFailure }
        .distinctUntilChanged()
        .transformLatest { (latency, readFailure) ->
            delay(latency)
            if (readFailure != null) {
                emit(whenFailed(readFailure))
            } else {
                emitAll(source)
            }
        }
