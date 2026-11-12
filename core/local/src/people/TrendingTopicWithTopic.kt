package ke.kotlinke.android254.core.local.people

import androidx.room.Embedded
import androidx.room.Relation

/**
 * A trending topic read with its topic.
 *
 * @property trending the trending row, carrying the count and position.
 * @property topic the topic, or null when it is not cached yet.
 */
data class TrendingTopicWithTopic(
    @Embedded val trending: TrendingTopicEntity,
    @Relation(parentColumn = "topicId", entityColumn = "id")
    val topic: TopicEntity?,
)
