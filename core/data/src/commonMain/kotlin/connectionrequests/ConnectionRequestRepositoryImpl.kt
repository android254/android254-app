package ke.kotlinke.android254.core.data.connectionrequests

import ke.kotlinke.android254.core.data.community.toConnection
import ke.kotlinke.android254.core.data.community.toDomain
import ke.kotlinke.android254.core.data.community.toEntities
import ke.kotlinke.android254.core.data.error.toDomainResult
import ke.kotlinke.android254.core.data.people.toEntities
import ke.kotlinke.android254.core.data.sync.Resendable
import ke.kotlinke.android254.core.data.write.RetryPolicy
import ke.kotlinke.android254.core.data.write.WriteResult
import ke.kotlinke.android254.core.data.write.WriteStrategy
import ke.kotlinke.android254.core.data.write.resendWrite
import ke.kotlinke.android254.core.data.write.write
import ke.kotlinke.android254.core.domain.community.Connection
import ke.kotlinke.android254.core.domain.community.ConnectionState
import ke.kotlinke.android254.core.domain.connectionrequests.ConnectionRequestRepository
import ke.kotlinke.android254.core.domain.connectionrequests.models.ConnectionRequestDomain
import ke.kotlinke.android254.core.domain.connectionrequests.models.ConnectionRequestsDomain
import ke.kotlinke.android254.core.domain.ids.MemberId
import ke.kotlinke.android254.core.domain.result.DomainError
import ke.kotlinke.android254.core.domain.result.DomainResult
import ke.kotlinke.android254.core.domain.result.map
import ke.kotlinke.android254.core.domain.result.onSuccess
import ke.kotlinke.android254.core.local.community.ConnectionDao
import ke.kotlinke.android254.core.local.community.PendingConnectionRequestDao
import ke.kotlinke.android254.core.local.community.PendingConnectionRequestEntity
import ke.kotlinke.android254.core.local.database.DatabaseTransactionRunner
import ke.kotlinke.android254.core.local.people.MemberDao
import ke.kotlinke.android254.core.network.auth.TokenStore
import ke.kotlinke.android254.core.network.community.ConnectionStateDto
import ke.kotlinke.android254.core.network.connectionrequests.AnswerConnectionRequest
import ke.kotlinke.android254.core.network.connectionrequests.GetConnectionRequests
import ke.kotlinke.android254.core.network.connectionrequests.SendConnectionRequest
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlin.time.Clock
import kotlin.uuid.Uuid

