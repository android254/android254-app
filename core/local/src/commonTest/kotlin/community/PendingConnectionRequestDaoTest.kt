package ke.kotlinke.android254.core.local.community

import ke.kotlinke.android254.core.local.database.Android254Database
import ke.kotlinke.android254.core.local.support.RobolectricTests
import ke.kotlinke.android254.core.local.support.inMemoryDatabase
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.time.Instant

class PendingConnectionRequestDaoTest : RobolectricTests() {
    private val database: Android254Database = inMemoryDatabase()
    private val dao = database.pendingConnectionRequestDao()

    private val firstQueuedAt = Instant.parse("2026-12-20T10:00:00Z")
    private val secondQueuedAt = Instant.parse("2026-12-21T10:00:00Z")

    @AfterTest
    fun tearDown() {
        database.close()
    }

    @Test
    fun getAllReturnsRequestsOldestFirst() =
        runTest {
            dao.insert(request("member-b", queuedAt = secondQueuedAt))
            dao.insert(request("member-a", queuedAt = firstQueuedAt))

            assertEquals(listOf("member-a", "member-b"), dao.getAll().map { it.memberId })
        }

    @Test
    fun insertKeepsTheNoteAndKeyOfTheStoredRow() =
        runTest {
            dao.insert(request("member-a", note = "Hi", key = "key-1"))

            assertEquals(request("member-a", note = "Hi", key = "key-1"), dao.getAll().single())
        }

    @Test
    fun insertForTheSameMemberReplacesTheRow() =
        runTest {
            dao.insert(request("member-a", note = "First", key = "key-1"))
            dao.insert(request("member-a", note = null, key = "key-2"))

            assertEquals(listOf(request("member-a", note = null, key = "key-2")), dao.getAll())
        }

    @Test
    fun deleteByMemberRemovesOnlyThatMember() =
        runTest {
            dao.insert(request("member-a", queuedAt = firstQueuedAt))
            dao.insert(request("member-b", queuedAt = secondQueuedAt))

            dao.deleteByMember("member-a")

            assertEquals(listOf("member-b"), dao.getAll().map { it.memberId })
        }

    @Test
    fun deleteAllRemovesEveryRequest() =
        runTest {
            dao.insert(request("member-a"))
            dao.insert(request("member-b"))

            dao.deleteAll()

            assertEquals(emptyList(), dao.getAll())
        }

    @Test
    fun observeAllEmitsCurrentRequestsOldestFirst() =
        runTest {
            dao.insert(request("member-b", queuedAt = secondQueuedAt))
            dao.insert(request("member-a", queuedAt = firstQueuedAt))

            assertEquals(listOf("member-a", "member-b"), dao.observeAll().first().map { it.memberId })
        }

    @Test
    fun observeByMemberEmitsTheRowThenNullAfterDelete() =
        runTest {
            dao.insert(request("member-a", note = "Hi"))
            assertEquals(request("member-a", note = "Hi"), dao.observeByMember("member-a").first())

            dao.deleteByMember("member-a")

            assertNull(dao.observeByMember("member-a").first())
        }

    @Test
    fun observeByMemberIsNullForAMemberWithNoRequest() =
        runTest {
            dao.insert(request("member-b"))

            assertNull(dao.observeByMember("member-a").first())
        }

    private fun request(
        memberId: String,
        note: String? = null,
        key: String = "key-$memberId",
        queuedAt: Instant = firstQueuedAt,
    ) = PendingConnectionRequestEntity(
        memberId = memberId,
        note = note,
        idempotencyKey = key,
        queuedAt = queuedAt,
    )
}
