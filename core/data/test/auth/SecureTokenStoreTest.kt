package ke.kotlinke.android254.core.data.auth

import ke.kotlinke.android254.core.local.secure.SecureStorage
import ke.kotlinke.android254.core.network.auth.models.AuthTokensDto
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.time.Instant

class SecureTokenStoreTest {
    private val tokens =
        AuthTokensDto(
            accessToken = "access-1",
            refreshToken = "refresh-1",
            expiresAt = Instant.parse("2030-01-01T00:00:00Z"),
            memberId = "member-1",
        )

    @Test
    fun `save then a new store loads the same tokens`() =
        runTest {
            val storage = InMemorySecureStorage()
            SecureTokenStore(storage).save(tokens)

            val reloaded = SecureTokenStore(storage).also { it.awaitLoaded() }

            assertEquals(tokens, reloaded.tokens.value)
        }

    @Test
    fun `clear then a new store loads null`() =
        runTest {
            val storage = InMemorySecureStorage()
            val first = SecureTokenStore(storage)
            first.save(tokens)
            first.clear()

            val reloaded = SecureTokenStore(storage).also { it.awaitLoaded() }

            assertNull(reloaded.tokens.value)
        }

    @Test
    fun `a corrupt stored value loads null and is removed`() =
        runTest {
            val storage = InMemorySecureStorage()
            storage.put("auth.tokens", "not json at all")

            val store = SecureTokenStore(storage).also { it.awaitLoaded() }

            assertNull(store.tokens.value)
            assertNull(storage.get("auth.tokens"))
        }

    @Test
    fun `tokens are null before awaitLoaded and then load`() =
        runTest {
            val storage = InMemorySecureStorage()
            SecureTokenStore(storage).save(tokens)

            val store = SecureTokenStore(storage)
            assertNull(store.tokens.value)

            store.awaitLoaded()

            assertEquals(tokens, store.tokens.value)
        }

    @Test
    fun `save before awaitLoaded is not overwritten by the load`() =
        runTest {
            val storage = InMemorySecureStorage()
            val older = tokens.copy(accessToken = "access-old")
            SecureTokenStore(storage).save(older)

            val store = SecureTokenStore(storage)
            store.save(tokens)
            store.awaitLoaded()

            assertEquals(tokens, store.tokens.value)
        }

    @Test
    fun `clear before awaitLoaded is not overwritten by the load`() =
        runTest {
            val storage = InMemorySecureStorage()
            SecureTokenStore(storage).save(tokens)

            val store = SecureTokenStore(storage)
            store.clear()
            store.awaitLoaded()

            assertNull(store.tokens.value)
        }

    private class InMemorySecureStorage : SecureStorage {
        private val values = mutableMapOf<String, String>()

        override suspend fun get(key: String): String? = values[key]

        override suspend fun put(
            key: String,
            value: String,
        ) {
            values[key] = value
        }

        override suspend fun remove(key: String) {
            values.remove(key)
        }
    }
}
