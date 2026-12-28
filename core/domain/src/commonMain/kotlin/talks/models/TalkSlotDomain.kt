package ke.kotlinke.android254.core.domain.talks.models

import ke.kotlinke.android254.core.domain.ids.EventId
import ke.kotlinke.android254.core.domain.ids.SessionId
import kotlin.time.Instant

data class TalkSlotDomain(
    val eventId: EventId,
    val sessionId: SessionId,
    val eventTitle: String,
    val startsAt: Instant,
    val venueName: String,
)
