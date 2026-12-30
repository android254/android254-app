package ke.kotlinke.android254.core.network.organiser.models

import ke.kotlinke.android254.core.network.events.EventLocationDto
import ke.kotlinke.android254.core.network.people.MemberSummaryDto
import ke.kotlinke.android254.core.network.people.TopicDto
import kotlinx.serialization.Serializable
import kotlin.time.Instant

@Serializable
data class ManagedEventDto(
    val id: String,
    val chapterId: String,
    val title: String,
    val description: String,
    val startsAt: Instant,
    val endsAt: Instant,
    val doorsOpenAt: Instant,
    val location: EventLocationDto,
    val capacity: Int?,
    val goingCount: Int,
    val status: ManagedEventStatusDto,
    val coverImageUrl: String?,
    val topics: List<TopicDto> = emptyList(),
    val organisers: List<MemberSummaryDto> = emptyList(),
    val announcedAt: Instant? = null,
    val canRun: Boolean = false,
)

@Serializable
enum class ManagedEventStatusDto {
    DRAFT,
    SCHEDULED,
    CANCELLED,
}
