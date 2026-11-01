package ke.kotlinke.android254.core.network.events

import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.request.get
import ke.kotlinke.android254.core.network.common.ItemsDto
import ke.kotlinke.android254.core.network.common.PageDto
import ke.kotlinke.android254.core.network.common.page
import ke.kotlinke.android254.core.network.people.MemberSummaryDto
import ke.kotlinke.android254.core.network.result.NetworkResult
import ke.kotlinke.android254.core.network.result.safeRequest

/**
 * The event and session endpoints of `docs/api/contract.md` → Meetups. [getChapterEvents], [getEvent], [getSessions]
 * and [getSession] are public. [getAttendees] needs a bearer token.
 */
interface EventsApi {
    /**
     * `GET /v1/chapters/{chapterId}/events?cursor=&limit=`: a chapter's events, ordered by start time, earliest first.
     *
     * @param chapterId the chapter whose events to list.
     * @param cursor the `nextCursor` from the previous page, or null for the first page.
     * @param limit the page size, or null for the backend default.
     */
    suspend fun getChapterEvents(
        chapterId: String,
        cursor: String?,
        limit: Int?,
    ): NetworkResult<PageDto<EventDto>>

    /**
     * `GET /v1/events/{id}`: one event.
     *
     * @param id the event's ID.
     */
    suspend fun getEvent(id: String): NetworkResult<EventDto>

    /**
     * `GET /v1/events/{eventId}/attendees?cursor=&limit=`: the members going to an event.
     *
     * @param eventId the event whose attendees to list.
     * @param cursor the `nextCursor` from the previous page, or null for the first page.
     * @param limit the page size, or null for the backend default.
     */
    suspend fun getAttendees(
        eventId: String,
        cursor: String?,
        limit: Int?,
    ): NetworkResult<PageDto<MemberSummaryDto>>

    /**
     * `GET /v1/events/{eventId}/sessions`: an event's sessions, ordered by start time, earliest first.
     *
     * @param eventId the event whose sessions to list.
     */
    suspend fun getSessions(eventId: String): NetworkResult<ItemsDto<SessionDto>>

    /**
     * `GET /v1/sessions/{id}`: one session.
     *
     * @param id the session's ID.
     */
    suspend fun getSession(id: String): NetworkResult<SessionDto>
}

/** The Ktor-backed [EventsApi]. Paths resolve under `/v1/` through the client's default request. */
internal class KtorEventsApi(
    private val client: HttpClient,
) : EventsApi {
    override suspend fun getChapterEvents(
        chapterId: String,
        cursor: String?,
        limit: Int?,
    ): NetworkResult<PageDto<EventDto>> =
        safeRequest(
            block = {
                client.get("chapters/$chapterId/events") {
                    page(cursor, limit)
                }
            },
            decode = { response -> response.body<PageDto<EventDto>>() },
        )

    override suspend fun getEvent(id: String): NetworkResult<EventDto> =
        safeRequest(
            block = { client.get("events/$id") },
            decode = { response -> response.body<EventDto>() },
        )

    override suspend fun getAttendees(
        eventId: String,
        cursor: String?,
        limit: Int?,
    ): NetworkResult<PageDto<MemberSummaryDto>> =
        safeRequest(
            block = {
                client.get("events/$eventId/attendees") {
                    page(cursor, limit)
                }
            },
            decode = { response -> response.body<PageDto<MemberSummaryDto>>() },
        )

    override suspend fun getSessions(eventId: String): NetworkResult<ItemsDto<SessionDto>> =
        safeRequest(
            block = { client.get("events/$eventId/sessions") },
            decode = { response -> response.body<ItemsDto<SessionDto>>() },
        )

    override suspend fun getSession(id: String): NetworkResult<SessionDto> =
        safeRequest(
            block = { client.get("sessions/$id") },
            decode = { response -> response.body<SessionDto>() },
        )
}
