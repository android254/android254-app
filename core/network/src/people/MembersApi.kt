package ke.kotlinke.android254.core.network.people

import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.request.get
import io.ktor.client.request.parameter
import io.ktor.client.request.put
import io.ktor.client.request.setBody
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

    /** `PUT /v1/me/onboarding`: marks onboarding finished for the signed-in member. Calling it again keeps the first time. */
    suspend fun completeOnboarding(): NetworkResult<MemberDto>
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

    override suspend fun completeOnboarding(): NetworkResult<MemberDto> =
        safeRequest(
            block = { client.put("me/onboarding") },
            decode = { response -> response.body<MemberDto>() },
        )
}
