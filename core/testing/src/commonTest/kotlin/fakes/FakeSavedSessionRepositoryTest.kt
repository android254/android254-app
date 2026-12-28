package ke.kotlinke.android254.core.testing.fakes

import ke.kotlinke.android254.core.domain.ids.SessionId
import ke.kotlinke.android254.core.domain.result.DomainError
import ke.kotlinke.android254.core.domain.result.DomainResult
import ke.kotlinke.android254.core.testing.conditions.FakeConditions
import ke.kotlinke.android254.core.testing.conditions.FakeConditionsState
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

class FakeSavedSessionRepositoryTest {
    @Test
    fun `saving then removing changes what savedSessionIds emits`() =
        runTest {
            val repository = FakeSavedSessionRepository()

            assertEquals(DomainResult.Success(true), repository.setSaved(SessionId("a"), true))
            assertEquals(setOf(SessionId("a")), repository.savedSessionIds.first())

            repository.setSaved(SessionId("a"), false)
            assertEquals(emptySet(), repository.savedSessionIds.first())
        }

    @Test
    fun `starts with the sessions it is given`() =
        runTest {
            val repository = FakeSavedSessionRepository(saved = setOf(SessionId("a")))

            assertEquals(setOf(SessionId("a")), repository.savedSessionIds.first())
        }

    @Test
    fun `a write failure is returned and leaves the set alone`() =
        runTest {
            val conditions = FakeConditions(FakeConditionsState(writeFailure = DomainError.Forbidden))
            val repository = FakeSavedSessionRepository(saved = setOf(SessionId("a")), conditions = conditions)

            val result = repository.setSaved(SessionId("b"), true)

            assertEquals(DomainResult.Failure(DomainError.Forbidden), result)
            assertEquals(setOf(SessionId("a")), repository.savedSessionIds.first())
        }
}
