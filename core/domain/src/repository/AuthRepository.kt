package ke.kotlinke.android254.core.domain.repository

import ke.kotlinke.android254.core.domain.result.DomainResult
import kotlinx.coroutines.flow.Flow

/**
 * Signs the viewer in and out, and tracks which [AuthState] they are in. Sign-in goes through the backend with GitHub
 * OAuth: the app opens [gitHubSignInUrl], then passes the code from the redirect to [completeGitHubSignIn].
 */
interface AuthRepository {
    /**
     * The viewer's current [AuthState].
     *
     * Emits: the stored state on subscribe, then each change. With no stored session it emits [AuthState.SignedOut].
     * Never fails.
     *
     * Guest: allowed. It reads `AuthState.Guest` for a guest.
     */
    val authState: Flow<AuthState>

    /**
     * The GitHub sign-in URL the app opens in a browser or Custom Tab. The URL carries the app's callback and a state
     * value the app checks on return.
     *
     * Returns: the URL, built locally with no network call.
     *
     * Guest: allowed.
     */
    fun gitHubSignInUrl(): String

    /**
     * Exchanges the [code] from the GitHub redirect for tokens, stores them and sets the state to
     * [AuthState.SignedIn].
     *
     * Returns: `Success(Unit)` once the tokens are stored. `Failure` with `Network`, `Unauthorized`, `Validation` (the
     * code expired or was already used) or `Unknown`.
     *
     * Guest: allowed; a successful sign-in turns the guest into a member.
     */
    suspend fun completeGitHubSignIn(code: String): DomainResult<Unit>

    /**
     * Sets the state to [AuthState.Guest] without any network call.
     *
     * Returns: `Success(Unit)`. Never fails.
     *
     * Guest: allowed; the state stays `Guest`.
     */
    suspend fun continueAsGuest(): DomainResult<Unit>

    /**
     * Signs the viewer out, asking the backend to revoke the refresh token. Local tokens are cleared either way, and
     * the state becomes [AuthState.SignedOut].
     *
     * Returns: `Success(Unit)`. `Failure` with `Network` or `Unknown` when the backend could not be reached; the local
     * sign-out still happens. `Unauthorized` means the backend had already revoked the token.
     *
     * Guest: allowed; the guest session ends.
     */
    suspend fun signOut(): DomainResult<Unit>
}
