package ke.kotlinke.android254.core.data.support

import ke.kotlinke.android254.core.network.attendance.CheckInApi
import ke.kotlinke.android254.core.network.attendance.CheckInCodeDto
import ke.kotlinke.android254.core.network.attendance.CheckInResultDto
import ke.kotlinke.android254.core.network.attendance.CheckInSummaryDto
import ke.kotlinke.android254.core.network.common.PageDto
import ke.kotlinke.android254.core.network.result.NetworkResult

/**
 * A hand-written [CheckInApi] for tests. Each function answers from its own queue of replies, in the order they were
 * queued, and a call with an empty queue fails the test. The codes and idempotency keys the calls sent are kept in
 * call order.
 */
class FakeCheckInApi : CheckInApi {
    val checkInReplies = Replies<CheckInResultDto>("checkIn")
    val undoReplies = Replies<CheckInResultDto>("undoLastCheckIn")
    val summaryReplies = Replies<CheckInSummaryDto>("getSummary")
    val recentReplies = Replies<PageDto<CheckInResultDto>>("getRecentCheckIns")

    /** The code each `checkIn` call sent, in call order. */
    val sentCodes = mutableListOf<CheckInCodeDto>()

    /** The `Idempotency-Key` of each `checkIn` and `undoLastCheckIn` call, in call order. */
    val idempotencyKeys = mutableListOf<String>()

    override suspend fun checkIn(
        eventId: String,
        code: CheckInCodeDto,
        idempotencyKey: String,
    ): NetworkResult<CheckInResultDto> {
        sentCodes += code
        idempotencyKeys += idempotencyKey
        return checkInReplies.next()
    }

    override suspend fun undoLastCheckIn(
        eventId: String,
        idempotencyKey: String,
    ): NetworkResult<CheckInResultDto> {
        idempotencyKeys += idempotencyKey
        return undoReplies.next()
    }

    override suspend fun getSummary(eventId: String): NetworkResult<CheckInSummaryDto> = summaryReplies.next()

    override suspend fun getRecentCheckIns(
        eventId: String,
        cursor: String?,
        limit: Int?,
    ): NetworkResult<PageDto<CheckInResultDto>> = recentReplies.next()
}
