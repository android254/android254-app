package ke.kotlinke.android254.core.local.people

import androidx.room.Entity

/**
 * A topic trending in one chapter, with how often it appears and its place in the chapter's list.
 *
 * There is no foreign key to `chapters` or `topics`, because a chapter's trending list can arrive before those are
 * cached.
 *
 * @property chapterId the chapter the topic trends in.
 * @property topicId the trending topic.
 * @property count how many times the topic appears in the chapter.
 * @property position the topic's index in the chapter's trending list.
 */
@Entity(tableName = "trending_topics", primaryKeys = ["chapterId", "topicId"])
data class TrendingTopicEntity(
    val chapterId: String,
    val topicId: String,
    val count: Int,
    val position: Int,
)
