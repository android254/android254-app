package ke.kotlinke.android254.core.data.community

import androidx.paging.ExperimentalPagingApi
import androidx.paging.Pager
import androidx.paging.PagingConfig
import androidx.paging.PagingData
import androidx.paging.map
import ke.kotlinke.android254.core.data.error.toDomainError
import ke.kotlinke.android254.core.data.paging.CursorRemoteMediator
import ke.kotlinke.android254.core.data.people.MemberGraph
import ke.kotlinke.android254.core.domain.community.Connection
import ke.kotlinke.android254.core.domain.community.ConnectionState
import ke.kotlinke.android254.core.domain.ids.MemberId
import ke.kotlinke.android254.core.domain.repository.ConnectionRepository
import ke.kotlinke.android254.core.domain.result.DomainError
import ke.kotlinke.android254.core.domain.result.DomainResult
import ke.kotlinke.android254.core.local.community.ConnectionDao
import ke.kotlinke.android254.core.local.community.ConnectionEntity
import ke.kotlinke.android254.core.local.community.ConnectionWithMember
import ke.kotlinke.android254.core.local.database.DatabaseTransactionRunner
import ke.kotlinke.android254.core.local.events.MemberSummaryEntity
import ke.kotlinke.android254.core.local.paging.RemoteKeyDao
import ke.kotlinke.android254.core.local.people.MemberDao
import ke.kotlinke.android254.core.local.people.MemberEntity
import ke.kotlinke.android254.core.network.community.ConnectionDto
import ke.kotlinke.android254.core.network.community.ConnectionStateDto
import ke.kotlinke.android254.core.network.community.ConnectionsApi
import ke.kotlinke.android254.core.network.result.NetworkResult
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.channels.ProducerScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.channelFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlin.time.Instant

/**
 * The offline-first [ConnectionRepository]. The connection list pages through [ConnectionsApi] into the cache that it
 * reads, and the connection state is read from the cache first, then fetched.
 *
 * Each connection's member profile and summary are stored with the connection, so the list shows them and their profile
 * screens open from the cache later.
 *
 * [observeConnectionState] stores what the fetch finds: a connection is added to the top of the list, and a removed one
 * is deleted. It does not use `cacheThenFetch`, because a fetched `NotConnected` deletes the cached row, and the cache
 * then has nothing to emit. The fresh state is sent explicitly, with the same failure rules as `cacheThenFetch`.
 *
 * The writes are not yet implemented: [connectByCode], [removeConnection], [observeMyCode] and [resetMyCode] are
 * `TODO(TASK_19)`.
 */
