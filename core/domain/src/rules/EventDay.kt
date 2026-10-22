package ke.kotlinke.android254.core.domain.rules

import ke.kotlinke.android254.core.domain.events.Event
import ke.kotlinke.android254.core.domain.time.toEatDate
import kotlin.time.Instant

/**
 * Whether [now] falls on the day [event] starts, counted in East Africa Time.
 *
 * @param event the event whose start date is checked.
 * @param now the current instant.
 * @return true when [now] and [Event.startsAt] are on the same EAT calendar date.
 */
fun isEventDay(
    event: Event,
    now: Instant,
): Boolean = now.toEatDate() == event.startsAt.toEatDate()
