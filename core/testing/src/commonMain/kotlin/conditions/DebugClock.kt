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
