package ke.kotlinke.android254.core.local.support

import androidx.room.Room
import androidx.sqlite.driver.AndroidSQLiteDriver
import androidx.test.core.app.ApplicationProvider
import ke.kotlinke.android254.core.local.database.Android254Database
import kotlinx.coroutines.Dispatchers

/** Uses the framework SQLite driver so Robolectric can run it on the host JVM. */
actual fun inMemoryDatabase(): Android254Database =
    Room
        .inMemoryDatabaseBuilder<Android254Database>(ApplicationProvider.getApplicationContext())
        .setDriver(AndroidSQLiteDriver())
        .setQueryCoroutineContext(Dispatchers.IO)
        .build()
