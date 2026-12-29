package ke.kotlinke.android254.core.domain.organiser.models

data class AnnouncementDomain(
    val event: ManagedEventDomain,
    val notifiedCount: Int,
)
