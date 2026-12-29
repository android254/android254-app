package ke.kotlinke.android254.feature.talks.impl

import ke.kotlinke.android254.core.domain.time.toEatDate
import kotlinx.datetime.YearMonth
import kotlin.time.Instant

private val WEEKDAYS = listOf("Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Sun")
private val MONTHS = listOf("Jan", "Feb", "Mar", "Apr", "May", "Jun", "Jul", "Aug", "Sep", "Oct", "Nov", "Dec")

internal fun dayLabel(instant: Instant): String {
    val date = instant.toEatDate()
    return "${WEEKDAYS[date.dayOfWeek.ordinal]}, ${date.day} ${MONTHS[date.month.ordinal]}"
}

internal fun monthLabel(month: YearMonth): String = "${MONTHS[month.month.ordinal]} ${month.year}"
