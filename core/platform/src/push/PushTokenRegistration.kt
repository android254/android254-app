package ke.kotlinke.android254.core.platform.push

import ke.kotlinke.android254.core.domain.notifications.PushTokenRegistrar
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filterNotNull

/**
 * Passes each distinct, non-null token from [source] to [registrar]. [run] collects until the source completes, so start it
 * once. A token the registrar rejects doesn't stop collection, and a later token is still registered.
 */
class PushTokenRegistration(
    private val source: PushTokenSource,
    private val registrar: PushTokenRegistrar,
) {
    /** Collects [PushTokenSource.tokens] and registers each distinct non-null token. */
    suspend fun run() {
        source.tokens
            .filterNotNull()
            .distinctUntilChanged()
            .collect { token -> registrar.register(token) }
    }
}
