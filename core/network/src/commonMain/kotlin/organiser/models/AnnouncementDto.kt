package ke.kotlinke.android254.core.network.organiser.models

import kotlinx.serialization.Serializable

@Serializable
data class AnnouncementDto(
    val event: ManagedEventDto,
    val notifiedCount: Int,
)
