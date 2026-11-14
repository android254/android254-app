package ke.kotlinke.android254.core.local.people

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index

/**
 * Links a member to a chapter they follow, with its place in the member's followed chapters.
 *
 * There is no foreign key to `chapters`, because a member's chapters can arrive before the chapter list is cached.
 * Deleting the member deletes their rows.
 *
 * @property memberId the member who follows the chapter.
 * @property chapterId the followed chapter.
 * @property position the chapter's index in the member's followed chapters.
 */
@Entity(
    tableName = "member_chapters",
    primaryKeys = ["memberId", "chapterId"],
    foreignKeys = [
        ForeignKey(
            entity = MemberEntity::class,
            parentColumns = ["id"],
            childColumns = ["memberId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index(value = ["chapterId"])],
)
data class MemberChapterCrossRef(
    val memberId: String,
    val chapterId: String,
    val position: Int,
)
