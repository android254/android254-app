package ke.kotlinke.android254.core.local.events

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import kotlin.time.Instant

/**
 * A cached event, mirroring the domain `Event`.
 *
 * The domain's `EventLocation` is flattened into [venueId] and [joinUrl]: an event without a venue is online. The attendee list is
 * stored as [attendeeCount] and its previews as [EventAttendeeCrossRef] rows. Sponsors are stored as [EventSponsorCrossRef]
 * rows.
 *
 * @property id the event's identifier.
 * @property chapterId the chapter that holds the event.
 * @property title the event's title.
 * @property description what the event is about.
 * @property startsAt when the event starts.
 * @property endsAt when the event ends.
 * @property doorsOpenAt when members can start arriving.
 * @property venueId the venue the event is held at, or null when it is online.
 * @property joinUrl the online join link, or null when the event is in person or the viewer may not see it.
 * @property capacity the number of seats, or null when there is no limit.
 * @property attendeeCount the event's going count, as saved when the event synced.
 * @property sessionCount the number of sessions in the schedule.
 * @property status the event's status name, such as `Scheduled` or `Cancelled`.
 * @property coverImageUrl the URL of the event's cover image, or null when it has none.
 * @property topics what the event is about, stored as a JSON list.
 * @property organisers the members who run the event, stored as a JSON list.
 * @property wifiNetwork the guest Wi-Fi network at this event, or null when there are no details to share. Events at the same venue can differ.
 * @property wifiPassword the password for [wifiNetwork], or null when there are no details to share.
 */
@Entity(tableName = "events", indices = [Index(value = ["chapterId"])])
data class EventEntity(
    @PrimaryKey val id: String,
    val chapterId: String,
    val title: String,
    val description: String,
    val startsAt: Instant,
    val endsAt: Instant,
    val doorsOpenAt: Instant,
    val venueId: String?,
    val joinUrl: String?,
    val capacity: Int?,
    val attendeeCount: Int,
    val sessionCount: Int,
    val status: String,
    val coverImageUrl: String?,
    val topics: List<SessionTopicEntry> = emptyList(),
    val organisers: List<EventOrganiserEntry> = emptyList(),
    val wifiNetwork: String? = null,
    val wifiPassword: String? = null,
)
