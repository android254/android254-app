package ke.kotlinke.android254.core.network.people

import io.ktor.client.request.HttpRequestData
import io.ktor.http.content.OutgoingContent
import ke.kotlinke.android254.core.network.common.ItemsDto
import ke.kotlinke.android254.core.network.fixtures.MEMBER_JSON
import ke.kotlinke.android254.core.network.fixtures.TOPICS_JSON
import ke.kotlinke.android254.core.network.fixtures.TRENDING_TOPICS_JSON
import ke.kotlinke.android254.core.network.result.NetworkResult
import ke.kotlinke.android254.core.network.support.mockClient
import ke.kotlinke.android254.core.network.support.respondJson
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDate
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import kotlin.test.Test
import kotlin.test.assertEquals

class TopicsApiContractTest {
    private val expectedTopic =
        TopicDto(id = "top_compose", name = "Jetpack Compose", category = "STACK", description = "Declarative UI for Android")

    private val expectedMember =
        MemberDto(
            id = "mem_01",
            displayName = "Zawadi Otieno",
            githubHandle = "zawadi",
            avatarUrl = null,
            headline = "Android engineer",
            bio = null,
            homeChapterId = "chp_nairobi",
            followedChapterIds = listOf("chp_nairobi", "chp_online"),
            topicIds = listOf("top_compose", "top_kmp"),
            links = listOf(ProfileLinkDto(ProfileLinkType.GITHUB, "https://github.com/zawadi")),
            openToWork = false,
            joinedOn = LocalDate.parse("2026-03-14"),
        )

    @Test
    fun `GET topics decodes the topic list`() =
        runTest {
            val sent = mutableListOf<HttpRequestData>()
            val api =
                KtorTopicsApi(
                    mockClient { request ->
                        sent += request
                        respondJson(TOPICS_JSON)
                    },
                )

            val result = api.getTopics()

            assertEquals(NetworkResult.Success(ItemsDto(listOf(expectedTopic))), result)
            val request = sent.single()
            assertEquals("GET", request.method.value)
            assertEquals("/v1/topics", request.url.encodedPath)
        }

    @Test
    fun `a topic without a category decodes with a null category`() =
        runTest {
            val api = KtorTopicsApi(mockClient { respondJson("""{ "items": [ { "id": "top_kmp", "name": "Kotlin Multiplatform" } ] }""") })

            val result = api.getTopics()

            assertEquals(NetworkResult.Success(ItemsDto(listOf(TopicDto(id = "top_kmp", name = "Kotlin Multiplatform")))), result)
        }

    @Test
    fun `GET trending topics for a chapter decodes the count and topic`() =
        runTest {
            val sent = mutableListOf<HttpRequestData>()
            val api =
                KtorTopicsApi(
                    mockClient { request ->
                        sent += request
                        respondJson(TRENDING_TOPICS_JSON)
                    },
                )

            val result = api.getTrendingTopics("chp_nairobi")

            assertEquals(
                NetworkResult.Success(ItemsDto(listOf(TrendingTopicDto(topic = expectedTopic, count = 42)))),
                result,
            )
            val request = sent.single()
            assertEquals("GET", request.method.value)
            assertEquals("/v1/chapters/chp_nairobi/trending-topics", request.url.encodedPath)
        }

    @Test
    fun `GET my topics decodes the member's topics`() =
        runTest {
            val sent = mutableListOf<HttpRequestData>()
            val api =
                KtorTopicsApi(
                    mockClient { request ->
                        sent += request
                        respondJson(TOPICS_JSON)
                    },
                )

            val result = api.getMyTopics()

            assertEquals(NetworkResult.Success(ItemsDto(listOf(expectedTopic))), result)
            val request = sent.single()
            assertEquals("GET", request.method.value)
            assertEquals("/v1/me/topics", request.url.encodedPath)
        }

    @Test
    fun `PUT my topics sends the topic IDs and decodes the member`() =
        runTest {
            val sent = mutableListOf<HttpRequestData>()
            val api =
                KtorTopicsApi(
                    mockClient { request ->
                        sent += request
                        respondJson(MEMBER_JSON)
                    },
                )

            val result = api.setMyTopics(listOf("top_compose", "top_kmp"))

            assertEquals(NetworkResult.Success(expectedMember), result)
            val request = sent.single()
            assertEquals("PUT", request.method.value)
            assertEquals("/v1/me/topics", request.url.encodedPath)
            assertEquals(
                buildJsonObject {
                    put(
                        "topicIds",
                        buildJsonArray {
                            add(JsonPrimitive("top_compose"))
                            add(JsonPrimitive("top_kmp"))
                        },
                    )
                },
                request.jsonBody(),
            )
        }

    @Test
    fun `PUT my topics sends the new topic names`() =
        runTest {
            val sent = mutableListOf<HttpRequestData>()
            val api =
                KtorTopicsApi(
                    mockClient { request ->
                        sent += request
                        respondJson(MEMBER_JSON)
                    },
                )

            api.setMyTopics(emptyList(), listOf("Flutter"))

            assertEquals(
                buildJsonObject {
                    put("topicIds", buildJsonArray { })
                    put("newTopics", buildJsonArray { add(JsonPrimitive("Flutter")) })
                },
                sent.single().jsonBody(),
            )
        }

    /** The request body as parsed JSON, so key order and whitespace don't matter. */
    private fun HttpRequestData.jsonBody(): JsonElement {
        val content = body as OutgoingContent.ByteArrayContent
        return Json.parseToJsonElement(content.bytes().decodeToString())
    }
}
