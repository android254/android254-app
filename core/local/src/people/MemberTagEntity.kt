package ke.kotlinke.android254.core.local.people

import androidx.room.Entity
import androidx.room.ForeignKey

/**
 * A tag on a member's profile, with its place in the member's tag list.
 *
 * Tags are server-defined, so [tagId] and [label] are stored as given. Deleting the member deletes their tags.
 *
 * @property memberId the member the tag belongs to.
 * @property position the tag's index in the member's tags.
 * @property tagId the tag's identifier.
 * @property label the text shown for the tag.
 */
@Entity(
    tableName = "member_tags",
    primaryKeys = ["memberId", "position"],
    foreignKeys = [
        ForeignKey(
            entity = MemberEntity::class,
            parentColumns = ["id"],
            childColumns = ["memberId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
)
data class MemberTagEntity(
    val memberId: String,
    val position: Int,
    val tagId: String,
    val label: String,
)
