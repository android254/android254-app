package ke.kotlinke.android254.core.domain.rules

import ke.kotlinke.android254.core.domain.events.Event
import ke.kotlinke.android254.core.domain.time.toEatDate
import kotlin.time.Instant

/**
 * Whether [now] falls on any day of [event], counted in East Africa Time. An event runs from the EAT date of its start
 * to the EAT date of its end, so a two-day event is an event day on both days.
 *
 * @param event the event whose days are checked.
 * @param now the current instant.
 * @return true when the EAT date of [now] is between the EAT dates of [Event.startsAt] and [Event.endsAt], inclusive.
 */
fun isEventDay(
    event: Event,
    now: Instant,
): Boolean = now.toEatDate() in event.startsAt.toEatDate()..event.endsAt.toEatDate()
