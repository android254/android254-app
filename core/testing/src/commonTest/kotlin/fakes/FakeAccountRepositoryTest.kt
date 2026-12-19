package ke.kotlinke.android254.core.testing.fakes

import ke.kotlinke.android254.core.domain.auth.models.AuthDomain
import ke.kotlinke.android254.core.domain.result.DomainError
import ke.kotlinke.android254.core.domain.result.DomainResult
import ke.kotlinke.android254.core.testing.conditions.FakeConditions
import ke.kotlinke.android254.core.testing.conditions.FakeConditionsState
import ke.kotlinke.android254.core.testing.session.FakeSession
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

class FakeAccountRepositoryTest {
    @Test
    fun `deleting the account signs the member out`() =
        runTest {
            val session = FakeSession()

            assertEquals(DomainResult.Success(true), FakeAccountRepository(session).deleteAccount())
            assertEquals(AuthDomain.SignedOut, session.state.value)
        }

    @Test
    fun `a guest has no account to delete`() =
        runTest {
            val session = FakeSession(AuthDomain.Guest)

            assertEquals(DomainResult.Failure(DomainError.Unauthorized), FakeAccountRepository(session).deleteAccount())
            assertEquals(AuthDomain.Guest, session.state.value)
        }

    @Test
    fun `a write failure keeps the member signed in`() =
        runTest {
            val session = FakeSession()
            val conditions = FakeConditions(FakeConditionsState(writeFailure = DomainError.Network))

            val result = FakeAccountRepository(session, conditions).deleteAccount()

            assertEquals(DomainResult.Failure(DomainError.Network), result)
            assertEquals(FakeSession().state.value, session.state.value)
        }
}
