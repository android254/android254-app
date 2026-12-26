package ke.kotlinke.android254.core.testing.fakes

import ke.kotlinke.android254.core.domain.community.ConnectionState
import ke.kotlinke.android254.core.domain.connectionrequests.models.ConnectionRequestDomain
import ke.kotlinke.android254.core.domain.connectionrequests.models.ConnectionRequestsDomain
import ke.kotlinke.android254.core.domain.result.DomainError
import ke.kotlinke.android254.core.domain.result.DomainResult
import ke.kotlinke.android254.core.testing.conditions.FakeConditions
import ke.kotlinke.android254.core.testing.conditions.FakeConditionsState
import ke.kotlinke.android254.core.testing.fixtures.Fixtures
import ke.kotlinke.android254.core.testing.session.FakeSession
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.time.Instant

class FakeConnectionRequestRepositoryTest {
    private val ada = request(Fixtures.brian, "2026-03-02T00:00:00Z")
    private val grace = request(Fixtures.kevin, "2026-03-01T00:00:00Z")

    private fun repository() = FakeConnectionRequestRepository(FakeSession(), requests = ConnectionRequestsDomain(listOf(ada, grace), sentCount = 0))

    private suspend fun FakeConnectionRequestRepository.receivedIds() = (observeRequests().first() as DomainResult.Success).value.received.map { it.member.id }

    @Test
    fun `ignore removes the request and restore brings it back`() =
        runTest {
            val repository = repository()

            repository.ignore(Fixtures.brian.id)
            assertEquals(listOf(Fixtures.kevin.id), repository.receivedIds())

            repository.restore(Fixtures.brian.id)
            assertEquals(listOf(Fixtures.brian.id, Fixtures.kevin.id), repository.receivedIds())
        }

    @Test
    fun `accept removes the request and returns the connection`() =
        runTest {
            val repository = repository()

            val result = repository.accept(Fixtures.brian.id)

            assertEquals(Fixtures.brian.id, assertIs<DomainResult.Success<ke.kotlinke.android254.core.domain.community.Connection>>(result).value.member.id)
            assertEquals(listOf(Fixtures.kevin.id), repository.receivedIds())
        }

    @Test
    fun `send records the call and counts it until withdrawn`() =
        runTest {
            val repository = repository()
            val target = Fixtures.members.first { it.id != Fixtures.me.id && it.id != Fixtures.brian.id && it.id != Fixtures.kevin.id }.id

            val sent = repository.send(target, "Hi")

            assertIs<ConnectionState.RequestSent>(assertIs<DomainResult.Success<ConnectionState>>(sent).value)
            assertEquals(listOf(target to "Hi"), repository.sent)
            assertEquals(1, (repository.observeRequests().first() as DomainResult.Success).value.sentCount)

            assertEquals(DomainResult.Success(true), repository.withdraw(target))
            assertEquals(0, (repository.observeRequests().first() as DomainResult.Success).value.sentCount)
        }

    @Test
    fun `offline, send is queued and counted, and withdrawing it needs no network`() =
        runTest {
            val conditions = FakeConditions(FakeConditionsState(offline = true))
            val repository = FakeConnectionRequestRepository(FakeSession(), conditions = conditions)
            val target = Fixtures.members.first { it.id != Fixtures.me.id && it.id != Fixtures.brian.id && it.id != Fixtures.kevin.id }.id

            val sent = repository.send(target, "Hi")

            assertIs<ConnectionState.RequestSent>(assertIs<DomainResult.Success<ConnectionState>>(sent).value)
            assertEquals(1, (repository.observeRequests().first() as DomainResult.Success).value.sentCount)

            assertEquals(DomainResult.Success(true), repository.withdraw(target))
            assertEquals(0, (repository.observeRequests().first() as DomainResult.Success).value.sentCount)
        }

    @Test
    fun `offline, withdrawing a request that was already sent fails with Network`() =
        runTest {
            val conditions = FakeConditions()
            val repository = FakeConnectionRequestRepository(FakeSession(), conditions = conditions)
            val target = Fixtures.members.first { it.id != Fixtures.me.id && it.id != Fixtures.brian.id && it.id != Fixtures.kevin.id }.id
            repository.send(target, null)
            conditions.set(FakeConditionsState(offline = true))

            assertEquals(DomainResult.Failure(DomainError.Network), repository.withdraw(target))
        }

    @Test
    fun `sending to a member who asked first connects at once`() =
        runTest {
            val repository = repository()

            val result = repository.send(Fixtures.brian.id, null)

            assertIs<ConnectionState.Connected>(assertIs<DomainResult.Success<ConnectionState>>(result).value)
            assertEquals(listOf(Fixtures.kevin.id), repository.receivedIds())
        }

    @Test
    fun `a guest gets Unauthorized`() =
        runTest {
            val repository = FakeConnectionRequestRepository(FakeSession(ke.kotlinke.android254.core.domain.auth.models.AuthDomain.Guest))

            assertEquals(DomainResult.Failure(DomainError.Unauthorized), repository.ignore(Fixtures.brian.id))
        }

    private fun request(
        member: ke.kotlinke.android254.core.domain.people.Member,
        sentAt: String,
    ) = ConnectionRequestDomain(member = member, note = null, sentAt = Instant.parse(sentAt), sharedTopics = emptyList())
}
