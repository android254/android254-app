package ke.kotlinke.android254.core.local.talks

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index

/**
 * Links a talk submission to a topic it covers, with the topic's place in the submission's topics.
 *
 * There is no foreign key to `topics`, because a submission's topics can be saved before the topic list is cached.
 * Deleting the submission deletes its rows.
 *
 * @property submissionId the submission the topic belongs to.
 * @property topicId the topic.
 * @property position the topic's index in the submission's topics.
 */
@Entity(
    tableName = "talk_topics",
    primaryKeys = ["submissionId", "topicId"],
    foreignKeys = [
        ForeignKey(
            entity = TalkSubmissionEntity::class,
            parentColumns = ["id"],
            childColumns = ["submissionId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index(value = ["topicId"])],
)
data class TalkTopicCrossRef(
    val submissionId: String,
    val topicId: String,
    val position: Int,
)
