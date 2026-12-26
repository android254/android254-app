package ke.kotlinke.android254.core.data.community

import androidx.paging.ExperimentalPagingApi
import androidx.paging.Pager
import androidx.paging.PagingConfig
import androidx.paging.PagingData
import androidx.paging.map
import ke.kotlinke.android254.core.data.error.toDomainError
import ke.kotlinke.android254.core.data.error.toDomainResult
import ke.kotlinke.android254.core.data.paging.CursorRemoteMediator
import ke.kotlinke.android254.core.data.paging.RefreshInvalidatedSources
import ke.kotlinke.android254.core.data.people.MemberGraph
import ke.kotlinke.android254.core.data.read.cacheThenFetch
import ke.kotlinke.android254.core.data.write.WriteStrategy
import ke.kotlinke.android254.core.data.write.toDomainResult
import ke.kotlinke.android254.core.data.write.write
import ke.kotlinke.android254.core.domain.community.Connection
import ke.kotlinke.android254.core.domain.community.ConnectionState
import ke.kotlinke.android254.core.domain.community.Network
import ke.kotlinke.android254.core.domain.community.models.MemberFoundDomain
import ke.kotlinke.android254.core.domain.ids.MemberId
import ke.kotlinke.android254.core.domain.repository.ConnectionRepository
import ke.kotlinke.android254.core.domain.result.DomainError
import ke.kotlinke.android254.core.domain.result.DomainResult
import ke.kotlinke.android254.core.domain.result.map
import ke.kotlinke.android254.core.local.community.ConnectionDao
import ke.kotlinke.android254.core.local.community.ConnectionEntity
import ke.kotlinke.android254.core.local.community.ConnectionWithMember
import ke.kotlinke.android254.core.local.community.PendingConnectionRequestDao
import ke.kotlinke.android254.core.local.database.DatabaseTransactionRunner
import ke.kotlinke.android254.core.local.events.MemberSummaryEntity
import ke.kotlinke.android254.core.local.events.MemberSummaryTag
import ke.kotlinke.android254.core.local.paging.RemoteKeyDao
import ke.kotlinke.android254.core.local.people.ChapterTopicDao
import ke.kotlinke.android254.core.local.people.MemberDao
import ke.kotlinke.android254.core.local.people.MemberEntity
import ke.kotlinke.android254.core.local.people.MemberTagEntity
import ke.kotlinke.android254.core.network.community.ConnectionDto
import ke.kotlinke.android254.core.network.community.ConnectionStateDto
import ke.kotlinke.android254.core.network.community.ConnectionsApi
import ke.kotlinke.android254.core.network.result.NetworkResult
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.channelFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlin.time.Instant
import kotlin.uuid.Uuid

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
 * [connectByCode], [connect] and [removeConnection] are Persistent writes: the cache changes only after the server confirms
 * them. [observeNetwork] reads from the network with no cache.
 * [observeMyCode] is cache-then-fetch over the stored code, and [resetMyCode] stores the new code on success.
 */
