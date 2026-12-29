package ke.kotlinke.android254.feature.organise.impl

import ke.kotlinke.android254.core.domain.events.EventLocation
import ke.kotlinke.android254.core.domain.time.formatEatClockTime
import ke.kotlinke.android254.core.domain.time.toEatDate
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime
import kotlin.time.Instant

internal const val POSTER_RATIO = 1200f / 675f

private const val HALF_DAY_HOURS = 12

private val WEEKDAYS = listOf("Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Sun")
private val MONTHS = listOf("Jan", "Feb", "Mar", "Apr", "May", "Jun", "Jul", "Aug", "Sep", "Oct", "Nov", "Dec")

internal fun shortDateLabel(date: LocalDate): String = "${WEEKDAYS[date.dayOfWeek.ordinal]} ${date.day} ${MONTHS[date.month.ordinal]}"

internal fun dateLabel(date: LocalDate): String = "${shortDateLabel(date)} ${date.year}"

internal fun timeLabel(time: LocalTime): String {
    val hour = (time.hour % HALF_DAY_HOURS).takeIf { it != 0 } ?: HALF_DAY_HOURS
    val period =
        when {
            time.hour < HALF_DAY_HOURS -> "AM"
            else -> "PM"
        }
    return "$hour:${time.minute.toString().padStart(2, '0')} $period"
}

internal fun timeRangeLabel(
    startsAt: Instant,
    endsAt: Instant,
): String = "${startsAt.formatEatClockTime()} – ${endsAt.formatEatClockTime()} EAT"

internal fun rowDateLabel(startsAt: Instant): String = "${dateLabel(startsAt.toEatDate())}, ${startsAt.formatEatClockTime()}"

internal fun EventLocation.venueName(): String? =
    when (this) {
        is EventLocation.InPerson -> venue.name
        is EventLocation.Online -> null
    }
