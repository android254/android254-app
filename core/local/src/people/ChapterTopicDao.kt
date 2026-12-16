package ke.kotlinke.android254.core.local.people

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow

/** Reads and writes chapters, topics, the member's followed topics and each chapter's trending topics. */
@Dao
abstract class ChapterTopicDao {
    /** Emits every cached chapter ordered by name, and re-emits on change. */
    @Query("SELECT * FROM chapters ORDER BY name ASC")
    abstract fun observeChapters(): Flow<List<ChapterEntity>>

    /** Returns the cached chapters with the given IDs. Unknown IDs are skipped. */
    @Query("SELECT * FROM chapters WHERE id IN (:ids)")
    abstract suspend fun chaptersByIds(ids: List<String>): List<ChapterEntity>

    /** Emits the cached chapters with the given IDs and re-emits on change. */
    @Query("SELECT * FROM chapters WHERE id IN (:ids)")
    abstract fun observeChaptersByIds(ids: List<String>): Flow<List<ChapterEntity>>

    /** Replaces every cached chapter with [chapters] in one transaction, dropping chapters missing from the list. */
    @Transaction
    open suspend fun replaceChapters(chapters: List<ChapterEntity>) {
        deleteAllChapters()
        insertChapters(chapters)
    }

    /** Emits every cached topic in the public list ordered by name, and re-emits on change. Topics members created are left out. */
    @Query("SELECT * FROM topics WHERE isCustom = 0 ORDER BY name ASC")
    abstract fun observeTopics(): Flow<List<TopicEntity>>

    /** Returns the cached topics with the given IDs. Unknown IDs are skipped. */
    @Query("SELECT * FROM topics WHERE id IN (:ids)")
    abstract suspend fun topicsByIds(ids: List<String>): List<TopicEntity>

    /** Replaces the cached public list with [topics] in one transaction, dropping topics missing from it. Topics members created stay. */
    @Transaction
    open suspend fun replaceTopics(topics: List<TopicEntity>) {
        deleteAllTopics()
        insertTopics(topics)
    }

    /** Inserts or replaces [topics] by ID in one transaction, leaving other cached topics in place. */
    @Transaction
    open suspend fun upsertTopics(topics: List<TopicEntity>) {
        insertTopics(topics)
    }

    /** Emits the topics the member follows, ordered by name, and re-emits on change. Skips IDs with no cached topic. */
    @Query(
        "SELECT topics.* FROM topics " +
            "INNER JOIN my_topics ON my_topics.topicId = topics.id " +
            "ORDER BY topics.name ASC",
    )
    abstract fun observeMyTopics(): Flow<List<TopicEntity>>

    /** Replaces the member's followed topics with [topicIds] in one transaction. */
    @Transaction
    open suspend fun replaceMyTopics(topicIds: List<String>) {
        clearMine()
        insertMyTopics(topicIds.map { MyTopicEntity(topicId = it) })
    }

    /** Emits a chapter's trending topics by position, each with its topic, and re-emits on change. */
    @Transaction
    @Query("SELECT * FROM trending_topics WHERE chapterId = :chapterId ORDER BY position ASC")
    abstract fun observeTrending(chapterId: String): Flow<List<TrendingTopicWithTopic>>

    /**
     * Replaces [chapterId]'s trending list with [rows] in one transaction. Other chapters' rows are left alone.
     *
     * Every row in [rows] should carry [chapterId].
     */
    @Transaction
    open suspend fun replaceTrending(
        chapterId: String,
        rows: List<TrendingTopicEntity>,
    ) {
        deleteTrendingForChapter(chapterId)
        insertTrending(rows)
    }

    /** Deletes every cached chapter. Used by [replaceChapters]. */
    @Query("DELETE FROM chapters")
    protected abstract suspend fun deleteAllChapters()

    /** Inserts or replaces chapter rows. Used by [replaceChapters]. */
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    protected abstract suspend fun insertChapters(chapters: List<ChapterEntity>)

    /** Deletes every cached topic in the public list. Used by [replaceTopics]. */
    @Query("DELETE FROM topics WHERE isCustom = 0")
    protected abstract suspend fun deleteAllTopics()

    /** Inserts or replaces topic rows. Used by [replaceTopics]. */
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    protected abstract suspend fun insertTopics(topics: List<TopicEntity>)

    /** Deletes every followed topic, leaving the cached topics and chapters in place. Also used on sign-out. */
    @Query("DELETE FROM my_topics")
    abstract suspend fun clearMine()

    /** Inserts or replaces followed-topic rows. Used by [replaceMyTopics]. */
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    protected abstract suspend fun insertMyTopics(topics: List<MyTopicEntity>)

    /** Deletes one chapter's trending rows. Used by [replaceTrending]. */
    @Query("DELETE FROM trending_topics WHERE chapterId = :chapterId")
    protected abstract suspend fun deleteTrendingForChapter(chapterId: String)

    /** Inserts or replaces trending rows. Used by [replaceTrending]. */
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    protected abstract suspend fun insertTrending(rows: List<TrendingTopicEntity>)
}
