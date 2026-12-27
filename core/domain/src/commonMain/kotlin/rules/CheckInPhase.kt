package ke.kotlinke.android254.core.domain.rules

import ke.kotlinke.android254.core.domain.events.Event
import ke.kotlinke.android254.core.domain.events.EventLocation
import ke.kotlinke.android254.core.domain.events.EventStatus
import ke.kotlinke.android254.core.domain.time.toEatDate
import kotlin.time.Instant

enum class CheckInPhase { BeforeDoors, Open, Closed }

fun checkInPhase(
    event: Event,
    now: Instant,
): CheckInPhase? =
    when {
        event.location !is EventLocation.InPerson -> null
        event.status == EventStatus.Cancelled -> null
        event.startsAt.toEatDate() != now.toEatDate() -> null
        now < event.doorsOpenAt -> CheckInPhase.BeforeDoors
        now < event.endsAt -> CheckInPhase.Open
        else -> CheckInPhase.Closed
    }
