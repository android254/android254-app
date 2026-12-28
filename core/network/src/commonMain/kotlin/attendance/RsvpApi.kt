package ke.kotlinke.android254.core.network.attendance

import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.request.delete
import io.ktor.client.request.get
import io.ktor.client.request.post
import ke.kotlinke.android254.core.network.common.idempotencyKey
import ke.kotlinke.android254.core.network.result.NetworkResult
import ke.kotlinke.android254.core.network.result.safeRequest

/**
 * The RSVP and ticket endpoints of `docs/api/contract.md` → Attendance. All need a bearer token. [rsvp] and
 * [cancelRsvp] are writes, so the caller passes an idempotency key that it reuses on every retry of the action.
 */
interface RsvpApi {
    /**
     * `GET /v1/events/{eventId}/rsvp`: the signed-in member's RSVP. The status is `NOT_RESPONDED` when there is none.
     *
     * @param eventId the event whose RSVP to read.
     */
    suspend fun getRsvp(eventId: String): NetworkResult<RsvpDto>

    /**
     * `POST /v1/events/{eventId}/rsvp`: RSVPs the signed-in member as going, or waitlisted when the event is full.
     *
     * @param eventId the event to RSVP to.
     * @param idempotencyKey an app-generated UUID, created once per user action and reused on retries.
     */
    suspend fun rsvp(
        eventId: String,
        idempotencyKey: String,
    ): NetworkResult<RsvpDto>

    /**
     * `DELETE /v1/events/{eventId}/rsvp`: cancels the signed-in member's RSVP.
     *
     * @param eventId the event whose RSVP to cancel.
     * @param idempotencyKey an app-generated UUID, created once per user action and reused on retries.
     */
    suspend fun cancelRsvp(
        eventId: String,
        idempotencyKey: String,
    ): NetworkResult<RsvpDto>

    /**
     * `GET /v1/events/{eventId}/ticket`: the signed-in member's ticket. `NOT_FOUND` when there is no ticket yet, or the
     * event is `ONLINE`.
     *
     * @param eventId the event whose ticket to read.
     */
    suspend fun getTicket(eventId: String): NetworkResult<TicketDto>
}

/** The Ktor-backed [RsvpApi]. Paths resolve under `/v1/` through the client's default request. */
internal class KtorRsvpApi(
    private val client: HttpClient,
) : RsvpApi {
    override suspend fun getRsvp(eventId: String): NetworkResult<RsvpDto> =
        safeRequest(
            block = { client.get(rsvpPath(eventId)) },
            decode = { response -> response.body<RsvpDto>() },
        )

    override suspend fun rsvp(
        eventId: String,
        idempotencyKey: String,
    ): NetworkResult<RsvpDto> =
        safeRequest(
            block = {
                client.post(rsvpPath(eventId)) {
                    idempotencyKey(idempotencyKey)
                }
            },
            decode = { response -> response.body<RsvpDto>() },
        )

    override suspend fun cancelRsvp(
        eventId: String,
        idempotencyKey: String,
    ): NetworkResult<RsvpDto> =
        safeRequest(
            block = {
                client.delete(rsvpPath(eventId)) {
                    idempotencyKey(idempotencyKey)
                }
            },
            decode = { response -> response.body<RsvpDto>() },
        )

    override suspend fun getTicket(eventId: String): NetworkResult<TicketDto> =
        safeRequest(
            block = { client.get("events/$eventId/ticket") },
            decode = { response -> response.body<TicketDto>() },
        )
}

/** The path of an event's RSVP, under `/v1/`. */
private fun rsvpPath(eventId: String): String = "events/$eventId/rsvp"
