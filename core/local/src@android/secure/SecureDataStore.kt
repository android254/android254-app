package ke.kotlinke.android254.core.local.secure

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences

/**
 * The DataStore that holds [EncryptedSecureStorage]'s ciphertext. It is a wrapper so Koin can tell it apart from the
 * app preferences DataStore by type.
 *
 * The platform module builds it; the app gets it through Koin and does not construct it.
 */
class SecureDataStore internal constructor(
    internal val dataStore: DataStore<Preferences>,
)
