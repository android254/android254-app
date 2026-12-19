package ke.kotlinke.android254.core.testing.fakes

import androidx.paging.PagingData
import ke.kotlinke.android254.core.domain.auth.models.AuthDomain
import ke.kotlinke.android254.core.domain.ids.NotificationId
import ke.kotlinke.android254.core.domain.notifications.Notification
import ke.kotlinke.android254.core.domain.notifications.models.NotificationCategoryDomain
import ke.kotlinke.android254.core.domain.notifications.models.category
import ke.kotlinke.android254.core.domain.repository.NotificationRepository
import ke.kotlinke.android254.core.domain.result.DomainError
import ke.kotlinke.android254.core.domain.result.DomainResult
import ke.kotlinke.android254.core.testing.conditions.FakeConditions
import ke.kotlinke.android254.core.testing.conditions.call
import ke.kotlinke.android254.core.testing.conditions.pager
import ke.kotlinke.android254.core.testing.conditions.read
import ke.kotlinke.android254.core.testing.fixtures.Fixtures
import ke.kotlinke.android254.core.testing.session.FakeSession
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.update

/**
 * An in-memory [NotificationRepository]. Notifications belong to the signed-in member, so a guest sees no unread count,
 * gets `Unauthorized` from every write and refresh, and the paged list fails its first load.
 *
 * @param session the viewer's session, which decides who is signed in.
 * @param notifications the notifications to start with. Defaults to [Fixtures.notifications].
 * @param conditions the conditions the reads and writes honour. Defaults to a fast, healthy, online server.
 */
class FakeNotificationRepository(
    private val session: FakeSession,
    notifications: List<Notification> = Fixtures.notifications,
    private val conditions: FakeConditions = FakeConditions(),
) : NotificationRepository {
    private val list = MutableStateFlow(notifications)

    @OptIn(ExperimentalCoroutinesApi::class)
    override fun observeNotifications(category: NotificationCategoryDomain?): Flow<PagingData<Notification>> =
        combine(session.state, list) { state, all -> state to all }
            .flatMapLatest { (state, all) ->
                conditions.pager(
                    gate = {
                        if (state !is AuthDomain.SignedIn) {
                            DomainError.Unauthorized
                        } else {
                            null
                        }
                    },
                    items = {
                        all
                            .filter { category == null || it.type.category == category }
                            .sortedByDescending { it.createdAt }
                    },
                )
            }

    override fun observeUnreadCount(): Flow<Int> =
        conditions.read(
            whenFailed = { 0 },
            source =
                combine(session.state, list) { state, all ->
                    if (state is AuthDomain.SignedIn) {
                        all.count { !it.isRead }
                    } else {
                        0
                    }
                },
        )

    override suspend fun markRead(id: NotificationId): DomainResult<Boolean> = conditions.call { markReadIfAllowed(id) }

    override suspend fun markAllRead(): DomainResult<Boolean> = conditions.call { markAllReadIfAllowed() }

    override suspend fun refresh(): DomainResult<Boolean> = conditions.call { refreshIfAllowed() }

    private fun markReadIfAllowed(id: NotificationId): DomainResult<Boolean> {
        if (session.signedInMemberId == null) {
            return DomainResult.Failure(DomainError.Unauthorized)
        }
        if (list.value.none { it.id == id }) {
            return DomainResult.Failure(DomainError.NotFound)
        }
        list.update { all ->
            all.map {
                if (it.id == id) {
                    it.copy(isRead = true)
                } else {
                    it
                }
            }
        }
        return DomainResult.Success(true)
    }

    private fun markAllReadIfAllowed(): DomainResult<Boolean> {
        if (session.signedInMemberId == null) {
            return DomainResult.Failure(DomainError.Unauthorized)
        }
        list.update { all -> all.map { it.copy(isRead = true) } }
        return DomainResult.Success(true)
    }

    private fun refreshIfAllowed(): DomainResult<Boolean> {
        if (session.signedInMemberId == null) {
            return DomainResult.Failure(DomainError.Unauthorized)
        }
        return DomainResult.Success(true)
    }
}
