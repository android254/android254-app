package ke.kotlinke.android254.core.data.notifications

import ke.kotlinke.android254.core.data.support.DirectTransactionRunner
import ke.kotlinke.android254.core.data.support.FakeNotificationsApi
import ke.kotlinke.android254.core.data.support.RobolectricTests
import ke.kotlinke.android254.core.data.support.awaitItems
import ke.kotlinke.android254.core.data.support.inMemoryDatabase
import ke.kotlinke.android254.core.domain.ids.EventId
import ke.kotlinke.android254.core.domain.ids.JobId
import ke.kotlinke.android254.core.domain.ids.MemberId
import ke.kotlinke.android254.core.domain.ids.NotificationId
import ke.kotlinke.android254.core.domain.ids.SessionId
import ke.kotlinke.android254.core.domain.ids.TalkSubmissionId
import ke.kotlinke.android254.core.domain.ids.TopicId
import ke.kotlinke.android254.core.domain.notifications.NotificationTarget
import ke.kotlinke.android254.core.domain.notifications.models.NotificationCategoryDomain
import ke.kotlinke.android254.core.domain.repository.NotificationRepository
import ke.kotlinke.android254.core.domain.result.DomainError
import ke.kotlinke.android254.core.domain.result.DomainResult
import ke.kotlinke.android254.core.local.database.Android254Database
import ke.kotlinke.android254.core.network.common.PageDto
import ke.kotlinke.android254.core.network.notifications.NotificationDto
import ke.kotlinke.android254.core.network.notifications.NotificationTargetDto
import ke.kotlinke.android254.core.network.notifications.NotificationType
import ke.kotlinke.android254.core.network.result.NetworkError
import ke.kotlinke.android254.core.network.result.NetworkResult
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Instant

class OfflineFirstNotificationRepositoryTest : RobolectricTests() {
    private val database: Android254Database = inMemoryDatabase()
    private val notificationsApi = FakeNotificationsApi()
    private val repository: NotificationRepository =
        OfflineFirstNotificationRepository(
            notificationsApi = notificationsApi,
            notificationDao = database.notificationDao(),
            remoteKeyDao = database.remoteKeyDao(),
            transactionRunner = DirectTransactionRunner,
        )

    @AfterTest
    fun tearDown() {
        database.close()
    }

    @Test
    fun everyTargetTypeComesBackFromThePagedList() =
        runTest {
            notificationsApi.getNotificationsReplies.enqueue(
                NetworkResult.Success(
                    PageDto(
                        items =
                            listOf(
                                notificationDto("n1", "2026-11-07T09:00:00Z", NotificationTargetDto.Event("evt_2701")),
                                notificationDto("n2", "2026-11-06T09:00:00Z", NotificationTargetDto.Session("evt_2701", "ses_01")),
                                notificationDto("n3", "2026-11-05T09:00:00Z", NotificationTargetDto.TalkSubmission("tsb_01")),
                                notificationDto("n4", "2026-11-04T09:00:00Z", NotificationTargetDto.Job("job_12")),
                                notificationDto("n5", "2026-11-03T09:00:00Z", NotificationTargetDto.Member("mem_07")),
                                notificationDto("n6", "2026-11-02T09:00:00Z", NotificationTargetDto.Topic("top_compose")),
                                notificationDto("n7", "2026-11-01T09:00:00Z", NotificationTargetDto.None),
                            ),
                        nextCursor = null,
                    ),
                ),
            )

            val targets = repository.observeNotifications().awaitItems(7).map { it.target }

            assertEquals(
                listOf(
                    NotificationTarget.Event(EventId("evt_2701")),
                    NotificationTarget.Session(EventId("evt_2701"), SessionId("ses_01")),
                    NotificationTarget.TalkSubmission(TalkSubmissionId("tsb_01")),
                    NotificationTarget.Job(JobId("job_12")),
                    NotificationTarget.Member(MemberId("mem_07")),
                    NotificationTarget.Topic(TopicId("top_compose")),
                    NotificationTarget.None,
                ),
                targets,
            )
        }

    @Test
    fun pagesComeNewestFirstAcrossTwoPages() =
        runTest {
            notificationsApi.getNotificationsReplies.enqueue(
                NetworkResult.Success(
                    PageDto(
                        items = listOf(notificationDto("n_new", "2026-11-03T09:00:00Z")),
                        nextCursor = "c2",
                    ),
                ),
            )
            notificationsApi.getNotificationsReplies.enqueue(
                NetworkResult.Success(
                    PageDto(
                        items = listOf(notificationDto("n_old", "2026-11-01T09:00:00Z")),
                        nextCursor = null,
                    ),
                ),
            )

            val ids = repository.observeNotifications().awaitItems(2).map { it.id.value }

            assertEquals(listOf("n_new", "n_old"), ids)
        }

