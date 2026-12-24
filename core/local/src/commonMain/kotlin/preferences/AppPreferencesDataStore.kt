package ke.kotlinke.android254.core.local.preferences

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences

/**
 * The DataStore that backs [AppPreferences]. It is a wrapper so Koin can tell it apart from the secure DataStore by type.
 *
 * The platform module builds it from [createPreferencesDataStore]. App code still resolves [AppPreferences] through Koin
 * and does not construct it; tests in other modules use [createAppPreferences].
 */
class AppPreferencesDataStore internal constructor(
    internal val dataStore: DataStore<Preferences>,
)
