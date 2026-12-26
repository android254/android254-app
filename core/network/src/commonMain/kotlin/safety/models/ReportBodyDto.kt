package ke.kotlinke.android254.core.network.safety.models

import kotlinx.serialization.Serializable

@Serializable
data class ReportBodyDto(
    val reason: String,
)
