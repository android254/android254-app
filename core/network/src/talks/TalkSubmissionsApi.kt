package ke.kotlinke.android254.core.network.talks

import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.request.delete
import io.ktor.client.request.get
import io.ktor.client.request.post
import io.ktor.client.request.put
import io.ktor.client.request.setBody
import ke.kotlinke.android254.core.network.common.PageDto
import ke.kotlinke.android254.core.network.common.idempotencyKey
import ke.kotlinke.android254.core.network.common.page
import ke.kotlinke.android254.core.network.result.NetworkResult
import ke.kotlinke.android254.core.network.result.safeRequest

/**
 * The talk submission endpoints of `docs/api/contract.md` → Talks and notifications → Talk submissions. All need a
 * bearer token. [submit] and [invitePanelist] are writes, so the caller passes an idempotency key that it reuses on
 * every retry of the action.
 */
interface TalkSubmissionsApi {
    /**
     * `GET /v1/me/talk-submissions?cursor=&limit=`: the signed-in member's submissions, most recently changed first.
     *
     * @param cursor the `nextCursor` from the previous page, or null for the first page.
     * @param limit the page size, or null for the backend default.
     */
    suspend fun getMySubmissions(
        cursor: String?,
        limit: Int?,
    ): NetworkResult<PageDto<TalkSubmissionDto>>

    /**
     * `GET /v1/me/talk-submissions/{id}`: one of the signed-in member's submissions.
     *
     * @param id the submission to read.
     */
    suspend fun getSubmission(id: String): NetworkResult<TalkSubmissionDto>

    /**
     * `PUT /v1/me/talk-submissions/{id}`: saves a draft. The backend answers `CONFLICT` once the talk is submitted.
     *
     * @param id the submission to save. The app generates the ID of a new draft.
     * @param body the full draft, with status `DRAFT`.
     */
    suspend fun saveSubmission(
        id: String,
        body: TalkSubmissionDto,
    ): NetworkResult<TalkSubmissionDto>

    /**
     * `POST /v1/me/talk-submissions/{id}/submit`: submits a draft. The backend checks the required fields.
     *
     * @param id the draft to submit.
     * @param idempotencyKey an app-generated UUID, created once per user action and reused on retries.
     */
    suspend fun submit(
        id: String,
        idempotencyKey: String,
    ): NetworkResult<TalkSubmissionDto>

    /**
     * `POST /v1/me/talk-submissions/{id}/panelists`: invites a member to a panel.
     *
     * @param id the panel submission to invite to.
     * @param memberId the member to invite.
     * @param idempotencyKey an app-generated UUID, created once per user action and reused on retries.
     */
    suspend fun invitePanelist(
        id: String,
        memberId: String,
        idempotencyKey: String,
    ): NetworkResult<PanelInviteDto>

    /**
     * `DELETE /v1/me/talk-submissions/{id}/panelists/me`: the signed-in member leaves a panel.
     *
     * @param id the panel submission to leave.
     */
    suspend fun leavePanel(id: String): NetworkResult<Unit>
}

/** The Ktor-backed [TalkSubmissionsApi]. Paths resolve under `/v1/` through the client's default request. */
internal class KtorTalkSubmissionsApi(
    private val client: HttpClient,
) : TalkSubmissionsApi {
    override suspend fun getMySubmissions(
        cursor: String?,
        limit: Int?,
    ): NetworkResult<PageDto<TalkSubmissionDto>> =
        safeRequest(
            block = {
                client.get("me/talk-submissions") {
                    page(cursor, limit)
                }
            },
            decode = { response -> response.body<PageDto<TalkSubmissionDto>>() },
        )

    override suspend fun getSubmission(id: String): NetworkResult<TalkSubmissionDto> =
        safeRequest(
            block = { client.get(submissionPath(id)) },
            decode = { response -> response.body<TalkSubmissionDto>() },
        )

    override suspend fun saveSubmission(
        id: String,
        body: TalkSubmissionDto,
    ): NetworkResult<TalkSubmissionDto> =
        safeRequest(
            block = {
                client.put(submissionPath(id)) {
                    setBody(body)
                }
            },
            decode = { response -> response.body<TalkSubmissionDto>() },
        )

    override suspend fun submit(
        id: String,
        idempotencyKey: String,
    ): NetworkResult<TalkSubmissionDto> =
        safeRequest(
            block = {
                client.post("${submissionPath(id)}/submit") {
                    idempotencyKey(idempotencyKey)
                }
            },
            decode = { response -> response.body<TalkSubmissionDto>() },
        )

    override suspend fun invitePanelist(
        id: String,
        memberId: String,
        idempotencyKey: String,
    ): NetworkResult<PanelInviteDto> =
        safeRequest(
            block = {
                client.post("${submissionPath(id)}/panelists") {
                    idempotencyKey(idempotencyKey)
                    setBody(InvitePanelistRequestDto(memberId))
                }
            },
            decode = { response -> response.body<PanelInviteDto>() },
        )

    override suspend fun leavePanel(id: String): NetworkResult<Unit> =
        safeRequest(
            block = { client.delete("${submissionPath(id)}/panelists/me") },
        )
}

/** The path of one of the signed-in member's talk submissions, under `/v1/`. */
private fun submissionPath(id: String): String = "me/talk-submissions/$id"
