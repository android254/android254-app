package ke.kotlinke.android254.core.testing.fakes

import ke.kotlinke.android254.core.domain.ids.MemberId
import ke.kotlinke.android254.core.domain.people.Member
import ke.kotlinke.android254.core.domain.result.DomainError
import ke.kotlinke.android254.core.domain.result.DomainResult
import ke.kotlinke.android254.core.domain.safety.BlockRepository
import ke.kotlinke.android254.core.testing.conditions.FakeConditions
import ke.kotlinke.android254.core.testing.conditions.call
import ke.kotlinke.android254.core.testing.fixtures.Fixtures
import ke.kotlinke.android254.core.testing.session.FakeSession

class FakeBlockRepository(
    private val session: FakeSession,
    private val members: List<Member> = Fixtures.members,
    private val conditions: FakeConditions = FakeConditions(),
) : BlockRepository {
    private val blockedIds = mutableListOf<MemberId>()

    val blocked: List<MemberId> get() = blockedIds.toList()

    override suspend fun block(memberId: MemberId): DomainResult<Boolean> = conditions.call { blockIfAllowed(memberId) }

    private fun blockIfAllowed(memberId: MemberId): DomainResult<Boolean> {
        val viewerId = session.signedInMemberId ?: return DomainResult.Failure(DomainError.Unauthorized)
        return when {
            memberId == viewerId -> {
                DomainResult.Failure(DomainError.Validation(field = "memberId", reason = "You cannot block yourself"))
            }

            members.none { it.id == memberId } -> {
                DomainResult.Failure(DomainError.NotFound)
            }

            memberId in blockedIds -> {
                DomainResult.Failure(DomainError.Conflict(reason = "You have already blocked this member"))
            }

            else -> {
                blockedIds += memberId
                DomainResult.Success(true)
            }
        }
    }
}
