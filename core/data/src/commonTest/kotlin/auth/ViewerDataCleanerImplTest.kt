package ke.kotlinke.android254.core.data.auth

import ke.kotlinke.android254.core.data.support.DirectTransactionRunner
import ke.kotlinke.android254.core.data.support.RobolectricTests
import ke.kotlinke.android254.core.data.support.inMemoryDatabase
import ke.kotlinke.android254.core.local.database.Android254Database
import ke.kotlinke.android254.core.local.people.MemberEntity
import ke.kotlinke.android254.core.local.preferences.ThemePreference
import ke.kotlinke.android254.core.local.preferences.createAppPreferences
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import okio.FileSystem
import kotlin.random.Random
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull

class ViewerDataCleanerImplTest : RobolectricTests() {
    private val database: Android254Database = inMemoryDatabase()
    private val preferencesPath = FileSystem.SYSTEM_TEMPORARY_DIRECTORY / "viewer-cleaner-${Random.nextLong()}.preferences_pb"
    private val preferences = createAppPreferences(preferencesPath)
    private val cleaner =
        ViewerDataCleanerImpl(
            transactionRunner = DirectTransactionRunner,
            memberDao = database.memberDao(),
            chapterTopicDao = database.chapterTopicDao(),
            myAttendanceDao = database.myAttendanceDao(),
            jobDao = database.jobDao(),
            connectionDao = database.connectionDao(),
            notificationDao = database.notificationDao(),
            talkSubmissionDao = database.talkSubmissionDao(),
            memberActivityDao = database.memberActivityDao(),
            appPreferences = preferences,
        )

    @AfterTest
    fun tearDown() {
        database.close()
        FileSystem.SYSTEM.delete(preferencesPath, mustExist = false)
    }

    @Test
    fun clearingRemovesTheSignedInViewer() =
        runTest {
            val memberDao = database.memberDao()
            memberDao.upsertMember(
                member =
                    MemberEntity(
                        id = "member-1",
                        displayName = "Zawadi",
                        githubHandle = "zawadi",
                        avatarUrl = null,
                        headline = null,
                        bio = null,
                        homeChapterId = null,
                        openToWork = false,
                        acceptsMentees = false,
                        joinedOn = "2026-01-01",
                        isOrganiser = false,
                    ),
                links = emptyList(),
                tags = emptyList(),
                chapterIds = emptyList(),
                topicIds = emptyList(),
            )
            memberDao.setViewer("member-1")
            assertNotNull(memberDao.observeViewer().first())

            cleaner.clear()

            assertNull(memberDao.observeViewer().first())
        }

    @Test
    fun clearingAnAccountRemovesItsProfileAndSettingsAndKeepsTheTheme() =
        runTest {
            val memberDao = database.memberDao()
            memberDao.upsertMember(
                member =
                    MemberEntity(
                        id = "member-1",
                        displayName = "Zawadi",
                        githubHandle = "zawadi",
                        avatarUrl = null,
                        headline = null,
                        bio = null,
                        homeChapterId = null,
                        openToWork = false,
                        acceptsMentees = false,
                        joinedOn = "2026-01-01",
                        isOrganiser = false,
                    ),
                links = emptyList(),
                tags = emptyList(),
                chapterIds = emptyList(),
                topicIds = emptyList(),
            )
            memberDao.setViewer("member-1")
            preferences.setTheme(ThemePreference.Dark)
            preferences.setOnboardedMemberId("member-1")

            cleaner.clearAccount("member-1")

            assertNull(memberDao.observeViewer().first())
            assertNull(memberDao.observeMember("member-1").first())
            assertNull(preferences.onboardedMemberId.first())
            assertEquals(ThemePreference.Dark, preferences.theme.first())
        }

    @Test
    fun clearingEmptiesTheSavedSessionsAndKeepsTheTheme() =
        runTest {
            preferences.setTheme(ThemePreference.Dark)
            preferences.setSessionSaved("session-1", true)

            cleaner.clear()

            assertEquals(emptySet(), preferences.savedSessionIds.first())
            assertEquals(ThemePreference.Dark, preferences.theme.first())
        }
}
