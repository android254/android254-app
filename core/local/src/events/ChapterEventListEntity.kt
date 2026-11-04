package ke.kotlinke.android254.core.local.events

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index

/**
 * Places an event in a chapter's event list, in the order the server returned it.
 *
 * Deleting the event deletes its membership rows. The event row itself is not touched when a chapter's list is
 * cleared.
 *
 * @property chapterId the chapter whose list holds the event.
 * @property eventId the event.
 * @property position the event's index in the chapter's list.
 */
@Entity(
    tableName = "chapter_event_list",
    primaryKeys = ["chapterId", "eventId"],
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
data class ChapterEventListEntity(
    val chapterId: String,
    val eventId: String,
    val position: Int,
)
