package ke.kotlinke.android254.feature.events.impl

import kotlinx.datetime.Month

internal fun weekday(day: Int): String = listOf("Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Sun").getOrElse(day - 1) { "" }

internal fun month(month: Month): String = listOf("Jan", "Feb", "Mar", "Apr", "May", "Jun", "Jul", "Aug", "Sep", "Oct", "Nov", "Dec").getOrElse(month.ordinal) { "" }

internal fun fullMonth(month: Month): String = month.name.lowercase().replaceFirstChar { it.uppercase() }
