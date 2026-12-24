package ke.kotlinke.android254.core.data.support

import ke.kotlinke.android254.core.network.common.ItemsDto
import ke.kotlinke.android254.core.network.people.MemberDto
import ke.kotlinke.android254.core.network.people.TopicDto
import ke.kotlinke.android254.core.network.people.TopicsApi
import ke.kotlinke.android254.core.network.people.TrendingTopicDto
import ke.kotlinke.android254.core.network.result.NetworkResult

/**
 * A hand-written [TopicsApi] for tests. Each function answers from its own queue of replies, in the order they were
 * queued, and a call with an empty queue fails the test.
 */
class FakeTopicsApi : TopicsApi {
    val getTopicsReplies = Replies<ItemsDto<TopicDto>>("getTopics")
    val getMyTopicsReplies = Replies<ItemsDto<TopicDto>>("getMyTopics")
    val getTrendingReplies = Replies<ItemsDto<TrendingTopicDto>>("getTrendingTopics")
    val setMyTopicsReplies = Replies<MemberDto>("setMyTopics")

    override suspend fun getTopics(): NetworkResult<ItemsDto<TopicDto>> = getTopicsReplies.next()

    override suspend fun getTrendingTopics(chapterId: String): NetworkResult<ItemsDto<TrendingTopicDto>> = getTrendingReplies.next()

    override suspend fun getMyTopics(): NetworkResult<ItemsDto<TopicDto>> = getMyTopicsReplies.next()

    override suspend fun setMyTopics(
        topicIds: List<String>,
        newTopics: List<String>,
    ): NetworkResult<MemberDto> = setMyTopicsReplies.next()
}
