package ke.kotlinke.android254.core.local.paging

import ke.kotlinke.android254.core.local.database.Android254Database
import ke.kotlinke.android254.core.local.support.RobolectricTests
import ke.kotlinke.android254.core.local.support.inMemoryDatabase
import kotlinx.coroutines.test.runTest
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class RemoteKeyDaoTest : RobolectricTests() {
    private val database: Android254Database = inMemoryDatabase()
    private val dao = database.remoteKeyDao()

    @AfterTest
    fun tearDown() {
        database.close()
    }

    @Test
    fun upsertedKeyReadsBack() =
        runTest {
            val key = RemoteKeyEntity(listKey = "connections", nextCursor = "cursor-1")

            dao.upsert(key)

            assertEquals(key, dao.remoteKey("connections"))
        }

    @Test
    fun unknownListKeyReturnsNull() =
        runTest {
            assertNull(dao.remoteKey("missing"))
        }

    @Test
    fun secondUpsertReplacesCursor() =
        runTest {
            dao.upsert(RemoteKeyEntity(listKey = "notifications", nextCursor = "cursor-1"))

            dao.upsert(RemoteKeyEntity(listKey = "notifications", nextCursor = "cursor-2"))

            assertEquals("cursor-2", dao.remoteKey("notifications")?.nextCursor)
        }

    @Test
    fun deleteLeavesNullAndKeepsOtherLists() =
        runTest {
            dao.upsert(RemoteKeyEntity(listKey = "connections", nextCursor = "cursor-1"))
            dao.upsert(RemoteKeyEntity(listKey = "talk_submissions", nextCursor = "cursor-9"))

            dao.delete("connections")

            assertNull(dao.remoteKey("connections"))
            assertEquals("cursor-9", dao.remoteKey("talk_submissions")?.nextCursor)
        }
}
