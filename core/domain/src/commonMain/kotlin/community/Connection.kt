package ke.kotlinke.android254.core.domain.community

import ke.kotlinke.android254.core.domain.connectionrequests.models.ConnectionRequestDomain
import ke.kotlinke.android254.core.domain.people.MemberSummary
import kotlin.time.Instant

/**
 * A member the signed-in member has connected with, usually by scanning a QR code at an event.
 *
 * @property member the connected member, shown as a summary.
 * @property connectedAt when the connection was made.
 */
data class Connection(
    val member: MemberSummary,
    val connectedAt: Instant,
)

/** Whether the signed-in member is connected with another member. */
sealed interface ConnectionState {
    /** The two members are not connected. */
    data object NotConnected : ConnectionState

    /**
     * The two members are connected.
     *
     * @property since when the connection was made.
     */
    data class Connected(
        val since: Instant,
    ) : ConnectionState

    data class RequestSent(
        val sentAt: Instant,
    ) : ConnectionState

    data class RequestReceived(
        val request: ConnectionRequestDomain,
    ) : ConnectionState
}
