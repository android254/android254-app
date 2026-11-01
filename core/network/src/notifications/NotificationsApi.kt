package ke.kotlinke.android254.core.network.notifications

import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.request.get
import io.ktor.client.request.post
import ke.kotlinke.android254.core.network.common.PageDto
import ke.kotlinke.android254.core.network.common.page
import ke.kotlinke.android254.core.network.result.NetworkResult
import ke.kotlinke.android254.core.network.result.safeRequest

/**
 * The notification endpoints of `docs/api/contract.md` → Talks and notifications → Notifications. All need a bearer
 * token. The unread count is computed from the cached list, so it has no endpoint.
 */
interface NotificationsApi {
    /**
     * `GET /v1/me/notifications?cursor=&limit=`: the signed-in member's notifications, newest first.
     *
     * @param cursor the `nextCursor` from the previous page, or null for the first page.
     * @param limit the page size, or null for the backend default.
     */
    suspend fun getNotifications(
        cursor: String?,
        limit: Int?,
    ): NetworkResult<PageDto<NotificationDto>>

    /**
     * `POST /v1/me/notifications/{id}/read`: marks one notification as read.
     *
     * @param id the notification to mark.
     */
    suspend fun markRead(id: String): NetworkResult<Unit>

    /** `POST /v1/me/notifications/read-all`: marks every notification as read. */
    suspend fun markAllRead(): NetworkResult<Unit>
}

/** The Ktor-backed [NotificationsApi]. Paths resolve under `/v1/` through the client's default request. */
internal class KtorNotificationsApi(
    private val client: HttpClient,
) : NotificationsApi {
    override suspend fun getNotifications(
        cursor: String?,
        limit: Int?,
    ): NetworkResult<PageDto<NotificationDto>> =
        safeRequest(
            block = {
                client.get("me/notifications") {
                    page(cursor, limit)
                }
            },
            decode = { response -> response.body<PageDto<NotificationDto>>() },
        )

    override suspend fun markRead(id: String): NetworkResult<Unit> =
        safeRequest(
            block = { client.post("me/notifications/$id/read") },
        )

    override suspend fun markAllRead(): NetworkResult<Unit> =
        safeRequest(
            block = { client.post("me/notifications/read-all") },
        )
}
