package ke.kotlinke.android254.core.data.connectionrequests

import ke.kotlinke.android254.core.data.community.OfflineFirstConnectionRepository
import ke.kotlinke.android254.core.data.support.DirectTransactionRunner
import ke.kotlinke.android254.core.data.support.FakeConnectionsApi
import ke.kotlinke.android254.core.data.support.RobolectricTests
import ke.kotlinke.android254.core.data.support.inMemoryDatabase
import ke.kotlinke.android254.core.domain.community.ConnectionState
import ke.kotlinke.android254.core.domain.ids.MemberId
import ke.kotlinke.android254.core.domain.result.DomainError
import ke.kotlinke.android254.core.domain.result.DomainResult
import ke.kotlinke.android254.core.local.database.Android254Database
import ke.kotlinke.android254.core.network.community.ConnectionDto
import ke.kotlinke.android254.core.network.community.ConnectionStateDto
import ke.kotlinke.android254.core.network.connectionrequests.AnswerConnectionRequest
import ke.kotlinke.android254.core.network.connectionrequests.GetConnectionRequests
import ke.kotlinke.android254.core.network.connectionrequests.SendConnectionRequest
import ke.kotlinke.android254.core.network.connectionrequests.models.ConnectionRequestDto
import ke.kotlinke.android254.core.network.connectionrequests.models.ConnectionRequestsDto
import ke.kotlinke.android254.core.network.people.MemberDto
import ke.kotlinke.android254.core.network.result.NetworkError
import ke.kotlinke.android254.core.network.result.NetworkResult
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDate
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Instant

private val sentAts = mapOf("mem_ada" to "2026-03-02T00:00:00Z", "mem_grace" to "2026-03-01T00:00:00Z", "mem_linus" to "2026-03-01T00:00:00Z")

class ConnectionRequestRepositoryImplTest : RobolectricTests() {
    private val database: Android254Database = inMemoryDatabase()
    private val connectionsApi = FakeConnectionsApi()
    private var listReply: NetworkResult<ConnectionRequestsDto> = NetworkResult.Success(listOf("mem_ada", "mem_grace").toRequests())
    private var sendReply: NetworkResult<ConnectionStateDto> = NetworkResult.Success(ConnectionStateDto.RequestSent(Instant.parse("2026-03-05T00:00:00Z")))
    private val answers = LambdaAnswers()
    private val repository =
        ConnectionRequestRepositoryImpl(
            getConnectionRequests = GetConnectionRequests { listReply },
            sendConnectionRequest = SendConnectionRequest { _, _, _ -> sendReply },
            answerConnectionRequest = answers,
            connectionDao = database.connectionDao(),
            memberDao = database.memberDao(),
            transactionRunner = DirectTransactionRunner,
        )

    @AfterTest
    fun tearDown() {
        database.close()
    }

    @Test
    fun theFirstEmissionMapsTheFetchedList() =
        runTest {
            val requests = repository.observeRequests().first().requests()

            assertEquals(listOf("mem_ada", "mem_grace"), requests.received.map { it.member.id.value })
            assertEquals("Hello mem_ada", requests.received.first().note)
            assertEquals(listOf("Kotlin"), requests.received.first().sharedTopics)
            assertEquals(2, requests.sentCount)
        }

    @Test
    fun withNothingHeldAFailedFetchIsReported() =
        runTest {
            listReply = NetworkResult.Failure(NetworkError.Unreachable)

            assertEquals(DomainResult.Failure(DomainError.Network), repository.observeRequests().first())
        }

    @Test
    fun refreshShowsTheFreshList() =
        runTest {
            repository.observeRequests().first()
            listReply = NetworkResult.Success(listOf("mem_linus").toRequests())

            assertEquals(DomainResult.Success(true), repository.refresh())

            assertEquals(
                listOf("mem_linus"),
                repository
                    .observeRequests()
                    .first()
                    .requests()
                    .received
                    .map { it.member.id.value },
            )
        }

    @Test
    fun ignoringRemovesTheRequestAndRestoringBringsItBack() =
        runTest {
            repository.observeRequests().first()

            assertEquals(DomainResult.Success(true), repository.ignore(MemberId("mem_ada")))
            assertEquals(
                listOf("mem_grace"),
                repository
                    .observeRequests()
                    .first()
                    .requests()
                    .received
                    .map { it.member.id.value },
            )

            assertEquals(DomainResult.Success(true), repository.restore(MemberId("mem_ada")))
            assertEquals(
                setOf("mem_ada", "mem_grace"),
                repository
                    .observeRequests()
                    .first()
                    .requests()
                    .received
                    .map { it.member.id.value }
                    .toSet(),
            )
        }

