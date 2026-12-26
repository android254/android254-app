package ke.kotlinke.android254.core.testing.fakes

import androidx.paging.PagingData
import ke.kotlinke.android254.core.domain.auth.models.AuthDomain
import ke.kotlinke.android254.core.domain.community.Connection
import ke.kotlinke.android254.core.domain.community.ConnectionState
import ke.kotlinke.android254.core.domain.community.Network
import ke.kotlinke.android254.core.domain.community.NetworkLink
import ke.kotlinke.android254.core.domain.community.NetworkMember
import ke.kotlinke.android254.core.domain.community.models.MemberFoundDomain
import ke.kotlinke.android254.core.domain.ids.MemberId
import ke.kotlinke.android254.core.domain.people.Member
import ke.kotlinke.android254.core.domain.people.sharedTopics
import ke.kotlinke.android254.core.domain.people.summary
import ke.kotlinke.android254.core.domain.repository.ConnectionRepository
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
import kotlin.time.Instant

/**
 * An in-memory [ConnectionRepository]. Connections and the connection code belong to the signed-in member, so a guest
 * gets `Unauthorized` everywhere, and the paged list fails its first load.
 *
 * A connection code is well formed when it reads `kke254:member:<handle>`. Each member's code is held in
 * [memberCodes]; resetting a code replaces it, so the old code stops matching anyone.
 *
 * @param session the viewer's session, which decides who is signed in.
 * @param members the members that codes and connections can refer to. Defaults to [Fixtures.members].
 * @param connections the signed-in member's connections to start with. Defaults to [Fixtures.connections].
 * @param memberCodes the current connection code for each member, by member ID. Defaults to [Fixtures.memberCodes].
 * @param conditions the conditions the reads and writes honour. Defaults to a fast, healthy, online server.
 * @param links the pairs of members who know each other. Defaults to [Fixtures.networkLinks]. The network keeps only
 * the pairs whose ends are both connections.
 * @param requestStates the `RequestSent` or `RequestReceived` state to report for members who are not connections.
 * Defaults to none, so such members read `NotConnected`.
 * @param sentRequests the requests sent through a [FakeConnectionRequestRepository] sharing this instance. Those
 * members read `RequestSent`.
 */
