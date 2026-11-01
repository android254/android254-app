package ke.kotlinke.android254.core.local.database

import androidx.room.TypeConverter
import kotlin.time.Instant

/**
 * Stores [Instant] columns as epoch milliseconds.
 *
 * Millisecond precision is the storage contract: sub-millisecond parts of an [Instant] are dropped on write.
 * Register it on a database with `@TypeConverters(InstantConverter::class)`.
 */
class InstantConverter {
    /** Converts an [Instant] to epoch milliseconds, or `null` for `null`. */
    @TypeConverter
    fun fromInstant(value: Instant?): Long? = value?.toEpochMilliseconds()

    /** Converts epoch milliseconds back to an [Instant], or `null` for `null`. */
    @TypeConverter
    fun toInstant(value: Long?): Instant? = value?.let { Instant.fromEpochMilliseconds(it) }
}
