package ke.kotlinke.android254.core.domain.time

import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Instant

/**
 * East Africa Time (`Africa/Nairobi`, UTC+3 with no daylight saving). Meetup dates and times are shown and grouped in
 * this zone, whatever the device's own zone is.
 */
val Eat: TimeZone = TimeZone.of("Africa/Nairobi")

/** The calendar date this instant falls on in [Eat]. */
fun Instant.toEatDate(): LocalDate = toEatDateTime().date

/** This instant as a date and wall-clock time in [Eat]. */
fun Instant.toEatDateTime(): LocalDateTime = toLocalDateTime(Eat)
