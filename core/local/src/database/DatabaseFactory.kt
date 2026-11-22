package ke.kotlinke.android254.core.local.database

import androidx.room.RoomDatabase
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO

/**
 * Finishes a platform builder with the bundled SQLite driver and IO query dispatching, then builds the database. A
 * version change drops and recreates every table, because the database is only a cache.
 *
 * @param builder the platform builder, such as the one from `android254DatabaseBuilder`.
 * @return the built database.
 */
fun buildAndroid254Database(builder: RoomDatabase.Builder<Android254Database>): Android254Database =
    builder
        .setDriver(BundledSQLiteDriver())
        .setQueryCoroutineContext(Dispatchers.IO)
        .fallbackToDestructiveMigration(dropAllTables = true)
        .build()
