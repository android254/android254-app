package ke.kotlinke.android254.core.network.community

import ke.kotlinke.android254.core.network.connectionrequests.models.ConnectionRequestDto
import ke.kotlinke.android254.core.network.people.MemberDto
import ke.kotlinke.android254.core.network.people.MemberSummaryDto
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlin.time.Instant

/**
 * A connection to another member, from `docs/api/contract.md` → Community → Models. Returned by
 * `GET /v1/me/connections` (inside the page) and `POST /v1/me/connections`.
 *
 * @property member the connected member's full profile.
 * @property connectedAt when the connection was made.
 */
@Serializable
data class ConnectionDto(
    val member: MemberDto,
    val connectedAt: Instant,
)

/**
 * Whether the signed-in member is connected to another member, from `docs/api/contract.md` → Community → Models. The
 * `type` discriminator picks the case: `NOT_CONNECTED` or `CONNECTED` (with a [Connected.since]).
 */
@Serializable
sealed interface ConnectionStateDto {
    /** No connection with the member. */
    @Serializable
    @SerialName("NOT_CONNECTED")
    data object NotConnected : ConnectionStateDto

    /**
     * A connection with the member.
     *
     * @property since when the connection was made.
     */
    @Serializable
    @SerialName("CONNECTED")
    data class Connected(
        val since: Instant,
    ) : ConnectionStateDto

    @Serializable
    @SerialName("REQUEST_SENT")
    data class RequestSent(
        val sentAt: Instant,
    ) : ConnectionStateDto

    @Serializable
    @SerialName("REQUEST_RECEIVED")
    data class RequestReceived(
        val request: ConnectionRequestDto,
    ) : ConnectionStateDto
}

/**
 * The member a connection code belongs to, and the signed-in member's connection state with them, from
 * `docs/api/contract.md` → Community → Connections. Returned by `GET /v1/members/by-code`.
 *
 * @property member the scanned member's full profile.
 * @property connection whether the signed-in member is connected to them.
 */
@Serializable
data class MemberFoundDto(
    val member: MemberDto,
    val connection: ConnectionStateDto,
)

/**
 * The body of `POST /v1/me/connections`: the QR payload the other member's code shows.
 *
 * @property qrPayload the payload read from the other member's connection code.
 */
@Serializable
data class ConnectRequestDto(
    val qrPayload: String,
)

/**
 * The signed-in member's connection code, from `docs/api/contract.md` → Community → Connections. Returned by
 * `GET /v1/me/connection-code` and `POST /v1/me/connection-code/reset`. The shape is proposed in the contract and has no
 * `core/domain` model yet.
 *
 * @property qrPayload the payload the code encodes. A reset gives a new one, and the old one stops working.
 */
@Serializable
data class ConnectionCodeDto(
    val qrPayload: String,
)

/**
 * The signed-in member's network, from `docs/api/contract.md` → Community → Connections. Returned by
 * `GET /v1/me/network`.
 *
 * @property connectionCount the number of connections.
 * @property sharedTopicCount the number of topics shared across the network.
 * @property members the connections, most shared topics first.
 * @property links the pairs of connections who know each other.
 */
@Serializable
data class NetworkDto(
    val connectionCount: Int,
    val sharedTopicCount: Int,
    val members: List<NetworkMemberDto>,
    val links: List<NetworkLinkDto>,
)

/**
 * One connection in a [NetworkDto].
 *
 * @property member the connected member as a short reference.
 * @property sharedTopics the number of topics the member shares with the viewer.
 */
@Serializable
data class NetworkMemberDto(
    val member: MemberSummaryDto,
    val sharedTopics: Int,
)

/**
 * A link between two connections who know each other, in a [NetworkDto].
 *
 * @property a the ID of one member.
 * @property b the ID of the other member.
 */
@Serializable
data class NetworkLinkDto(
    val a: String,
    val b: String,
)
