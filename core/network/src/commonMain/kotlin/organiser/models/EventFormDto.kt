package ke.kotlinke.android254.core.network.organiser.models

import ke.kotlinke.android254.core.network.events.WifiInfoDto
import kotlinx.serialization.Serializable
import kotlin.time.Instant

@Serializable
data class EventFormDto(
    val title: String,
    val description: String,
    val chapterId: String,
    val startsAt: Instant,
    val endsAt: Instant,
    val doorsOpenAt: Instant?,
    val locationType: String,
    val venueId: String?,
    val newVenue: NewVenueDto?,
    val joinUrl: String?,
    val capacity: Int?,
    val topicIds: List<String>,
    val organiserIds: List<String>,
    val copiedFromEventId: String?,
    val wifi: WifiInfoDto? = null,
)

@Serializable
data class NewVenueDto(
    val name: String,
    val address: String,
    val directions: String?,
    val mapUrl: String?,
)
