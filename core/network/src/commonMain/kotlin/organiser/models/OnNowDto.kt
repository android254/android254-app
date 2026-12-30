package ke.kotlinke.android254.core.network.organiser.models

import kotlinx.serialization.Serializable

@Serializable
data class OnNowDto(
    val sessionId: String,
    val moveTimes: Boolean = false,
    val preview: Boolean = false,
)
