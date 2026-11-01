package ke.kotlinke.android254.core.local.events

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index

/**
 * Links a speaker to a session, with the speaker's place in the session's speaker list.
 *
 * Deleting the session deletes its links.
 *
 * @property sessionId the session the speaker presents.
 * @property speakerId the speaker.
 * @property position the speaker's index in the session's speaker list.
 */
@Entity(
    tableName = "session_speakers",
    primaryKeys = ["sessionId", "speakerId"],
    foreignKeys = [
        ForeignKey(
            entity = SessionEntity::class,
            parentColumns = ["id"],
            childColumns = ["sessionId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index(value = ["speakerId"])],
)
data class SessionSpeakerCrossRef(
    val sessionId: String,
    val speakerId: String,
    val position: Int,
)
