package ke.kotlinke.android254.core.testing.fakes

import ke.kotlinke.android254.core.domain.ids.MemberId
import ke.kotlinke.android254.core.domain.people.Member
import ke.kotlinke.android254.core.domain.result.DomainError
import ke.kotlinke.android254.core.domain.result.DomainResult
import ke.kotlinke.android254.core.domain.safety.ReportRepository
import ke.kotlinke.android254.core.domain.safety.models.ReportReasonDomain
import ke.kotlinke.android254.core.testing.conditions.FakeConditions
import ke.kotlinke.android254.core.testing.conditions.call
import ke.kotlinke.android254.core.testing.fixtures.Fixtures
import ke.kotlinke.android254.core.testing.session.FakeSession

class FakeReportRepository(
    private val session: FakeSession,
    private val members: List<Member> = Fixtures.members,
    private val conditions: FakeConditions = FakeConditions(),
) : ReportRepository {
    private val reports = mutableListOf<Pair<MemberId, ReportReasonDomain>>()

    val reported: List<Pair<MemberId, ReportReasonDomain>> get() = reports.toList()

    override suspend fun report(
        memberId: MemberId,
        reason: ReportReasonDomain,
    ): DomainResult<Boolean> = conditions.call { reportIfAllowed(memberId, reason) }

    private fun reportIfAllowed(
        memberId: MemberId,
        reason: ReportReasonDomain,
    ): DomainResult<Boolean> {
        val viewerId = session.signedInMemberId ?: return DomainResult.Failure(DomainError.Unauthorized)
        return when {
            memberId == viewerId -> {
                DomainResult.Failure(DomainError.Validation(field = "memberId", reason = "You cannot report yourself"))
            }

            members.none { it.id == memberId } -> {
                DomainResult.Failure(DomainError.NotFound)
            }

            else -> {
                reports += memberId to reason
                DomainResult.Success(true)
            }
        }
    }
}
