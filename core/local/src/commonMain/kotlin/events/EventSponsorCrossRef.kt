package ke.kotlinke.android254.core.local.events

import androidx.room.Entity
import androidx.room.ForeignKey

/**
 * Links a sponsor to an event, with the sponsor's role and its place in the event's sponsor list.
 *
 * Deleting the event deletes its links.
 *
 * @property eventId the event the sponsor is attached to.
 * @property sponsorId the sponsor.
 * @property role the sponsor's role name, such as `Host` or `Support`.
 * @property position the sponsor's index in the event's sponsor list.
 */
@Entity(
    tableName = "event_sponsors",
    primaryKeys = ["eventId", "sponsorId"],
    foreignKeys = [
        ForeignKey(
            entity = EventEntity::class,
            parentColumns = ["id"],
            childColumns = ["eventId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
)
data class EventSponsorCrossRef(
    val eventId: String,
    val sponsorId: String,
    val role: String,
    val position: Int,
)
