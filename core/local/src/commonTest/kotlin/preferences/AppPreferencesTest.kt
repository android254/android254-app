package ke.kotlinke.android254.core.local.preferences

import androidx.datastore.preferences.core.edit
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import okio.FileSystem
import okio.SYSTEM
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class AppPreferencesTest {
    private val path = FileSystem.SYSTEM_TEMPORARY_DIRECTORY / "app-preferences-${Counter.next()}.preferences_pb"
    private val dataStore = createPreferencesDataStore(path)
    private val preferences = AppPreferences(AppPreferencesDataStore(dataStore))

    @AfterTest
    fun tearDown() {
        FileSystem.SYSTEM.delete(path, mustExist = false)
    }

    @Test
    fun unknownStoredThemeReadsAsSystem() =
        runTest {
            // Written straight to the key, as an old or future build would have left it.
            dataStore.edit { it[AppPreferences.THEME_KEY] = "NoLongerAValue" }
            assertEquals(ThemePreference.System, preferences.theme.first())
        }

    @Test
    fun defaultsWhenNothingStored() =
        runTest {
            assertDefaults()
        }

    @Test
    fun themeReadsBackAfterSet() =
        runTest {
            preferences.setTheme(ThemePreference.Dark)
            assertEquals(ThemePreference.Dark, preferences.theme.first())
        }

    @Test
    fun homeChapterIdReadsBackAfterSet() =
        runTest {
            preferences.setHomeChapterId("nairobi")
            assertEquals("nairobi", preferences.homeChapterId.first())
        }

    @Test
    fun onboardedMemberIdReadsBackAfterSet() =
        runTest {
            preferences.setOnboardedMemberId("member-1")
            assertEquals("member-1", preferences.onboardedMemberId.first())
        }

    @Test
    fun settingHomeChapterIdToNullRemovesIt() =
        runTest {
            preferences.setHomeChapterId("nairobi")
            preferences.setHomeChapterId(null)
            assertNull(preferences.homeChapterId.first())
        }

    @Test
    fun savingAndRemovingASessionChangesTheSavedIds() =
        runTest {
            preferences.setSessionSaved("session-1", true)
            preferences.setSessionSaved("session-2", true)
            assertEquals(setOf("session-1", "session-2"), preferences.savedSessionIds.first())

            preferences.setSessionSaved("session-1", false)
            assertEquals(setOf("session-2"), preferences.savedSessionIds.first())
        }

    @Test
    fun aNewPreferencesOverTheSameStoreStillReadsTheSavedId() =
        runTest {
            preferences.setSessionSaved("session-1", true)

            val reopened = AppPreferences(AppPreferencesDataStore(dataStore))

            assertEquals(setOf("session-1"), reopened.savedSessionIds.first())
        }

    @Test
    fun clearingSavedSessionsKeepsTheOtherSettings() =
        runTest {
            preferences.setTheme(ThemePreference.Dark)
            preferences.setSessionSaved("session-1", true)

            preferences.clearSavedSessions()

            assertEquals(emptySet(), preferences.savedSessionIds.first())
            assertEquals(ThemePreference.Dark, preferences.theme.first())
        }

    @Test
    fun theNotificationPromptStaysShownAfterClearingAMember() =
        runTest {
            assertEquals(false, preferences.notificationPromptShown.first())

            preferences.setNotificationPromptShown()
            preferences.clearMember("member-1")

            assertEquals(true, preferences.notificationPromptShown.first())
        }

    @Test
    fun clearingAMemberKeepsTheThemeAndOtherMembersBadges() =
        runTest {
            preferences.setTheme(ThemePreference.Dark)
            preferences.setHomeChapterId("nairobi")
            preferences.setOnboardedMemberId("member-1")
            preferences.setSessionSaved("session-1", true)
            preferences.setSkippedRatingEventId("event-1")
            preferences.addSeenBadgeIds("member-1", setOf("first_meetup"))
            preferences.addSeenBadgeIds("member-2", setOf("first_talk"))

            preferences.clearMember("member-1")

            assertNull(preferences.homeChapterId.first())
            assertNull(preferences.onboardedMemberId.first())
            assertEquals(emptySet(), preferences.savedSessionIds.first())
            assertNull(preferences.skippedRatingEventId.first())
            assertNull(preferences.seenBadgeIds("member-1").first())
            assertEquals(setOf("first_talk"), preferences.seenBadgeIds("member-2").first())
            assertEquals(ThemePreference.Dark, preferences.theme.first())
        }

    @Test
    fun clearRestoresDefaults() =
        runTest {
            preferences.setTheme(ThemePreference.Light)
            preferences.setHomeChapterId("nairobi")
            preferences.setOnboardedMemberId("member-1")
            preferences.clear()
            assertDefaults()
        }

    private suspend fun assertDefaults() {
        assertEquals(ThemePreference.System, preferences.theme.first())
        assertNull(preferences.homeChapterId.first())
        assertNull(preferences.onboardedMemberId.first())
        assertEquals(emptySet(), preferences.savedSessionIds.first())
    }

    private object Counter {
        private var value = 0L

        fun next(): String = "${kotlin.random.Random.nextLong().toULong()}-${value++}"
    }
}
