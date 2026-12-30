package ke.kotlinke.android254.core.local.notifications

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import kotlin.time.Instant

/**
 * A cached notification, mirroring the domain `Notification`.
 *
 * The domain's `NotificationTarget` is flattened into [targetType], [targetId] and [targetEventId]. [type] and
 * [targetType] are stored as enum names.
 *
 * @property id the notification's identifier.
 * @property type the notification type name, such as `TalkAccepted`.
 * @property title the short heading.
 * @property body the message text.
 * @property createdAt when the notification was created.
 * @property isRead whether the member has read it.
 * @property targetType the target's kind name: `Event`, `Session`, `TalkSubmission`, `Job`, `Member`, `Topic`, `Rating` or `None`.
 * @property targetId the target's identifier, or null when the target is `None`.
 * @property targetEventId the event a session target belongs to, or null for other targets.
 */
@Entity(tableName = "notifications", indices = [Index(value = ["createdAt"])])
data class NotificationEntity(
    @PrimaryKey val id: String,
    val type: String,
    val title: String,
    val body: String,
    val createdAt: Instant,
    val isRead: Boolean,
    val targetType: String,
    val targetId: String?,
    val targetEventId: String?,
)
