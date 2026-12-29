package ke.kotlinke.android254.core.network.people

import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.request.delete
import io.ktor.client.request.get
import io.ktor.client.request.parameter
import io.ktor.client.request.post
import io.ktor.client.request.put
import io.ktor.client.request.setBody
import io.ktor.http.ContentType
import io.ktor.http.content.ByteArrayContent
import ke.kotlinke.android254.core.network.common.ItemsDto
import ke.kotlinke.android254.core.network.common.PageDto
import ke.kotlinke.android254.core.network.common.page
import ke.kotlinke.android254.core.network.result.NetworkResult
import ke.kotlinke.android254.core.network.result.safeRequest

/** The member endpoints of `docs/api/contract.md` → People and topics. Every call needs a bearer token. */
interface MembersApi {
    /** `GET /v1/me`: the signed-in member's profile. */
    suspend fun getMe(): NetworkResult<MemberDto>

    /**
     * `GET /v1/members/{id}`: one member's profile.
     *
     * @param id the member's ID.
     */
    suspend fun getMember(id: String): NetworkResult<MemberDto>

    /**
     * `GET /v1/members?q=&cursor=&limit=`: members matching [query], ordered by display name.
     *
     * @param query the search text. The backend rejects a query that is too short.
     * @param cursor the `nextCursor` from the previous page, or null for the first page.
     * @param limit the page size, or null for the backend default.
     */
    suspend fun searchMembers(
        query: String,
        cursor: String?,
        limit: Int?,
    ): NetworkResult<PageDto<MemberDto>>

    /**
     * `PUT /v1/me`: replaces the signed-in member's editable profile fields.
     *
     * @param body the new profile fields.
     */
    suspend fun updateMe(body: ProfileUpdateDto): NetworkResult<MemberDto>

    /**
     * `GET /v1/members/directory?q=&tag=&openToWork=&cursor=&limit=`: members other than the viewer, ordered by shared
     * topics with the viewer (most first), then by display name.
     *
     * @param q the search text. An empty string is allowed.
     * @param tag the tag ID to keep, or null for every member.
     * @param openToWork true to keep only members open to work. False sends no filter.
     * @param cursor the `nextCursor` from the previous page, or null for the first page.
     * @param limit the page size, or null for the backend default.
     */
    suspend fun getDirectory(
        q: String,
        tag: String?,
        openToWork: Boolean,
        cursor: String?,
        limit: Int?,
    ): NetworkResult<PageDto<MemberDto>>

    /** `GET /v1/me/suggested-members`: at most 10 members the viewer isn't connected to. */
    suspend fun getSuggestions(): NetworkResult<ItemsDto<MemberDto>>

    /**
     * `GET /v1/members/{id}/talks`: the member's accepted talks, newest `startsAt` first.
     *
     * @param id the member's ID.
     */
    suspend fun getTalks(id: String): NetworkResult<ItemsDto<MemberTalkDto>>

    /**
     * `POST /v1/members/{id}/mentorship-requests`: asks a member to mentor the viewer.
     *
     * @param id the member's ID.
     */
    suspend fun requestMentorship(id: String): NetworkResult<Unit>

    /** `PUT /v1/me/onboarding`: marks onboarding finished for the signed-in member. Calling it again keeps the first time. */
    suspend fun completeOnboarding(): NetworkResult<MemberDto>

    suspend fun deleteMe(): NetworkResult<Unit>

    suspend fun setPhoto(jpeg: ByteArray): NetworkResult<MemberDto>

    suspend fun removePhoto(): NetworkResult<MemberDto>
}

/** The Ktor-backed [MembersApi]. Paths resolve under `/v1/` through the client's default request. */
internal class KtorMembersApi(
    private val client: HttpClient,
) : MembersApi {
    override suspend fun getMe(): NetworkResult<MemberDto> =
        safeRequest(
            block = { client.get("me") },
            decode = { response -> response.body<MemberDto>() },
        )

    override suspend fun getMember(id: String): NetworkResult<MemberDto> =
        safeRequest(
            block = { client.get("members/$id") },
            decode = { response -> response.body<MemberDto>() },
        )

    override suspend fun searchMembers(
        query: String,
        cursor: String?,
        limit: Int?,
    ): NetworkResult<PageDto<MemberDto>> =
        safeRequest(
            block = {
                client.get("members") {
                    parameter("q", query)
                    page(cursor, limit)
                }
            },
            decode = { response -> response.body<PageDto<MemberDto>>() },
        )

    override suspend fun updateMe(body: ProfileUpdateDto): NetworkResult<MemberDto> =
        safeRequest(
            block = {
                client.put("me") {
                    setBody(body)
                }
            },
            decode = { response -> response.body<MemberDto>() },
        )

    override suspend fun getDirectory(
        q: String,
        tag: String?,
        openToWork: Boolean,
        cursor: String?,
        limit: Int?,
    ): NetworkResult<PageDto<MemberDto>> =
        safeRequest(
            block = {
                client.get("members/directory") {
                    parameter("q", q)
                    tag?.let { parameter("tag", it) }
                    if (openToWork) {
                        parameter("openToWork", true)
                    }
                    page(cursor, limit)
                }
            },
            decode = { response -> response.body<PageDto<MemberDto>>() },
        )

    override suspend fun getSuggestions(): NetworkResult<ItemsDto<MemberDto>> =
        safeRequest(
            block = { client.get("me/suggested-members") },
            decode = { response -> response.body<ItemsDto<MemberDto>>() },
        )

    override suspend fun getTalks(id: String): NetworkResult<ItemsDto<MemberTalkDto>> =
        safeRequest(
            block = { client.get("members/$id/talks") },
            decode = { response -> response.body<ItemsDto<MemberTalkDto>>() },
        )

    override suspend fun requestMentorship(id: String): NetworkResult<Unit> =
        safeRequest(
            block = { client.post("members/$id/mentorship-requests") },
        )

    override suspend fun completeOnboarding(): NetworkResult<MemberDto> =
        safeRequest(
            block = { client.put("me/onboarding") },
            decode = { response -> response.body<MemberDto>() },
        )

    override suspend fun deleteMe(): NetworkResult<Unit> =
        safeRequest(
            block = { client.delete("me") },
        )

    override suspend fun setPhoto(jpeg: ByteArray): NetworkResult<MemberDto> =
        safeRequest(
            block = {
                client.put("me/photo") {
                    setBody(ByteArrayContent(jpeg, ContentType.Image.JPEG))
                }
            },
            decode = { response -> response.body<MemberDto>() },
        )

    override suspend fun removePhoto(): NetworkResult<MemberDto> =
        safeRequest(
            block = { client.delete("me/photo") },
            decode = { response -> response.body<MemberDto>() },
        )
}
