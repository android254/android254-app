package ke.kotlinke.android254.core.domain.ratings.models

import ke.kotlinke.android254.core.domain.ids.EventId
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.Month
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Instant

class RatingPromptDomainTest {
    @Test
    fun `the prompt names the last day to rate, not the midnight after it`() {
        val ratings =
            MeetupRatingsDomain(
                eventId = EventId("january"),
                eventTitle = "January meetup",
                eventStartsAt = Instant.parse("2027-01-31T21:30:00Z"),
                canRate = true,
                closesAt = Instant.parse("2027-02-05T21:00:00Z"),
                rating = null,
                talks = emptyList(),
            )

        assertEquals(RatingPromptDomain(EventId("january"), Month.FEBRUARY, DayOfWeek.FRIDAY), ratings.prompt())
    }
}
