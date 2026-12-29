package ke.kotlinke.android254.core.local.talks

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import kotlin.time.Instant

/**
 * A cached talk or panel submission, mirroring the domain `TalkSubmission`, plus the state of its pending writes.
 *
 * Enums are stored by name. The status is flattened into [statusType] and [statusAt]. The topics are stored as
 * [TalkTopicCrossRef] rows and the panelists as [PanelistEntity] rows. Material links are stored as one text value,
 * one link per line.
 *
 * Server writes skip rows whose [synced] is false, so a change waiting to be sent is never overwritten.
 *
 * @property id the submission's identifier.
 * @property title the proposed title, blank while the draft has none.
 * @property format the kind name: `Talk` or `Panel`.
 * @property abstractText the summary shown to organisers and attendees, blank while the draft has none.
 * @property outline how the talk or panel is structured, blank while the draft has none.
 * @property level the audience level name, or null until the author picks one.
 * @property priorSpeaking what the author has spoken about before, or blank when nothing.
 * @property isFirstTimeSpeaker whether the author has never spoken at a meetup.
 * @property materialLinks the links to slides or other material, one per line, in the order the author added them.
 * @property ownRole the author's part on a panel: `Moderator` or `Panelist`.
 * @property preferredMonth the month the author would like to speak, such as `2027-03`, or null for any month.
 * @property statusType the status name: `Draft`, `Submitted`, `Accepted` or `Declined`.
 * @property statusAt when the draft was last saved or the submission was sent, which an accepted or declined talk keeps.
 * @property editedAt when a submitted talk was last changed, or null.
 * @property slotEventId the meetup an accepted talk is scheduled at, or null when it has no slot.
 * @property slotSessionId the session of the slot, or null.
 * @property slotEventTitle the meetup's title, or null.
 * @property slotStartsAt when the slot starts, or null.
 * @property slotVenueName the slot's venue name, or null.
 * @property synced whether the latest change has reached the server.
 * @property pendingOp the queued operation name, `SAVE`, `SUBMIT`, or `SAVE_SUBMIT` for a submit queued after an unsynced
 *   save, or null when nothing is queued.
 * @property idempotencyKey the `Idempotency-Key` sent with the queued operation, or null when nothing is queued.
 * @property failedErrorType the name of the `DomainError` case the server rejected the queued change with, or null.
 * @property failedErrorField the field named by a `Validation` error, or null.
 * @property failedErrorMessage the reason of a `Validation` or `Conflict` error, or the message of an `Unknown` error.
 * @property lastSyncedStatusType the status name the server last confirmed, so a failed submit can return to it.
 * @property lastSyncedStatusAt the time of [lastSyncedStatusType], or null when it has none.
 * @property position the submission's index in the author's list.
 */
@Entity(
    tableName = "talk_submissions",
    indices = [Index(value = ["synced", "position"])],
)
data class TalkSubmissionEntity(
    @PrimaryKey val id: String,
    val title: String,
    val format: String,
    val abstractText: String,
    val outline: String,
    val level: String?,
    val priorSpeaking: String,
    val isFirstTimeSpeaker: Boolean,
    val materialLinks: String,
    val ownRole: String,
    val preferredMonth: String? = null,
    val statusType: String,
    val statusAt: Instant?,
    val editedAt: Instant? = null,
    val slotEventId: String? = null,
    val slotSessionId: String? = null,
    val slotEventTitle: String? = null,
    val slotStartsAt: Instant? = null,
    val slotVenueName: String? = null,
    val synced: Boolean,
    val pendingOp: String?,
    val idempotencyKey: String?,
    val failedErrorType: String?,
    val failedErrorField: String?,
    val failedErrorMessage: String?,
    val lastSyncedStatusType: String?,
    val lastSyncedStatusAt: Instant?,
    val position: Int,
)
