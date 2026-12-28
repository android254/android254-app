package ke.kotlinke.android254.core.data.auth

import ke.kotlinke.android254.core.local.secure.SecureStorage
import ke.kotlinke.android254.core.network.auth.TokenStore
import ke.kotlinke.android254.core.network.auth.models.AuthTokensDto
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json

/**
 * A [TokenStore] that keeps the signed-in tokens in [SecureStorage] as JSON under one key. [awaitLoaded] reads the key
 * once; [save] and [clear] write through and mark the store loaded, so a later load never overwrites them.
 *
 * A stored value that doesn't decode reads as signed out and is removed.
 *
 * @param secureStorage the encrypted key-value store the tokens live in.
 */
class SecureTokenStore(
    private val secureStorage: SecureStorage,
) : TokenStore {
    private val state = MutableStateFlow<AuthTokensDto?>(null)

    override val tokens: StateFlow<AuthTokensDto?> = state.asStateFlow()

    private val mutex = Mutex()

    /** Guarded by [mutex]. */
    private var loaded = false

    override suspend fun awaitLoaded() {
        mutex.withLock {
            if (!loaded) {
                state.value = readStoredTokens()
                loaded = true
            }
        }
    }

    override suspend fun save(tokens: AuthTokensDto) {
        mutex.withLock {
            secureStorage.put(KEY, json.encodeToString(AuthTokensDto.serializer(), tokens))
            state.value = tokens
            loaded = true
        }
    }

    override suspend fun clear() {
        mutex.withLock {
            secureStorage.remove(KEY)
            state.value = null
            loaded = true
        }
    }

    private suspend fun readStoredTokens(): AuthTokensDto? {
        val raw = secureStorage.get(KEY) ?: return null
        return try {
            json.decodeFromString(AuthTokensDto.serializer(), raw)
        } catch (_: SerializationException) {
            secureStorage.remove(KEY)
            null
        } catch (_: IllegalArgumentException) {
            secureStorage.remove(KEY)
            null
        }
    }

    private companion object {
        const val KEY = "auth.tokens"
        val json = Json { ignoreUnknownKeys = true }
    }
}
