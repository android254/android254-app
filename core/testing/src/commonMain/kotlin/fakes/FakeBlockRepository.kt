package ke.kotlinke.android254.core.testing.fakes

import ke.kotlinke.android254.core.domain.ids.MemberId
import ke.kotlinke.android254.core.domain.people.Member
import ke.kotlinke.android254.core.domain.people.MemberSummary
import ke.kotlinke.android254.core.domain.people.summary
import ke.kotlinke.android254.core.domain.result.DomainError
import ke.kotlinke.android254.core.domain.result.DomainResult
import ke.kotlinke.android254.core.domain.safety.BlockRepository
import ke.kotlinke.android254.core.testing.conditions.FakeConditions
import ke.kotlinke.android254.core.testing.conditions.call
import ke.kotlinke.android254.core.testing.fixtures.Fixtures
import ke.kotlinke.android254.core.testing.session.FakeSession
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class FakeBlockRepository(
    private val session: FakeSession,
    private val members: List<Member> = Fixtures.members,
    private val conditions: FakeConditions = FakeConditions(),
) : BlockRepository {
    private val blockedIds = mutableListOf<MemberId>()
    private val knownIds = MutableStateFlow<Set<MemberId>>(emptySet())

    val blocked: List<MemberId> get() = blockedIds.toList()

    override val knownBlockedIds: StateFlow<Set<MemberId>> = knownIds.asStateFlow()

    override suspend fun block(memberId: MemberId): DomainResult<Boolean> = conditions.call { blockIfAllowed(memberId) }

    override suspend fun blockedMembers(): DomainResult<List<MemberSummary>> =
        conditions.call {
            when (session.signedInMemberId) {
                null -> DomainResult.Failure(DomainError.Unauthorized)
                else -> DomainResult.Success(blockedIds.reversed().mapNotNull { id -> members.firstOrNull { it.id == id }?.summary() })
            }
        }

    override suspend fun unblock(memberId: MemberId): DomainResult<Boolean> =
        conditions.call {
            when (session.signedInMemberId) {
                null -> {
                    DomainResult.Failure(DomainError.Unauthorized)
                }

                else -> {
                    blockedIds -= memberId
                    knownIds.value = blockedIds.toSet()
                    DomainResult.Success(true)
                }
            }
        }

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
                knownIds.value = blockedIds.toSet()
                DomainResult.Success(true)
            }
        }
    }
}
