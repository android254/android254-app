package ke.kotlinke.android254.core.testing.fakes

import ke.kotlinke.android254.core.domain.auth.models.AuthDomain
import ke.kotlinke.android254.core.domain.community.Connection
import ke.kotlinke.android254.core.domain.community.ConnectionState
import ke.kotlinke.android254.core.domain.connectionrequests.ConnectionRequestRepository
import ke.kotlinke.android254.core.domain.connectionrequests.models.ConnectionRequestDomain
import ke.kotlinke.android254.core.domain.connectionrequests.models.ConnectionRequestsDomain
import ke.kotlinke.android254.core.domain.ids.MemberId
import ke.kotlinke.android254.core.domain.people.Member
import ke.kotlinke.android254.core.domain.people.summary
import ke.kotlinke.android254.core.domain.result.DomainError
import ke.kotlinke.android254.core.domain.result.DomainResult
import ke.kotlinke.android254.core.testing.conditions.FakeConditions
import ke.kotlinke.android254.core.testing.conditions.call
import ke.kotlinke.android254.core.testing.conditions.read
import ke.kotlinke.android254.core.testing.fixtures.Fixtures
import ke.kotlinke.android254.core.testing.session.FakeSession
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.update
import kotlin.time.Instant

class FakeConnectionRequestRepository(
    private val session: FakeSession,
    private val members: List<Member> = Fixtures.members,
    requests: ConnectionRequestsDomain = ConnectionRequestsDomain(received = emptyList(), sentCount = 0),
    private val conditions: FakeConditions = FakeConditions(),
    private val sentRequestIds: FakeSentRequests = FakeSentRequests(),
) : ConnectionRequestRepository {
    private val current = MutableStateFlow(requests)
    private val ignored = MutableStateFlow<List<ConnectionRequestDomain>>(emptyList())
    private val sentRequests = mutableListOf<Pair<MemberId, String?>>()
    private val withdrawnIds = mutableListOf<MemberId>()
    private val queuedIds = mutableSetOf<MemberId>()

    val sent: List<Pair<MemberId, String?>> get() = sentRequests.toList()

    override fun observeRequests(): Flow<DomainResult<ConnectionRequestsDomain>> =
        conditions.read(
            whenFailed = { DomainResult.Failure(it) },
            source =
                combine(session.state, current) { state, requests ->
                    if (state is AuthDomain.SignedIn) {
                        DomainResult.Success(requests)
                    } else {
                        DomainResult.Failure(DomainError.Unauthorized)
                    }
                },
        )

    override suspend fun refresh(): DomainResult<Boolean> =
        conditions.call {
            if (session.signedInMemberId == null) {
                DomainResult.Failure(DomainError.Unauthorized)
            } else {
                DomainResult.Success(true)
            }
        }

    override suspend fun send(
        memberId: MemberId,
        note: String?,
    ): DomainResult<ConnectionState> =
        if (conditions.state.value.offline) {
            sendIfAllowed(memberId, note, queued = true)
        } else {
            conditions.call { sendIfAllowed(memberId, note, queued = false) }
        }

    override suspend fun withdraw(memberId: MemberId): DomainResult<Boolean> =
        if (conditions.state.value.offline && memberId in queuedIds && memberId !in withdrawnIds) {
            withdrawIfAllowed(memberId)
        } else {
            conditions.call { withdrawIfAllowed(memberId) }
        }

    private fun withdrawIfAllowed(memberId: MemberId): DomainResult<Boolean> =
        when {
            session.signedInMemberId == null -> {
                DomainResult.Failure(DomainError.Unauthorized)
            }

            sentRequests.none { it.first == memberId } || memberId in withdrawnIds -> {
                DomainResult.Failure(DomainError.NotFound)
            }

            else -> {
                withdrawnIds += memberId
                queuedIds -= memberId
                sentRequestIds.remove(memberId)
                current.update { it.copy(sentCount = (it.sentCount - 1).coerceAtLeast(0)) }
                DomainResult.Success(true)
            }
        }

    override suspend fun accept(memberId: MemberId): DomainResult<Connection> =
        conditions.call {
            if (session.signedInMemberId == null) {
                return@call DomainResult.Failure(DomainError.Unauthorized)
            }
            val request =
                current.value.received.firstOrNull { it.member.id == memberId }
                    ?: ignored.value.firstOrNull { it.member.id == memberId }
                    ?: return@call DomainResult.Failure(DomainError.NotFound)
            removeRequest(memberId)
            DomainResult.Success(Connection(member = request.member.summary(), connectedAt = ANSWERED_AT))
        }

    override suspend fun ignore(memberId: MemberId): DomainResult<Boolean> =
        conditions.call {
            if (session.signedInMemberId == null) {
                return@call DomainResult.Failure(DomainError.Unauthorized)
            }
            val request =
                current.value.received.firstOrNull { it.member.id == memberId }
                    ?: return@call DomainResult.Failure(DomainError.NotFound)
            ignored.update { it + request }
            current.update { state -> state.copy(received = state.received.filterNot { it.member.id == memberId }) }
            DomainResult.Success(true)
        }

    override suspend fun restore(memberId: MemberId): DomainResult<Boolean> =
        conditions.call {
            if (session.signedInMemberId == null) {
                return@call DomainResult.Failure(DomainError.Unauthorized)
            }
            val request =
                ignored.value.firstOrNull { it.member.id == memberId }
                    ?: return@call DomainResult.Failure(DomainError.NotFound)
            ignored.update { list -> list.filterNot { it.member.id == memberId } }
            current.update { state -> state.copy(received = (state.received + request).sortedByDescending { it.sentAt }) }
            DomainResult.Success(true)
        }

    private fun sendIfAllowed(
        memberId: MemberId,
        note: String?,
        queued: Boolean,
    ): DomainResult<ConnectionState> {
        val viewerId = session.signedInMemberId ?: return DomainResult.Failure(DomainError.Unauthorized)
        if (memberId == viewerId) {
            return DomainResult.Failure(DomainError.Validation(field = "memberId", reason = "You cannot connect with yourself"))
        }
        if (note != null && note.length > MAX_NOTE_LENGTH) {
            return DomainResult.Failure(DomainError.Validation(field = "note", reason = "The note is too long"))
        }
        if (members.none { it.id == memberId }) {
            return DomainResult.Failure(DomainError.NotFound)
        }
        if (sentRequests.any { it.first == memberId } && memberId !in withdrawnIds) {
            return DomainResult.Failure(DomainError.Conflict(reason = "You have already sent a request"))
        }
        if (!queued && current.value.received.any { it.member.id == memberId }) {
            removeRequest(memberId)
            return DomainResult.Success(ConnectionState.Connected(since = ANSWERED_AT))
        }
        withdrawnIds -= memberId
        sentRequests += memberId to note
        if (queued) {
            queuedIds += memberId
        }
        sentRequestIds.add(memberId)
        current.update { it.copy(sentCount = it.sentCount + 1) }
        return DomainResult.Success(ConnectionState.RequestSent(sentAt = ANSWERED_AT))
    }

    private fun removeRequest(memberId: MemberId) {
        ignored.update { list -> list.filterNot { it.member.id == memberId } }
        current.update { state -> state.copy(received = state.received.filterNot { it.member.id == memberId }) }
    }

    private companion object {
        val ANSWERED_AT: Instant = Instant.parse("2027-02-01T09:00:00Z")
        const val MAX_NOTE_LENGTH = 200
    }
}
