package ke.kotlinke.android254.core.testing.fakes

import androidx.paging.Pager
import androidx.paging.PagingConfig
import androidx.paging.PagingData
import androidx.paging.PagingSource
import androidx.paging.PagingState
import ke.kotlinke.android254.core.domain.ids.NotificationId
import ke.kotlinke.android254.core.domain.notifications.Notification
import ke.kotlinke.android254.core.domain.repository.AuthState
import ke.kotlinke.android254.core.domain.repository.NotificationRepository
import ke.kotlinke.android254.core.domain.result.DomainError
import ke.kotlinke.android254.core.domain.result.DomainException
import ke.kotlinke.android254.core.domain.result.DomainResult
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
 */
class FakeNotificationRepository(
    private val session: FakeSession,
    notifications: List<Notification> = Fixtures.notifications,
) : NotificationRepository {
    private val list = MutableStateFlow(notifications)

    @OptIn(ExperimentalCoroutinesApi::class)
    override fun observeNotifications(): Flow<PagingData<Notification>> =
        combine(session.state, list) { state, all -> state to all }
            .flatMapLatest { (state, all) ->
                Pager(
                    config = PagingConfig(pageSize = PAGE_SIZE),
                    pagingSourceFactory = {
                        NotificationPagingSource(
                            matches = all.sortedByDescending { it.createdAt },
                            signedIn = state is AuthState.SignedIn,
                        )
                    },
                ).flow
            }

    override fun observeUnreadCount(): Flow<Int> =
        combine(session.state, list) { state, all ->
            if (state is AuthState.SignedIn) {
                all.count { !it.isRead }
            } else {
                0
            }
        }

    override suspend fun markRead(id: NotificationId): DomainResult<Unit> {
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
        return DomainResult.Success(Unit)
    }

    override suspend fun markAllRead(): DomainResult<Unit> {
        if (session.signedInMemberId == null) {
            return DomainResult.Failure(DomainError.Unauthorized)
        }
        list.update { all -> all.map { it.copy(isRead = true) } }
        return DomainResult.Success(Unit)
    }

    override suspend fun refresh(): DomainResult<Unit> {
        if (session.signedInMemberId == null) {
            return DomainResult.Failure(DomainError.Unauthorized)
        }
        return DomainResult.Success(Unit)
    }

    private companion object {
        const val PAGE_SIZE = 50
    }
}

/**
 * Serves the notifications in a single page. A viewer who isn't signed in gets a load error holding `Unauthorized`
 * instead of the notifications.
 */
private class NotificationPagingSource(
    private val matches: List<Notification>,
    private val signedIn: Boolean,
) : PagingSource<Int, Notification>() {
    override fun getRefreshKey(state: PagingState<Int, Notification>): Int? = null

    override suspend fun load(params: LoadParams<Int>): LoadResult<Int, Notification> {
        if (!signedIn) {
            return LoadResult.Error(DomainException(DomainError.Unauthorized))
        }
        return LoadResult.Page(data = matches, prevKey = null, nextKey = null)
    }
}
