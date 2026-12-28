package ke.kotlinke.android254.core.network.attendance

import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.request.get
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import ke.kotlinke.android254.core.network.common.PageDto
import ke.kotlinke.android254.core.network.common.idempotencyKey
import ke.kotlinke.android254.core.network.common.page
import ke.kotlinke.android254.core.network.result.NetworkResult
import ke.kotlinke.android254.core.network.result.safeRequest

/**
 * The check-in endpoints of `docs/api/contract.md` → Attendance. All need a bearer token. [checkIn] and
 * [undoLastCheckIn] are writes, so the caller passes an idempotency key that it reuses on every retry of the action.
 */
interface CheckInApi {
    /**
     * `POST /v1/events/{eventId}/check-ins`: checks an attendee in with a scanned QR payload or a typed short code.
     *
     * @param eventId the event to check in to.
     * @param code the code scanned or typed at the door, with its type.
     * @param idempotencyKey an app-generated UUID, created once per user action and reused on retries.
     */
    suspend fun checkIn(
        eventId: String,
        code: CheckInCodeDto,
        idempotencyKey: String,
    ): NetworkResult<CheckInResultDto>

    /**
     * `POST /v1/events/{eventId}/check-ins/undo`: undoes the most recent check-in for the event.
     *
     * @param eventId the event whose last check-in to undo.
     * @param idempotencyKey an app-generated UUID, created once per user action and reused on retries.
     */
    suspend fun undoLastCheckIn(
        eventId: String,
        idempotencyKey: String,
    ): NetworkResult<CheckInResultDto>

    /**
     * `GET /v1/events/{eventId}/check-in-summary`: how many attendees have checked in to an event.
     *
     * @param eventId the event whose summary to read.
     */
    suspend fun getSummary(eventId: String): NetworkResult<CheckInSummaryDto>

    /**
     * `GET /v1/events/{eventId}/check-ins/recent?cursor=&limit=`: the event's recent check-ins, newest first.
     *
     * @param eventId the event whose recent check-ins to list.
     * @param cursor the `nextCursor` from the previous page, or null for the first page.
     * @param limit the page size, or null for the backend default.
     */
    suspend fun getRecentCheckIns(
        eventId: String,
        cursor: String?,
        limit: Int?,
    ): NetworkResult<PageDto<CheckInResultDto>>
}

/** The Ktor-backed [CheckInApi]. Paths resolve under `/v1/` through the client's default request. */
internal class KtorCheckInApi(
    private val client: HttpClient,
) : CheckInApi {
    override suspend fun checkIn(
        eventId: String,
        code: CheckInCodeDto,
        idempotencyKey: String,
    ): NetworkResult<CheckInResultDto> =
        safeRequest(
            block = {
                client.post("events/$eventId/check-ins") {
                    idempotencyKey(idempotencyKey)
                    setBody(code)
                }
            },
            decode = { response -> response.body<CheckInResultDto>() },
        )

    override suspend fun undoLastCheckIn(
        eventId: String,
        idempotencyKey: String,
    ): NetworkResult<CheckInResultDto> =
        safeRequest(
            block = {
                client.post("events/$eventId/check-ins/undo") {
                    idempotencyKey(idempotencyKey)
                }
            },
            decode = { response -> response.body<CheckInResultDto>() },
        )

    override suspend fun getSummary(eventId: String): NetworkResult<CheckInSummaryDto> =
        safeRequest(
            block = { client.get("events/$eventId/check-in-summary") },
            decode = { response -> response.body<CheckInSummaryDto>() },
        )

    override suspend fun getRecentCheckIns(
        eventId: String,
        cursor: String?,
        limit: Int?,
    ): NetworkResult<PageDto<CheckInResultDto>> =
        safeRequest(
            block = {
                client.get("events/$eventId/check-ins/recent") {
                    page(cursor, limit)
                }
            },
            decode = { response -> response.body<PageDto<CheckInResultDto>>() },
        )
}
