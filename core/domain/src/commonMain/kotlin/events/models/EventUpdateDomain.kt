package ke.kotlinke.android254.core.domain.events.models

import kotlin.time.Instant

const val EVENT_UPDATE_MAX_LENGTH = 500

data class EventUpdateDomain(
    val id: String,
    val text: String,
    val sentAt: Instant,
)

data class SentUpdatesDomain(
    val updates: List<EventUpdateDomain>,
    val audienceCount: Int,
)

data class SentUpdateDomain(
    val update: EventUpdateDomain,
    val notifiedCount: Int,
)
