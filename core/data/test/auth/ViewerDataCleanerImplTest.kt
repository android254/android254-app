package ke.kotlinke.android254.core.data.auth

import ke.kotlinke.android254.core.data.support.DirectTransactionRunner
import ke.kotlinke.android254.core.data.support.RobolectricTests
import ke.kotlinke.android254.core.data.support.inMemoryDatabase
import ke.kotlinke.android254.core.local.database.Android254Database
import ke.kotlinke.android254.core.local.people.MemberEntity
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertNotNull
import kotlin.test.assertNull

class ViewerDataCleanerImplTest : RobolectricTests() {
    private val database: Android254Database = inMemoryDatabase()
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
        )

    @AfterTest
    fun tearDown() {
        database.close()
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
}
