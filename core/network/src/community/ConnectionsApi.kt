package ke.kotlinke.android254.core.network.community

import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.request.delete
import io.ktor.client.request.get
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import ke.kotlinke.android254.core.network.common.PageDto
import ke.kotlinke.android254.core.network.common.idempotencyKey
import ke.kotlinke.android254.core.network.common.page
import ke.kotlinke.android254.core.network.result.NetworkResult
import ke.kotlinke.android254.core.network.result.safeRequest

/**
 * The connection endpoints of `docs/api/contract.md` → Community → Connections. All need a bearer token. [connect] is a
 * write, so the caller passes an idempotency key that it reuses on every retry of the action.
 */
interface ConnectionsApi {
    /**
     * `GET /v1/me/connections?cursor=&limit=`: the signed-in member's connections, newest first.
     *
     * @param cursor the `nextCursor` from the previous page, or null for the first page.
     * @param limit the page size, or null for the backend default.
     */
    suspend fun getConnections(
        cursor: String?,
        limit: Int?,
    ): NetworkResult<PageDto<ConnectionDto>>

    /**
     * `GET /v1/me/connections/{memberId}`: whether the signed-in member is connected to a member.
     *
     * @param memberId the member to check.
     */
    suspend fun getConnection(memberId: String): NetworkResult<ConnectionStateDto>

    /**
     * `POST /v1/me/connections`: connects the signed-in member to the owner of a connection code.
     *
     * @param code the QR payload read from the other member's connection code.
     * @param idempotencyKey an app-generated UUID, created once per user action and reused on retries.
     */
    suspend fun connect(
        code: String,
        idempotencyKey: String,
    ): NetworkResult<ConnectionDto>

    /**
     * `POST /v1/me/connections/{memberId}`: connects the signed-in member to a member by ID.
     *
     * @param memberId the member to connect to.
     * @param idempotencyKey an app-generated UUID, created once per user action and reused on retries.
     */
    suspend fun connectToMember(
        memberId: String,
        idempotencyKey: String,
    ): NetworkResult<ConnectionDto>

    /** `GET /v1/me/network`: the connections, the shared topic counts and the links between connections. */
    suspend fun getNetwork(): NetworkResult<NetworkDto>

    /**
     * `DELETE /v1/me/connections/{memberId}`: removes a connection.
     *
     * @param memberId the member to disconnect from.
     */
    suspend fun removeConnection(memberId: String): NetworkResult<Unit>

    /** `GET /v1/me/connection-code`: the signed-in member's connection code. */
    suspend fun getMyCode(): NetworkResult<ConnectionCodeDto>

    /** `POST /v1/me/connection-code/reset`: issues a new connection code. The old one stops working. */
    suspend fun resetMyCode(): NetworkResult<ConnectionCodeDto>
}

private const val CONNECTIONS_PATH = "me/connections"

private fun connectionPath(memberId: String) = "$CONNECTIONS_PATH/$memberId"

/** The Ktor-backed [ConnectionsApi]. Paths resolve under `/v1/` through the client's default request. */
internal class KtorConnectionsApi(
    private val client: HttpClient,
) : ConnectionsApi {
    override suspend fun getConnections(
        cursor: String?,
        limit: Int?,
    ): NetworkResult<PageDto<ConnectionDto>> =
        safeRequest(
            block = {
                client.get(CONNECTIONS_PATH) {
                    page(cursor, limit)
                }
            },
            decode = { response -> response.body<PageDto<ConnectionDto>>() },
        )

    override suspend fun getConnection(memberId: String): NetworkResult<ConnectionStateDto> =
        safeRequest(
            block = { client.get(connectionPath(memberId)) },
            decode = { response -> response.body<ConnectionStateDto>() },
        )

    override suspend fun connect(
        code: String,
        idempotencyKey: String,
    ): NetworkResult<ConnectionDto> =
        safeRequest(
            block = {
                client.post(CONNECTIONS_PATH) {
                    idempotencyKey(idempotencyKey)
                    setBody(ConnectRequestDto(code))
                }
            },
            decode = { response -> response.body<ConnectionDto>() },
        )

    override suspend fun connectToMember(
        memberId: String,
        idempotencyKey: String,
    ): NetworkResult<ConnectionDto> =
        safeRequest(
            block = {
                client.post(connectionPath(memberId)) {
                    idempotencyKey(idempotencyKey)
                }
            },
            decode = { response -> response.body<ConnectionDto>() },
        )

    override suspend fun getNetwork(): NetworkResult<NetworkDto> =
        safeRequest(
            block = { client.get("me/network") },
            decode = { response -> response.body<NetworkDto>() },
        )

    override suspend fun removeConnection(memberId: String): NetworkResult<Unit> =
        safeRequest(
            block = { client.delete(connectionPath(memberId)) },
        )

    override suspend fun getMyCode(): NetworkResult<ConnectionCodeDto> =
        safeRequest(
            block = { client.get("me/connection-code") },
            decode = { response -> response.body<ConnectionCodeDto>() },
        )

    override suspend fun resetMyCode(): NetworkResult<ConnectionCodeDto> =
        safeRequest(
            block = { client.post("me/connection-code/reset") },
            decode = { response -> response.body<ConnectionCodeDto>() },
        )
}
