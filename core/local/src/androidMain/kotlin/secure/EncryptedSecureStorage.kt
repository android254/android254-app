package ke.kotlinke.android254.core.local.secure

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import kotlinx.coroutines.flow.first

/**
 * A [SecureStorage] that encrypts each value with [cipher] and keeps the ciphertext in [dataStore], under the same key.
 * Production uses the DataStore file `android254.secure.preferences_pb` and the key alias `android254.secure`.
 *
 * @param store the DataStore wrapper the ciphertext is written to.
 * @param cipher encrypts values before they are stored and decrypts them on read.
 */
class EncryptedSecureStorage(
    store: SecureDataStore,
    private val cipher: AesGcmCipher,
) : SecureStorage {
    private val dataStore: DataStore<Preferences> = store.dataStore

    override suspend fun get(key: String): String? {
        val encrypted = dataStore.data.first()[stringPreferencesKey(key)] ?: return null
        return cipher.decrypt(encrypted)
    }

    override suspend fun put(
        key: String,
        value: String,
    ) {
        val encrypted = cipher.encrypt(value)
        dataStore.edit { preferences -> preferences[stringPreferencesKey(key)] = encrypted }
    }

    override suspend fun remove(key: String) {
        dataStore.edit { preferences -> preferences.remove(stringPreferencesKey(key)) }
    }
}
