package ke.kotlinke.android254.core.network.organiser.models

import kotlinx.serialization.Serializable
import kotlin.time.Instant

@Serializable
data class AgendaTimesDto(
    val endsAt: Instant,
    val items: List<SessionTimesDto>,
)

@Serializable
data class SessionTimesDto(
    val id: String,
    val startsAt: Instant,
    val endsAt: Instant,
)

@Serializable
data class TimesFormDto(
    val startsAt: Instant,
    val endsAt: Instant,
    val previousStartsAt: Instant,
    val previousEndsAt: Instant,
    val moveLater: Boolean = true,
    val preview: Boolean = false,
)
