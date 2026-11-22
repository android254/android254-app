package ke.kotlinke.android254.core.local.preferences

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

/**
 * The app's small on-device settings, read and written through a DataStore.
 *
 * @param store the DataStore wrapper the platform module binds, built from [createPreferencesDataStore].
 */
class AppPreferences(
    store: AppPreferencesDataStore,
) {
    private val dataStore: DataStore<Preferences> = store.dataStore

    /** Emits the theme choice and re-emits on change. Defaults to [ThemePreference.System]; an unknown name reads as that default. */
    val theme: Flow<ThemePreference> =
        dataStore.data.map { preferences ->
            val name = preferences[THEME_KEY]
            // Lookup by name, not valueOf: a renamed or removed value, or a downgrade, must read as the default
            // rather than crash on startup. Guarded by AppPreferencesTest.unknownStoredThemeReadsAsSystem.
            ThemePreference.entries.firstOrNull { it.name == name } ?: ThemePreference.System
        }

    /** Emits the chapter the member chose as home, or `null` while none is set. */
    val homeChapterId: Flow<String?> = dataStore.data.map { preferences -> preferences[HOME_CHAPTER_ID_KEY] }

    /** Emits the ID of the member who finished onboarding on this device, or `null` while none has. */
    val onboardedMemberId: Flow<String?> = dataStore.data.map { preferences -> preferences[ONBOARDED_MEMBER_ID_KEY] }

    /** Stores the theme choice. */
    suspend fun setTheme(theme: ThemePreference) {
        dataStore.edit { preferences -> preferences[THEME_KEY] = theme.name }
    }

    /** Stores the home chapter ID, or removes it when [id] is `null`. */
    suspend fun setHomeChapterId(id: String?) {
        dataStore.edit { preferences ->
            if (id == null) {
                preferences.remove(HOME_CHAPTER_ID_KEY)
            } else {
                preferences[HOME_CHAPTER_ID_KEY] = id
            }
        }
    }

    /** Stores the member who finished onboarding, so a different account on the same device still sees it. */
    suspend fun setOnboardedMemberId(id: String) {
        dataStore.edit { preferences -> preferences[ONBOARDED_MEMBER_ID_KEY] = id }
    }

    /** Removes every stored setting, so each reads as its default again. */
    suspend fun clear() {
        dataStore.edit { preferences -> preferences.clear() }
    }

    internal companion object {
        internal val THEME_KEY = stringPreferencesKey("theme")
        private val HOME_CHAPTER_ID_KEY = stringPreferencesKey("home_chapter_id")
        private val ONBOARDED_MEMBER_ID_KEY = stringPreferencesKey("onboarded_member_id")
    }
}