class OfflineFirstConnectionRepository(
    private val connectionsApi: ConnectionsApi,
    private val connectionDao: ConnectionDao,
    private val pendingConnectionRequestDao: PendingConnectionRequestDao,
    private val memberDao: MemberDao,
    private val chapterTopicDao: ChapterTopicDao,
    private val remoteKeyDao: RemoteKeyDao,
    private val transactionRunner: DatabaseTransactionRunner,
) : ConnectionRepository {
    @OptIn(ExperimentalPagingApi::class)
    override fun observeConnections(): Flow<PagingData<Connection>> {
        val sources = RefreshInvalidatedSources { connectionDao.pagingSource() }
        return Pager(
            config = PagingConfig(pageSize = CONNECTION_PAGE_SIZE),
            remoteMediator =
                CursorRemoteMediator<ConnectionDto, ConnectionWithMember>(
                    listKey = CONNECTIONS_LIST_KEY,
                    remoteKeyDao = remoteKeyDao,
                    transactionRunner = transactionRunner,
                    fetch = { cursor, limit -> connectionsApi.getConnections(cursor, limit) },
                    storePage = { items, isRefresh -> storeConnectionPage(items, isRefresh) },
                    onStored = sources::invalidate,
                ),
            pagingSourceFactory = sources::newSource,
        ).flow.map { pages -> pages.map { it.toDomain() } }
    }

    override fun observeConnectionState(memberId: MemberId): Flow<DomainResult<ConnectionState>> =
        channelFlow {
            val remote = MutableStateFlow<DomainResult<ConnectionState>?>(null)
            // The fetch waits for the first cache read, so the cached state is emitted before any fetch result.
            val cacheRead = CompletableDeferred<Unit>()
            launch {
                connectionDao.observeConnection(memberId.value).collect { row ->
                    if (row != null) {
                        remote.value = DomainResult.Success(ConnectionState.Connected(row.connectedAt))
                    }
                    cacheRead.complete(Unit)
                }
            }
            launch {
                cacheRead.await()
                fetchConnectionState(memberId.value) { remote.value = it }
            }
            launch {
                var wasQueued = false
                pendingConnectionRequestDao.observeByMember(memberId.value).collect { queued ->
                    if (queued == null && wasQueued) {
                        // The queued request was sent or dropped, so the state fetched before it is stale.
                        remote.value = null
                        fetchConnectionState(memberId.value) { remote.value = it }
                    }
                    wasQueued = queued != null
                }
            }
            combine(remote, pendingConnectionRequestDao.observeByMember(memberId.value)) { state, queued ->
                val connected = state is DomainResult.Success && state.value is ConnectionState.Connected
                if (queued != null && !connected) {
                    DomainResult.Success(ConnectionState.RequestSent(queued.queuedAt))
                } else {
                    state
                }
            }.filterNotNull().collect { send(it) }
        }.distinctUntilChanged()

    override suspend fun lookUpCode(qrPayload: String): DomainResult<MemberFoundDomain> =
        connectionsApi.lookUpCode(qrPayload).toDomainResult { found ->
            val member = found.member
            val chapterIds = member.followedChapterIds + listOfNotNull(member.homeChapterId)
            val chapters = chapterTopicDao.chaptersByIds(chapterIds).associateBy { it.id }
            val topics = chapterTopicDao.topicsByIds(member.topicIds).associateBy { it.id }
            found.toDomain(chapters = chapters, topics = topics)
        }

    /**
     * Sends the connect under the Persistent rules, with one idempotency key for every attempt. On success the member and
     * their summary are stored, and the connection goes to the top of the list.
     */
    override suspend fun connectByCode(qrPayload: String): DomainResult<Connection> {
        val idempotencyKey = Uuid.random().toString()
        return connectWith { connectionsApi.connect(qrPayload, idempotencyKey) }
    }

    /** Emits the network once, read from the backend. Nothing is cached this phase. */
    override fun observeNetwork(): Flow<DomainResult<Network>> = flow { emit(connectionsApi.getNetwork().toDomainResult { it.toDomain() }) }

    private suspend fun connectWith(push: suspend () -> NetworkResult<ConnectionDto>): DomainResult<Connection> =
        write(
            strategy = WriteStrategy.Persistent,
            remotePush = push,
            onSynced = { dto ->
                val graph = dto.toEntities()
                transactionRunner.inTransaction {
                    storeMember(graph.member)
                    memberDao.upsertSummaries(listOf(graph.summary))
                    connectionDao.insertAtTop(graph.connection)
                    pendingConnectionRequestDao.deleteByMember(graph.connection.memberId)
                }
            },
            onNeedsAttention = {},
        ).toDomainResult().map { it.toConnection() }

    /** Removes the connection under the Persistent rules. The cached connection is deleted once the server confirms it. */
    override suspend fun removeConnection(memberId: MemberId): DomainResult<Unit> =
        write(
            strategy = WriteStrategy.Persistent,
            remotePush = { connectionsApi.removeConnection(memberId.value) },
            onSynced = { connectionDao.delete(memberId.value) },
            onNeedsAttention = {},
        ).toDomainResult()

    /** Emits the cached connection code, then the fetched one. */
    override fun observeMyCode(): Flow<DomainResult<String>> =
        cacheThenFetch(
            cached = connectionDao.observeCode().map { it?.qrPayload },
            fetch = { connectionsApi.getMyCode() },
            store = { connectionDao.setCode(it.qrPayload) },
        ).distinctUntilChanged()

    /** Resets the connection code under the Persistent rules, and stores the new code once the server confirms it. */
    override suspend fun resetMyCode(): DomainResult<String> =
        write(
            strategy = WriteStrategy.Persistent,
            remotePush = { connectionsApi.resetMyCode() },
            onSynced = { connectionDao.setCode(it.qrPayload) },
            onNeedsAttention = {},
        ).toDomainResult().map { it.qrPayload }

    /**
     * Fetches the state with [memberId] and stores it. A success is sent as the fresh state. A failure is sent when the
     * error is `Unauthorized`, or when nothing is cached to show instead.
     */
    private suspend fun fetchConnectionState(
        memberId: String,
        emit: (DomainResult<ConnectionState>) -> Unit,
    ) {
        val hadCache = connectionDao.observeConnection(memberId).first() != null
        when (val result = connectionsApi.getConnection(memberId)) {
            is NetworkResult.Success -> {
                emit(DomainResult.Success(storeConnectionState(memberId, result.value)))
            }

            is NetworkResult.Failure -> {
                val error = result.error.toDomainError()
                if (error == DomainError.Unauthorized || !hadCache) {
                    emit(DomainResult.Failure(error))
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
            ConnectionStateDto.NotConnected, is ConnectionStateDto.RequestSent, is ConnectionStateDto.RequestReceived -> {
                connectionDao.delete(memberId)
                state.toDomain()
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
            memberDao.observeMember(memberId).first()?.let { cached ->
                memberDao.upsertSummaries(listOf(cached.member.toSummaryEntity(cached.tags)))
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
        memberDao.upsertMember(graph.member, graph.links, graph.tags, graph.chapterIds, graph.topicIds)
    }

    /** The summary a cached profile gives: the same fields the connection list shows. */
    private fun MemberEntity.toSummaryEntity(tags: List<MemberTagEntity>): MemberSummaryEntity =
        MemberSummaryEntity(
            id = id,
            displayName = displayName,
            githubHandle = githubHandle,
            avatarUrl = avatarUrl,
            tags = tags.map { MemberSummaryTag(tagId = it.tagId, label = it.label) },
        )

    private companion object {
        const val CONNECTION_PAGE_SIZE = 20
        const val CONNECTIONS_LIST_KEY = "connections"
    }
}
