package ke.kotlinke.android254.core.local.events

import androidx.room.Entity
import androidx.room.ForeignKey

/**
 * Links a member preview to an event, with its place in the event's attendee previews.
 *
 * Deleting the event deletes its links.
 *
 * @property eventId the event the member is attending.
 * @property memberId the member.
 * @property position the member's index in the event's attendee previews.
 */
@Entity(
    tableName = "event_attendees",
    primaryKeys = ["eventId", "memberId"],
    foreignKeys = [
        ForeignKey(
            entity = EventEntity::class,
            parentColumns = ["id"],
            childColumns = ["eventId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
)
data class EventAttendeeCrossRef(
    val eventId: String,
    val memberId: String,
    val position: Int,
)
