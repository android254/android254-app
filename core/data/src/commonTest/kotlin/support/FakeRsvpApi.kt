package ke.kotlinke.android254.core.data.support

import ke.kotlinke.android254.core.network.attendance.RsvpApi
import ke.kotlinke.android254.core.network.attendance.RsvpDto
import ke.kotlinke.android254.core.network.attendance.TicketDto
import ke.kotlinke.android254.core.network.result.NetworkResult

/**
 * A hand-written [RsvpApi] for tests. Each function answers from its own queue of replies, in the order they were
 * queued, and a call with an empty queue fails the test. The idempotency keys the write calls sent are kept in order.
 */
class FakeRsvpApi : RsvpApi {
    val getRsvpReplies = Replies<RsvpDto>("getRsvp")
    val rsvpReplies = Replies<RsvpDto>("rsvp")
    val cancelRsvpReplies = Replies<RsvpDto>("cancelRsvp")
    val ticketReplies = Replies<TicketDto>("getTicket")

    /** The `Idempotency-Key` of each `rsvp` and `cancelRsvp` call, in call order. */
    val idempotencyKeys = mutableListOf<String>()

    override suspend fun getRsvp(eventId: String): NetworkResult<RsvpDto> = getRsvpReplies.next()

    override suspend fun rsvp(
        eventId: String,
        idempotencyKey: String,
    ): NetworkResult<RsvpDto> {
        idempotencyKeys += idempotencyKey
        return rsvpReplies.next()
    }

    override suspend fun cancelRsvp(
        eventId: String,
        idempotencyKey: String,
    ): NetworkResult<RsvpDto> {
        idempotencyKeys += idempotencyKey
        return cancelRsvpReplies.next()
    }

    override suspend fun getTicket(eventId: String): NetworkResult<TicketDto> = ticketReplies.next()
}
