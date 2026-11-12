package ke.kotlinke.android254.core.local.people

import androidx.room.Entity
import androidx.room.ForeignKey

/**
 * A link on a member's profile, with its place in the profile's list.
 *
 * Deleting the member deletes their links.
 *
 * @property memberId the member the link belongs to.
 * @property position the link's index in the member's links.
 * @property type the link's type, stored as its name.
 * @property url the link's URL.
 */
@Entity(
    tableName = "member_links",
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
data class MemberLinkEntity(
    val memberId: String,
    val position: Int,
    val type: String,
    val url: String,
)
