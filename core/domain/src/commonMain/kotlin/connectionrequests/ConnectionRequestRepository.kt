package ke.kotlinke.android254.core.domain.connectionrequests

import ke.kotlinke.android254.core.domain.community.Connection
import ke.kotlinke.android254.core.domain.community.ConnectionState
import ke.kotlinke.android254.core.domain.connectionrequests.models.ConnectionRequestsDomain
import ke.kotlinke.android254.core.domain.ids.MemberId
import ke.kotlinke.android254.core.domain.result.DomainResult
import kotlinx.coroutines.flow.Flow

/** Sends, answers and lists connection requests between the viewer and other members. */
interface ConnectionRequestRepository {
    /**
     * The requests the viewer has received, and how many they have sent.
     *
     * Emits: the cached requests first when there are any, then the fresh ones. Emits `Failure(Network)` when the
     * backend cannot be reached and nothing is cached, and `Failure(Unauthorized)` when nobody is signed in.
     *
     * Guest: `Failure(Unauthorized)`.
     */
    fun observeRequests(): Flow<DomainResult<ConnectionRequestsDomain>>

    /**
     * Fetches the viewer's requests again and stores them, so [observeRequests] emits the fresh list.
     *
     * Returns: `Success(true)` once the cache is updated. `Failure` with `Unauthorized` or `Network`.
     *
     * Guest: `Failure(Unauthorized)`.
     */
    suspend fun refresh(): DomainResult<Boolean>

    /**
     * Asks a member to connect, with an optional note.
     *
     * The request is stored first, then sent. When it can't be sent yet (offline), it stays queued and is sent when
     * the network is back, so the call still returns `Success(RequestSent)` and [observeRequests] counts it. A queued
     * request the server refuses later is dropped silently.
     *
     * Returns: `Success` with the new state: `RequestSent`, or `Connected` when the member had already asked the
     * viewer, in which case the two connect at once. `Failure` with `NotFound` (no such member, or blocked either
     * way), `Validation` (the viewer's own ID, or a note over 200 characters), `Conflict` (already connected or
     * already requested) or `Unauthorized`, when the server refuses it on the first try.
     *
     * Guest: `Failure(Unauthorized)`, and nothing is stored.
     *
     * @param memberId the member to ask.
     * @param note what to tell them, at most 200 characters, or null for none. A blank note is stored as none.
     */
    suspend fun send(
        memberId: MemberId,
        note: String?,
    ): DomainResult<ConnectionState>

    /**
     * Withdraws a request the viewer sent that is still pending or ignored. A request still queued on this device is
     * deleted locally, and nothing is sent.
     *
     * Returns: `Success(true)` once it is withdrawn. `Failure` with `NotFound` (no such request), `Unauthorized` or
     * `Network`.
     *
     * Guest: `Failure(Unauthorized)`.
     *
     * @param memberId the member the request was sent to.
     */
    suspend fun withdraw(memberId: MemberId): DomainResult<Boolean>

    /**
     * Accepts a request the viewer received, pending or ignored. The two members are connected and the request is gone.
     *
     * Returns: `Success` with the new connection. `Failure` with `NotFound` (no such request), `Unauthorized` or
     * `Network`. After it succeeds, `ConnectionRepository.observeConnectionState` emits `Connected` for [memberId].
     *
     * Guest: `Failure(Unauthorized)`.
     *
     * @param memberId the member who sent the request.
     */
    suspend fun accept(memberId: MemberId): DomainResult<Connection>

    /**
     * Ignores a pending request the viewer received. It leaves the list, and the sender isn't told.
     *
     * Returns: `Success(true)` once it is ignored. `Failure` with `NotFound` (no pending request), `Unauthorized` or
     * `Network`.
     *
     * Guest: `Failure(Unauthorized)`.
     *
     * @param memberId the member who sent the request.
     */
    suspend fun ignore(memberId: MemberId): DomainResult<Boolean>

    /**
     * Undoes an ignore, so the request is pending again.
     *
     * Returns: `Success(true)` once it is pending. `Failure` with `NotFound` (no ignored request), `Unauthorized` or
     * `Network`.
     *
     * Guest: `Failure(Unauthorized)`.
     *
     * @param memberId the member who sent the request.
     */
    suspend fun restore(memberId: MemberId): DomainResult<Boolean>
}