internal class ConnectionRequestRepositoryImpl(
    private val getConnectionRequests: GetConnectionRequests,
    private val sendConnectionRequest: SendConnectionRequest,
    private val answerConnectionRequest: AnswerConnectionRequest,
    private val connectionDao: ConnectionDao,
    private val memberDao: MemberDao,
    private val transactionRunner: DatabaseTransactionRunner,
    private val pendingConnectionRequestDao: PendingConnectionRequestDao,
    private val tokenStore: TokenStore,
) : ConnectionRequestRepository,
    Resendable {
    private val held = MutableStateFlow<HeldRequests?>(null)
    private val ignored = MutableStateFlow<Map<MemberId, ConnectionRequestDomain>>(emptyMap())
    private val storeLock = Mutex()
    private var generation = 0

    override fun observeRequests(): Flow<DomainResult<ConnectionRequestsDomain>> =
        flow {
            while (held.value == null) {
                val fetched = fetch()
                if (fetched is DomainResult.Failure) {
                    emit(fetched)
                    return@flow
                }
            }
            emitAll(
                combine(held.filterNotNull(), pendingConnectionRequestDao.observeAll()) { current, queued ->
                    DomainResult.Success(current.data.copy(sentCount = current.data.sentCount + queued.count { it.memberId !in current.confirmed }))
                },
            )
        }

    override suspend fun refresh(): DomainResult<Boolean> = fetch().map { true }

    override suspend fun send(
        memberId: MemberId,
        note: String?,
    ): DomainResult<ConnectionState> {
        tokenStore.awaitLoaded()
        if (tokenStore.tokens.value?.takeUnless { it.isAnonymous } == null) {
            return DomainResult.Failure(DomainError.Unauthorized)
        }
        val idempotencyKey = Uuid.random().toString()
        val queuedAt = Clock.System.now()
        val result =
            write(
                strategy = WriteStrategy.OfflineFirst,
                localWrite = {
                    held.update { it?.copy(confirmed = it.confirmed - memberId.value) }
                    pendingConnectionRequestDao.insert(PendingConnectionRequestEntity(memberId.value, note, idempotencyKey, queuedAt))
                },
                remotePush = { sendConnectionRequest(memberId.value, note, idempotencyKey) },
                onSynced = { state -> applySent(memberId, state) },
                onNeedsAttention = { pendingConnectionRequestDao.deleteByMember(memberId.value) },
                policy = RetryPolicy(maxAttempts = 1),
            )
        return when (result) {
            is WriteResult.Synced -> DomainResult.Success(result.value.toDomain())
            WriteResult.Pending -> DomainResult.Success(ConnectionState.RequestSent(sentAt = queuedAt))
            is WriteResult.NeedsAttention -> DomainResult.Failure(result.error)
        }
    }

    override suspend fun resendUnsynced() {
        for (row in pendingConnectionRequestDao.getAll()) {
            resendWrite(
                remotePush = { sendConnectionRequest(row.memberId, row.note, row.idempotencyKey) },
                onSynced = { state -> applySent(MemberId(row.memberId), state) },
                onNeedsAttention = { pendingConnectionRequestDao.deleteByMember(row.memberId) },
            )
        }
    }

    override suspend fun withdraw(memberId: MemberId): DomainResult<Boolean> {
        if (pendingConnectionRequestDao.getAll().any { it.memberId == memberId.value }) {
            pendingConnectionRequestDao.deleteByMember(memberId.value)
            return DomainResult.Success(true)
        }
        return answerConnectionRequest
            .withdraw(memberId.value)
            .toDomainResult { true }
            .onSuccess { updateData { it.copy(sentCount = (it.sentCount - 1).coerceAtLeast(0)) } }
    }

    override suspend fun accept(memberId: MemberId): DomainResult<Connection> =
        answerConnectionRequest.accept(memberId.value).toDomainResult { dto ->
            val graph = dto.toEntities()
            transactionRunner.inTransaction {
                memberDao.upsertMember(graph.member.member, graph.member.links, graph.member.tags, graph.member.chapterIds, graph.member.topicIds)
                memberDao.upsertSummaries(listOf(graph.summary))
                connectionDao.insertAtTop(graph.connection)
            }
            removeReceived(memberId)
            dto.toConnection()
        }

    override suspend fun ignore(memberId: MemberId): DomainResult<Boolean> =
        answerConnectionRequest
            .ignore(memberId.value)
            .toDomainResult { true }
            .onSuccess {
                held.value?.data?.received?.firstOrNull { it.member.id == memberId }?.let { request ->
                    ignored.update { it + (memberId to request) }
                }
                removeReceived(memberId)
            }

    override suspend fun restore(memberId: MemberId): DomainResult<Boolean> {
        val result = answerConnectionRequest.restore(memberId.value).toDomainResult { true }
        if (result is DomainResult.Success) {
            val request = ignored.value[memberId]
            if (request == null) {
                fetch()
            } else {
                ignored.update { it - memberId }
                updateData { current -> current.copy(received = (current.received + request).sortedByDescending { it.sentAt }) }
            }
        }
        return result
    }

    internal suspend fun dropRequestsWith(memberId: MemberId) {
        pendingConnectionRequestDao.deleteByMember(memberId.value)
        ignored.update { it - memberId }
        removeReceived(memberId)
        if (held.value != null) {
            fetch()
        }
    }

    internal suspend fun clearHeldRequests() {
        pendingConnectionRequestDao.deleteAll()
        storeLock.withLock {
            generation++
            held.value = null
            ignored.value = emptyMap()
        }
    }

    private suspend fun fetch(): DomainResult<ConnectionRequestsDomain> {
        val started = storeLock.withLock { generation }
        val result = getConnectionRequests().toDomainResult { it.toDomain() }
        if (result is DomainResult.Success) {
            storeLock.withLock {
                if (generation == started) {
                    held.value = HeldRequests(result.value)
                    ignored.value = emptyMap()
                }
            }
        }
        return result
    }

    private fun removeReceived(memberId: MemberId) {
        updateData { current -> current.copy(received = current.received.filterNot { it.member.id == memberId }) }
    }

    private fun updateData(transform: (ConnectionRequestsDomain) -> ConnectionRequestsDomain) {
        held.update { it?.copy(data = transform(it.data)) }
    }

    private suspend fun applySent(
        memberId: MemberId,
        state: ConnectionStateDto,
    ) {
        val stillQueued = pendingConnectionRequestDao.getAll().any { it.memberId == memberId.value }
        when (state.toDomain()) {
            is ConnectionState.RequestSent -> {
                if (stillQueued) {
                    held.update { it?.copy(data = it.data.copy(sentCount = it.data.sentCount + 1), confirmed = it.confirmed + memberId.value) }
                } else {
                    answerConnectionRequest.withdraw(memberId.value)
                }
            }

            is ConnectionState.Connected -> {
                removeReceived(memberId)
            }

            else -> {}
        }
        pendingConnectionRequestDao.deleteByMember(memberId.value)
    }
}

private data class HeldRequests(
    val data: ConnectionRequestsDomain,
    val confirmed: Set<String> = emptySet(),
)
