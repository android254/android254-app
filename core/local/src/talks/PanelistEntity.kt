package ke.kotlinke.android254.core.local.talks

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index

/**
 * A member invited to a panel submission, with the invitation's state.
 *
 * There is no foreign key to `member_summaries`, which is filled from the same server responses. Deleting the submission
 * deletes its panelist rows.
 *
 * @property submissionId the panel the member is invited to.
 * @property memberId the invited member, whose summary is in `member_summaries`.
 * @property status the invitation's status name: `Pending`, `Accepted`, `Declined` or `Expired`.
 * @property position the panelist's index in the panel's list.
 * @property pendingInviteKey the idempotency key of an invite that hasn't been sent yet, or null once it has been sent.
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
    val status: String,
    val position: Int,
    val pendingInviteKey: String?,
)
