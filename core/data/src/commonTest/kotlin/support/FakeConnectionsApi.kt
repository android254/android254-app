package ke.kotlinke.android254.core.data.support

import ke.kotlinke.android254.core.network.common.PageDto
import ke.kotlinke.android254.core.network.community.ConnectionCodeDto
import ke.kotlinke.android254.core.network.community.ConnectionDto
import ke.kotlinke.android254.core.network.community.ConnectionStateDto
import ke.kotlinke.android254.core.network.community.ConnectionsApi
import ke.kotlinke.android254.core.network.community.NetworkDto
import ke.kotlinke.android254.core.network.result.NetworkResult

/**
 * A hand-written [ConnectionsApi] for tests. Each function answers from its own queue of replies, in the order they were
 * queued, and a call with an empty queue fails the test.
 */
class FakeConnectionsApi : ConnectionsApi {
    val getConnectionsReplies = Replies<PageDto<ConnectionDto>>("getConnections")

    /** Every list request received, in call order, so a test can check which cursor was sent. */
    val getConnectionsRequests = mutableListOf<Pair<String?, Int?>>()
    val getConnectionReplies = Replies<ConnectionStateDto>("getConnection")
    val connectReplies = Replies<ConnectionDto>("connect")

    /** The idempotency key of every connect request received, in call order, so a test can check retries reuse it. */
    val connectKeys = mutableListOf<String>()
    val connectToMemberReplies = Replies<ConnectionDto>("connectToMember")
    val getNetworkReplies = Replies<NetworkDto>("getNetwork")

    /** The member ID of every connect-by-member request received, in call order. */
    val connectToMemberIds = mutableListOf<String>()
    val removeConnectionReplies = Replies<Unit>("removeConnection")
    val getMyCodeReplies = Replies<ConnectionCodeDto>("getMyCode")
    val resetMyCodeReplies = Replies<ConnectionCodeDto>("resetMyCode")

    override suspend fun getConnections(
        cursor: String?,
        limit: Int?,
    ): NetworkResult<PageDto<ConnectionDto>> {
        getConnectionsRequests += cursor to limit
        return getConnectionsReplies.next()
    }

    override suspend fun getConnection(memberId: String): NetworkResult<ConnectionStateDto> = getConnectionReplies.next()

    override suspend fun connect(
        code: String,
        idempotencyKey: String,
    ): NetworkResult<ConnectionDto> {
        connectKeys += idempotencyKey
        return connectReplies.next()
    }

    override suspend fun connectToMember(
        memberId: String,
        idempotencyKey: String,
    ): NetworkResult<ConnectionDto> {
        connectToMemberIds += memberId
        connectKeys += idempotencyKey
        return connectToMemberReplies.next()
    }

    override suspend fun getNetwork(): NetworkResult<NetworkDto> = getNetworkReplies.next()

    override suspend fun removeConnection(memberId: String): NetworkResult<Unit> = removeConnectionReplies.next()

    override suspend fun getMyCode(): NetworkResult<ConnectionCodeDto> = getMyCodeReplies.next()

    override suspend fun resetMyCode(): NetworkResult<ConnectionCodeDto> = resetMyCodeReplies.next()
}
