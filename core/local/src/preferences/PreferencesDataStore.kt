package ke.kotlinke.android254.core.local.preferences

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import okio.Path

/**
 * Creates the DataStore that backs [AppPreferences], stored at [path].
 *
 * @param path the file the preferences are written to. Platform helpers such as `preferencesPath` resolve it.
 * @return a DataStore that reads and writes preferences at [path].
 */
fun createPreferencesDataStore(path: Path): DataStore<Preferences> =
    PreferenceDataStoreFactory.createWithPath(produceFile = { path })
