package ke.kotlinke.android254.core.testing.conditions

import ke.kotlinke.android254.core.domain.time.Eat
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.toInstant
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Clock
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Instant

class DebugClockTest {
    private class MovingClock(
        var instant: Instant,
    ) : Clock {
        override fun now(): Instant = instant
    }

    private val realNow = Instant.parse("2026-12-19T15:00:00Z")

    private fun eat(
        hour: Int,
        minute: Int,
    ): Instant = LocalDateTime(2027, 1, 23, hour, minute).toInstant(Eat)

    private fun clockFor(
        scenario: EventDayScenario?,
        real: Clock = MovingClock(realNow),
    ) = DebugClock(FakeConditions(FakeConditionsState(eventDay = scenario)), real)

    @Test
    fun `off gives the real time`() {
        assertEquals(realNow, clockFor(null).now())
    }

    @Test
    fun `before doors is half an hour before doors on the meetup day`() {
        assertEquals(eat(8, 0), clockFor(EventDayScenario.BeforeDoors).now())
    }

    @Test
    fun `check-in open is twenty minutes after the start on the meetup day`() {
        assertEquals(eat(9, 20), clockFor(EventDayScenario.CheckInOpen).now())
    }

    @Test
    fun `check-in closed is half an hour after the end on the meetup day`() {
        assertEquals(eat(12, 30), clockFor(EventDayScenario.CheckInClosed).now())
    }

    @Test
    fun `it keeps ticking from the chosen time`() {
        val real = MovingClock(realNow)
        val clock = clockFor(EventDayScenario.CheckInOpen, real)
        clock.now()

        real.instant = realNow + 7.minutes

        assertEquals(eat(9, 27), clock.now())
    }

    @Test
    fun `picking another scenario restarts from its time`() {
        val real = MovingClock(realNow)
        val conditions = FakeConditions(FakeConditionsState(eventDay = EventDayScenario.CheckInOpen))
        val clock = DebugClock(conditions, real)
        clock.now()
        real.instant = realNow + 7.minutes

        conditions.set(FakeConditionsState(eventDay = EventDayScenario.BeforeDoors))

        assertEquals(eat(8, 0), clock.now())
    }

    @Test
    fun `turning it off goes back to the real time`() {
        val real = MovingClock(realNow)
        val conditions = FakeConditions(FakeConditionsState(eventDay = EventDayScenario.CheckInOpen))
        val clock = DebugClock(conditions, real)
        clock.now()
        real.instant = realNow + 7.minutes

        conditions.set(FakeConditionsState())

        assertEquals(realNow + 7.minutes, clock.now())
    }
}
