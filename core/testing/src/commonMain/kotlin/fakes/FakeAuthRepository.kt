package ke.kotlinke.android254.core.testing.fakes

import ke.kotlinke.android254.core.domain.auth.AuthRepository
import ke.kotlinke.android254.core.domain.auth.models.AuthDomain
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
 * The [auth] read isn't wrapped in the conditions: [AuthRepository.auth] can't carry a failure, so there is
 * nothing for a read failure to change.
 *
 * @param session the viewer's session, which this fake reads and changes.
 * @param conditions the conditions the writes honour. Defaults to a fast, healthy, online server.
 */
class FakeAuthRepository(
    private val session: FakeSession,
    private val conditions: FakeConditions = FakeConditions(),
) : AuthRepository {
    override val auth: Flow<AuthDomain>
        get() = session.state

    override suspend fun githubSignInUrl(): DomainResult<String> = conditions.call { DomainResult.Success(SIGN_IN_URL) }

    override suspend fun githubLinkUrl(): DomainResult<String> = conditions.call { DomainResult.Success(LINK_URL) }

    override suspend fun completeGithubSignIn(code: String): DomainResult<Boolean> = conditions.call { signInWith(code) }

    override suspend fun continueAsGuest(): DomainResult<Boolean> =
        conditions.call {
            session.set(AuthDomain.Guest)
            DomainResult.Success(true)
        }

    override suspend fun signOut(): DomainResult<Boolean> =
        conditions.call {
            session.set(AuthDomain.SignedOut)
            DomainResult.Success(true)
        }

    private fun signInWith(code: String): DomainResult<Boolean> {
        if (code.isBlank()) {
            return DomainResult.Failure(DomainError.Validation(field = "code", reason = "The sign-in code is blank."))
        }
        session.set(AuthDomain.SignedIn(Fixtures.me.id))
        return DomainResult.Success(true)
    }

    companion object {
        const val LINK_URL = "https://github.com/login/oauth/authorize?client_id=fake-client&state=fake-link-state"
        const val SIGN_IN_URL = "https://github.com/login/oauth/authorize?client_id=fake-client&state=fake-state"
    }
}
