package ke.kotlinke.android254.core.network.organiser.models

import kotlinx.serialization.Serializable

@Serializable
data class TimeAlertAnswerDto(
    val alertId: String,
    val addMinutes: Int? = null,
)
