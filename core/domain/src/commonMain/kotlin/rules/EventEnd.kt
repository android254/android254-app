package ke.kotlinke.android254.core.domain.rules

import ke.kotlinke.android254.core.domain.events.Event
import kotlin.time.Instant

fun hasEnded(
    event: Event,
    now: Instant,
): Boolean = event.endsAt < now
