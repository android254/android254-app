package ke.kotlinke.android254.core.local.support

import androidx.room.Room
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import ke.kotlinke.android254.core.local.database.Android254Database
import kotlinx.coroutines.Dispatchers

/** Unverified: iOS tests are deferred (Xcode uninstalled). */
actual fun inMemoryDatabase(): Android254Database =
    Room
        .inMemoryDatabaseBuilder<Android254Database>()
        .setDriver(BundledSQLiteDriver())
        .setQueryCoroutineContext(Dispatchers.IO)
        .build()