    @Test
    fun acceptingRemovesTheRequestAndTheMemberIsConnected() =
        runTest {
            repository.observeRequests().first()
            answers.acceptReply = NetworkResult.Success(connectionDto("mem_ada"))

            val result = repository.accept(MemberId("mem_ada"))

            assertEquals(
                "mem_ada",
                (result as DomainResult.Success)
                    .value.member.id.value,
            )
            assertEquals(
                listOf("mem_grace"),
                repository
                    .observeRequests()
                    .first()
                    .requests()
                    .received
                    .map { it.member.id.value },
            )
            val connections =
                OfflineFirstConnectionRepository(
                    connectionsApi = connectionsApi,
                    connectionDao = database.connectionDao(),
                    memberDao = database.memberDao(),
                    chapterTopicDao = database.chapterTopicDao(),
                    remoteKeyDao = database.remoteKeyDao(),
                    transactionRunner = DirectTransactionRunner,
                )
            assertEquals(
                DomainResult.Success(ConnectionState.Connected(Instant.parse("2026-03-04T00:00:00Z"))),
                connections.observeConnectionState(MemberId("mem_ada")).first(),
            )
        }

    @Test
    fun withdrawingLowersTheSentCount() =
        runTest {
            repository.observeRequests().first()

            assertEquals(DomainResult.Success(true), repository.withdraw(MemberId("mem_zed")))

            assertEquals(
                1,
                repository
                    .observeRequests()
                    .first()
                    .requests()
                    .sentCount,
            )
        }

    @Test
    fun eachFailureMapsToItsDomainError() =
        runTest {
            val failures =
                mapOf(
                    NetworkError.NotFound to DomainError.NotFound,
                    NetworkError.Unauthorized to DomainError.Unauthorized,
                    NetworkError.Unreachable to DomainError.Network,
                    NetworkError.Conflict(null) to DomainError.Conflict(null),
                )
            failures.forEach { (networkError, domainError) ->
                val failure = NetworkResult.Failure(networkError)
                answers.withdrawReply = failure
                answers.ignoreReply = failure
                answers.restoreReply = failure
                answers.acceptReply = failure
                sendReply = failure

                assertEquals(DomainResult.Failure(domainError), repository.withdraw(MemberId("mem_ada")))
                assertEquals(DomainResult.Failure(domainError), repository.ignore(MemberId("mem_ada")))
                assertEquals(DomainResult.Failure(domainError), repository.restore(MemberId("mem_ada")))
                assertEquals(DomainResult.Failure(domainError), repository.accept(MemberId("mem_ada")))
                assertEquals(DomainResult.Failure(domainError), repository.send(MemberId("mem_ada"), null))
            }
        }

    @Test
    fun sendingReturnsRequestSent() =
        runTest {
            assertEquals(
                DomainResult.Success<ConnectionState>(ConnectionState.RequestSent(Instant.parse("2026-03-05T00:00:00Z"))),
                repository.send(MemberId("mem_ada"), "Hi"),
            )
        }

    @Test
    fun sendingToAMemberWhoAskedFirstReturnsConnected() =
        runTest {
            val since = Instant.parse("2026-03-06T00:00:00Z")
            sendReply = NetworkResult.Success(ConnectionStateDto.Connected(since))

            assertEquals(DomainResult.Success<ConnectionState>(ConnectionState.Connected(since)), repository.send(MemberId("mem_ada"), null))
        }

    private fun DomainResult<ke.kotlinke.android254.core.domain.connectionrequests.models.ConnectionRequestsDomain>.requests() = (this as DomainResult.Success).value

    private fun List<String>.toRequests() = ConnectionRequestsDto(received = map { requestDto(it) }, sentCount = 2)

    private fun requestDto(id: String) =
        ConnectionRequestDto(
            member = memberDto(id),
            note = "Hello $id",
            sentAt = Instant.parse(sentAts.getValue(id)),
            sharedTopics = listOf("Kotlin"),
        )

    private fun connectionDto(id: String) = ConnectionDto(member = memberDto(id), connectedAt = Instant.parse("2026-03-04T00:00:00Z"))

    private fun memberDto(id: String) =
        MemberDto(
            id = id,
            displayName = id.removePrefix("mem_"),
            githubHandle = id.removePrefix("mem_"),
            avatarUrl = null,
            headline = null,
            bio = null,
            homeChapterId = null,
            followedChapterIds = emptyList(),
            topicIds = emptyList(),
            links = emptyList(),
            openToWork = false,
            joinedOn = LocalDate(2026, 3, 1),
        )

    private class LambdaAnswers : AnswerConnectionRequest {
        var withdrawReply: NetworkResult<Unit> = NetworkResult.Success(Unit)
        var ignoreReply: NetworkResult<Unit> = NetworkResult.Success(Unit)
        var restoreReply: NetworkResult<Unit> = NetworkResult.Success(Unit)
        var acceptReply: NetworkResult<ConnectionDto> = NetworkResult.Failure(NetworkError.NotFound)

        override suspend fun withdraw(memberId: String) = withdrawReply

        override suspend fun accept(memberId: String) = acceptReply

        override suspend fun ignore(memberId: String) = ignoreReply

        override suspend fun restore(memberId: String) = restoreReply
    }
}
