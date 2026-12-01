package ke.kotlinke.android254.core.network.auth

import ke.kotlinke.android254.core.network.auth.models.AuthTokensDto
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Holds the signed-in tokens for the HTTP client. The client reads [tokens] on every request, so a save or clear
 * takes effect on the next call. The data layer supplies a persistent implementation; [InMemoryTokenStore] is the
 * in-memory one.
 */
interface TokenStore {
    /** The current tokens, or `null` when signed out. */
    val tokens: StateFlow<AuthTokensDto?>

    /**
     * Suspends until stored tokens are in [tokens]. The client calls this before it reads [tokens] for a request, so a
     * store that loads from disk can finish before the first call. The default returns at once.
     */
    suspend fun awaitLoaded() {}

    /** Replaces the stored tokens. */
    suspend fun save(tokens: AuthTokensDto)

    /** Forgets the stored tokens. */
    suspend fun clear()
}

/**
 * A [TokenStore] that keeps the tokens in memory only. They are lost when the process ends.
 *
 * @param initial the tokens to start with, or `null` for signed out.
 */
class InMemoryTokenStore(
    initial: AuthTokensDto? = null,
) : TokenStore {
    private val state = MutableStateFlow(initial)

    override val tokens: StateFlow<AuthTokensDto?> = state.asStateFlow()

    override suspend fun save(tokens: AuthTokensDto) {
        state.value = tokens
    }

    override suspend fun clear() {
        state.value = null
    }
}
