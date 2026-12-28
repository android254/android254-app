package ke.kotlinke.android254.core.local.people

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * A topic the signed-in member follows.
 *
 * There is no foreign key to `topics`, because the member's topics can arrive before the topic list is cached. The
 * join in `ChapterTopicDao.observeMyTopics` drops any ID that has no cached topic.
 *
 * @property topicId the followed topic.
 */
@Entity(tableName = "my_topics")
data class MyTopicEntity(
    @PrimaryKey val topicId: String,
)
