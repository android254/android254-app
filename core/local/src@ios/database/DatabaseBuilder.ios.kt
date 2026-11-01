package ke.kotlinke.android254.core.local.database

import androidx.room.Room
import androidx.room.RoomDatabase
import platform.Foundation.NSDocumentDirectory
import platform.Foundation.NSSearchPathForDirectoriesInDomains
import platform.Foundation.NSUserDomainMask

/**
 * Returns the iOS builder for the app database, stored at `android254.db` in the documents directory.
 *
 * Unverified: written without an Xcode build, since Xcode is uninstalled on this machine.
 *
 * @return a builder to pass to [buildAndroid254Database].
 */
fun android254DatabaseBuilder(): RoomDatabase.Builder<Android254Database> {
    val documentsPath =
        NSSearchPathForDirectoriesInDomains(
            NSDocumentDirectory,
            NSUserDomainMask,
            true,
        ).first() as String
    return Room.databaseBuilder<Android254Database>(name = "$documentsPath/android254.db")
}
