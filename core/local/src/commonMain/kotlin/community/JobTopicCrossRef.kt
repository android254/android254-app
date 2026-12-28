package ke.kotlinke.android254.core.local.community

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index

/**
 * Links a job to a topic it is tagged with, with its place in the job's topics.
 *
 * There is no foreign key to `topics`, because a job's topics can arrive before the topic list is cached. Deleting the
 * job deletes its rows.
 *
 * @property jobId the job the topic tags.
 * @property topicId the topic.
 * @property position the topic's index in the job's topics.
 */
@Entity(
    tableName = "job_topics",
    primaryKeys = ["jobId", "topicId"],
    foreignKeys = [
        ForeignKey(
            entity = JobEntity::class,
            parentColumns = ["id"],
            childColumns = ["jobId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index(value = ["topicId"])],
)
data class JobTopicCrossRef(
    val jobId: String,
    val topicId: String,
    val position: Int,
)
