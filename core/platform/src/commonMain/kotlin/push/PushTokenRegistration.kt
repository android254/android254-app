package ke.kotlinke.android254.core.platform.push

import ke.kotlinke.android254.core.domain.auth.AuthRepository
import ke.kotlinke.android254.core.domain.auth.models.AuthDomain
import ke.kotlinke.android254.core.domain.notifications.PushTokenRegistrar
import ke.kotlinke.android254.core.domain.result.DomainResult
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.map
import kotlin.time.Duration.Companion.minutes

private val DELETE_RETRY_DELAY = 1.minutes

/**
 * While a member is signed in, passes each distinct, non-null token from [source] to [registrar]. For a guest or a signed-out
 * viewer it deletes the token instead, and tries again until that works, so a phone that signed out offline stops getting
 * pushes. Signing in again registers a token again. [run] collects for the app's life, so start it once. A token the registrar
 * rejects doesn't stop collection, and a later token is still registered.
 *
 * @param authRepository tells who is signed in.
 */
class PushTokenRegistration(
    private val source: PushTokenSource,
    private val registrar: PushTokenRegistrar,
    private val authRepository: AuthRepository,
) {
    /** Collects [PushTokenSource.tokens] while a member is signed in, and registers each distinct non-null token. */
    suspend fun run() {
        authRepository.auth
            .map { auth -> (auth as? AuthDomain.SignedIn)?.memberId }
            .distinctUntilChanged()
            .collectLatest { memberId ->
                if (memberId != null) {
                    registerTokens()
                } else {
                    deleteToken()
                }
            }
    }

    private suspend fun deleteToken() {
        while (source.deleteToken() is DomainResult.Failure) {
            delay(DELETE_RETRY_DELAY)
        }
    }

    private suspend fun registerTokens() {
        source.tokens
            .filterNotNull()
            .distinctUntilChanged()
            .collect { token -> registrar.register(token) }
    }
}
