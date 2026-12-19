package ke.kotlinke.android254.core.testing.fakes

import ke.kotlinke.android254.core.domain.auth.models.AuthDomain
import ke.kotlinke.android254.core.domain.result.DomainError
import ke.kotlinke.android254.core.domain.result.DomainResult
import ke.kotlinke.android254.core.testing.conditions.FakeConditions
import ke.kotlinke.android254.core.testing.conditions.FakeConditionsState
import ke.kotlinke.android254.core.testing.fixtures.Fixtures
import ke.kotlinke.android254.core.testing.session.FakeSession
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs

class FakeAuthRepositoryTest {
    @Test
    fun `signing in with a code makes the viewer Fixtures me`() =
        runTest {
            val session = FakeSession(AuthDomain.SignedOut)
            val repository = FakeAuthRepository(session)

            val result = repository.completeGithubSignIn("abc")

            assertEquals(DomainResult.Success(true), result)
            assertEquals(AuthDomain.SignedIn(Fixtures.me.id), repository.auth.first())
        }

    @Test
    fun `a blank sign-in code fails with a validation error`() =
        runTest {
            val repository = FakeAuthRepository(FakeSession(AuthDomain.SignedOut))

            val result = repository.completeGithubSignIn("  ")

            val failure = assertIs<DomainResult.Failure>(result)
            assertIs<DomainError.Validation>(failure.error)
        }

    @Test
    fun `signing out gives SignedOut`() =
        runTest {
            val repository = FakeAuthRepository(FakeSession())

            val result = repository.signOut()

            assertEquals(DomainResult.Success(true), result)
            assertEquals(AuthDomain.SignedOut, repository.auth.first())
        }

    @Test
    fun `completeGithubSignIn fails with the write failure and leaves the session unchanged`() =
        runTest {
            val conditions = FakeConditions(FakeConditionsState(writeFailure = DomainError.Forbidden))
            val repository = FakeAuthRepository(FakeSession(AuthDomain.SignedOut), conditions)

            assertEquals(DomainResult.Failure(DomainError.Forbidden), repository.completeGithubSignIn("abc"))
            assertEquals(AuthDomain.SignedOut, repository.auth.first())
        }

    @Test
    fun `signOut fails with Network while offline and leaves the session unchanged`() =
        runTest {
            val conditions = FakeConditions(FakeConditionsState(offline = true))
            val repository = FakeAuthRepository(FakeSession(), conditions)

            assertEquals(DomainResult.Failure(DomainError.Network), repository.signOut())
            assertEquals(AuthDomain.SignedIn(Fixtures.me.id), repository.auth.first())
        }
}
