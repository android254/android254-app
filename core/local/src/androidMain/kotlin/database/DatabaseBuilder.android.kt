package ke.kotlinke.android254.core.local.database

import android.content.Context
import androidx.room.Room
import androidx.room.RoomDatabase

/**
 * Returns the Android builder for the app database, stored at the app's `android254.db` database path.
 *
 * @param context the application context used to resolve the database path.
 * @return a builder to pass to [buildAndroid254Database].
 */
fun android254DatabaseBuilder(context: Context): RoomDatabase.Builder<Android254Database> =
    Room.databaseBuilder<Android254Database>(
        context = context,
        name = context.getDatabasePath("android254.db").absolutePath,
    )
