package ke.kotlinke.android254.core.data.safety

import ke.kotlinke.android254.core.data.connectionrequests.ConnectionRequestRepositoryImpl
import ke.kotlinke.android254.core.data.support.DirectTransactionRunner
import ke.kotlinke.android254.core.data.support.RobolectricTests
import ke.kotlinke.android254.core.data.support.inMemoryDatabase
import ke.kotlinke.android254.core.data.support.signedInTokens
import ke.kotlinke.android254.core.domain.ids.MemberId
import ke.kotlinke.android254.core.domain.result.DomainError
import ke.kotlinke.android254.core.domain.result.DomainResult
import ke.kotlinke.android254.core.domain.result.getOrNull
import ke.kotlinke.android254.core.domain.safety.models.ReportReasonDomain
import ke.kotlinke.android254.core.local.community.ConnectionEntity
import ke.kotlinke.android254.core.local.database.Android254Database
import ke.kotlinke.android254.core.network.auth.InMemoryTokenStore
import ke.kotlinke.android254.core.network.common.ItemsDto
import ke.kotlinke.android254.core.network.connectionrequests.AnswerConnectionRequest
import ke.kotlinke.android254.core.network.connectionrequests.GetConnectionRequests
import ke.kotlinke.android254.core.network.connectionrequests.SendConnectionRequest
import ke.kotlinke.android254.core.network.connectionrequests.models.ConnectionRequestsDto
import ke.kotlinke.android254.core.network.people.MemberSummaryDto
import ke.kotlinke.android254.core.network.result.NetworkError
import ke.kotlinke.android254.core.network.result.NetworkResult
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.time.Instant

class BlockRepositoryImplTest : RobolectricTests() {
    private val database: Android254Database = inMemoryDatabase()
    private var blockReply: NetworkResult<Unit> = NetworkResult.Success(Unit)
    private var reported: Pair<String, String>? = null
    private var reportReply: NetworkResult<Unit> = NetworkResult.Success(Unit)
    private val requests =
        ConnectionRequestRepositoryImpl(
            getConnectionRequests = GetConnectionRequests { NetworkResult.Success(ConnectionRequestsDto(received = emptyList(), sentCount = 0)) },
            sendConnectionRequest = SendConnectionRequest { _, _, _ -> NetworkResult.Failure(NetworkError.NotFound) },
            answerConnectionRequest = NoAnswers,
            connectionDao = database.connectionDao(),
            memberDao = database.memberDao(),
            transactionRunner = DirectTransactionRunner,
            pendingConnectionRequestDao = database.pendingConnectionRequestDao(),
            tokenStore = InMemoryTokenStore(signedInTokens()),
        )
    private var unblockReply: NetworkResult<Unit> = NetworkResult.Success(Unit)
    private var blockedReply: NetworkResult<ItemsDto<MemberSummaryDto>> = NetworkResult.Failure(NetworkError.Unreachable)
    private val blocks =
        BlockRepositoryImpl(
            blockMember = { blockReply },
            unblockMember = { unblockReply },
            getBlockedMembers = { blockedReply },
            connectionDao = database.connectionDao(),
            connectionRequests = requests,
        )
    private val reports =
        ReportRepositoryImpl { memberId, reason ->
            reported = memberId to reason
            reportReply
        }

    private suspend fun cachedSince() =
        database
            .connectionDao()
            .observeConnection("mem_ada")
            .first()
            ?.connectedAt

    @AfterTest
    fun tearDown() {
        database.close()
    }

    @Test
    fun blockingRemovesTheCachedConnection() =
        runTest {
            database.connectionDao().insertAtTop(ConnectionEntity("mem_ada", Instant.parse("2026-03-01T00:00:00Z"), 0))
            assertEquals(Instant.parse("2026-03-01T00:00:00Z"), cachedSince())

            assertEquals(DomainResult.Success(true), blocks.block(MemberId("mem_ada")))

            assertNull(cachedSince())
        }

    @Test
    fun aFailedBlockKeepsTheConnectionAndMapsTheError() =
        runTest {
            database.connectionDao().insertAtTop(ConnectionEntity("mem_ada", Instant.parse("2026-03-01T00:00:00Z"), 0))
            blockReply = NetworkResult.Failure(NetworkError.Conflict(null))

            assertEquals(DomainResult.Failure(DomainError.Conflict(null)), blocks.block(MemberId("mem_ada")))
            assertEquals(Instant.parse("2026-03-01T00:00:00Z"), cachedSince())
        }

    @Test
    fun blockedMembersAreListedInTheOrderTheServerSends() =
        runTest {
            blockedReply =
                NetworkResult.Success(
                    ItemsDto(
                        listOf(
                            MemberSummaryDto("mem_brian", "Brian Otieno", "brian", avatarUrl = null),
                            MemberSummaryDto("mem_ada", "Ada Lovelace", "ada", avatarUrl = null),
                        ),
                    ),
                )

            val blocked = blocks.blockedMembers().getOrNull()

            assertEquals(listOf("Brian Otieno", "Ada Lovelace"), blocked?.map { it.displayName })
        }

    @Test
    fun knownBlocksFollowBlockingUnblockingAndSignOut() =
        runTest {
            blocks.block(MemberId("mem_ada"))
            blocks.block(MemberId("mem_brian"))
            assertEquals(setOf(MemberId("mem_ada"), MemberId("mem_brian")), blocks.knownBlockedIds.value)

            blocks.unblock(MemberId("mem_ada"))
            assertEquals(setOf(MemberId("mem_brian")), blocks.knownBlockedIds.value)

            blocks.clearKnownBlocks()
            assertEquals(emptySet(), blocks.knownBlockedIds.value)
        }

    @Test
    fun aBlockedListThatCantBeReachedFails() =
        runTest {
            assertEquals(DomainResult.Failure(DomainError.Network), blocks.blockedMembers())
        }

    @Test
    fun unblockingSomeoneWhoIsntBlockedCountsAsDone() =
        runTest {
            assertEquals(DomainResult.Success(true), blocks.unblock(MemberId("mem_ada")))

            unblockReply = NetworkResult.Failure(NetworkError.NotFound)
            assertEquals(DomainResult.Success(true), blocks.unblock(MemberId("mem_ada")))

            unblockReply = NetworkResult.Failure(NetworkError.Unreachable)
            assertEquals(DomainResult.Failure(DomainError.Network), blocks.unblock(MemberId("mem_ada")))
        }

    @Test
    fun reportingSendsTheReasonInTheWireForm() =
        runTest {
            val sent =
                ReportReasonDomain.entries.map { reason ->
                    assertEquals(DomainResult.Success(true), reports.report(MemberId("mem_ada"), reason))
                    reported
                }

            assertEquals(listOf("SPAM", "HARASSMENT", "OTHER").map { "mem_ada" to it }, sent)
        }

    @Test
    fun aFailedReportMapsTheError() =
        runTest {
            reportReply = NetworkResult.Failure(NetworkError.NotFound)

            assertEquals(DomainResult.Failure(DomainError.NotFound), reports.report(MemberId("mem_ada"), ReportReasonDomain.Spam))
        }

    private object NoAnswers : AnswerConnectionRequest {
        override suspend fun withdraw(memberId: String) = NetworkResult.Success(Unit)

        override suspend fun accept(memberId: String) = NetworkResult.Failure(NetworkError.NotFound)

        override suspend fun ignore(memberId: String) = NetworkResult.Success(Unit)

        override suspend fun restore(memberId: String) = NetworkResult.Success(Unit)
    }
}
