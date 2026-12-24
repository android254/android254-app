package ke.kotlinke.android254.core.network.people

import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.request.delete
import io.ktor.client.request.get
import io.ktor.client.request.put
import io.ktor.client.request.setBody
import ke.kotlinke.android254.core.network.common.ItemsDto
import ke.kotlinke.android254.core.network.result.NetworkResult
import ke.kotlinke.android254.core.network.result.safeRequest

/**
 * The chapter endpoints of `docs/api/contract.md` → People and topics. [getChapters] is public. The others need a
 * bearer token.
 */
interface ChaptersApi {
    /** `GET /v1/chapters`: every chapter, ordered by name. */
    suspend fun getChapters(): NetworkResult<ItemsDto<ChapterDto>>

    /**
     * `PUT /v1/me/home-chapter`: sets the member's home chapter.
     *
     * @param chapterId the chapter to set as the home chapter.
     */
    suspend fun setHomeChapter(chapterId: String): NetworkResult<MemberDto>

    /**
     * `PUT /v1/me/chapters/{chapterId}/follow`: follows a chapter.
     *
     * @param chapterId the chapter to follow.
     */
    suspend fun followChapter(chapterId: String): NetworkResult<MemberDto>

    /**
     * `DELETE /v1/me/chapters/{chapterId}/follow`: unfollows a chapter.
     *
     * @param chapterId the chapter to unfollow.
     */
    suspend fun unfollowChapter(chapterId: String): NetworkResult<MemberDto>
}

/** The Ktor-backed [ChaptersApi]. Paths resolve under `/v1/` through the client's default request. */
internal class KtorChaptersApi(
    private val client: HttpClient,
) : ChaptersApi {
    override suspend fun getChapters(): NetworkResult<ItemsDto<ChapterDto>> =
        safeRequest(
            block = { client.get("chapters") },
            decode = { response -> response.body<ItemsDto<ChapterDto>>() },
        )

    override suspend fun setHomeChapter(chapterId: String): NetworkResult<MemberDto> =
        safeRequest(
            block = {
                client.put("me/home-chapter") {
                    setBody(SetHomeChapterRequestDto(chapterId))
                }
            },
            decode = { response -> response.body<MemberDto>() },
        )

    override suspend fun followChapter(chapterId: String): NetworkResult<MemberDto> =
        safeRequest(
            block = { client.put("me/chapters/$chapterId/follow") },
            decode = { response -> response.body<MemberDto>() },
        )

    override suspend fun unfollowChapter(chapterId: String): NetworkResult<MemberDto> =
        safeRequest(
            block = { client.delete("me/chapters/$chapterId/follow") },
            decode = { response -> response.body<MemberDto>() },
        )
}
