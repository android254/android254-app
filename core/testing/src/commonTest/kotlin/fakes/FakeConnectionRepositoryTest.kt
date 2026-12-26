package ke.kotlinke.android254.core.testing.fakes

import androidx.paging.testing.asSnapshot
import ke.kotlinke.android254.core.domain.auth.models.AuthDomain
import ke.kotlinke.android254.core.domain.community.Connection
import ke.kotlinke.android254.core.domain.community.ConnectionState
import ke.kotlinke.android254.core.domain.community.Network
import ke.kotlinke.android254.core.domain.community.NetworkLink
import ke.kotlinke.android254.core.domain.community.models.MemberFoundDomain
import ke.kotlinke.android254.core.domain.result.DomainError
import ke.kotlinke.android254.core.domain.result.DomainResult
import ke.kotlinke.android254.core.testing.conditions.FakeConditions
import ke.kotlinke.android254.core.testing.conditions.FakeConditionsState
import ke.kotlinke.android254.core.testing.fixtures.Fixtures
import ke.kotlinke.android254.core.testing.session.FakeSession
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertContains
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNotEquals
import kotlin.time.Instant

class FakeConnectionRepositoryTest {
    @Test
    fun `lookUpCode returns a connected member with Connected`() =
        runTest {
            val repository = FakeConnectionRepository(FakeSession())
            val connection = Fixtures.connections.first()

            val result = repository.lookUpCode(Fixtures.memberCodes.getValue(connection.member.id))

            val found = assertIs<DomainResult.Success<MemberFoundDomain>>(result).value
            assertEquals(connection.member.id, found.member.id)
            assertEquals(ConnectionState.Connected(connection.connectedAt), found.connection)
        }

    @Test
    fun `lookUpCode returns NotConnected for a member who is not a connection`() =
        runTest {
            val repository = FakeConnectionRepository(FakeSession())

            val result = repository.lookUpCode(Fixtures.memberCodes.getValue(Fixtures.kevin.id))

            val found = assertIs<DomainResult.Success<MemberFoundDomain>>(result).value
            assertEquals(Fixtures.kevin.id, found.member.id)
            assertEquals(ConnectionState.NotConnected, found.connection)
        }

    @Test
    fun `a request sent offline reads RequestSent once back online`() =
        runTest {
            val conditions = FakeConditions(FakeConditionsState(offline = true))
            val sent = FakeSentRequests()
            val session = FakeSession()
            val requests = FakeConnectionRequestRepository(session, conditions = conditions, sentRequestIds = sent)
            val connections = FakeConnectionRepository(session, conditions = conditions, sentRequests = sent)
            val target = Fixtures.members.first { member -> member.id != Fixtures.me.id && Fixtures.connections.none { it.member.id == member.id } }.id

            requests.send(target, "Hi")
            conditions.set(FakeConditionsState(offline = false))

            val state = connections.observeConnectionState(target).first()

            assertIs<ConnectionState.RequestSent>(assertIs<DomainResult.Success<ConnectionState>>(state).value)
        }

    @Test
    fun `lookUpCode returns the request state when there is one`() =
        runTest {
            val state = ConnectionState.RequestSent(Instant.parse("2026-11-01T00:00:00Z"))
            val repository = FakeConnectionRepository(FakeSession(), requestStates = mapOf(Fixtures.kevin.id to state))

            val result = repository.lookUpCode(Fixtures.memberCodes.getValue(Fixtures.kevin.id))

            assertEquals(state, assertIs<DomainResult.Success<MemberFoundDomain>>(result).value.connection)
        }

    @Test
    fun `lookUpCode fails with Unauthorized for a guest`() =
        runTest {
            val repository = FakeConnectionRepository(FakeSession(AuthDomain.Guest))

            assertEquals(
                DomainResult.Failure(DomainError.Unauthorized),
                repository.lookUpCode(Fixtures.memberCodes.getValue(Fixtures.kevin.id)),
            )
        }

