package ke.kotlinke.android254.core.domain.time

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Instant

class EatClockTest {
    @Test
    fun `a morning time reads as AM`() {
        assertEquals("9:30 AM", Instant.parse("2027-01-22T06:30:00Z").formatEatClockTime())
    }

    @Test
    fun `noon reads as 12 PM`() {
        assertEquals("12:00 PM", Instant.parse("2027-01-22T09:00:00Z").formatEatClockTime())
    }

    @Test
    fun `midnight reads as 12 AM`() {
        assertEquals("12:15 AM", Instant.parse("2027-01-21T21:15:00Z").formatEatClockTime())
    }

    @Test
    fun `the hour can be padded and the period left off`() {
        val instant = Instant.parse("2027-01-22T06:05:00Z")

        assertEquals("09:05 AM", instant.formatEatClockTime(padHour = true))
        assertEquals("09:05", instant.formatEatClockTime(padHour = true, withPeriod = false))
    }
}
