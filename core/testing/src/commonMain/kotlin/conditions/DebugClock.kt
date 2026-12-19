package ke.kotlinke.android254.core.testing.conditions

import ke.kotlinke.android254.core.testing.fixtures.Fixtures
import kotlin.time.Clock
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Instant

fun EventDayScenario.clockStart(): Instant =
    when (this) {
        EventDayScenario.BeforeDoors -> Fixtures.meetup.doorsOpenAt - 30.minutes
        EventDayScenario.CheckInOpen -> Fixtures.meetup.startsAt + 20.minutes
        EventDayScenario.CheckInClosed -> Fixtures.meetup.endsAt + 30.minutes
    }

/**
 * The app's clock in demo and debug builds. While [FakeConditionsState.eventDay] is off it is the real clock. Once a
 * scenario is picked it reads the chosen time on the meetup's day ([clockStart]) and keeps ticking from there, so
 * two reads a minute apart are a minute apart.
 *
 * @param conditions the switchboard whose event day scenario picks the time.
 * @param realClock the clock that tells how much real time has passed since the scenario was picked.
 */
class DebugClock(
    private val conditions: FakeConditions,
    private val realClock: Clock = Clock.System,
) : Clock {
    private var scenario: EventDayScenario? = null
    private var pickedAt: Instant = Instant.DISTANT_PAST

    override fun now(): Instant {
        val real = realClock.now()
        val current = conditions.state.value.eventDay
        if (current != scenario) {
            scenario = current
            pickedAt = real
        }
        return current?.let { it.clockStart() + (real - pickedAt) } ?: real
    }
}