    @Test
    fun `lookUpCode fails with Validation for a malformed code`() =
        runTest {
            val repository = FakeConnectionRepository(FakeSession())

            assertIs<DomainError.Validation>(assertIs<DomainResult.Failure>(repository.lookUpCode("nonsense")).error)
        }

    @Test
    fun `lookUpCode fails with Validation for the viewer's own code`() =
        runTest {
            val repository = FakeConnectionRepository(FakeSession())

            assertIs<DomainError.Validation>(assertIs<DomainResult.Failure>(repository.lookUpCode(Fixtures.meCode)).error)
        }

    @Test
    fun `lookUpCode fails with NotFound for an unknown code`() =
        runTest {
            val repository = FakeConnectionRepository(FakeSession())

            assertEquals(DomainResult.Failure(DomainError.NotFound), repository.lookUpCode("kke254:member:nobody-here"))
        }

    @Test
    fun `lookUpCode fails with Network while offline`() =
        runTest {
            val conditions = FakeConditions(FakeConditionsState(offline = true))
            val repository = FakeConnectionRepository(FakeSession(), conditions = conditions)

            assertEquals(
                DomainResult.Failure(DomainError.Network),
                repository.lookUpCode(Fixtures.memberCodes.getValue(Fixtures.kevin.id)),
            )
        }

    @Test
    fun `connectByCode adds the connection to observeConnections`() =
        runTest {
            val repository = FakeConnectionRepository(FakeSession())
            val code = Fixtures.memberCodes.getValue(Fixtures.kevin.id)

            val result = repository.connectByCode(code)

            val connection = assertIs<DomainResult.Success<Connection>>(result).value
            assertContains(repository.observeConnections().asSnapshot(), connection)
        }

    @Test
    fun `removeConnection drops the connection from observeConnections`() =
        runTest {
            val repository = FakeConnectionRepository(FakeSession())

            repository.removeConnection(Fixtures.brian.id)

            val remaining = repository.observeConnections().asSnapshot().map { it.member.id }
            assertFalse(Fixtures.brian.id in remaining)
        }

    @Test
    fun `connectByCode fails with NotFound for an unknown code`() =
        runTest {
            val repository = FakeConnectionRepository(FakeSession())

            assertEquals(
                DomainResult.Failure(DomainError.NotFound),
                repository.connectByCode("kke254:member:nobody-here"),
            )
        }

    @Test
    fun `resetMyCode returns a new code that observeMyCode then emits`() =
        runTest {
            val repository = FakeConnectionRepository(FakeSession())
            val previous = Fixtures.meCode

            val reset = assertIs<DomainResult.Success<String>>(repository.resetMyCode()).value

            assertNotEquals(previous, reset)
            assertEquals(DomainResult.Success(reset), repository.observeMyCode().first())
        }

    @Test
    fun `connectByCode fails with Unauthorized for a guest`() =
        runTest {
            val repository = FakeConnectionRepository(FakeSession(AuthDomain.Guest))

            assertEquals(
                DomainResult.Failure(DomainError.Unauthorized),
                repository.connectByCode(Fixtures.memberCodes.getValue(Fixtures.kevin.id)),
            )
        }

    @Test
    fun `observeConnectionState fails with the read failure while one is set`() =
        runTest {
            val conditions = FakeConditions(FakeConditionsState(readFailure = DomainError.Network))
            val repository = FakeConnectionRepository(FakeSession(), conditions = conditions)

            assertEquals(
                DomainResult.Failure(DomainError.Network),
                repository.observeConnectionState(Fixtures.brian.id).first(),
            )
        }

    @Test
    fun `connectByCode fails with the write failure and leaves the connections unchanged`() =
        runTest {
            val conditions = FakeConditions(FakeConditionsState(writeFailure = DomainError.Forbidden))
            val repository = FakeConnectionRepository(FakeSession(), conditions = conditions)
            val code = Fixtures.memberCodes.getValue(Fixtures.kevin.id)

            assertEquals(DomainResult.Failure(DomainError.Forbidden), repository.connectByCode(code))
            assertEquals(Fixtures.connections.sortedByDescending { it.connectedAt }, repository.observeConnections().asSnapshot())
        }

