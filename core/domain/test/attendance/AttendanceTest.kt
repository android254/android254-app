package ke.kotlinke.android254.core.domain.attendance

import ke.kotlinke.android254.core.domain.ids.EventId
import ke.kotlinke.android254.core.domain.ids.TicketId
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNull

class AttendanceTest {
    @Test
    fun `a six-character uppercase short code is accepted`() {
        ticket(shortCode = "AB12CD")
    }

    @Test
    fun `a lowercase short code is rejected`() {
        assertFailsWith<IllegalArgumentException> { ticket(shortCode = "ab12cd") }
    }

    @Test
    fun `a five-character short code is rejected`() {
        assertFailsWith<IllegalArgumentException> { ticket(shortCode = "AB12C") }
    }

    @Test
    fun `a seven-character short code is rejected`() {
        assertFailsWith<IllegalArgumentException> { ticket(shortCode = "AB12CDE") }
    }

    @Test
    fun `still to arrive is the seats not yet filled`() {
        assertEquals(38, summary(checkedIn = 62, capacity = 100).stillToArrive)
    }

    @Test
    fun `still to arrive never drops below zero`() {
        assertEquals(0, summary(checkedIn = 105, capacity = 100).stillToArrive)
    }

    @Test
    fun `still to arrive is null when the event has no capacity limit`() {
        assertNull(summary(checkedIn = 62, capacity = null).stillToArrive)
    }

    @Test
    fun `a not on list scan of a short code shows that code`() {
        assertEquals("ZZ99ZZ", CheckInResult.NotOnList("ZZ99ZZ").displayCode)
    }

    @Test
    fun `a not on list scan of a ticket payload shows the code at its end`() {
        assertEquals("ZZ99ZZ", CheckInResult.NotOnList("kke254:ticket:unknown-ZZ99ZZ").displayCode)
    }

    @Test
    fun `a not on list scan with no ticket code shows none`() {
        assertNull(CheckInResult.NotOnList("kke254:ticket:unknown-abc").displayCode)
        assertNull(CheckInResult.NotOnList("https://example.com").displayCode)
    }

    private fun ticket(shortCode: String) =
        Ticket(
            id = TicketId("tkt_9981"),
            eventId = EventId("evt_2701"),
            attendeeName = "Zawadi Otieno",
            entryType = EntryType.General,
            hall = "Hall A",
            floor = "2",
            qrPayload = "A254:tkt_9981:sig_3f9a",
            shortCode = shortCode,
        )

    private fun summary(
        checkedIn: Int,
        capacity: Int?,
    ) = CheckInSummary(
        eventId = EventId("evt_2701"),
        checkedIn = checkedIn,
        capacity = capacity,
    )
}
