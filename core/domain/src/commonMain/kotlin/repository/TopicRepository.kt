package ke.kotlinke.android254.core.domain.repository

import ke.kotlinke.android254.core.domain.ids.ChapterId
import ke.kotlinke.android254.core.domain.ids.TopicId
import ke.kotlinke.android254.core.domain.people.Topic
import ke.kotlinke.android254.core.domain.people.TrendingTopic
import ke.kotlinke.android254.core.domain.result.DomainResult
import kotlinx.coroutines.flow.Flow

/** Reads topics and trending topics, and saves the viewer's own topics. */
interface TopicRepository {
    /**
     * Every topic the app knows about.
     *
     * Emits: the cached list first when there is one, then the fresh list. Never fails; topics are read with the
     * chapter list and a failed read keeps the cached list. Not paged: the topic catalogue is small and bounded.
     * Ordered by `name`, A to Z.
     *
     * Guest: allowed (public).
     */
    fun observeTopics(): Flow<List<Topic>>

    /**
     * The signed-in member's own topics: the complete list for the topic picker.
     *
     * Emits: the cached list first when there is one, then the fresh list from the backend. Changes made by
     * [setMyTopics] show up here. Emits an empty list when the member has no topics. Never fails; a failed read keeps
     * the cached list. Not paged: a member lists only a handful of topics, so the list is bounded. Unordered.
     *
     * Guest: emits an empty list; the flow cannot carry `Unauthorized`.
     */
    fun observeMyTopics(): Flow<List<Topic>>

    /**
     * The topics trending in a chapter.
     *
     * Emits: the cached list first when there is one, then the fresh list. Emits an empty list when the chapter has no
     * trending topics. Never fails with a chapter that exists; an unknown [chapterId] leaves the cache empty. Not
     * paged: the backend returns a fixed top list per chapter. Ordered by `count`, highest first.
     *
     * Guest: allowed (public).
     *
     * @param chapterId the chapter to read.
     */
    fun observeTrending(chapterId: ChapterId): Flow<List<TrendingTopic>>

    /**
     * Replaces the signed-in member's topics with [ids] and [newTopics].
     *
     * Returns `Unit`, not the updated member: the updated `Member` is stored and emitted by
     * `MemberRepository.observeMe()`, and the new list shows up in [observeMyTopics].
     *
     * Returns: `Success(Unit)` once saved. `Failure` with `Validation` (`field` is `topicIds` for an unknown topic, or
     * `newTopics` for a name that isn't allowed), `Unauthorized` or `Network`.
     *
     * Guest: `Failure(Unauthorized)`.
     *
     * @param ids the topics the member follows.
     * @param newTopics names the member typed. A name that already exists picks that topic.
     */
    suspend fun setMyTopics(
        ids: List<TopicId>,
        newTopics: List<String> = emptyList(),
    ): DomainResult<Unit>
}
