package ke.kotlinke.android254.core.domain.events

import ke.kotlinke.android254.core.domain.ids.SessionId
import ke.kotlinke.android254.core.domain.result.DomainResult
import kotlinx.coroutines.flow.Flow

interface SavedSessionRepository {
    val savedSessionIds: Flow<Set<SessionId>>

    suspend fun setSaved(
        id: SessionId,
        saved: Boolean,
    ): DomainResult<Boolean>

    suspend fun saveCount(id: SessionId): DomainResult<Int>
}
