package ke.kotlinke.android254.core.testing.fakes

import androidx.paging.Pager
import androidx.paging.PagingConfig
import androidx.paging.PagingData
import androidx.paging.PagingSource
import androidx.paging.PagingState
import ke.kotlinke.android254.core.domain.community.Connection
import ke.kotlinke.android254.core.domain.community.ConnectionState
import ke.kotlinke.android254.core.domain.ids.MemberId
import ke.kotlinke.android254.core.domain.people.Member
import ke.kotlinke.android254.core.domain.people.MemberSummary
import ke.kotlinke.android254.core.domain.repository.AuthState
import ke.kotlinke.android254.core.domain.repository.ConnectionRepository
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
 */
class FakeConnectionRepository(
    private val session: FakeSession,
    private val members: List<Member> = Fixtures.members,
    connections: List<Connection> = Fixtures.connections,
    memberCodes: Map<MemberId, String> = Fixtures.memberCodes,
) : ConnectionRepository {
    private val connectionList = MutableStateFlow(connections)
    private val codes = MutableStateFlow(memberCodes)
    private var resetCount = 0

    @OptIn(ExperimentalCoroutinesApi::class)
    override fun observeConnections(): Flow<PagingData<Connection>> =
        combine(session.state, connectionList) { state, all -> state to all }
            .flatMapLatest { (state, all) ->
                Pager(
                    config = PagingConfig(pageSize = PAGE_SIZE),
                    pagingSourceFactory = {
                        ConnectionPagingSource(
                            matches = all.sortedByDescending { it.connectedAt },
                            signedIn = state is AuthState.SignedIn,
                        )
                    },
                ).flow
            }

    override fun observeConnectionState(memberId: MemberId): Flow<DomainResult<ConnectionState>> =
        combine(session.state, connectionList) { state, all ->
            when {
                state !is AuthState.SignedIn -> {
                    DomainResult.Failure(DomainError.Unauthorized)
                }

                members.none { it.id == memberId } -> {
                    DomainResult.Failure(DomainError.NotFound)
                }

                else -> {
                    val connection = all.firstOrNull { it.member.id == memberId }
                    DomainResult.Success(
                        connection?.let { ConnectionState.Connected(since = it.connectedAt) }
                            ?: ConnectionState.NotConnected,
                    )
                }
            }
        }

    override suspend fun connectByCode(qrPayload: String): DomainResult<Connection> {
        val viewerId = session.signedInMemberId ?: return DomainResult.Failure(DomainError.Unauthorized)
        if (!WELL_FORMED_CODE.matches(qrPayload)) {
            return DomainResult.Failure(
                DomainError.Validation(field = "qrPayload", reason = "The code is not a connection code"),
            )
        }
        val ownerId =
            codes.value.entries
                .firstOrNull { it.value == qrPayload }
                ?.key
                ?: return DomainResult.Failure(DomainError.NotFound)
        if (ownerId == viewerId) {
            return DomainResult.Failure(
                DomainError.Validation(field = "qrPayload", reason = "You cannot connect with your own code"),
            )
        }
        if (connectionList.value.any { it.member.id == ownerId }) {
            return DomainResult.Failure(DomainError.Conflict(reason = "You are already connected"))
        }
        val owner = members.firstOrNull { it.id == ownerId } ?: return DomainResult.Failure(DomainError.NotFound)
        val connection = Connection(member = owner.summary(), connectedAt = CONNECTED_AT)
        connectionList.update { it + connection }
        return DomainResult.Success(connection)
    }

    override suspend fun removeConnection(memberId: MemberId): DomainResult<Unit> {
        if (session.signedInMemberId == null) {
            return DomainResult.Failure(DomainError.Unauthorized)
        }
        if (connectionList.value.none { it.member.id == memberId }) {
            return DomainResult.Failure(DomainError.NotFound)
        }
        connectionList.update { list -> list.filterNot { it.member.id == memberId } }
        return DomainResult.Success(Unit)
    }

    override fun observeMyCode(): Flow<DomainResult<String>> =
        combine(session.state, codes) { state, all ->
            val viewerId = (state as? AuthState.SignedIn)?.memberId
            val code = viewerId?.let { all[it] }
            when {
                viewerId == null -> DomainResult.Failure(DomainError.Unauthorized)
                code == null -> DomainResult.Failure(DomainError.NotFound)
                else -> DomainResult.Success(code)
            }
        }

    override suspend fun resetMyCode(): DomainResult<String> {
        val viewerId = session.signedInMemberId ?: return DomainResult.Failure(DomainError.Unauthorized)
        val handle =
            members.firstOrNull { it.id == viewerId }?.githubHandle
                ?: return DomainResult.Failure(DomainError.NotFound)
        resetCount += 1
        val code = "kke254:member:$handle-$resetCount"
        codes.update { it + (viewerId to code) }
        return DomainResult.Success(code)
    }

    private fun Member.summary(): MemberSummary = MemberSummary(id = id, displayName = displayName, githubHandle = githubHandle, avatarUrl = avatarUrl)

    private companion object {
        const val PAGE_SIZE = 50
        val CONNECTED_AT: Instant = Instant.parse("2027-02-01T09:00:00Z")
        val WELL_FORMED_CODE = Regex("kke254:member:[A-Za-z0-9-]+")
    }
}

/**
 * Serves the connections in a single page. A viewer who isn't signed in gets a load error holding `Unauthorized`
 * instead of the connections.
 */
private class ConnectionPagingSource(
    private val matches: List<Connection>,
    private val signedIn: Boolean,
) : PagingSource<Int, Connection>() {
    override fun getRefreshKey(state: PagingState<Int, Connection>): Int? = null

    override suspend fun load(params: LoadParams<Int>): LoadResult<Int, Connection> {
        if (!signedIn) {
            return LoadResult.Error(DomainException(DomainError.Unauthorized))
        }
        return LoadResult.Page(data = matches, prevKey = null, nextKey = null)
    }
}
