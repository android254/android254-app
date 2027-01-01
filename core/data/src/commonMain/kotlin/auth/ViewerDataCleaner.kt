package ke.kotlinke.android254.core.data.auth

import ke.kotlinke.android254.core.data.connectionrequests.ConnectionRequestRepositoryImpl
import ke.kotlinke.android254.core.data.safety.BlockRepositoryImpl
import ke.kotlinke.android254.core.local.activity.MemberActivityDao
import ke.kotlinke.android254.core.local.attendance.MyAttendanceDao
import ke.kotlinke.android254.core.local.community.ConnectionDao
import ke.kotlinke.android254.core.local.community.JobDao
import ke.kotlinke.android254.core.local.database.DatabaseTransactionRunner
import ke.kotlinke.android254.core.local.events.EventDao
import ke.kotlinke.android254.core.local.events.EventUpdateDao
import ke.kotlinke.android254.core.local.events.VenueDao
import ke.kotlinke.android254.core.local.notifications.NotificationDao
import ke.kotlinke.android254.core.local.people.ChapterTopicDao
import ke.kotlinke.android254.core.local.people.MemberDao
import ke.kotlinke.android254.core.local.preferences.AppPreferences
import ke.kotlinke.android254.core.local.talks.TalkSubmissionDao

internal interface ViewerDataCleaner {
    suspend fun clear()

    suspend fun clearAccount(memberId: String)
}

internal class ViewerDataCleanerImpl(
    private val transactionRunner: DatabaseTransactionRunner,
    private val memberDao: MemberDao,
    private val chapterTopicDao: ChapterTopicDao,
    private val myAttendanceDao: MyAttendanceDao,
    private val jobDao: JobDao,
    private val connectionDao: ConnectionDao,
    private val notificationDao: NotificationDao,
    private val talkSubmissionDao: TalkSubmissionDao,
    private val memberActivityDao: MemberActivityDao,
    private val eventDao: EventDao,
    private val venueDao: VenueDao,
    private val eventUpdateDao: EventUpdateDao,
    private val appPreferences: AppPreferences,
    private val connectionRequests: ConnectionRequestRepositoryImpl,
    private val blocks: BlockRepositoryImpl,
) : ViewerDataCleaner {
    override suspend fun clear() {
        transactionRunner.inTransaction {
            memberDao.clearViewer()
            chapterTopicDao.clearMine()
            myAttendanceDao.clearMine()
            jobDao.clearMine()
            connectionDao.clearMine()
            notificationDao.clearMine()
            talkSubmissionDao.clearMine()
            memberActivityDao.clearMine()
            eventDao.clearWifi()
            eventDao.clearJoinLinks()
            venueDao.clearWifi()
            eventUpdateDao.clearMine()
        }
        connectionRequests.clearHeldRequests()
        blocks.clearKnownBlocks()
        appPreferences.clearSavedSessions()
    }

    override suspend fun clearAccount(memberId: String) {
        clear()
        memberDao.deleteMember(memberId)
        appPreferences.clearMember(memberId)
    }
}
