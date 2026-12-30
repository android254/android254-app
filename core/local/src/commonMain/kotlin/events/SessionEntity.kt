package ke.kotlinke.android254.core.local.events

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import kotlin.time.Instant

/**
 * A cached session, mirroring the domain `Session`.
 *
 * The domain's optional `LivePoll` is flattened into [pollOpen] and [pollSponsorId]. The speakers are stored as
 * [SessionSpeakerCrossRef] rows. Deleting the event deletes its sessions.
 *
 * @property id the session's identifier.
 * @property eventId the event the session belongs to.
 * @property title the session's title.
 * @property description what the session covers.
 * @property format the session's format name, such as `Talk` or `Break`.
 * @property startsAt when the session starts.
 * @property endsAt when the session ends.
 * @property room the room the session is in, or null when it has no room yet.
 * @property pollOpen whether the session's poll is open, or null when the session has no poll.
 * @property pollSponsorId the sponsor of the session's poll, or null when the poll is not sponsored.
 * @property topics the session's topics, in server order.
 * @property takeaways what attendees take away, in server order.
 * @property resources the session's slides, demo and recording links, in server order.
 * @property pickedPhase the phase's name when an organiser picked what's on now, or null when the planned times apply.
 */
@Entity(
    tableName = "sessions",
    foreignKeys = [
        ForeignKey(
            entity = EventEntity::class,
            parentColumns = ["id"],
            childColumns = ["eventId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index(value = ["eventId"])],
)
data class SessionEntity(
    @PrimaryKey val id: String,
    val eventId: String,
    val title: String,
    val description: String,
    val format: String,
    val startsAt: Instant,
    val endsAt: Instant,
    val room: String?,
    val pollOpen: Boolean?,
    val pollSponsorId: String?,
    val topics: List<SessionTopicEntry> = emptyList(),
    val takeaways: List<SessionTakeawayEntry> = emptyList(),
    val resources: List<SessionResourceEntry> = emptyList(),
    val pickedPhase: String? = null,
)
