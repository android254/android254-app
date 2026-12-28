package ke.kotlinke.android254.core.local.preferences

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import okio.Path

/**
 * Creates the DataStore that backs [AppPreferences], stored at [path].
 *
 * @param path the file the preferences are written to. Platform helpers such as `preferencesPath` resolve it.
 * @return a DataStore that reads and writes preferences at [path].
 */
fun createPreferencesDataStore(path: Path): DataStore<Preferences> = PreferenceDataStoreFactory.createWithPath(produceFile = { path })

/**
 * Creates an [AppPreferences] stored at [path], for tests in other modules that need a real one on a temporary file.
 *
 * App code does not call this. It resolves [AppPreferences] through Koin, and the platform module builds the wrapper.
 *
 * @param path the file the preferences are written to.
 * @return an [AppPreferences] that reads and writes its settings at [path].
 */
fun createAppPreferences(path: Path): AppPreferences = AppPreferences(AppPreferencesDataStore(createPreferencesDataStore(path)))
