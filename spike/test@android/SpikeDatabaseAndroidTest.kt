package ke.kotlinke.android254.spike

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import kotlinx.coroutines.test.runTest
import org.junit.Test
import org.junit.runner.RunWith
import kotlin.test.assertEquals

@RunWith(AndroidJUnit4::class)
class SpikeDatabaseAndroidTest {
    @Test
    fun `inserted row is read back`() =
        runTest {
            val context = ApplicationProvider.getApplicationContext<android.content.Context>()
            val db =
                Room
                    .inMemoryDatabaseBuilder(context, SpikeDatabaseConstructor::initialize)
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
