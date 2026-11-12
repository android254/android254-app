package ke.kotlinke.android254.core.local.community

import androidx.paging.Pager
import androidx.paging.PagingConfig
import androidx.paging.testing.asSnapshot
import ke.kotlinke.android254.core.local.database.Android254Database
import ke.kotlinke.android254.core.local.events.MemberSummaryEntity
import ke.kotlinke.android254.core.local.support.RobolectricTests
import ke.kotlinke.android254.core.local.support.inMemoryDatabase
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.time.Instant

class ConnectionDaoTest : RobolectricTests() {
    private val database: Android254Database = inMemoryDatabase()
    private val dao = database.connectionDao()
    private val memberDao = database.memberDao()

    private val connectedAt = Instant.parse("2026-11-01T09:00:00Z")

    @AfterTest
    fun tearDown() {
        database.close()
    }

    @Test
    fun pagingSourceOrdersConnectionsByPosition() =
        runTest {
            cacheSummaries("m1", "m2", "m3")
            dao.replaceFirstPage(listOf(connection("m1"), connection("m2")))
            dao.appendPage(listOf(connection("m3")))

            assertEquals(listOf("m1", "m2", "m3"), pagedMemberIds())
        }

    @Test
    fun pagingSourceJoinsMemberSummaries() =
        runTest {
            cacheSummaries("m1")
            dao.replaceFirstPage(listOf(connection("m1")))

            val row = pagedRows().single()

            assertEquals("m1", row.member.id)
            assertEquals("Member m1", row.member.displayName)
        }

    @Test
    fun insertAtTopComesFirst() =
        runTest {
            cacheSummaries("m1", "m2", "m3")
            dao.replaceFirstPage(listOf(connection("m1"), connection("m2")))

            dao.insertAtTop(connection("m3"))

            assertEquals(listOf("m3", "m1", "m2"), pagedMemberIds())
        }

    @Test
    fun appendPageContinuesAfterTheCurrentMaximum() =
        runTest {
            cacheSummaries("m1", "m2", "m3")
            dao.replaceFirstPage(listOf(connection("m1")))
            dao.insertAtTop(connection("m2"))

            dao.appendPage(listOf(connection("m3")))

            assertEquals(listOf("m2", "m1", "m3"), pagedMemberIds())
        }

    @Test
    fun replaceFirstPageDropsOldConnectionsAndKeepsMemberSummaries() =
        runTest {
            cacheSummaries("m1", "m2")
            dao.replaceFirstPage(listOf(connection("m1")))

            dao.replaceFirstPage(listOf(connection("m2")))

            assertEquals(listOf("m2"), pagedMemberIds())
            assertNotNull(memberDao.summary("m1"))
        }

    @Test
    fun observeConnectionEmitsTheRowOrNull() =
        runTest {
            cacheSummaries("m1")
            dao.replaceFirstPage(listOf(connection("m1")))

            assertEquals("m1", dao.observeConnection("m1").first()?.memberId)
            assertNull(dao.observeConnection("m2").first())
        }

    @Test
    fun deleteRemovesOnlyThatConnection() =
        runTest {
            cacheSummaries("m1", "m2")
            dao.replaceFirstPage(listOf(connection("m1"), connection("m2")))

            dao.delete("m1")

            assertEquals(listOf("m2"), pagedMemberIds())
        }

    @Test
    fun codeIsSetAndObserved() =
        runTest {
            assertNull(dao.observeCode().first())

            dao.setCode("kasha://connect/m1")
            dao.setCode("kasha://connect/m2")

            assertEquals("kasha://connect/m2", dao.observeCode().first()?.qrPayload)
        }

    @Test
    fun clearMineEmptiesConnectionsAndCodeAndKeepsSummaries() =
        runTest {
            cacheSummaries("m1")
            dao.replaceFirstPage(listOf(connection("m1")))
            dao.setCode("kasha://connect/m1")

            dao.clearMine()

            assertEquals(emptyList(), pagedMemberIds())
            assertNull(dao.observeCode().first())
            assertNotNull(memberDao.summary("m1"))
        }

    private suspend fun cacheSummaries(vararg ids: String) {
        memberDao.upsertSummaries(
            ids.map { MemberSummaryEntity(id = it, displayName = "Member $it", githubHandle = it, avatarUrl = null) },
        )
    }

    private suspend fun pagedRows(): List<ConnectionWithMember> =
        Pager(PagingConfig(pageSize = 2, enablePlaceholders = false)) { dao.pagingSource() }
            .flow
            .asSnapshot()

    private suspend fun pagedMemberIds(): List<String> = pagedRows().map { it.connection.memberId }

    private fun connection(memberId: String) = ConnectionEntity(memberId = memberId, connectedAt = connectedAt, position = 0)
}
