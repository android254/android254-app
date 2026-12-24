package ke.kotlinke.android254.core.local.community

import androidx.room.Embedded
import androidx.room.Relation

/**
 * A job read with its topic links.
 *
 * The relation list comes back in no particular order, so [topicIds] sorts it by position.
 *
 * @property job the job's row.
 * @property topicRows the job's topic rows, in any order.
 */
data class JobWithTopics(
    @Embedded val job: JobEntity,
    @Relation(parentColumn = "id", entityColumn = "jobId")
    val topicRows: List<JobTopicCrossRef>,
) {
    /** The IDs of the job's topics, sorted by position. */
    val topicIds: List<String>
        get() = topicRows.sortedBy { it.position }.map { it.topicId }
}
