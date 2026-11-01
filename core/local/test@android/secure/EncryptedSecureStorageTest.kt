package ke.kotlinke.android254.core.local.secure

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.stringPreferencesKey
import ke.kotlinke.android254.core.local.preferences.createPreferencesDataStore
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import okio.FileSystem
import javax.crypto.KeyGenerator
import kotlin.random.Random
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

private const val SECRET = "super-secret-token"
private const val KEY = "token"
private const val ACCESS_KEY = "access"

class EncryptedSecureStorageTest {
    private val path = FileSystem.SYSTEM_TEMPORARY_DIRECTORY / "secure-storage-${Random.nextLong().toULong()}.preferences_pb"
    private val dataStore: DataStore<Preferences> = createPreferencesDataStore(path)
    private val inMemoryKey = KeyGenerator.getInstance("AES").apply { init(256) }.generateKey()
    private val storage = EncryptedSecureStorage(SecureDataStore(dataStore), AesGcmCipher { inMemoryKey })

    @AfterTest
    fun tearDown() {
        FileSystem.SYSTEM.delete(path, mustExist = false)
    }

    @Test
    fun putThenGetReturnsTheValue() =
        runTest {
            storage.put(KEY, SECRET)

            assertEquals(SECRET, storage.get(KEY))
        }

    @Test
    fun getReturnsNullWhenAbsent() =
        runTest {
            assertNull(storage.get(KEY))
        }

    @Test
    fun removeThenGetReturnsNull() =
        runTest {
            storage.put(KEY, SECRET)
            storage.remove(KEY)

            assertNull(storage.get(KEY))
        }

    @Test
    fun rawStoredValueIsNotPlaintext() =
        runTest {
            storage.put(KEY, SECRET)

            val raw = dataStore.data.first()[stringPreferencesKey(KEY)]
            assertNotNull(raw)
            assertTrue(raw.isNotEmpty())
            assertFalse(raw.contains(SECRET))
        }

    @Test
    fun keysAreIndependent() =
        runTest {
            storage.put(ACCESS_KEY, "access-value")
            storage.put("refresh", "refresh-value")
            storage.remove(ACCESS_KEY)

            assertNull(storage.get(ACCESS_KEY))
            assertEquals("refresh-value", storage.get("refresh"))
        }
}
