package ke.kotlinke.android254.core.domain.activity

import ke.kotlinke.android254.core.domain.activity.models.MemberActivityDomain
import ke.kotlinke.android254.core.domain.ids.BadgeId
import ke.kotlinke.android254.core.domain.result.DomainResult
import kotlinx.coroutines.flow.Flow

interface MemberActivityRepository {
    fun observeActivity(): Flow<DomainResult<MemberActivityDomain>>

    suspend fun markBadgesSeen(ids: Set<BadgeId>): DomainResult<Boolean>
}
