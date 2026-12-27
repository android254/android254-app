package ke.kotlinke.android254.core.domain.rules

import ke.kotlinke.android254.core.domain.common.CappedList
import ke.kotlinke.android254.core.domain.events.Event
import ke.kotlinke.android254.core.domain.events.EventLocation
import ke.kotlinke.android254.core.domain.events.EventStatus
import ke.kotlinke.android254.core.domain.events.Venue
import ke.kotlinke.android254.core.domain.ids.ChapterId
import ke.kotlinke.android254.core.domain.ids.EventId
import ke.kotlinke.android254.core.domain.ids.VenueId
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.time.Duration.Companion.days
import kotlin.time.Duration.Companion.seconds
import kotlin.time.Instant

class CheckInPhaseTest {
    private val doors = Instant.parse("2027-01-23T05:30:00Z")
    private val start = Instant.parse("2027-01-23T06:00:00Z")
    private val end = Instant.parse("2027-01-23T09:00:00Z")
    private val event =
        Event(
            EventId("event"),
            ChapterId("nairobi"),
            "Meetup",
            "",
            start,
            end,
            doors,
            EventLocation.InPerson(Venue(VenueId("venue"), "iHub", "", null, null, null)),
            null,
            CappedList(emptyList(), 0),
            0,
            EventStatus.Scheduled,
            emptyList(),
            null,
        )

    @Test
    fun `before doors until doors open`() {
        assertEquals(CheckInPhase.BeforeDoors, checkInPhase(event, doors - 1.seconds))
        assertEquals(CheckInPhase.Open, checkInPhase(event, doors))
    }

    @Test
    fun `open until the event ends, then closed`() {
        assertEquals(CheckInPhase.Open, checkInPhase(event, end - 1.seconds))
        assertEquals(CheckInPhase.Closed, checkInPhase(event, end))
    }

    @Test
    fun `no phase on another day`() {
        assertNull(checkInPhase(event, start - 1.days))
        assertNull(checkInPhase(event, start + 1.days))
    }

    @Test
    fun `every day of a two-day event has a phase`() {
        val twoDays = event.copy(endsAt = end + 1.days)

        assertEquals(CheckInPhase.BeforeDoors, checkInPhase(twoDays, doors - 1.seconds))
        assertEquals(CheckInPhase.Open, checkInPhase(twoDays, start))
        assertEquals(CheckInPhase.Open, checkInPhase(twoDays, start + 1.days))
        assertEquals(CheckInPhase.Closed, checkInPhase(twoDays, end + 1.days))
        assertNull(checkInPhase(twoDays, start + 2.days))
    }

    @Test
    fun `no phase for online or cancelled events`() {
        assertNull(checkInPhase(event.copy(location = EventLocation.Online("https://example.org")), doors))
        assertNull(checkInPhase(event.copy(status = EventStatus.Cancelled), doors))
    }
}