class OfflineFirstConnectionRepository(
    private val connectionsApi: ConnectionsApi,
    private val connectionDao: ConnectionDao,
    private val memberDao: MemberDao,
    private val remoteKeyDao: RemoteKeyDao,
    private val transactionRunner: DatabaseTransactionRunner,
) : ConnectionRepository {
    @OptIn(ExperimentalPagingApi::class)
    override fun observeConnections(): Flow<PagingData<Connection>> =
        Pager(
            config = PagingConfig(pageSize = CONNECTION_PAGE_SIZE),
            remoteMediator =
                CursorRemoteMediator<ConnectionDto, ConnectionWithMember>(
                    listKey = CONNECTIONS_LIST_KEY,
                    remoteKeyDao = remoteKeyDao,
                    transactionRunner = transactionRunner,
                    fetch = { cursor, limit -> connectionsApi.getConnections(cursor, limit) },
                    storePage = { items, isRefresh -> storeConnectionPage(items, isRefresh) },
                ),
            pagingSourceFactory = { connectionDao.pagingSource() },
        ).flow.map { pages -> pages.map { it.toDomain() } }

    override fun observeConnectionState(memberId: MemberId): Flow<DomainResult<ConnectionState>> =
        channelFlow {
            // The fetch waits for the first cache read, so the cached state is emitted before any fetch result.
            val cacheRead = CompletableDeferred<Unit>()
            launch {
                connectionDao.observeConnection(memberId.value).collect { row ->
                    if (row != null) {
                        send(DomainResult.Success(ConnectionState.Connected(row.connectedAt)))
                    }
                    cacheRead.complete(Unit)
                }
            }
            launch {
                cacheRead.await()
                fetchConnectionState(memberId.value)
            }
        }.distinctUntilChanged()

    override suspend fun connectByCode(qrPayload: String): DomainResult<Connection> = TODO(TASK_19)

    override suspend fun removeConnection(memberId: MemberId): DomainResult<Unit> = TODO(TASK_19)

    override fun observeMyCode(): Flow<DomainResult<String>> = TODO(TASK_19)

    override suspend fun resetMyCode(): DomainResult<String> = TODO(TASK_19)

    /**
     * Fetches the state with [memberId] and stores it. A success is sent as the fresh state. A failure is sent when the
     * error is `Unauthorized`, or when nothing is cached to show instead.
     */
    private suspend fun ProducerScope<DomainResult<ConnectionState>>.fetchConnectionState(memberId: String) {
        val hadCache = connectionDao.observeConnection(memberId).first() != null
        when (val result = connectionsApi.getConnection(memberId)) {
            is NetworkResult.Success -> {
                send(DomainResult.Success(storeConnectionState(memberId, result.value)))
            }

            is NetworkResult.Failure -> {
                val error = result.error.toDomainError()
                if (error == DomainError.Unauthorized || !hadCache) {
                    send(DomainResult.Failure(error))
                }
            }
        }
    }

    /**
     * Stores the fetched state and returns it as domain state. A connected state adds the row, and a not-connected state
     * deletes it.
     */
    private suspend fun storeConnectionState(
        memberId: String,
        state: ConnectionStateDto,
    ): ConnectionState =
        when (state) {
            ConnectionStateDto.NotConnected -> {
                connectionDao.delete(memberId)
                ConnectionState.NotConnected
            }

            is ConnectionStateDto.Connected -> {
                storeNewConnection(memberId, state.since)
                ConnectionState.Connected(state.since)
            }
        }

    /**
     * Adds a connection at the top of the list if it isn't stored yet. The member's summary is stored first, from their
     * cached profile, because the list joins on it. A member who isn't cached stays hidden from the list until the next
     * page load.
     */
    private suspend fun storeNewConnection(
        memberId: String,
        since: Instant,
    ) {
        if (connectionDao.observeConnection(memberId).first() != null) {
            return
        }
        transactionRunner.inTransaction {
            memberDao.observeMember(memberId).first()?.member?.let { member ->
                memberDao.upsertSummaries(listOf(member.toSummaryEntity()))
            }
            connectionDao.insertAtTop(ConnectionEntity(memberId = memberId, connectedAt = since, position = 0))
        }
    }

    /**
     * Stores one page of connections with their members and summaries. A refresh replaces the list; any other page is
     * appended. The mediator runs this inside its own transaction.
     */
    private suspend fun storeConnectionPage(
        items: List<ConnectionDto>,
        isRefresh: Boolean,
    ) {
        val graphs = items.map { it.toEntities() }
        graphs.forEach { storeMember(it.member) }
        memberDao.upsertSummaries(graphs.map { it.summary })
        val rows = graphs.map { it.connection }
        if (isRefresh) {
            connectionDao.replaceFirstPage(rows)
        } else {
            connectionDao.appendPage(rows)
        }
    }

    private suspend fun storeMember(graph: MemberGraph) {
        memberDao.upsertMember(graph.member, graph.links, graph.chapterIds, graph.topicIds)
    }

    /** The summary a cached profile gives: the same fields the connection list shows. */
    private fun MemberEntity.toSummaryEntity(): MemberSummaryEntity =
        MemberSummaryEntity(
            id = id,
            displayName = displayName,
            githubHandle = githubHandle,
            avatarUrl = avatarUrl,
        )

    private companion object {
        const val CONNECTION_PAGE_SIZE = 20
        const val CONNECTIONS_LIST_KEY = "connections"
        const val TASK_19 = "Task 19"
    }
}
