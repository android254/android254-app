package ke.kotlinke.android254.core.testing.fakes

import ke.kotlinke.android254.core.domain.repository.AuthRepository
import ke.kotlinke.android254.core.domain.repository.AuthState
import ke.kotlinke.android254.core.domain.result.DomainError
import ke.kotlinke.android254.core.domain.result.DomainResult
import ke.kotlinke.android254.core.testing.conditions.FakeConditions
import ke.kotlinke.android254.core.testing.conditions.call
import ke.kotlinke.android254.core.testing.fixtures.Fixtures
import ke.kotlinke.android254.core.testing.session.FakeSession
import kotlinx.coroutines.flow.Flow

/**
 * An in-memory [AuthRepository] that moves the shared [FakeSession] between states. Sign-in always succeeds as
 * [Fixtures.me] for any non-blank code.
 *
 * The [authState] read isn't wrapped in the conditions: [AuthRepository.authState] can't carry a failure, so there is
 * nothing for a read failure to change.
 *
 * @param session the viewer's session, which this fake reads and changes.
 * @param conditions the conditions the writes honour. Defaults to a fast, healthy, online server.
 */
class FakeAuthRepository(
    private val session: FakeSession,
    private val conditions: FakeConditions = FakeConditions(),
) : AuthRepository {
    override val authState: Flow<AuthState>
        get() = session.state

    override fun gitHubSignInUrl(): String = SIGN_IN_URL

    override suspend fun completeGitHubSignIn(code: String): DomainResult<Unit> = conditions.call { signInWith(code) }

    override suspend fun continueAsGuest(): DomainResult<Unit> =
        conditions.call {
            session.set(AuthState.Guest)
            DomainResult.Success(Unit)
        }

    override suspend fun signOut(): DomainResult<Unit> =
        conditions.call {
            session.set(AuthState.SignedOut)
            DomainResult.Success(Unit)
        }

    private fun signInWith(code: String): DomainResult<Unit> {
        if (code.isBlank()) {
            return DomainResult.Failure(DomainError.Validation(field = "code", reason = "The sign-in code is blank."))
        }
        session.set(AuthState.SignedIn(Fixtures.me.id))
        return DomainResult.Success(Unit)
    }

    private companion object {
        const val SIGN_IN_URL = "https://github.com/login/oauth/authorize?client_id=fake-client&state=fake-state"
    }
}
