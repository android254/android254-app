package ke.kotlinke.android254.core.domain.repository

import androidx.paging.PagingData
import ke.kotlinke.android254.core.domain.community.Connection
import ke.kotlinke.android254.core.domain.community.ConnectionState
import ke.kotlinke.android254.core.domain.community.Network
import ke.kotlinke.android254.core.domain.community.models.MemberFoundDomain
import ke.kotlinke.android254.core.domain.ids.MemberId
import ke.kotlinke.android254.core.domain.result.DomainResult
import kotlinx.coroutines.flow.Flow

/** Reads and changes the viewer's connections with other members, and manages the viewer's own connection code. */
interface ConnectionRepository {
    /**
     * The members the viewer is connected to, one page at a time.
     *
     * Emits: pages come from the local cache, and more load from the network as the list is read. Failures arrive as
     * `LoadState.Error` holding a `DomainException`. Newest `connectedAt` first.
     *
     * Guest: the first load fails with `LoadState.Error` holding `Unauthorized`.
     */
    fun observeConnections(): Flow<PagingData<Connection>>

    /**
     * Whether the viewer is connected to one member.
     *
     * Emits: the cached state first when there is one, then the fresh state. Emits `Failure(NotFound)` when no member
     * has the given [memberId], and `Failure(Network)` when the backend cannot be reached and nothing is cached.
     *
     * Guest: `Failure(Unauthorized)`.
     *
     * @param memberId the member to check.
     */
    fun observeConnectionState(memberId: MemberId): Flow<DomainResult<ConnectionState>>

    /**
     * Looks up the member whose connection code is [qrPayload], without connecting to them.
     *
     * Returns: `Success` with the member and the viewer's connection state with them. `Failure` with `NotFound` (not a
     * member's code, or a block between the two), `Validation` (a malformed payload, or the viewer's own code),
     * `Unauthorized` or `Network`.
     *
     * Guest: `Failure(Unauthorized)`. Online only: nothing is cached.
     *
     * @param qrPayload the payload read from the other member's connection code.
     */
    suspend fun lookUpCode(qrPayload: String): DomainResult<MemberFoundDomain>

    /**
     * Connects the viewer to the member whose connection code is [qrPayload], usually from a scanned QR code.
     *
     * Returns: `Success` with the new connection. `Failure` with `NotFound` (not a member's code), `Validation` (a
     * malformed payload, or the viewer's own code), `Conflict` (already connected), `Unauthorized` or `Network`.
     *
     * Guest: `Failure(Unauthorized)`.
     *
     * @param qrPayload the payload read from the other member's connection code.
     */
    suspend fun connectByCode(qrPayload: String): DomainResult<Connection>

    /**
     * Removes the viewer's connection with a member.
     *
     * Returns: `Success(Unit)` once the connection is removed. `Failure` with `NotFound` (the member or the
     * connection), `Unauthorized` or `Network`.
     *
     * Guest: `Failure(Unauthorized)`.
     *
     * @param memberId the member to disconnect from.
     */
    suspend fun removeConnection(memberId: MemberId): DomainResult<Unit>

    /**
     * The viewer's own connection code, the payload other members scan to connect with them.
     *
     * Emits: the cached code first when there is one, then the fresh code. Emits `Failure(Unauthorized)` when nobody is
     * signed in, and `Failure(Network)` when the backend cannot be reached and nothing is cached.
     *
     * Guest: `Failure(Unauthorized)`.
     */
    fun observeMyCode(): Flow<DomainResult<String>>

    /**
     * Replaces the viewer's connection code. The previous code stops working once this succeeds.
     *
     * Returns: `Success` with the new code payload. `Failure` with `Unauthorized` or `Network`.
     *
     * Guest: `Failure(Unauthorized)`.
     */
    suspend fun resetMyCode(): DomainResult<String>

    /**
     * The viewer's developer network: counts, connections and the links between them.
     *
     * Emits: the fresh network from the backend. It is not cached or paged, since it is read whole to draw the map.
     * `Network.members` is ordered by shared topics, most first. Emits `Failure(Network)` when the backend cannot be
     * reached, and `Failure(Unauthorized)` when nobody is signed in.
     *
     * Guest: `Failure(Unauthorized)`.
     */
    fun observeNetwork(): Flow<DomainResult<Network>>
}
