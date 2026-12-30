package ke.kotlinke.android254.core.domain.organiser.models

import ke.kotlinke.android254.core.domain.events.EventLocation
import ke.kotlinke.android254.core.domain.ids.ChapterId
import ke.kotlinke.android254.core.domain.ids.EventId
import ke.kotlinke.android254.core.domain.people.MemberSummary
import ke.kotlinke.android254.core.domain.people.Topic
import kotlin.time.Instant

data class ManagedEventDomain(
    val id: EventId,
    val chapterId: ChapterId,
    val title: String,
    val description: String,
    val startsAt: Instant,
    val endsAt: Instant,
    val doorsOpenAt: Instant,
    val location: EventLocation,
    val capacity: Int?,
    val goingCount: Int,
    val status: ManagedEventStatusDomain,
    val posterUrl: String?,
    val topics: List<Topic>,
    val organisers: List<MemberSummary>,
    val announcedAt: Instant?,
    val canRun: Boolean = true,
)

enum class ManagedEventStatusDomain {
    Draft,
    Published,
    Cancelled,
}
