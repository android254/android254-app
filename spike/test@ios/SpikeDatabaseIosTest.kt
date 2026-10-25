package ke.kotlinke.android254.spike

import androidx.room.Room
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

class SpikeDatabaseIosTest {
    @Test
    fun `inserted row is read back`() =
        runTest {
            val db =
                Room
                    .inMemoryDatabaseBuilder(SpikeDatabaseConstructor::initialize)
                    .setDriver(BundledSQLiteDriver())
                    .build()
            try {
                val entity = SpikeEntity(id = 1L, name = "room")
                db.spikeDao().insert(entity)
                assertEquals(listOf(entity), db.spikeDao().getAll())
            } finally {
                db.close()
            }
        }
}
