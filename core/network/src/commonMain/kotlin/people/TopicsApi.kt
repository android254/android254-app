package ke.kotlinke.android254.core.network.people

import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.request.get
import io.ktor.client.request.put
import io.ktor.client.request.setBody
import ke.kotlinke.android254.core.network.common.ItemsDto
import ke.kotlinke.android254.core.network.result.NetworkResult
import ke.kotlinke.android254.core.network.result.safeRequest

/**
 * The topic endpoints of `docs/api/contract.md` → People and topics. [getTopics] and [getTrendingTopics] are public.
 * The others need a bearer token.
 */
interface TopicsApi {
    /** `GET /v1/topics`: every topic, ordered by name. */
    suspend fun getTopics(): NetworkResult<ItemsDto<TopicDto>>

    /**
     * `GET /v1/chapters/{chapterId}/trending-topics`: the topics trending in a chapter, highest count first.
     *
     * @param chapterId the chapter to read the trending topics for.
     */
    suspend fun getTrendingTopics(chapterId: String): NetworkResult<ItemsDto<TrendingTopicDto>>

    /** `GET /v1/me/topics`: the signed-in member's topics. */
    suspend fun getMyTopics(): NetworkResult<ItemsDto<TopicDto>>

    /**
     * `PUT /v1/me/topics`: replaces the signed-in member's topics.
     *
     * @param topicIds the IDs of the topics to set. The backend rejects an unknown ID.
     * @param newTopics names the member typed, which the backend finds or creates.
     */
    suspend fun setMyTopics(
        topicIds: List<String>,
        newTopics: List<String> = emptyList(),
    ): NetworkResult<MemberDto>
}

/** The Ktor-backed [TopicsApi]. Paths resolve under `/v1/` through the client's default request. */
internal class KtorTopicsApi(
    private val client: HttpClient,
) : TopicsApi {
    override suspend fun getTopics(): NetworkResult<ItemsDto<TopicDto>> =
        safeRequest(
            block = { client.get("topics") },
            decode = { response -> response.body<ItemsDto<TopicDto>>() },
        )

    override suspend fun getTrendingTopics(chapterId: String): NetworkResult<ItemsDto<TrendingTopicDto>> =
        safeRequest(
            block = { client.get("chapters/$chapterId/trending-topics") },
            decode = { response -> response.body<ItemsDto<TrendingTopicDto>>() },
        )

    override suspend fun getMyTopics(): NetworkResult<ItemsDto<TopicDto>> =
        safeRequest(
            block = { client.get("me/topics") },
            decode = { response -> response.body<ItemsDto<TopicDto>>() },
        )

    override suspend fun setMyTopics(
        topicIds: List<String>,
        newTopics: List<String>,
    ): NetworkResult<MemberDto> =
        safeRequest(
            block = {
                client.put("me/topics") {
                    setBody(SetMyTopicsRequestDto(topicIds, newTopics))
                }
            },
            decode = { response -> response.body<MemberDto>() },
        )
}
