package ke.kotlinke.android254.core.network.organiser.models

import ke.kotlinke.android254.core.network.events.SessionFormat
import kotlinx.serialization.Serializable
import kotlin.time.Instant

@Serializable
data class SessionFormDto(
    val title: String,
    val description: String,
    val format: SessionFormat,
    val startsAt: Instant,
    val endsAt: Instant,
    val room: String?,
    val speakers: List<SessionSpeakerDto>,
)

@Serializable
data class SessionSpeakerDto(
    val speakerId: String? = null,
    val memberId: String? = null,
    val name: String? = null,
)

@Serializable
data class SessionPlaceDto(
    val before: String? = null,
    val after: String? = null,
)
