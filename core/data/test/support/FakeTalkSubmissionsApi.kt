package ke.kotlinke.android254.core.data.support

import ke.kotlinke.android254.core.network.common.PageDto
import ke.kotlinke.android254.core.network.result.NetworkResult
import ke.kotlinke.android254.core.network.talks.PanelInviteDto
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
    val saveSubmissionReplies = Replies<TalkSubmissionDto>("saveSubmission")
    val submitReplies = Replies<TalkSubmissionDto>("submit")
    val invitePanelistReplies = Replies<PanelInviteDto>("invitePanelist")
    val leavePanelReplies = Replies<Unit>("leavePanel")

    /** The ID of every draft save request received, in call order, so a test can check whether a save was sent. */
    val saveSubmissionIds = mutableListOf<String>()

    /** The idempotency key of every submit request received, in call order, so a test can compare them with the stored keys. */
    val submitKeys = mutableListOf<String>()

    /** The idempotency key of every invite request received, in call order. */
    val invitePanelistKeys = mutableListOf<String>()

    override suspend fun getMySubmissions(
        cursor: String?,
        limit: Int?,
    ): NetworkResult<PageDto<TalkSubmissionDto>> {
        getMySubmissionsRequests += cursor to limit
        return getMySubmissionsReplies.next()
    }

    override suspend fun getSubmission(id: String): NetworkResult<TalkSubmissionDto> = getSubmissionReplies.next()

    override suspend fun saveSubmission(
        id: String,
        body: TalkSubmissionDto,
    ): NetworkResult<TalkSubmissionDto> {
        saveSubmissionIds += id
        return saveSubmissionReplies.next()
    }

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
        idempotencyKey: String,
    ): NetworkResult<PanelInviteDto> {
        invitePanelistKeys += idempotencyKey
        return invitePanelistReplies.next()
    }

    override suspend fun leavePanel(id: String): NetworkResult<Unit> = leavePanelReplies.next()
}