    @Test
    fun aCategoryKeepsLoadingUntilItFindsItsNotifications() =
        runTest {
            notificationsApi.getNotificationsReplies.enqueue(
                NetworkResult.Success(
                    PageDto(items = listOf(notificationDto("n_talk", "2026-11-03T09:00:00Z")), nextCursor = "c2"),
                ),
            )
            notificationsApi.getNotificationsReplies.enqueue(
                NetworkResult.Success(
                    PageDto(items = listOf(notificationDto("n_talk_2", "2026-11-02T09:00:00Z")), nextCursor = "c3"),
                ),
            )
            notificationsApi.getNotificationsReplies.enqueue(
                NetworkResult.Success(
                    PageDto(
                        items = listOf(notificationDto("n_event", "2026-11-01T09:00:00Z", type = NotificationType.EVENT_CANCELLED)),
                        nextCursor = null,
                    ),
                ),
            )

            val ids = repository.observeNotifications(NotificationCategoryDomain.Events).awaitItems(1).map { it.id.value }

            assertEquals(listOf("n_event"), ids)
        }

    @Test
    fun marksAndRefreshesSucceedWithTrue() =
        runTest {
            notificationsApi.getNotificationsReplies.enqueue(NetworkResult.Success(PageDto(items = emptyList(), nextCursor = null)))
            notificationsApi.markReadReplies.enqueue(NetworkResult.Success(Unit))
            notificationsApi.markAllReadReplies.enqueue(NetworkResult.Success(Unit))

            val results = listOf(repository.refresh(), repository.markRead(NotificationId("n1")), repository.markAllRead())

            assertEquals(List(3) { DomainResult.Success(true) }, results)
        }

    @Test
    fun theUnreadCountIsTwoThenOneThenZero() =
        runTest {
            notificationsApi.getNotificationsReplies.enqueue(
                NetworkResult.Success(PageDto(items = listOf(notificationDto("n1", "2026-11-02T09:00:00Z"), notificationDto("n2", "2026-11-01T09:00:00Z")), nextCursor = null)),
            )
            notificationsApi.markReadReplies.enqueue(NetworkResult.Success(Unit))
            notificationsApi.markAllReadReplies.enqueue(NetworkResult.Success(Unit))
            repository.refresh()
            val afterRefresh = repository.observeUnreadCount().first()

            repository.markRead(NotificationId("n1"))
            val afterMarkRead = repository.observeUnreadCount().first()

            repository.markAllRead()
            val afterMarkAllRead = repository.observeUnreadCount().first()

            assertEquals(listOf(2, 1, 0), listOf(afterRefresh, afterMarkRead, afterMarkAllRead))
        }

    @Test
    fun aMarkReadThatIsNotFoundLeavesTheCountUnchanged() =
        runTest {
            notificationsApi.getNotificationsReplies.enqueue(
                NetworkResult.Success(PageDto(items = listOf(notificationDto("n1", "2026-11-02T09:00:00Z"), notificationDto("n2", "2026-11-01T09:00:00Z")), nextCursor = null)),
            )
            notificationsApi.markReadReplies.enqueue(NetworkResult.Failure(NetworkError.NotFound))
            repository.refresh()

            val result = repository.markRead(NotificationId("n_missing"))

            assertEquals(DomainResult.Failure(DomainError.NotFound), result)
            assertEquals(2, repository.observeUnreadCount().first())
        }

    @Test
    fun aGuestHasNoUnreadAndRefreshIsUnauthorized() =
        runTest {
            notificationsApi.getNotificationsReplies.enqueue(NetworkResult.Failure(NetworkError.Unauthorized))

            val unread = repository.observeUnreadCount().first()
            val refresh = repository.refresh()

            assertEquals(0, unread)
            assertEquals(DomainResult.Failure(DomainError.Unauthorized), refresh)
        }

    @Test
    fun refreshReplacesTheCachedFirstPage() =
        runTest {
            notificationsApi.getNotificationsReplies.enqueue(
                NetworkResult.Success(
                    PageDto(items = listOf(notificationDto("n1", "2026-11-01T09:00:00Z"), notificationDto("n2", "2026-11-02T09:00:00Z")), nextCursor = null),
                ),
            )
            notificationsApi.getNotificationsReplies.enqueue(
                NetworkResult.Success(PageDto(items = listOf(notificationDto("n3", "2026-11-03T09:00:00Z")), nextCursor = null)),
            )
            repository.refresh()

            repository.refresh()

            assertEquals(1, repository.observeUnreadCount().first())
        }

    private fun notificationDto(
        id: String,
        createdAt: String,
        target: NotificationTargetDto = NotificationTargetDto.None,
        type: NotificationType = NotificationType.TALK_ACCEPTED,
    ) = NotificationDto(
        id = id,
        type = type,
        title = "Title $id",
        body = "Body $id",
        createdAt = Instant.parse(createdAt),
        isRead = false,
        target = target,
    )
}
