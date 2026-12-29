package ke.kotlinke.android254.core.network.talks

import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.request.delete
import io.ktor.client.request.get
import io.ktor.client.request.post
import io.ktor.client.request.put
import io.ktor.client.request.setBody
import ke.kotlinke.android254.core.network.NetworkJson
import ke.kotlinke.android254.core.network.common.PageDto
import ke.kotlinke.android254.core.network.common.idempotencyKey
import ke.kotlinke.android254.core.network.common.page
import ke.kotlinke.android254.core.network.result.NetworkResult
import ke.kotlinke.android254.core.network.result.safeRequest
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.encodeToJsonElement
import kotlinx.serialization.json.jsonObject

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

    suspend fun getTalkMonths(): NetworkResult<TalkMonthsDto>

    /**
     * `GET /v1/me/talk-submissions/{id}`: one of the signed-in member's submissions.
     *
     * @param id the submission to read.
     */
    suspend fun getSubmission(id: String): NetworkResult<TalkSubmissionDto>

    /**
     * `PUT /v1/me/talk-submissions/{id}`: saves a draft, or edits a submitted talk. The backend answers `CONFLICT` once
     * the talk is decided.
     *
     * @param id the submission to save. The app generates the ID of a new draft.
     * @param body the full talk, with status `DRAFT` or `SUBMITTED`.
     */
    suspend fun saveSubmission(
        id: String,
        body: TalkSubmissionDto,
    ): NetworkResult<TalkSubmissionDto>

    suspend fun deleteSubmission(id: String): NetworkResult<Unit>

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
     * @param role the part the invited member will play, `MODERATOR` or `PANELIST`.
     * @param idempotencyKey an app-generated UUID, created once per user action and reused on retries.
     */
    suspend fun invitePanelist(
        id: String,
        memberId: String,
        role: PanelRoleDto,
        idempotencyKey: String,
    ): NetworkResult<PanelInviteDto>

    /**
     * `DELETE /v1/me/talk-submissions/{id}/panelists/me`: the signed-in member leaves a panel.
     *
     * @param id the panel submission to leave.
     */
    suspend fun leavePanel(id: String): NetworkResult<Unit>

    /**
     * `GET /v1/me/panel-invites/{submissionId}`: the viewer's own invitation to a panel.
     *
     * @param submissionId the panel submission the viewer may be invited to.
     */
    suspend fun getPanelInvitation(submissionId: String): NetworkResult<PanelInvitationDto>

    /**
     * `POST /v1/me/panel-invites/{submissionId}/response`: accepts or declines the viewer's invitation.
     *
     * @param submissionId the panel submission the invitation is for.
     * @param accept true to join the panel, false to decline.
     */
    suspend fun respondToPanelInvite(
        submissionId: String,
        accept: Boolean,
    ): NetworkResult<PanelInvitationDto>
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

    override suspend fun getTalkMonths(): NetworkResult<TalkMonthsDto> =
        safeRequest(
            block = { client.get("me/talk-months") },
            decode = { response -> response.body<TalkMonthsDto>() },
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
                    setBody(body.withExplicitMonth())
                }
            },
            decode = { response -> response.body<TalkSubmissionDto>() },
        )

    override suspend fun deleteSubmission(id: String): NetworkResult<Unit> =
        safeRequest(
            block = { client.delete(submissionPath(id)) },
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
        role: PanelRoleDto,
        idempotencyKey: String,
    ): NetworkResult<PanelInviteDto> =
        safeRequest(
            block = {
                client.post("${submissionPath(id)}/panelists") {
                    idempotencyKey(idempotencyKey)
                    setBody(InvitePanelistRequestDto(memberId = memberId, role = role))
                }
            },
            decode = { response -> response.body<PanelInviteDto>() },
        )

    override suspend fun leavePanel(id: String): NetworkResult<Unit> =
        safeRequest(
            block = { client.delete("${submissionPath(id)}/panelists/me") },
        )

    override suspend fun getPanelInvitation(submissionId: String): NetworkResult<PanelInvitationDto> =
        safeRequest(
            block = { client.get(panelInvitePath(submissionId)) },
            decode = { response -> response.body<PanelInvitationDto>() },
        )

    override suspend fun respondToPanelInvite(
        submissionId: String,
        accept: Boolean,
    ): NetworkResult<PanelInvitationDto> =
        safeRequest(
            block = {
                client.post("${panelInvitePath(submissionId)}/response") {
                    setBody(RespondToPanelInviteRequestDto(accept))
                }
            },
            decode = { response -> response.body<PanelInvitationDto>() },
        )
}

// NetworkJson leaves nulls out, and the backend keeps the saved month when the field is missing, so "any month" is sent as null.
private fun TalkSubmissionDto.withExplicitMonth(): JsonObject =
    JsonObject(
        NetworkJson.encodeToJsonElement(this).jsonObject + ("preferredMonth" to JsonPrimitive(preferredMonth?.toString())),
    )

/** The path of one of the signed-in member's talk submissions, under `/v1/`. */
private fun submissionPath(id: String): String = "me/talk-submissions/$id"

/** The path of the signed-in member's invitation to a panel, under `/v1/`. */
private fun panelInvitePath(submissionId: String): String = "me/panel-invites/$submissionId"