class FakeConnectionRepository(
    private val session: FakeSession,
    private val members: List<Member> = Fixtures.members,
    connections: List<Connection> = Fixtures.connections,
    memberCodes: Map<MemberId, String> = Fixtures.memberCodes,
    private val conditions: FakeConditions = FakeConditions(),
    private val links: List<NetworkLink> = Fixtures.networkLinks,
    private val requestStates: Map<MemberId, ConnectionState> = emptyMap(),
    private val sentRequests: FakeSentRequests = FakeSentRequests(),
) : ConnectionRepository {
    private val connectionList = MutableStateFlow(connections)
    private val codes = MutableStateFlow(memberCodes)
    private var resetCount = 0

    @OptIn(ExperimentalCoroutinesApi::class)
    override fun observeConnections(): Flow<PagingData<Connection>> =
        combine(session.state, connectionList) { state, all -> state to all }
            .flatMapLatest { (state, all) ->
                conditions.pager(
                    gate = {
                        if (state !is AuthDomain.SignedIn) {
                            DomainError.Unauthorized
                        } else {
                            null
                        }
                    },
                    items = { all.sortedByDescending { it.connectedAt } },
                )
            }

    override fun observeConnectionState(memberId: MemberId): Flow<DomainResult<ConnectionState>> =
        conditions.read(
            whenFailed = { DomainResult.Failure(it) },
            source =
                combine(session.state, connectionList, sentRequests.ids) { state, all, sent ->
                    when {
                        state !is AuthDomain.SignedIn -> {
                            DomainResult.Failure(DomainError.Unauthorized)
                        }

                        members.none { it.id == memberId } -> {
                            DomainResult.Failure(DomainError.NotFound)
                        }

                        else -> {
                            val connection = all.firstOrNull { it.member.id == memberId }
                            DomainResult.Success(
                                connection?.let { ConnectionState.Connected(since = it.connectedAt) }
                                    ?: requestStates[memberId]
                                    ?: sentState(memberId, sent),
                            )
                        }
                    }
                },
        )

    override fun observeNetwork(): Flow<DomainResult<Network>> =
        conditions.read(
            whenFailed = { DomainResult.Failure(it) },
            source =
                combine(session.state, connectionList) { state, all ->
                    val viewer = (state as? AuthDomain.SignedIn)?.memberId?.let { id -> members.firstOrNull { it.id == id } }
                    if (viewer == null) {
                        DomainResult.Failure(DomainError.Unauthorized)
                    } else {
                        DomainResult.Success(buildNetwork(viewer, all))
                    }
                },
        )

    override suspend fun lookUpCode(qrPayload: String): DomainResult<MemberFoundDomain> = conditions.call { lookUpIfAllowed(qrPayload) }

    override suspend fun connectByCode(qrPayload: String): DomainResult<Connection> = conditions.call { connectIfAllowed(qrPayload) }

    override suspend fun removeConnection(memberId: MemberId): DomainResult<Unit> = conditions.call { removeIfAllowed(memberId) }

    override fun observeMyCode(): Flow<DomainResult<String>> =
        conditions.read(
            whenFailed = { DomainResult.Failure(it) },
            source =
                combine(session.state, codes) { state, all ->
                    val viewerId = (state as? AuthDomain.SignedIn)?.memberId
                    val code = viewerId?.let { all[it] }
                    when {
                        viewerId == null -> DomainResult.Failure(DomainError.Unauthorized)
                        code == null -> DomainResult.Failure(DomainError.NotFound)
                        else -> DomainResult.Success(code)
                    }
                },
        )

    override suspend fun resetMyCode(): DomainResult<String> = conditions.call { resetIfAllowed() }

    private fun sentState(
        memberId: MemberId,
        sent: Set<MemberId>,
    ): ConnectionState =
        if (memberId in sent) {
            ConnectionState.RequestSent(sentAt = CONNECTED_AT)
        } else {
            ConnectionState.NotConnected
        }

    private fun malformedCode() = DomainResult.Failure(DomainError.Validation(field = "qrPayload", reason = "The code is not a connection code"))

    private fun ownCode() = DomainResult.Failure(DomainError.Validation(field = "qrPayload", reason = "You cannot connect with your own code"))

    private fun lookUpIfAllowed(qrPayload: String): DomainResult<MemberFoundDomain> {
        val viewerId = session.signedInMemberId ?: return DomainResult.Failure(DomainError.Unauthorized)
        if (!WELL_FORMED_CODE.matches(qrPayload)) {
            return malformedCode()
        }
        val ownerId =
            codes.value.entries
                .firstOrNull { it.value == qrPayload }
                ?.key
                ?: return DomainResult.Failure(DomainError.NotFound)
        if (ownerId == viewerId) {
            return ownCode()
        }
        val owner = members.firstOrNull { it.id == ownerId } ?: return DomainResult.Failure(DomainError.NotFound)
        val connection = connectionList.value.firstOrNull { it.member.id == ownerId }
        val state =
            connection?.let { ConnectionState.Connected(since = it.connectedAt) }
                ?: requestStates[ownerId]
                ?: ConnectionState.NotConnected
        return DomainResult.Success(MemberFoundDomain(member = owner, connection = state))
    }

    private fun connectIfAllowed(qrPayload: String): DomainResult<Connection> {
        val viewerId = session.signedInMemberId ?: return DomainResult.Failure(DomainError.Unauthorized)
        if (!WELL_FORMED_CODE.matches(qrPayload)) {
            return malformedCode()
        }
        val ownerId =
            codes.value.entries
                .firstOrNull { it.value == qrPayload }
                ?.key
                ?: return DomainResult.Failure(DomainError.NotFound)
        if (ownerId == viewerId) {
            return ownCode()
        }
        if (connectionList.value.any { it.member.id == ownerId }) {
            return DomainResult.Failure(DomainError.Conflict(reason = "You are already connected"))
        }
        val owner = members.firstOrNull { it.id == ownerId } ?: return DomainResult.Failure(DomainError.NotFound)
        val connection = Connection(member = owner.summary(), connectedAt = CONNECTED_AT)
        connectionList.update { it + connection }
        return DomainResult.Success(connection)
    }

    private fun buildNetwork(
        viewer: Member,
        all: List<Connection>,
    ): Network {
        val myTopics = viewer.topics.items
        val byId = members.associateBy { it.id }
        val networkMembers =
            all
                .map { connection ->
                    val shared = byId[connection.member.id]?.let { sharedTopics(it, myTopics) }.orEmpty()
                    NetworkMember(member = connection.member, sharedTopics = shared.size) to shared.map { it.id }
                }
        val connectedIds = all.mapTo(HashSet()) { it.member.id }
        return Network(
            connectionCount = all.size,
            sharedTopicCount = networkMembers.flatMap { it.second }.toSet().size,
            members =
                networkMembers
                    .map { it.first }
                    .sortedWith(compareByDescending<NetworkMember> { it.sharedTopics }.thenBy { it.member.displayName.lowercase() }),
            links = links.filter { it.a in connectedIds && it.b in connectedIds },
        )
    }

    private fun removeIfAllowed(memberId: MemberId): DomainResult<Unit> {
        if (session.signedInMemberId == null) {
            return DomainResult.Failure(DomainError.Unauthorized)
        }
        if (connectionList.value.none { it.member.id == memberId }) {
            return DomainResult.Failure(DomainError.NotFound)
        }
        connectionList.update { list -> list.filterNot { it.member.id == memberId } }
        return DomainResult.Success(Unit)
    }

    private fun resetIfAllowed(): DomainResult<String> {
        val viewerId = session.signedInMemberId ?: return DomainResult.Failure(DomainError.Unauthorized)
        val handle =
            members.firstOrNull { it.id == viewerId }?.githubHandle
                ?: return DomainResult.Failure(DomainError.NotFound)
        resetCount += 1
        val code = "kke254:member:$handle-$resetCount"
        codes.update { it + (viewerId to code) }
        return DomainResult.Success(code)
    }

    private companion object {
        val CONNECTED_AT: Instant = Instant.parse("2027-02-01T09:00:00Z")
        val WELL_FORMED_CODE = Regex("kke254:member:[A-Za-z0-9-]+")
    }
}
