package ke.kotlinke.android254.core.testing.fakes

import ke.kotlinke.android254.core.domain.events.SavedSessionRepository
import ke.kotlinke.android254.core.domain.ids.SessionId
import ke.kotlinke.android254.core.domain.result.DomainResult
import ke.kotlinke.android254.core.testing.conditions.FakeConditions
import ke.kotlinke.android254.core.testing.conditions.call
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow

class FakeSavedSessionRepository(
    saved: Set<SessionId> = emptySet(),
    private val conditions: FakeConditions = FakeConditions(),
) : SavedSessionRepository {
    private val savedState = MutableStateFlow(saved)

    override val savedSessionIds: Flow<Set<SessionId>> = savedState

    override suspend fun setSaved(
        id: SessionId,
        saved: Boolean,
    ): DomainResult<Boolean> =
        conditions.call {
            savedState.value =
                if (saved) {
                    savedState.value + id
                } else {
                    savedState.value - id
                }
            DomainResult.Success(true)
        }
}
