package ke.kotlinke.android254.core.local.database

import androidx.room.ConstructedBy
import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.RoomDatabaseConstructor
import androidx.room.TypeConverters
import ke.kotlinke.android254.core.local.activity.MemberActivityDao
import ke.kotlinke.android254.core.local.activity.MemberActivityEntity
import ke.kotlinke.android254.core.local.attendance.MyAttendanceDao
import ke.kotlinke.android254.core.local.attendance.MyRsvpEntity
import ke.kotlinke.android254.core.local.attendance.MyTicketEntity
import ke.kotlinke.android254.core.local.community.ConnectionCodeEntity
import ke.kotlinke.android254.core.local.community.ConnectionDao
import ke.kotlinke.android254.core.local.community.ConnectionEntity
import ke.kotlinke.android254.core.local.community.JobDao
import ke.kotlinke.android254.core.local.community.JobEntity
import ke.kotlinke.android254.core.local.community.JobTopicCrossRef
import ke.kotlinke.android254.core.local.community.PendingConnectionRequestDao
import ke.kotlinke.android254.core.local.community.PendingConnectionRequestEntity
import ke.kotlinke.android254.core.local.community.SavedJobEntity
import ke.kotlinke.android254.core.local.events.ChapterEventListEntity
import ke.kotlinke.android254.core.local.events.EventAttendeeCrossRef
import ke.kotlinke.android254.core.local.events.EventDao
import ke.kotlinke.android254.core.local.events.EventEntity
import ke.kotlinke.android254.core.local.events.EventRemoteKeyEntity
import ke.kotlinke.android254.core.local.events.EventSponsorCrossRef
import ke.kotlinke.android254.core.local.events.MemberSummaryEntity
import ke.kotlinke.android254.core.local.events.MemberSummaryTagsConverter
import ke.kotlinke.android254.core.local.events.SessionContentConverter
import ke.kotlinke.android254.core.local.events.SessionDao
import ke.kotlinke.android254.core.local.events.SessionEntity
import ke.kotlinke.android254.core.local.events.SessionSpeakerCrossRef
import ke.kotlinke.android254.core.local.events.SpeakerEntity
import ke.kotlinke.android254.core.local.events.SponsorEntity
import ke.kotlinke.android254.core.local.events.VenueDao
import ke.kotlinke.android254.core.local.events.VenueEntity
import ke.kotlinke.android254.core.local.notifications.NotificationDao
import ke.kotlinke.android254.core.local.notifications.NotificationEntity
import ke.kotlinke.android254.core.local.paging.RemoteKeyDao
import ke.kotlinke.android254.core.local.paging.RemoteKeyEntity
import ke.kotlinke.android254.core.local.people.ChapterEntity
import ke.kotlinke.android254.core.local.people.ChapterTopicDao
import ke.kotlinke.android254.core.local.people.MemberChapterCrossRef
import ke.kotlinke.android254.core.local.people.MemberDao
import ke.kotlinke.android254.core.local.people.MemberEntity
import ke.kotlinke.android254.core.local.people.MemberLinkEntity
import ke.kotlinke.android254.core.local.people.MemberTagEntity
import ke.kotlinke.android254.core.local.people.MemberTalkEntity
import ke.kotlinke.android254.core.local.people.MemberTopicCrossRef
import ke.kotlinke.android254.core.local.people.MyTopicEntity
import ke.kotlinke.android254.core.local.people.TopicEntity
import ke.kotlinke.android254.core.local.people.TrendingTopicEntity
import ke.kotlinke.android254.core.local.people.ViewerEntity
import ke.kotlinke.android254.core.local.talks.PanelistEntity
import ke.kotlinke.android254.core.local.talks.TalkSubmissionDao
import ke.kotlinke.android254.core.local.talks.TalkSubmissionEntity
import ke.kotlinke.android254.core.local.talks.TalkTopicCrossRef

/**
 * The app's on-device Room database.
 *
 * Built through [buildAndroid254Database] so every platform uses the bundled SQLite driver.
 */
@Database(
    entities = [
        VenueEntity::class,
        EventEntity::class,
        SponsorEntity::class,
        EventSponsorCrossRef::class,
        MemberSummaryEntity::class,
        EventAttendeeCrossRef::class,
        SessionEntity::class,
        SpeakerEntity::class,
        SessionSpeakerCrossRef::class,
        MyRsvpEntity::class,
        MyTicketEntity::class,
        ChapterEventListEntity::class,
        EventRemoteKeyEntity::class,
        RemoteKeyEntity::class,
        ChapterEntity::class,
        TopicEntity::class,
        MyTopicEntity::class,
        TrendingTopicEntity::class,
        MemberEntity::class,
        MemberLinkEntity::class,
        MemberTagEntity::class,
        MemberTalkEntity::class,
        MemberChapterCrossRef::class,
        MemberTopicCrossRef::class,
        ViewerEntity::class,
        JobEntity::class,
        JobTopicCrossRef::class,
        SavedJobEntity::class,
        ConnectionEntity::class,
        ConnectionCodeEntity::class,
        PendingConnectionRequestEntity::class,
        NotificationEntity::class,
        TalkSubmissionEntity::class,
        TalkTopicCrossRef::class,
        PanelistEntity::class,
        MemberActivityEntity::class,
    ],
    version = 8,
    exportSchema = false,
)
@TypeConverters(InstantConverter::class, MemberSummaryTagsConverter::class, SessionContentConverter::class)
@ConstructedBy(Android254DatabaseConstructor::class)
abstract class Android254Database : RoomDatabase() {
    /** The DAO for cached venues. */
    abstract fun venueDao(): VenueDao

    /** The DAO for events with their venue, sponsors and attendees. */
    abstract fun eventDao(): EventDao

    /** The DAO for sessions with their speakers and poll sponsors. */
    abstract fun sessionDao(): SessionDao

    /** The DAO for the signed-in member's RSVPs and tickets. */
    abstract fun myAttendanceDao(): MyAttendanceDao

    /** The DAO for the paging cursors of cursor-paged lists. */
    abstract fun remoteKeyDao(): RemoteKeyDao

    /** The DAO for chapters, topics, the member's followed topics and each chapter's trending topics. */
    abstract fun chapterTopicDao(): ChapterTopicDao

    /** The DAO for member profiles, their relations, and the signed-in viewer. */
    abstract fun memberDao(): MemberDao

    /** The DAO for cached jobs with their topic links, and the signed-in member's saved jobs. */
    abstract fun jobDao(): JobDao

    /** The DAO for the connections list and the signed-in member's connection code. */
    abstract fun connectionDao(): ConnectionDao

    /** The DAO for the signed-in member's cached notifications. */
    abstract fun notificationDao(): NotificationDao

    /** The DAO for the signed-in member's talk submissions, with their topics, panelists and pending writes. */
    abstract fun talkSubmissionDao(): TalkSubmissionDao

    abstract fun memberActivityDao(): MemberActivityDao

    abstract fun pendingConnectionRequestDao(): PendingConnectionRequestDao
}

/**
 * Room's per-platform constructor for [Android254Database].
 *
 * Room's KSP processor generates the platform `actual` implementations, so only this declaration is written by hand.
 */
expect object Android254DatabaseConstructor : RoomDatabaseConstructor<Android254Database> {
    override fun initialize(): Android254Database
}
