package ke.kotlinke.android254.feature.home.impl.home

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Instant

class HomeLabelsTest {
    @Test
    fun `the meetup date and time are in east africa time`() {
        val startsAt = Instant.parse("2027-01-24T06:30:00Z")

        assertEquals("Jan 24, 2027", meetupDateLabel(startsAt))
        assertEquals("09:30 AM EAT", meetupTimeLabel(startsAt))
    }

    @Test
    fun `an afternoon time reads pm and noon reads twelve`() {
        assertEquals("06:00 PM EAT", meetupTimeLabel(Instant.parse("2027-01-24T15:00:00Z")))
        assertEquals("12:00 PM EAT", meetupTimeLabel(Instant.parse("2027-01-24T09:00:00Z")))
    }

    @Test
    fun `a late evening utc time falls on the next day in nairobi`() {
        assertEquals("11 Feb", shortDateLabel(Instant.parse("2027-02-10T21:30:00Z")))
        assertEquals("10 Feb", shortDateLabel(Instant.parse("2027-02-10T20:59:00Z")))
    }

    @Test
    fun `a session time range ends with its period`() {
        assertEquals(
            "09:45 – 10:30 AM",
            sessionTimeLabel(Instant.parse("2027-01-24T06:45:00Z"), Instant.parse("2027-01-24T07:30:00Z")),
        )
    }
}
