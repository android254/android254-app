package ke.kotlinke.android254.core.data.connectionrequests

import ke.kotlinke.android254.core.data.community.OfflineFirstConnectionRepository
import ke.kotlinke.android254.core.data.support.DirectTransactionRunner
import ke.kotlinke.android254.core.data.support.FakeConnectionsApi
import ke.kotlinke.android254.core.data.support.RobolectricTests
import ke.kotlinke.android254.core.data.support.inMemoryDatabase
import ke.kotlinke.android254.core.data.support.signedInTokens
import ke.kotlinke.android254.core.domain.community.ConnectionState
import ke.kotlinke.android254.core.domain.ids.MemberId
import ke.kotlinke.android254.core.domain.result.DomainError
import ke.kotlinke.android254.core.domain.result.DomainResult
import ke.kotlinke.android254.core.local.database.Android254Database
import ke.kotlinke.android254.core.network.auth.InMemoryTokenStore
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
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDate
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals
import kotlin.time.Instant

private val sentAts = mapOf("mem_ada" to "2026-03-02T00:00:00Z", "mem_grace" to "2026-03-01T00:00:00Z", "mem_linus" to "2026-03-01T00:00:00Z")

class ConnectionRequestRepositoryImplTest : RobolectricTests() {
    private val database: Android254Database = inMemoryDatabase()
    private val connectionsApi = FakeConnectionsApi()
    private var listReply: NetworkResult<ConnectionRequestsDto> = NetworkResult.Success(listOf("mem_ada", "mem_grace").toRequests())
    private var sendReply: NetworkResult<ConnectionStateDto> = NetworkResult.Success(ConnectionStateDto.RequestSent(Instant.parse("2026-03-05T00:00:00Z")))
    private val answers = LambdaAnswers()
    private val tokenStore = InMemoryTokenStore(signedInTokens())
    private val sentKeys = mutableListOf<Pair<String, String>>()
    private var sendGate: CompletableDeferred<Unit>? = null
    private val sendStarted = CompletableDeferred<Unit>()
    private val repository =
        ConnectionRequestRepositoryImpl(
            getConnectionRequests = GetConnectionRequests { listReply },
            sendConnectionRequest =
                SendConnectionRequest { memberId, _, key ->
                    sentKeys += memberId to key
                    if (sendGate != null) {
                        sendStarted.complete(Unit)
                        sendGate?.await()
                    }
                    sendReply
                },
            answerConnectionRequest = answers,
            connectionDao = database.connectionDao(),
            pendingConnectionRequestDao = database.pendingConnectionRequestDao(),
            memberDao = database.memberDao(),
            transactionRunner = DirectTransactionRunner,
            tokenStore = tokenStore,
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
                    pendingConnectionRequestDao = database.pendingConnectionRequestDao(),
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
            val sendFailures = failures - NetworkError.Unreachable
            failures.forEach { (networkError, domainError) ->
                val failure = NetworkResult.Failure(networkError)
                answers.withdrawReply = failure
                answers.ignoreReply = failure
                answers.restoreReply = failure
                answers.acceptReply = failure

                assertEquals(DomainResult.Failure(domainError), repository.withdraw(MemberId("mem_ada")))
                assertEquals(DomainResult.Failure(domainError), repository.ignore(MemberId("mem_ada")))
                assertEquals(DomainResult.Failure(domainError), repository.restore(MemberId("mem_ada")))
                assertEquals(DomainResult.Failure(domainError), repository.accept(MemberId("mem_ada")))
            }
            sendFailures.forEach { (networkError, domainError) ->
                sendReply = NetworkResult.Failure(networkError)

                assertEquals(DomainResult.Failure(domainError), repository.send(MemberId("mem_ada"), null))
                assertEquals(0, pendingRows().size)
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

    private suspend fun pendingRows() = database.pendingConnectionRequestDao().getAll()

    private suspend fun sentCount() =
        repository
            .observeRequests()
            .first()
            .requests()
            .sentCount

    @Test
    fun sendingOfflineQueuesTheRequestAndReturnsRequestSent() =
        runTest {
            sendReply = NetworkResult.Failure(NetworkError.Unreachable)
            repository.observeRequests().first()

            val result = repository.send(MemberId("mem_ada"), "Hi")

            assertEquals(true, (result as DomainResult.Success).value is ConnectionState.RequestSent)
            assertEquals(listOf("mem_ada"), pendingRows().map { it.memberId })
            assertEquals("Hi", pendingRows().single().note)
            assertEquals(3, sentCount())
        }

    @Test
    fun sendingOfflineReturnsWithoutWaitingForARetry() =
        runTest {
            sendReply = NetworkResult.Failure(NetworkError.Unreachable)

            repository.send(MemberId("mem_ada"), null)

            assertEquals(0, testScheduler.currentTime)
        }

    @Test
    fun scanningAMemberWithAQueuedRequestDropsItFromTheQueueAndTheCount() =
        runTest {
            sendReply = NetworkResult.Failure(NetworkError.Unreachable)
            repository.observeRequests().first()
            repository.send(MemberId("mem_ada"), null)
            connectionsApi.connectReplies.enqueue(NetworkResult.Success(connectionDto("mem_ada")))

            connections().connectByCode("A254:mem_ada:code_1")

            assertEquals(emptyList(), pendingRows())
            assertEquals(2, sentCount())
        }

    @Test
    fun aSentRequestLeavesNothingQueuedAndCountsOnce() =
        runTest {
            repository.observeRequests().first()

            repository.send(MemberId("mem_ada"), null)

            assertEquals(emptyList(), pendingRows())
            assertEquals(3, sentCount())
        }

    @Test
    fun aGuestSendFailsAndStoresNothing() =
        runTest {
            tokenStore.save(signedInTokens(isAnonymous = true))

            assertEquals(DomainResult.Failure(DomainError.Unauthorized), repository.send(MemberId("mem_ada"), null))
            assertEquals(emptyList(), pendingRows())
            assertEquals(emptyList(), sentKeys)
        }

    @Test
    fun resendingSendsWithTheStoredKeyAndDeletesTheRow() =
        runTest {
            sendReply = NetworkResult.Failure(NetworkError.Unreachable)
            repository.observeRequests().first()
            repository.send(MemberId("mem_ada"), "Hi")
            val storedKey = pendingRows().single().idempotencyKey
            sentKeys.clear()
            sendReply = NetworkResult.Success(ConnectionStateDto.RequestSent(Instant.parse("2026-03-05T00:00:00Z")))

            repository.resendUnsynced()

            assertEquals(listOf("mem_ada" to storedKey), sentKeys)
            assertEquals(emptyList(), pendingRows())
            assertEquals(3, sentCount())
        }

    @Test
    fun aResendThatIsStillUnreachableKeepsTheRow() =
        runTest {
            sendReply = NetworkResult.Failure(NetworkError.Unreachable)
            repository.send(MemberId("mem_ada"), null)

            repository.resendUnsynced()

            assertEquals(listOf("mem_ada"), pendingRows().map { it.memberId })
        }

    @Test
    fun aRefusedResendDropsTheRowSilently() =
        runTest {
            sendReply = NetworkResult.Failure(NetworkError.Unreachable)
            repository.observeRequests().first()
            repository.send(MemberId("mem_ada"), null)
            sendReply = NetworkResult.Failure(NetworkError.Conflict(null))

            repository.resendUnsynced()

            assertEquals(emptyList(), pendingRows())
            assertEquals(2, sentCount())
        }

    @Test
    fun aResendThatConnectsDropsTheReceivedRequestAndTheRow() =
        runTest {
            sendReply = NetworkResult.Failure(NetworkError.Unreachable)
            repository.observeRequests().first()
            repository.send(MemberId("mem_ada"), null)
            sendReply = NetworkResult.Success(ConnectionStateDto.Connected(Instant.parse("2026-03-06T00:00:00Z")))

            repository.resendUnsynced()

            assertEquals(emptyList(), pendingRows())
            assertEquals(
                listOf("mem_grace"),
                repository
                    .observeRequests()
                    .first()
                    .requests()
                    .received
                    .map { it.member.id.value },
            )
        }

    @Test
    fun withdrawingAQueuedRequestDeletesItAndSendsNothing() =
        runTest {
            sendReply = NetworkResult.Failure(NetworkError.Unreachable)
            repository.observeRequests().first()
            repository.send(MemberId("mem_ada"), null)
            answers.withdrawReply = NetworkResult.Failure(NetworkError.Unreachable)

            assertEquals(DomainResult.Success(true), repository.withdraw(MemberId("mem_ada")))

            assertEquals(emptyList(), pendingRows())
            assertEquals(2, sentCount())
        }

    @Test
    fun withdrawingWhileAResendIsInFlightWithdrawsOnTheServerAndKeepsTheCount() =
        runTest {
            sendReply = NetworkResult.Failure(NetworkError.Unreachable)
            repository.observeRequests().first()
            repository.send(MemberId("mem_ada"), null)
            sendReply = NetworkResult.Success(ConnectionStateDto.RequestSent(Instant.parse("2026-03-05T00:00:00Z")))
            val gate = CompletableDeferred<Unit>()
            sendGate = gate
            val emitted = mutableListOf<Int>()
            val collector =
                launch(UnconfinedTestDispatcher(testScheduler)) {
                    repository.observeRequests().collect { emitted += it.requests().sentCount }
                }
            val resend = async { repository.resendUnsynced() }
            sendStarted.await()

            assertEquals(DomainResult.Success(true), repository.withdraw(MemberId("mem_ada")))
            gate.complete(Unit)
            resend.await()
            advanceUntilIdle()
            collector.cancel()

            assertEquals(listOf("mem_ada"), answers.withdrawnIds)
            assertEquals(emptyList(), pendingRows())
            assertEquals(2, sentCount())
            assertEquals(true, emitted.all { it <= 3 })
        }

    @Test
    fun aSentRequestNeverShowsTheCountTooHigh() =
        runTest {
            repository.observeRequests().first()
            val emitted = mutableListOf<Int>()
            val collector =
                launch(UnconfinedTestDispatcher(testScheduler)) {
                    repository.observeRequests().collect { emitted += it.requests().sentCount }
                }

            repository.send(MemberId("mem_ada"), null)
            advanceUntilIdle()
            collector.cancel()

            assertEquals(true, emitted.all { it <= 3 })
            assertEquals(3, emitted.last())
        }

    @Test
    fun aQueuedRequestShowsInTheConnectionState() =
        runTest {
            sendReply = NetworkResult.Failure(NetworkError.Unreachable)
            connectionsApi.getConnectionReplies.enqueue(NetworkResult.Success(ConnectionStateDto.NotConnected))
            repository.send(MemberId("mem_ada"), null)

            val state =
                connections()
                    .observeConnectionState(MemberId("mem_ada"))
                    .first()

            assertEquals(true, (state as DomainResult.Success).value is ConnectionState.RequestSent)
        }

    @Test
    fun signingOutClearsQueuedRequests() =
        runTest {
            sendReply = NetworkResult.Failure(NetworkError.Unreachable)
            repository.send(MemberId("mem_ada"), null)

            repository.clearHeldRequests()

            assertEquals(emptyList(), pendingRows())
        }

    @Test
    fun blockingAMemberDropsTheirQueuedRequest() =
        runTest {
            sendReply = NetworkResult.Failure(NetworkError.Unreachable)
            repository.send(MemberId("mem_ada"), null)
            repository.send(MemberId("mem_grace"), null)

            repository.dropRequestsWith(MemberId("mem_ada"))

            assertEquals(listOf("mem_grace"), pendingRows().map { it.memberId })
        }

    @Test
    fun eachSendUsesAFreshKey() =
        runTest {
            repository.send(MemberId("mem_ada"), null)
            repository.send(MemberId("mem_grace"), null)

            assertNotEquals(sentKeys[0].second, sentKeys[1].second)
        }

    private fun connections() =
        OfflineFirstConnectionRepository(
            connectionsApi = connectionsApi,
            connectionDao = database.connectionDao(),
            pendingConnectionRequestDao = database.pendingConnectionRequestDao(),
            memberDao = database.memberDao(),
            chapterTopicDao = database.chapterTopicDao(),
            remoteKeyDao = database.remoteKeyDao(),
            transactionRunner = DirectTransactionRunner,
        )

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

        val withdrawnIds = mutableListOf<String>()

        override suspend fun withdraw(memberId: String): NetworkResult<Unit> {
            withdrawnIds += memberId
            return withdrawReply
        }

        override suspend fun accept(memberId: String) = acceptReply

        override suspend fun ignore(memberId: String) = ignoreReply

        override suspend fun restore(memberId: String) = restoreReply
    }
}
