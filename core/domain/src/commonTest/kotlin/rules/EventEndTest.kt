package ke.kotlinke.android254.core.domain.rules

import ke.kotlinke.android254.core.domain.common.CappedList
import ke.kotlinke.android254.core.domain.events.Event
import ke.kotlinke.android254.core.domain.events.EventLocation
import ke.kotlinke.android254.core.domain.events.EventStatus
import ke.kotlinke.android254.core.domain.ids.ChapterId
import ke.kotlinke.android254.core.domain.ids.EventId
import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.seconds
import kotlin.time.Instant

class EventEndTest {
    private val end = Instant.parse("2027-01-23T09:00:00Z")
    private val event =
        Event(
            id = EventId("event"),
            chapterId = ChapterId("nairobi"),
            title = "Meetup",
            description = "",
            startsAt = end - 3.hours,
            endsAt = end,
            doorsOpenAt = end - 4.hours,
            location = EventLocation.Online("https://example.org"),
            capacity = null,
            attendees = CappedList(emptyList(), 0),
            sessionCount = 0,
            status = EventStatus.Scheduled,
            sponsors = emptyList(),
            coverImageUrl = null,
        )

    @Test
    fun `an event has not ended up to its end`() {
        assertFalse(hasEnded(event, end - 1.seconds))
        assertFalse(hasEnded(event, end))
    }

    @Test
    fun `an event has ended once its end is past`() {
        assertTrue(hasEnded(event, end + 1.seconds))
    }
}
