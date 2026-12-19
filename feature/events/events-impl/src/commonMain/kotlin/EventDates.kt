package ke.kotlinke.android254.feature.events.impl

import ke.kotlinke.android254.core.domain.time.toEatDateTime
import kotlinx.datetime.Month
import kotlin.time.Instant

internal fun formatEatTime(instant: Instant): String {
    val value = instant.toEatDateTime()
    val hour =
        (value.hour % 12).let {
            if (it == 0) {
                12
            } else {
                it
            }
        }
    val period =
        if (value.hour < 12) {
            "AM"
        } else {
            "PM"
        }
    return "$hour:${value.minute.toString().padStart(2, '0')} $period"
}

internal fun weekday(day: Int): String = listOf("Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Sun").getOrElse(day - 1) { "" }

internal fun month(month: Month): String = listOf("Jan", "Feb", "Mar", "Apr", "May", "Jun", "Jul", "Aug", "Sep", "Oct", "Nov", "Dec").getOrElse(month.ordinal) { "" }

internal fun fullMonth(month: Month): String = month.name.lowercase().replaceFirstChar { it.uppercase() }
