package ke.kotlinke.android254.core.data.safety

import ke.kotlinke.android254.core.data.connectionrequests.ConnectionRequestRepositoryImpl
import ke.kotlinke.android254.core.data.error.toDomainResult
import ke.kotlinke.android254.core.domain.ids.MemberId
import ke.kotlinke.android254.core.domain.result.DomainResult
import ke.kotlinke.android254.core.domain.safety.BlockRepository
import ke.kotlinke.android254.core.local.community.ConnectionDao
import ke.kotlinke.android254.core.network.safety.BlockMember

internal class BlockRepositoryImpl(
    private val blockMember: BlockMember,
    private val connectionDao: ConnectionDao,
    private val connectionRequests: ConnectionRequestRepositoryImpl,
) : BlockRepository {
    override suspend fun block(memberId: MemberId): DomainResult<Boolean> {
        val result = blockMember(memberId.value).toDomainResult { true }
        if (result is DomainResult.Success) {
            connectionDao.delete(memberId.value)
            connectionRequests.dropRequestsWith(memberId)
        }
        return result
    }
}
