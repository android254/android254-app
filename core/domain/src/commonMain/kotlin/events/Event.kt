package ke.kotlinke.android254.core.domain.events

import ke.kotlinke.android254.core.domain.common.CappedList
import ke.kotlinke.android254.core.domain.ids.ChapterId
import ke.kotlinke.android254.core.domain.ids.EventId
import ke.kotlinke.android254.core.domain.people.MemberSummary
import ke.kotlinke.android254.core.domain.people.Topic
import kotlin.time.Instant

/**
 * A meetup held by a [ke.kotlinke.android254.core.domain.people.Chapter]. Whether it is upcoming, live or ended is
 * worked out from [startsAt], [endsAt] and the current time, not stored here.
 *
 * @property id the event's identifier.
 * @property chapterId the chapter that holds the event.
 * @property title the event's title.
 * @property description what the event is about.
 * @property startsAt when the event starts.
 * @property endsAt when the event ends. Never before [startsAt].
 * @property doorsOpenAt when members can start arriving. Never after [startsAt].
 * @property location where the event is held: an in-person venue or an online join link.
 * @property capacity the number of seats at the venue, or null when there is no limit. Never negative.
 * @property attendees the members going to the event, with only the first few loaded. `attendees.totalCount` is the
 *   event's going count, saved in Room when the event syncs, so it is not computed from the loaded items.
 * @property sessionCount the number of sessions in the schedule.
 * @property status whether the event is still scheduled or has been cancelled.
 * @property sponsors the sponsors of the event, with their roles.
 * @property coverImageUrl the URL of the event's cover image, or null when it has none.
 * @property topics what the event is about.
 * @property organisers the members who run the event.
 * @throws IllegalArgumentException when [endsAt] is before [startsAt], [doorsOpenAt] is after [startsAt], or [capacity]
 *   is negative.
 */
data class Event(
    val id: EventId,
    val chapterId: ChapterId,
    val title: String,
    val description: String,
    val startsAt: Instant,
    val endsAt: Instant,
    val doorsOpenAt: Instant,
    val location: EventLocation,
    val capacity: Int?,
    val attendees: CappedList<MemberSummary>,
    val sessionCount: Int,
    val status: EventStatus,
    val sponsors: List<EventSponsor>,
    val coverImageUrl: String?,
    val topics: List<Topic> = emptyList(),
    val organisers: List<MemberSummary> = emptyList(),
) {
    init {
        require(endsAt >= startsAt) { "An event cannot end before it starts" }
        require(doorsOpenAt <= startsAt) { "Doors cannot open after the event starts" }
        require(capacity == null || capacity >= 0) { "Capacity cannot be negative" }
    }
}

/** Whether an [Event] is still going ahead. */
enum class EventStatus {
    /** The event is going ahead. */
    Scheduled,

    /** The event has been cancelled. */
    Cancelled,
}
