package ke.kotlinke.android254.feature.events.impl.ticket

import ke.kotlinke.android254.core.domain.attendance.EntryType
import ke.kotlinke.android254.core.ui.resources.Android254Strings
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Instant

class TicketPresentationTest {
    private val meetupStart = Instant.parse("2027-01-23T06:00:00Z")

    @Test
    fun `the day reads weekday, date and month`() {
        assertEquals("Sat 23 Jan", ticketDay(meetupStart))
    }

    @Test
    fun `the date line adds the East Africa time`() {
        assertEquals("Sat 23 Jan, 9:00 AM", ticketDateLine(meetupStart))
    }

    @Test
    fun `the detail line joins the title and the date line`() {
        assertEquals(
            "January Android254 & Kotlin Meetup · Sat 23 Jan, 9:00 AM",
            ticketDetailLine("January Android254 & Kotlin Meetup", meetupStart),
        )
    }

    @Test
    fun `a late evening in UTC is already the next day in East Africa`() {
        val lateUtc = Instant.parse("2027-01-23T22:30:00Z")
        assertEquals("Sun 24 Jan", ticketDay(lateUtc))
        assertEquals("Sun 24 Jan, 1:30 AM", ticketDateLine(lateUtc))
    }

    @Test
    fun `every entry type has its own label`() {
        assertEquals(Android254Strings.TicketEntryGeneral, entryTypeLabel(EntryType.General))
        assertEquals(Android254Strings.TicketEntrySpeaker, entryTypeLabel(EntryType.Speaker))
        assertEquals(Android254Strings.TicketEntryOrganiser, entryTypeLabel(EntryType.Organiser))
        assertEquals(Android254Strings.TicketEntrySponsor, entryTypeLabel(EntryType.Sponsor))
        assertEquals(Android254Strings.TicketEntryVolunteer, entryTypeLabel(EntryType.Volunteer))
    }
}
