package ke.kotlinke.android254.core.domain.safety

import ke.kotlinke.android254.core.domain.ids.MemberId
import ke.kotlinke.android254.core.domain.result.DomainResult
import ke.kotlinke.android254.core.domain.safety.models.ReportReasonDomain

/** Reports other members to the organisers. */
interface ReportRepository {
    /**
     * Reports a member. The organisers read the report; the member isn't told.
     *
     * Returns: `Success(true)` once the report is stored. `Failure` with `NotFound` (no such member), `Validation`
     * (the viewer's own ID), `Unauthorized` or `Network`.
     *
     * Guest: `Failure(Unauthorized)`.
     *
     * @param memberId the member to report.
     * @param reason why they are reported.
     */
    suspend fun report(
        memberId: MemberId,
        reason: ReportReasonDomain,
    ): DomainResult<Boolean>
}
