package ke.kotlinke.android254.core.data.safety

import ke.kotlinke.android254.core.data.connectionrequests.ConnectionRequestRepositoryImpl
import ke.kotlinke.android254.core.data.error.toDomainResult
import ke.kotlinke.android254.core.data.people.toDomain
import ke.kotlinke.android254.core.domain.ids.MemberId
import ke.kotlinke.android254.core.domain.people.MemberSummary
import ke.kotlinke.android254.core.domain.result.DomainError
import ke.kotlinke.android254.core.domain.result.DomainResult
import ke.kotlinke.android254.core.domain.result.onSuccess
import ke.kotlinke.android254.core.domain.safety.BlockRepository
import ke.kotlinke.android254.core.local.community.ConnectionDao
import ke.kotlinke.android254.core.network.safety.BlockMember
import ke.kotlinke.android254.core.network.safety.GetBlockedMembers
import ke.kotlinke.android254.core.network.safety.UnblockMember
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

internal class BlockRepositoryImpl(
    private val blockMember: BlockMember,
    private val unblockMember: UnblockMember,
    private val getBlockedMembers: GetBlockedMembers,
    private val connectionDao: ConnectionDao,
    private val connectionRequests: ConnectionRequestRepositoryImpl,
) : BlockRepository {
    private val blockedIds = MutableStateFlow<Set<MemberId>>(emptySet())

    override val knownBlockedIds: StateFlow<Set<MemberId>> = blockedIds.asStateFlow()

    override suspend fun block(memberId: MemberId): DomainResult<Boolean> {
        val result = blockMember(memberId.value).toDomainResult { true }
        if (result is DomainResult.Success) {
            blockedIds.update { it + memberId }
            connectionDao.delete(memberId.value)
            connectionRequests.dropRequestsWith(memberId)
        }
        return result
    }

    override suspend fun blockedMembers(): DomainResult<List<MemberSummary>> =
        getBlockedMembers()
            .toDomainResult { reply -> reply.items.map { it.toDomain() } }
            .onSuccess { members -> blockedIds.value = members.mapTo(HashSet()) { it.id } }

    override suspend fun unblock(memberId: MemberId): DomainResult<Boolean> {
        val result = unblockMember(memberId.value).toDomainResult { true }
        val done =
            when ((result as? DomainResult.Failure)?.error) {
                DomainError.NotFound -> DomainResult.Success(true)
                else -> result
            }
        return done.onSuccess { blockedIds.update { it - memberId } }
    }

    internal fun clearKnownBlocks() {
        blockedIds.value = emptySet()
    }
}
