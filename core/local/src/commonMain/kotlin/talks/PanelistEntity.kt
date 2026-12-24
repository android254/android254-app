package ke.kotlinke.android254.core.local.talks

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import kotlin.time.Instant

/**
 * A member invited to a panel submission, with the invitation's state.
 *
 * There is no foreign key to `member_summaries`, which is filled from the same server responses. Deleting the submission
 * deletes its panelist rows.
 *
 * @property submissionId the panel the member is invited to.
 * @property memberId the invited member, whose summary is in `member_summaries`.
 * @property status the invitation's status name: `Pending`, `Accepted`, `Declined` or `Expired`.
 * @property role the invited member's part: `Moderator` or `Panelist`.
 * @property expiresAt when the invite runs out, or null for an invite not yet sent, which the server has not dated.
 * @property position the panelist's index in the panel's list.
 * @property pendingInviteKey the idempotency key of an invite that hasn't been sent yet, or null once it has been sent.
 * @property failedErrorType the name of the `DomainError` case the server rejected the invite with, or null.
 * @property failedErrorField the field named by a `Validation` error, or null.
 * @property failedErrorMessage the reason of a `Validation` or `Conflict` error, or the message of an `Unknown` error.
 */
@Entity(
    tableName = "talk_panelists",
    primaryKeys = ["submissionId", "memberId"],
    foreignKeys = [
        ForeignKey(
            entity = TalkSubmissionEntity::class,
            parentColumns = ["id"],
            childColumns = ["submissionId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index(value = ["memberId"])],
)
data class PanelistEntity(
    val submissionId: String,
    val memberId: String,
    val role: String,
    val status: String,
    val expiresAt: Instant?,
    val position: Int,
    val pendingInviteKey: String?,
    val failedErrorType: String?,
    val failedErrorField: String?,
    val failedErrorMessage: String?,
)
