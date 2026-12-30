package ke.kotlinke.android254.core.domain.ratings.models

import ke.kotlinke.android254.core.domain.ids.EventId
import ke.kotlinke.android254.core.domain.time.toEatDate
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.Month
import kotlin.time.Duration.Companion.seconds

data class RatingPromptDomain(
    val eventId: EventId,
    val month: Month,
    val closesOn: DayOfWeek,
)

fun MeetupRatingsDomain.prompt(): RatingPromptDomain =
    RatingPromptDomain(
        eventId = eventId,
        month = eventStartsAt.toEatDate().month,
        closesOn = (closesAt - 1.seconds).toEatDate().dayOfWeek,
    )
