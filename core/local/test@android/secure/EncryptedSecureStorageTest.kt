package ke.kotlinke.android254.core.local.secure

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.stringPreferencesKey
import javax.crypto.KeyGenerator
import ke.kotlinke.android254.core.local.preferences.createPreferencesDataStore
import kotlin.random.Random
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import okio.FileSystem

class EncryptedSecureStorageTest {
    private val path = FileSystem.SYSTEM_TEMPORARY_DIRECTORY / "secure-storage-${Random.nextLong().toULong()}.preferences_pb"
    private val dataStore: DataStore<Preferences> = createPreferencesDataStore(path)
    private val inMemoryKey = KeyGenerator.getInstance("AES").apply { init(256) }.generateKey()
    private val storage = EncryptedSecureStorage(dataStore, AesGcmCipher { inMemoryKey })

    @AfterTest
    fun tearDown() {
        FileSystem.SYSTEM.delete(path, mustExist = false)
    }

    @Test
    fun putThenGetReturnsTheValue() = runTest {
        storage.put("token", "super-secret-token")

        assertEquals("super-secret-token", storage.get("token"))
    }

    @Test
    fun getReturnsNullWhenAbsent() = runTest {
        assertNull(storage.get("token"))
    }

    @Test
    fun removeThenGetReturnsNull() = runTest {
        storage.put("token", "super-secret-token")
        storage.remove("token")

        assertNull(storage.get("token"))
    }

    @Test
    fun rawStoredValueIsNotPlaintext() = runTest {
        storage.put("token", "super-secret-token")

        val raw = dataStore.data.first()[stringPreferencesKey("token")]
        assertNotNull(raw)
        assertTrue(raw.isNotEmpty())
        assertFalse(raw.contains("super-secret-token"))
    }

    @Test
    fun keysAreIndependent() = runTest {
        storage.put("access", "access-value")
        storage.put("refresh", "refresh-value")
        storage.remove("access")

        assertNull(storage.get("access"))
        assertEquals("refresh-value", storage.get("refresh"))
    }
}
