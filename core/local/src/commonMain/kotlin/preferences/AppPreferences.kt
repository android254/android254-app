package ke.kotlinke.android254.core.local.preferences

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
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

    /** Emits the IDs of the sessions saved on this device, empty while none are. */
    val savedSessionIds: Flow<Set<String>> = dataStore.data.map { preferences -> preferences[SAVED_SESSION_IDS_KEY] ?: emptySet() }

    val notificationPromptShown: Flow<Boolean> = dataStore.data.map { preferences -> preferences[NOTIFICATION_PROMPT_SHOWN_KEY] ?: false }

    suspend fun setNotificationPromptShown() {
        dataStore.edit { preferences -> preferences[NOTIFICATION_PROMPT_SHOWN_KEY] = true }
    }

    val skippedRatingEventId: Flow<String?> = dataStore.data.map { preferences -> preferences[SKIPPED_RATING_EVENT_ID_KEY] }

    suspend fun setSkippedRatingEventId(id: String) {
        dataStore.edit { preferences -> preferences[SKIPPED_RATING_EVENT_ID_KEY] = id }
    }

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

    /** Adds [id] to the saved sessions, or removes it when [saved] is false. */
    suspend fun setSessionSaved(
        id: String,
        saved: Boolean,
    ) {
        dataStore.edit { preferences ->
            val current = preferences[SAVED_SESSION_IDS_KEY] ?: emptySet()
            preferences[SAVED_SESSION_IDS_KEY] =
                if (saved) {
                    current + id
                } else {
                    current - id
                }
            preferences[UNSENT_SESSION_IDS_KEY] = preferences[UNSENT_SESSION_IDS_KEY].orEmpty() + id
        }
    }

    val unsentSessionIds: Flow<Set<String>> = dataStore.data.map { preferences -> preferences[UNSENT_SESSION_IDS_KEY].orEmpty() }

    suspend fun setSessionSent(
        id: String,
        saved: Boolean,
    ) {
        dataStore.edit { preferences ->
            if ((id in preferences[SAVED_SESSION_IDS_KEY].orEmpty()) == saved) {
                preferences[UNSENT_SESSION_IDS_KEY] = preferences[UNSENT_SESSION_IDS_KEY].orEmpty() - id
            }
        }
    }

    suspend fun removeSession(id: String) {
        dataStore.edit { preferences ->
            preferences[SAVED_SESSION_IDS_KEY] = preferences[SAVED_SESSION_IDS_KEY].orEmpty() - id
            preferences[UNSENT_SESSION_IDS_KEY] = preferences[UNSENT_SESSION_IDS_KEY].orEmpty() - id
        }
    }

    suspend fun replaceSentSessions(ids: Set<String>) {
        dataStore.edit { preferences ->
            val unsent = preferences[UNSENT_SESSION_IDS_KEY].orEmpty()
            preferences[SAVED_SESSION_IDS_KEY] = (ids - unsent) + preferences[SAVED_SESSION_IDS_KEY].orEmpty().intersect(unsent)
        }
    }

    /** Removes every saved session and leaves the other settings as they are. */
    suspend fun clearSavedSessions() {
        dataStore.edit { preferences ->
            preferences.remove(SAVED_SESSION_IDS_KEY)
            preferences.remove(UNSENT_SESSION_IDS_KEY)
        }
    }

    fun seenBadgeIds(memberId: String): Flow<Set<String>?> = dataStore.data.map { preferences -> preferences[seenBadgesKey(memberId)] }

    suspend fun addSeenBadgeIds(
        memberId: String,
        ids: Set<String>,
    ) {
        dataStore.edit { preferences ->
            val key = seenBadgesKey(memberId)
            preferences[key] = preferences[key].orEmpty() + ids
        }
    }

    suspend fun clearMember(memberId: String) {
        dataStore.edit { preferences ->
            preferences.remove(HOME_CHAPTER_ID_KEY)
            preferences.remove(ONBOARDED_MEMBER_ID_KEY)
            preferences.remove(SAVED_SESSION_IDS_KEY)
            preferences.remove(UNSENT_SESSION_IDS_KEY)
            preferences.remove(SKIPPED_RATING_EVENT_ID_KEY)
            preferences.remove(seenBadgesKey(memberId))
        }
    }

    /** Removes every stored setting, so each reads as its default again. */
    suspend fun clear() {
        dataStore.edit { preferences -> preferences.clear() }
    }

    internal companion object {
        internal val THEME_KEY = stringPreferencesKey("theme")
        private val HOME_CHAPTER_ID_KEY = stringPreferencesKey("home_chapter_id")
        private val ONBOARDED_MEMBER_ID_KEY = stringPreferencesKey("onboarded_member_id")
        private val SAVED_SESSION_IDS_KEY = stringSetPreferencesKey("saved_session_ids")
        private val UNSENT_SESSION_IDS_KEY = stringSetPreferencesKey("unsent_session_ids")
        private val NOTIFICATION_PROMPT_SHOWN_KEY = booleanPreferencesKey("notification_prompt_shown")
        private val SKIPPED_RATING_EVENT_ID_KEY = stringPreferencesKey("skipped_rating_event_id")

        private fun seenBadgesKey(memberId: String) = stringSetPreferencesKey("seen_badges_$memberId")
    }
}
