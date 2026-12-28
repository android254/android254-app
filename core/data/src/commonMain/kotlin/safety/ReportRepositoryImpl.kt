package ke.kotlinke.android254.core.data.safety

import ke.kotlinke.android254.core.data.error.toDomainResult
import ke.kotlinke.android254.core.domain.ids.MemberId
import ke.kotlinke.android254.core.domain.result.DomainResult
import ke.kotlinke.android254.core.domain.safety.ReportRepository
import ke.kotlinke.android254.core.domain.safety.models.ReportReasonDomain
import ke.kotlinke.android254.core.network.safety.ReportMember

internal class ReportRepositoryImpl(
    private val reportMember: ReportMember,
) : ReportRepository {
    override suspend fun report(
        memberId: MemberId,
        reason: ReportReasonDomain,
    ): DomainResult<Boolean> = reportMember(memberId.value, reason.toWireValue()).toDomainResult { true }

    private fun ReportReasonDomain.toWireValue(): String =
        when (this) {
            ReportReasonDomain.Spam -> "SPAM"
            ReportReasonDomain.Harassment -> "HARASSMENT"
            ReportReasonDomain.Other -> "OTHER"
        }
}
