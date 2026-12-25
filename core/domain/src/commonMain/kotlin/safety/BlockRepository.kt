package ke.kotlinke.android254.core.domain.safety

import ke.kotlinke.android254.core.domain.ids.MemberId
import ke.kotlinke.android254.core.domain.result.DomainResult

/** Blocks other members for the viewer. */
interface BlockRepository {
    /**
     * Blocks a member. Any connection and request between the two are removed, and from then on neither sees the other.
     *
     * Returns: `Success(true)` once the member is blocked. `Failure` with `NotFound` (no such member), `Validation`
     * (the viewer's own ID), `Conflict` (already blocked), `Unauthorized` or `Network`. After it succeeds, the cached
     * connection with [memberId] is gone.
     *
     * Guest: `Failure(Unauthorized)`.
     *
     * @param memberId the member to block.
     */
    suspend fun block(memberId: MemberId): DomainResult<Boolean>
}