    @Test
    fun `removeConnection fails with Network while offline and keeps the connection`() =
        runTest {
            val conditions = FakeConditions(FakeConditionsState(offline = true))
            val repository = FakeConnectionRepository(FakeSession(), conditions = conditions)

            assertEquals(DomainResult.Failure(DomainError.Network), repository.removeConnection(Fixtures.brian.id))
            assertEquals(Fixtures.connections.sortedByDescending { it.connectedAt }, repository.observeConnections().asSnapshot())
        }

    @Test
    fun `observeConnections split across pages gives the same connections as one page`() =
        runTest {
            val unsplit = FakeConnectionRepository(FakeSession()).observeConnections().asSnapshot()
            val conditions = FakeConditions(FakeConditionsState(pageSize = 1))
            val repository = FakeConnectionRepository(FakeSession(), conditions = conditions)

            val split = repository.observeConnections().asSnapshot { scrollTo(Fixtures.connections.lastIndex) }

            assertEquals(unsplit, split)
            assertEquals(Fixtures.connections.size, split.size)
        }

    @Test
    fun `observeNetwork counts the connections and the topics they share`() =
        runTest {
            val repository = FakeConnectionRepository(FakeSession())

            val network = assertIs<DomainResult.Success<Network>>(repository.observeNetwork().first()).value

            // Brian shares none, Faith shares KMP, Amani shares Compose, KMP.
            assertEquals(3, network.connectionCount)
            assertEquals(2, network.sharedTopicCount)
            assertEquals(
                listOf(Fixtures.amani.id to 2, Fixtures.faith.id to 1, Fixtures.brian.id to 0),
                network.members.map { it.member.id to it.sharedTopics },
            )
        }

    @Test
    fun `observeNetwork counts follow connect and remove`() =
        runTest {
            val repository = FakeConnectionRepository(FakeSession())

            repository.connectByCode(Fixtures.memberCodes.getValue(Fixtures.kevin.id))
            val afterConnect = assertIs<DomainResult.Success<Network>>(repository.observeNetwork().first()).value
            repository.removeConnection(Fixtures.amani.id)
            val afterRemove = assertIs<DomainResult.Success<Network>>(repository.observeNetwork().first()).value

            assertEquals(4, afterConnect.connectionCount)
            assertEquals(3, afterConnect.sharedTopicCount)
            assertEquals(3, afterRemove.connectionCount)
            assertEquals(2, afterRemove.sharedTopicCount)
        }

    @Test
    fun `observeNetwork keeps only links between current connections`() =
        runTest {
            val repository = FakeConnectionRepository(FakeSession())

            val before = assertIs<DomainResult.Success<Network>>(repository.observeNetwork().first()).value
            repository.connectByCode(Fixtures.memberCodes.getValue(Fixtures.kevin.id))
            val afterConnect = assertIs<DomainResult.Success<Network>>(repository.observeNetwork().first()).value
            repository.removeConnection(Fixtures.faith.id)
            val afterRemove = assertIs<DomainResult.Success<Network>>(repository.observeNetwork().first()).value

            assertEquals(listOf(NetworkLink(Fixtures.brian.id, Fixtures.faith.id), NetworkLink(Fixtures.faith.id, Fixtures.amani.id)), before.links)
            assertEquals(3, afterConnect.links.size)
            assertEquals(listOf(NetworkLink(Fixtures.brian.id, Fixtures.kevin.id)), afterRemove.links)
        }

    @Test
    fun `observeNetwork fails with Unauthorized for a guest`() =
        runTest {
            val repository = FakeConnectionRepository(FakeSession(AuthDomain.Guest))

            assertEquals(DomainResult.Failure(DomainError.Unauthorized), repository.observeNetwork().first())
        }
}
