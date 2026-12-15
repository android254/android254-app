package ke.kotlinke.android254.feature.home.impl.home

import ke.kotlinke.android254.core.domain.time.toEatDateTime
import kotlinx.datetime.LocalDateTime
import kotlin.time.Instant

private val MONTHS = listOf("Jan", "Feb", "Mar", "Apr", "May", "Jun", "Jul", "Aug", "Sep", "Oct", "Nov", "Dec")
private const val NOON = 12

internal fun meetupDateLabel(startsAt: Instant): String {
    val date = startsAt.toEatDateTime().date
    return "${MONTHS[date.month.ordinal]} ${date.day}, ${date.year}"
}

internal fun meetupTimeLabel(startsAt: Instant): String = "${clockTime(startsAt.toEatDateTime())} EAT"

internal fun shortDateLabel(instant: Instant): String {
    val date = instant.toEatDateTime().date
    return "${date.day} ${MONTHS[date.month.ordinal]}"
}

private val WEEKDAYS = listOf("Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Sun")

internal fun weekdayDateLabel(instant: Instant): String {
    val date = instant.toEatDateTime().date
    return "${WEEKDAYS[date.dayOfWeek.ordinal]} ${date.day} ${MONTHS[date.month.ordinal]}"
}

internal fun memberCountLabel(count: Int): String =
    count
        .toString()
        .reversed()
        .chunked(3)
        .joinToString(",")
        .reversed()

internal fun sessionTimeLabel(
    startsAt: Instant,
    endsAt: Instant,
): String {
    val start = startsAt.toEatDateTime()
    val end = endsAt.toEatDateTime()
    return "${twoDigits(twelveHour(start.hour))}:${twoDigits(start.minute)} – ${clockTime(end)}"
}

private fun clockTime(time: LocalDateTime): String {
    val period =
        when {
            time.hour < NOON -> "AM"
            else -> "PM"
        }
    return "${twoDigits(twelveHour(time.hour))}:${twoDigits(time.minute)} $period"
}

private fun twelveHour(hour: Int): Int = (hour % NOON).takeIf { it != 0 } ?: NOON

private fun twoDigits(value: Int): String = value.toString().padStart(2, '0')

internal fun doorsTimeLabel(instant: Instant): String {
    val time = instant.toEatDateTime()
    val period =
        when {
            time.hour < NOON -> "AM"
            else -> "PM"
        }
    return "${twelveHour(time.hour)}:${twoDigits(time.minute)} $period"
}

internal fun startTimeLabel(instant: Instant): String = clockTime(instant.toEatDateTime())
