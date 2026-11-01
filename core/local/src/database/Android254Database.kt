package ke.kotlinke.android254.core.local.database

import androidx.room.ConstructedBy
import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.RoomDatabaseConstructor
import androidx.room.TypeConverters
import ke.kotlinke.android254.core.local.events.EventAttendeeCrossRef
import ke.kotlinke.android254.core.local.events.EventDao
import ke.kotlinke.android254.core.local.events.EventEntity
import ke.kotlinke.android254.core.local.events.EventSponsorCrossRef
import ke.kotlinke.android254.core.local.events.MemberSummaryEntity
import ke.kotlinke.android254.core.local.events.SponsorEntity
import ke.kotlinke.android254.core.local.events.VenueDao
import ke.kotlinke.android254.core.local.events.VenueEntity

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
    ],
    version = 1,
    exportSchema = false,
)
@TypeConverters(InstantConverter::class)
@ConstructedBy(Android254DatabaseConstructor::class)
abstract class Android254Database : RoomDatabase() {
    /** The DAO for cached venues. */
    abstract fun venueDao(): VenueDao

    /** The DAO for events with their venue, sponsors and attendees. */
    abstract fun eventDao(): EventDao
}

/**
 * Room's per-platform constructor for [Android254Database].
 *
 * Room's KSP processor generates the platform `actual` implementations, so only this declaration is written by hand.
 */
expect object Android254DatabaseConstructor : RoomDatabaseConstructor<Android254Database> {
    override fun initialize(): Android254Database
}
