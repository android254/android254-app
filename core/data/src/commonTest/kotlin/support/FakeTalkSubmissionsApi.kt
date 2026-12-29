package ke.kotlinke.android254.core.data.support

import ke.kotlinke.android254.core.network.common.PageDto
import ke.kotlinke.android254.core.network.result.NetworkResult
import ke.kotlinke.android254.core.network.talks.PanelInvitationDto
import ke.kotlinke.android254.core.network.talks.PanelInviteDto
import ke.kotlinke.android254.core.network.talks.PanelRoleDto
import ke.kotlinke.android254.core.network.talks.TalkMonthsDto
import ke.kotlinke.android254.core.network.talks.TalkSubmissionDto
import ke.kotlinke.android254.core.network.talks.TalkSubmissionsApi

/**
 * A hand-written [TalkSubmissionsApi] for tests. Each function answers from its own queue of replies, in the order they were
 * queued, and a call with an empty queue fails the test.
 */
class FakeTalkSubmissionsApi : TalkSubmissionsApi {
    val getMySubmissionsReplies = Replies<PageDto<TalkSubmissionDto>>("getMySubmissions")

    /** Every list request received, in call order, so a test can check which cursor was sent. */
    val getMySubmissionsRequests = mutableListOf<Pair<String?, Int?>>()
    val getSubmissionReplies = Replies<TalkSubmissionDto>("getSubmission")
    val getTalkMonthsReplies = Replies<TalkMonthsDto>("getTalkMonths")
    val saveSubmissionReplies = Replies<TalkSubmissionDto>("saveSubmission")
    val deleteSubmissionReplies = Replies<Unit>("deleteSubmission")
    val submitReplies = Replies<TalkSubmissionDto>("submit")
    val invitePanelistReplies = Replies<PanelInviteDto>("invitePanelist")
    val leavePanelReplies = Replies<Unit>("leavePanel")
    val getPanelInvitationReplies = Replies<PanelInvitationDto>("getPanelInvitation")
    val respondToPanelInviteReplies = Replies<PanelInvitationDto>("respondToPanelInvite")

    /** The ID of every draft save request received, in call order, so a test can check whether a save was sent. */
    val saveSubmissionIds = mutableListOf<String>()

    val saveSubmissionBodies = mutableListOf<TalkSubmissionDto>()

    /** The idempotency key of every submit request received, in call order, so a test can compare them with the stored keys. */
    val submitKeys = mutableListOf<String>()

    /** The idempotency key of every invite request received, in call order. */
    val invitePanelistKeys = mutableListOf<String>()

    /** The role sent with every invite request received, in call order. */
    val invitePanelistRoles = mutableListOf<PanelRoleDto>()

    override suspend fun getMySubmissions(
        cursor: String?,
        limit: Int?,
    ): NetworkResult<PageDto<TalkSubmissionDto>> {
        getMySubmissionsRequests += cursor to limit
        return getMySubmissionsReplies.next()
    }

    override suspend fun getTalkMonths(): NetworkResult<TalkMonthsDto> = getTalkMonthsReplies.next()

    override suspend fun getSubmission(id: String): NetworkResult<TalkSubmissionDto> = getSubmissionReplies.next()

    override suspend fun saveSubmission(
        id: String,
        body: TalkSubmissionDto,
    ): NetworkResult<TalkSubmissionDto> {
        saveSubmissionIds += id
        saveSubmissionBodies += body
        return saveSubmissionReplies.next()
    }

    override suspend fun deleteSubmission(id: String): NetworkResult<Unit> = deleteSubmissionReplies.next()

    override suspend fun submit(
        id: String,
        idempotencyKey: String,
    ): NetworkResult<TalkSubmissionDto> {
        submitKeys += idempotencyKey
        return submitReplies.next()
    }

    override suspend fun invitePanelist(
        id: String,
        memberId: String,
        role: PanelRoleDto,
        idempotencyKey: String,
    ): NetworkResult<PanelInviteDto> {
        invitePanelistKeys += idempotencyKey
        invitePanelistRoles += role
        return invitePanelistReplies.next()
    }

    override suspend fun leavePanel(id: String): NetworkResult<Unit> = leavePanelReplies.next()

    override suspend fun getPanelInvitation(
        submissionId: String,
    ): NetworkResult<PanelInvitationDto> = getPanelInvitationReplies.next()

    override suspend fun respondToPanelInvite(
        submissionId: String,
        accept: Boolean,
    ): NetworkResult<PanelInvitationDto> = respondToPanelInviteReplies.next()
}
