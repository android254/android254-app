package ke.kotlinke.android254.core.local.preferences

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

/**
 * The app's small on-device settings, read and written through a DataStore.
 *
 * @param dataStore the DataStore from [createPreferencesDataStore].
 */
class AppPreferences(
    private val dataStore: DataStore<Preferences>,
) {
    /** Emits the theme choice and re-emits on change. Defaults to [ThemePreference.System]; an unknown name reads as that default. */
    val theme: Flow<ThemePreference> =
        dataStore.data.map { preferences ->
            val name = preferences[THEME_KEY]
            ThemePreference.entries.firstOrNull { it.name == name } ?: ThemePreference.System
        }

    /** Emits the chapter the member chose as home, or `null` while none is set. */
    val homeChapterId: Flow<String?> = dataStore.data.map { preferences -> preferences[HOME_CHAPTER_ID_KEY] }

    /** Emits whether onboarding has been finished. Defaults to `false`. */
    val onboardingDone: Flow<Boolean> = dataStore.data.map { preferences -> preferences[ONBOARDING_DONE_KEY] ?: false }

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

    /** Stores whether onboarding has been finished. */
    suspend fun setOnboardingDone(done: Boolean) {
        dataStore.edit { preferences -> preferences[ONBOARDING_DONE_KEY] = done }
    }

    /** Removes every stored setting, so each reads as its default again. */
    suspend fun clear() {
        dataStore.edit { preferences -> preferences.clear() }
    }

    private companion object {
        val THEME_KEY = stringPreferencesKey("theme")
        val HOME_CHAPTER_ID_KEY = stringPreferencesKey("home_chapter_id")
        val ONBOARDING_DONE_KEY = booleanPreferencesKey("onboarding_done")
    }
}
