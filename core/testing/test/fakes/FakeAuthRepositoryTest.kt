package ke.kotlinke.android254.core.testing.fakes

import ke.kotlinke.android254.core.domain.repository.AuthState
import ke.kotlinke.android254.core.domain.result.DomainError
import ke.kotlinke.android254.core.domain.result.DomainResult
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
            val session = FakeSession(AuthState.SignedOut)
            val repository = FakeAuthRepository(session)

            val result = repository.completeGitHubSignIn("abc")

            assertEquals(DomainResult.Success(Unit), result)
            assertEquals(AuthState.SignedIn(Fixtures.me.id), repository.authState.first())
        }

    @Test
    fun `a blank sign-in code fails with a validation error`() =
        runTest {
            val repository = FakeAuthRepository(FakeSession(AuthState.SignedOut))

            val result = repository.completeGitHubSignIn("  ")

            val failure = assertIs<DomainResult.Failure>(result)
            assertIs<DomainError.Validation>(failure.error)
        }

    @Test
    fun `signing out gives SignedOut`() =
        runTest {
            val repository = FakeAuthRepository(FakeSession())

            val result = repository.signOut()

            assertEquals(DomainResult.Success(Unit), result)
            assertEquals(AuthState.SignedOut, repository.authState.first())
        }
}
