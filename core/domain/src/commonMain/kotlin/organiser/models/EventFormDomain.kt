package ke.kotlinke.android254.core.domain.organiser.models

import ke.kotlinke.android254.core.domain.events.WifiInfo
import ke.kotlinke.android254.core.domain.ids.ChapterId
import ke.kotlinke.android254.core.domain.ids.EventId
import ke.kotlinke.android254.core.domain.ids.MemberId
import ke.kotlinke.android254.core.domain.ids.TopicId
import ke.kotlinke.android254.core.domain.ids.VenueId
import kotlin.time.Instant

data class EventFormDomain(
    val title: String,
    val description: String,
    val chapterId: ChapterId,
    val startsAt: Instant,
    val endsAt: Instant,
    val doorsOpenAt: Instant?,
    val place: EventPlaceDomain,
    val capacity: Int?,
    val topicIds: List<TopicId>,
    val organiserIds: List<MemberId>,
    val copiedFromEventId: EventId? = null,
    val wifi: WifiInfo? = null,
)

sealed interface EventPlaceDomain {
    data class SavedVenue(
        val venueId: VenueId,
    ) : EventPlaceDomain

    data class NewVenue(
        val name: String,
        val address: String,
        val directions: String?,
        val mapUrl: String?,
    ) : EventPlaceDomain

    data class Online(
        val joinUrl: String,
    ) : EventPlaceDomain
}
