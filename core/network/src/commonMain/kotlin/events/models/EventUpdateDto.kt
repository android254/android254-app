package ke.kotlinke.android254.core.network.events.models

import kotlinx.serialization.Serializable
import kotlin.time.Instant

@Serializable
data class EventUpdateDto(
    val id: String,
    val text: String,
    val sentAt: Instant,
)

@Serializable
data class SentUpdatesDto(
    val items: List<EventUpdateDto>,
    val audienceCount: Int,
)

@Serializable
data class SentUpdateDto(
    val update: EventUpdateDto,
    val notifiedCount: Int,
)

@Serializable
data class NewEventUpdateDto(
    val text: String,
)
