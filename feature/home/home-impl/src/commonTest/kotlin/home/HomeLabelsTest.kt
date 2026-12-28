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

    @Test
    fun `a next meetup date reads weekday, day and month in nairobi`() {
        assertEquals("Sun 24 Jan", weekdayDateLabel(Instant.parse("2027-01-24T06:30:00Z")))
        assertEquals("Sat 6 Feb", weekdayDateLabel(Instant.parse("2027-02-05T21:30:00Z")))
    }

    @Test
    fun `member counts group thousands with commas`() {
        assertEquals("140", memberCountLabel(140))
        assertEquals("1,240", memberCountLabel(1240))
        assertEquals("1,000,000", memberCountLabel(1_000_000))
    }

    @Test
    fun `the doors time has no leading zero`() {
        assertEquals("8:30 AM", doorsTimeLabel(Instant.parse("2027-01-24T05:30:00Z")))
        assertEquals("12:05 PM", doorsTimeLabel(Instant.parse("2027-01-24T09:05:00Z")))
    }

    @Test
    fun `a start time keeps its leading zero`() {
        assertEquals("09:45 AM", startTimeLabel(Instant.parse("2027-01-24T06:45:00Z")))
        assertEquals("06:00 PM", startTimeLabel(Instant.parse("2027-01-24T15:00:00Z")))
    }
}
