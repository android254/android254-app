package ke.kotlinke.android254.core.data.connectionrequests

import ke.kotlinke.android254.core.data.community.toConnection
import ke.kotlinke.android254.core.data.community.toDomain
import ke.kotlinke.android254.core.data.community.toEntities
import ke.kotlinke.android254.core.data.error.toDomainResult
import ke.kotlinke.android254.core.data.people.toEntities
import ke.kotlinke.android254.core.domain.community.Connection
import ke.kotlinke.android254.core.domain.community.ConnectionState
import ke.kotlinke.android254.core.domain.connectionrequests.ConnectionRequestRepository
import ke.kotlinke.android254.core.domain.connectionrequests.models.ConnectionRequestDomain
import ke.kotlinke.android254.core.domain.connectionrequests.models.ConnectionRequestsDomain
import ke.kotlinke.android254.core.domain.ids.MemberId
import ke.kotlinke.android254.core.domain.result.DomainResult
import ke.kotlinke.android254.core.domain.result.map
import ke.kotlinke.android254.core.domain.result.onSuccess
import ke.kotlinke.android254.core.local.community.ConnectionDao
import ke.kotlinke.android254.core.local.database.DatabaseTransactionRunner
import ke.kotlinke.android254.core.local.people.MemberDao
import ke.kotlinke.android254.core.network.connectionrequests.AnswerConnectionRequest
import ke.kotlinke.android254.core.network.connectionrequests.GetConnectionRequests
import ke.kotlinke.android254.core.network.connectionrequests.SendConnectionRequest
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlin.uuid.Uuid

internal class ConnectionRequestRepositoryImpl(
    private val getConnectionRequests: GetConnectionRequests,
    private val sendConnectionRequest: SendConnectionRequest,
    private val answerConnectionRequest: AnswerConnectionRequest,
    private val connectionDao: ConnectionDao,
    private val memberDao: MemberDao,
    private val transactionRunner: DatabaseTransactionRunner,
) : ConnectionRequestRepository {
    private val requests = MutableStateFlow<ConnectionRequestsDomain?>(null)
    private val ignored = MutableStateFlow<Map<MemberId, ConnectionRequestDomain>>(emptyMap())
    private val storeLock = Mutex()
    private var generation = 0

    override fun observeRequests(): Flow<DomainResult<ConnectionRequestsDomain>> =
        flow {
            while (requests.value == null) {
                val fetched = fetch()
                if (fetched is DomainResult.Failure) {
                    emit(fetched)
                    return@flow
                }
            }
            emitAll(requests.filterNotNull().map { DomainResult.Success(it) })
        }

    override suspend fun refresh(): DomainResult<Boolean> = fetch().map { true }

    override suspend fun send(
        memberId: MemberId,
        note: String?,
    ): DomainResult<ConnectionState> {
        val idempotencyKey = Uuid.random().toString()
        return sendConnectionRequest(memberId.value, note, idempotencyKey)
            .toDomainResult { it.toDomain() }
            .onSuccess { state ->
                when (state) {
                    is ConnectionState.RequestSent -> requests.update { it?.copy(sentCount = it.sentCount + 1) }
                    is ConnectionState.Connected -> removeReceived(memberId)
                    else -> Unit
                }
            }
    }

    override suspend fun withdraw(memberId: MemberId): DomainResult<Boolean> =
        answerConnectionRequest
            .withdraw(memberId.value)
            .toDomainResult { true }
            .onSuccess { requests.update { it?.copy(sentCount = (it.sentCount - 1).coerceAtLeast(0)) } }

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
                requests.value?.received?.firstOrNull { it.member.id == memberId }?.let { request ->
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
                requests.update { current ->
                    current?.copy(received = (current.received + request).sortedByDescending { it.sentAt })
                }
            }
        }
        return result
    }

    internal suspend fun dropRequestsWith(memberId: MemberId) {
        ignored.update { it - memberId }
        removeReceived(memberId)
        if (requests.value != null) {
            fetch()
        }
    }

    internal suspend fun clearHeldRequests() {
        storeLock.withLock {
            generation++
            requests.value = null
            ignored.value = emptyMap()
        }
    }

    private suspend fun fetch(): DomainResult<ConnectionRequestsDomain> {
        val started = storeLock.withLock { generation }
        val result = getConnectionRequests().toDomainResult { it.toDomain() }
        if (result is DomainResult.Success) {
            storeLock.withLock {
                if (generation == started) {
                    requests.value = result.value
                    ignored.value = emptyMap()
                }
            }
        }
        return result
    }

    private fun removeReceived(memberId: MemberId) {
        requests.update { current -> current?.copy(received = current.received.filterNot { it.member.id == memberId }) }
    }
}
