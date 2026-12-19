package ke.kotlinke.android254.feature.home.impl.home

import ke.kotlinke.android254.core.domain.time.formatEatClockTime
import ke.kotlinke.android254.core.domain.time.toEatDateTime
import kotlin.time.Instant

private val MONTHS = listOf("Jan", "Feb", "Mar", "Apr", "May", "Jun", "Jul", "Aug", "Sep", "Oct", "Nov", "Dec")

internal fun meetupDateLabel(startsAt: Instant): String {
    val date = startsAt.toEatDateTime().date
    return "${MONTHS[date.month.ordinal]} ${date.day}, ${date.year}"
}

internal fun meetupTimeLabel(startsAt: Instant): String = "${startsAt.formatEatClockTime(padHour = true)} EAT"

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
): String = "${startsAt.formatEatClockTime(padHour = true, withPeriod = false)} – ${endsAt.formatEatClockTime(padHour = true)}"

internal fun doorsTimeLabel(instant: Instant): String = instant.formatEatClockTime()

internal fun startTimeLabel(instant: Instant): String = instant.formatEatClockTime(padHour = true)
