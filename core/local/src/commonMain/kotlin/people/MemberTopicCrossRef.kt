package ke.kotlinke.android254.core.local.people

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index

/**
 * Links a member to a topic on their profile, with its place in the member's topics.
 *
 * There is no foreign key to `topics`, because a member's topics can arrive before the topic list is cached.
 * Deleting the member deletes their rows.
 *
 * @property memberId the member the topic belongs to.
 * @property topicId the topic.
 * @property position the topic's index in the member's topics.
 */
@Entity(
    tableName = "member_topics",
    primaryKeys = ["memberId", "topicId"],
    foreignKeys = [
        ForeignKey(
            entity = MemberEntity::class,
            parentColumns = ["id"],
            childColumns = ["memberId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index(value = ["topicId"])],
)
data class MemberTopicCrossRef(
    val memberId: String,
    val topicId: String,
    val position: Int,
)
