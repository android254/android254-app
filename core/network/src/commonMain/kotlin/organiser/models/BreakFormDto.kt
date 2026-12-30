package ke.kotlinke.android254.core.network.organiser.models

import kotlinx.serialization.Serializable

@Serializable
data class BreakFormDto(
    val title: String,
    val minutes: Int,
    val after: String? = null,
)
