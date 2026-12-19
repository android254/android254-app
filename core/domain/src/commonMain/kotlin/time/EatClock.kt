package ke.kotlinke.android254.core.domain.time

import kotlin.time.Instant

private const val HALF_DAY = 12
private const val MORNING_SUFFIX = "AM"
private const val AFTERNOON_SUFFIX = "PM"

fun Instant.formatEatClockTime(
    padHour: Boolean = false,
    withPeriod: Boolean = true,
): String {
    val time = toEatDateTime()
    val hour = (time.hour % HALF_DAY).takeIf { it != 0 } ?: HALF_DAY
    val hourText = hour.toString().padStart(hourWidth(padHour), '0')
    val clock = "$hourText:${time.minute.toString().padStart(2, '0')}"
    if (!withPeriod) {
        return clock
    }
    val period =
        when {
            time.hour < HALF_DAY -> MORNING_SUFFIX
            else -> AFTERNOON_SUFFIX
        }
    return "$clock $period"
}

private fun hourWidth(padHour: Boolean): Int =
    when {
        padHour -> 2
        else -> 1
    }
