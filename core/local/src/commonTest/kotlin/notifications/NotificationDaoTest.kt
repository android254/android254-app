package ke.kotlinke.android254.core.local.notifications

import androidx.paging.Pager
import androidx.paging.PagingConfig
import androidx.paging.PagingSource
import androidx.paging.testing.asSnapshot
import ke.kotlinke.android254.core.local.database.Android254Database
import ke.kotlinke.android254.core.local.support.RobolectricTests
import ke.kotlinke.android254.core.local.support.inMemoryDatabase
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Instant

class NotificationDaoTest : RobolectricTests() {
    private val database: Android254Database = inMemoryDatabase()
    private val dao = database.notificationDao()

    private val older = Instant.parse("2026-11-01T09:00:00Z")
    private val newer = Instant.parse("2026-11-02T09:00:00Z")

    @AfterTest
    fun tearDown() {
        database.close()
    }

    @Test
    fun pagingSourceOrdersNewestFirst() =
        runTest {
            dao.replaceFirstPage(listOf(notification("n-old", older), notification("n-new", newer)))

            assertEquals(listOf("n-new", "n-old"), pagedIds())
        }

    @Test
    fun pagingSourceOfTypesKeepsOnlyThoseTypesNewestFirst() =
        runTest {
            dao.replaceFirstPage(
                listOf(
                    notification("n-old", older, type = "MeetupReminder"),
                    notification("n-talk", newer, type = "TalkAccepted"),
                    notification("n-new", newer, type = "EventCancelled"),
                ),
            )

            assertEquals(listOf("n-new", "n-old"), pagedIds { dao.pagingSourceOfTypes(listOf("MeetupReminder", "EventCancelled")) })
        }

    @Test
    fun appendPageKeepsExistingRows() =
        runTest {
            dao.replaceFirstPage(listOf(notification("n-new", newer)))

            dao.appendPage(listOf(notification("n-old", older)))

            assertEquals(listOf("n-new", "n-old"), pagedIds())
        }

    @Test
    fun replaceFirstPageDropsOldRows() =
        runTest {
            dao.replaceFirstPage(listOf(notification("n-old", older)))

            dao.replaceFirstPage(listOf(notification("n-new", newer)))

            assertEquals(listOf("n-new"), pagedIds())
        }

    @Test
    fun unreadCountDropsAfterMarkReadAndIsZeroAfterMarkAllRead() =
        runTest {
            dao.replaceFirstPage(
                listOf(notification("n-old", older), notification("n-new", newer), notification("n-read", newer, isRead = true)),
            )
            assertEquals(2, dao.observeUnreadCount().first())

            dao.markRead("n-new")
            assertEquals(1, dao.observeUnreadCount().first())

            dao.markAllRead()
            assertEquals(0, dao.observeUnreadCount().first())
        }

    @Test
    fun clearMineRemovesEveryNotification() =
        runTest {
            dao.replaceFirstPage(listOf(notification("n-new", newer)))

            dao.clearMine()

            assertEquals(emptyList(), pagedIds())
            assertEquals(0, dao.observeUnreadCount().first())
        }

    private suspend fun pagedIds(source: () -> PagingSource<Int, NotificationEntity> = { dao.pagingSource() }): List<String> =
        Pager(PagingConfig(pageSize = 2, enablePlaceholders = false)) { source() }
            .flow
            .asSnapshot()
            .map { it.id }

    private fun notification(
        id: String,
        createdAt: Instant,
        isRead: Boolean = false,
        type: String = "General",
    ) = NotificationEntity(
        id = id,
        type = type,
        title = "Title $id",
        body = "Body $id",
        createdAt = createdAt,
        isRead = isRead,
        targetType = "None",
        targetId = null,
        targetEventId = null,
    )
}
