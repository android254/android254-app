package ke.kotlinke.android254.core.network.people

import io.ktor.client.request.HttpRequestData
import io.ktor.http.content.OutgoingContent
import ke.kotlinke.android254.core.network.common.ItemsDto
import ke.kotlinke.android254.core.network.fixtures.CHAPTERS_JSON
import ke.kotlinke.android254.core.network.fixtures.MEMBER_JSON
import ke.kotlinke.android254.core.network.result.NetworkResult
import ke.kotlinke.android254.core.network.support.mockClient
import ke.kotlinke.android254.core.network.support.respondJson
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDate
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import kotlin.test.Test
import kotlin.test.assertEquals

class ChaptersApiContractTest {
    private val expectedChapter =
        ChapterDto(
            id = "chp_nairobi",
            name = "Nairobi",
            city = "Nairobi",
            kind = ChapterKind.CITY,
            memberCount = 1240,
        )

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
    fun `GET chapters decodes the chapter list`() =
        runTest {
            val sent = mutableListOf<HttpRequestData>()
            val api =
                KtorChaptersApi(
                    mockClient { request ->
                        sent += request
                        respondJson(CHAPTERS_JSON)
                    },
                )

            val result = api.getChapters()

            assertEquals(NetworkResult.Success(ItemsDto(listOf(expectedChapter))), result)
            val request = sent.single()
            assertEquals("GET", request.method.value)
            assertEquals("/v1/chapters", request.url.encodedPath)
        }

    @Test
    fun `PUT me home-chapter sends the chapter ID and decodes the member`() =
        runTest {
            val sent = mutableListOf<HttpRequestData>()
            val api =
                KtorChaptersApi(
                    mockClient { request ->
                        sent += request
                        respondJson(MEMBER_JSON)
                    },
                )

            val result = api.setHomeChapter("chp_nairobi")

            assertEquals(NetworkResult.Success(expectedMember), result)
            val request = sent.single()
            assertEquals("PUT", request.method.value)
            assertEquals("/v1/me/home-chapter", request.url.encodedPath)
            assertEquals(buildJsonObject { put("chapterId", "chp_nairobi") }, request.jsonBody())
        }

    @Test
    fun `PUT follow sends no body and decodes the member`() =
        runTest {
            val sent = mutableListOf<HttpRequestData>()
            val api =
                KtorChaptersApi(
                    mockClient { request ->
                        sent += request
                        respondJson(MEMBER_JSON)
                    },
                )

            val result = api.followChapter("chp_nairobi")

            assertEquals(NetworkResult.Success(expectedMember), result)
            val request = sent.single()
            assertEquals("PUT", request.method.value)
            assertEquals("/v1/me/chapters/chp_nairobi/follow", request.url.encodedPath)
        }

    @Test
    fun `DELETE follow sends no body and decodes the member`() =
        runTest {
            val sent = mutableListOf<HttpRequestData>()
            val api =
                KtorChaptersApi(
                    mockClient { request ->
                        sent += request
                        respondJson(MEMBER_JSON)
                    },
                )

            val result = api.unfollowChapter("chp_nairobi")

            assertEquals(NetworkResult.Success(expectedMember), result)
            val request = sent.single()
            assertEquals("DELETE", request.method.value)
            assertEquals("/v1/me/chapters/chp_nairobi/follow", request.url.encodedPath)
        }

    /** The request body as parsed JSON, so key order and whitespace don't matter. */
    private fun HttpRequestData.jsonBody(): JsonElement {
        val content = body as OutgoingContent.ByteArrayContent
        return Json.parseToJsonElement(content.bytes().decodeToString())
    }
}
