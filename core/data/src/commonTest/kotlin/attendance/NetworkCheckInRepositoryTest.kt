package ke.kotlinke.android254.core.data.attendance

import androidx.paging.testing.asSnapshot
import ke.kotlinke.android254.core.data.support.FakeCheckInApi
import ke.kotlinke.android254.core.data.support.awaitUntil
import ke.kotlinke.android254.core.domain.attendance.CheckInResult
import ke.kotlinke.android254.core.domain.attendance.CheckInSummary
import ke.kotlinke.android254.core.domain.attendance.EntryType
import ke.kotlinke.android254.core.domain.ids.EventId
import ke.kotlinke.android254.core.domain.result.DomainError
import ke.kotlinke.android254.core.domain.result.DomainException
import ke.kotlinke.android254.core.domain.result.DomainResult
import ke.kotlinke.android254.core.network.attendance.CheckInApi
import ke.kotlinke.android254.core.network.attendance.CheckInCodeDto
import ke.kotlinke.android254.core.network.attendance.CheckInResultDto
import ke.kotlinke.android254.core.network.attendance.CheckInSummaryDto
import ke.kotlinke.android254.core.network.common.PageDto
import ke.kotlinke.android254.core.network.result.NetworkError
import ke.kotlinke.android254.core.network.result.NetworkResult
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertIs
import kotlin.test.assertNotEquals
import kotlin.test.assertNull
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Instant
import kotlin.time.TestTimeSource
import ke.kotlinke.android254.core.network.attendance.EntryType as EntryTypeDto

class NetworkCheckInRepositoryTest {
    private val api = FakeCheckInApi()
    private val timeSource = TestTimeSource()
    private val repository = NetworkCheckInRepository(api, timeSource)
    private val eventId = EventId("evt_2701")
    private val at = Instant.parse("2027-01-23T06:15:00Z")

    @Test
    fun checkInReturnsCheckedInWithTheAttendeeAndEntryType() =
        runTest {
            api.checkInReplies.enqueue(NetworkResult.Success(CheckInResultDto.CheckedIn("Zawadi Otieno", EntryTypeDto.SPEAKER, at)))
            api.summaryReplies.enqueue(NetworkResult.Success(summaryDto(checkedIn = 1, capacity = 100)))

            val result = repository.checkIn(eventId, "AB12CD")

            assertEquals(
                DomainResult.Success(CheckInResult.CheckedIn("Zawadi Otieno", EntryType.Speaker, at)),
                result,
            )
        }

    @Test
    fun checkInReturnsAlreadyCheckedInAsASuccess() =
        runTest {
            val first = Instant.parse("2027-01-23T06:01:00Z")
            api.checkInReplies.enqueue(NetworkResult.Success(CheckInResultDto.AlreadyCheckedIn("Zawadi Otieno", first)))
            api.summaryReplies.enqueue(NetworkResult.Success(summaryDto(checkedIn = 1, capacity = 100)))

            val result = repository.checkIn(eventId, "AB12CD")

            assertEquals(
                DomainResult.Success(CheckInResult.AlreadyCheckedIn("Zawadi Otieno", first)),
                result,
            )
        }

    @Test
    fun checkInReturnsNotOnListAsASuccess() =
        runTest {
            api.checkInReplies.enqueue(NetworkResult.Success(CheckInResultDto.NotOnList("ZZ99ZZ")))
            api.summaryReplies.enqueue(NetworkResult.Success(summaryDto(checkedIn = 0, capacity = 100)))

            val result = repository.checkIn(eventId, "ZZ99ZZ")

            assertEquals(DomainResult.Success(CheckInResult.NotOnList("ZZ99ZZ")), result)
        }

    @Test
    fun checkInSendsAShortCodeAndAQrPayloadAsTheirOwnCodeTypes() =
        runTest {
            api.checkInReplies.enqueue(NetworkResult.Success(CheckInResultDto.NotOnList("AB12CD")))
            api.checkInReplies.enqueue(NetworkResult.Success(CheckInResultDto.NotOnList("A254:tkt_9981:sig_3f9a")))
            api.summaryReplies.enqueue(NetworkResult.Success(summaryDto(checkedIn = 0, capacity = 100)))
            api.summaryReplies.enqueue(NetworkResult.Success(summaryDto(checkedIn = 0, capacity = 100)))

            repository.checkIn(eventId, "AB12CD")
            repository.checkIn(eventId, "A254:tkt_9981:sig_3f9a")

            assertEquals(
                listOf<CheckInCodeDto>(
                    CheckInCodeDto.ShortCode("AB12CD"),
                    CheckInCodeDto.QrPayload("A254:tkt_9981:sig_3f9a"),
                ),
                api.sentCodes,
            )
        }

    @Test
    fun checkInForbiddenFailsWithForbidden() =
        runTest {
            api.checkInReplies.enqueue(NetworkResult.Failure(NetworkError.Forbidden))

            assertEquals(DomainResult.Failure(DomainError.Forbidden), repository.checkIn(eventId, "AB12CD"))
        }

    @Test
    fun checkInConflictFailsWithConflict() =
        runTest {
            api.checkInReplies.enqueue(NetworkResult.Failure(NetworkError.Conflict("Online events have no door check-in")))

            assertEquals(
                DomainResult.Failure(DomainError.Conflict(reason = "Online events have no door check-in")),
                repository.checkIn(eventId, "AB12CD"),
            )
        }

    @Test
    fun undoLastCheckInConflictFailsWithConflict() =
        runTest {
            api.undoReplies.enqueue(NetworkResult.Failure(NetworkError.Conflict("There is no check-in to undo")))

            assertEquals(
                DomainResult.Failure(DomainError.Conflict(reason = "There is no check-in to undo")),
                repository.undoLastCheckIn(eventId),
            )
        }

    @Test
    fun checkInAndUndoSendAFreshIdempotencyKeyPerCall() =
        runTest {
            api.checkInReplies.enqueue(NetworkResult.Success(CheckInResultDto.NotOnList("AB12CD")))
            api.checkInReplies.enqueue(NetworkResult.Success(CheckInResultDto.NotOnList("AB12CD")))
            api.undoReplies.enqueue(NetworkResult.Success(CheckInResultDto.NotOnList("AB12CD")))
            repeat(3) { api.summaryReplies.enqueue(NetworkResult.Success(summaryDto(checkedIn = 0, capacity = 100))) }

            repository.checkIn(eventId, "AB12CD")
            repository.checkIn(eventId, "AB12CD")
            repository.undoLastCheckIn(eventId)

            assertEquals(3, api.idempotencyKeys.size)
            assertEquals(3, api.idempotencyKeys.toSet().size)
            assertNotEquals(api.idempotencyKeys[0], api.idempotencyKeys[1])
        }

    @Test
    fun observeSummaryEmitsTheSummaryBeforeAndAfterACheckIn() =
        runTest {
            api.summaryReplies.enqueue(NetworkResult.Success(summaryDto(checkedIn = 0, capacity = 100)))
            api.checkInReplies.enqueue(NetworkResult.Success(CheckInResultDto.CheckedIn("Zawadi Otieno", EntryTypeDto.GENERAL, at)))
            api.summaryReplies.enqueue(NetworkResult.Success(summaryDto(checkedIn = 1, capacity = 100)))

            val seen = collect(repository.observeSummary(eventId))
            awaitUntil { summaryCounts(seen) == listOf(0 to 100) }
            assertEquals(listOf(0 to 100), summaryCounts(seen))

            repository.checkIn(eventId, "AB12CD")
            awaitUntil { summaryCounts(seen) == listOf(0 to 100, 1 to 100) }
            assertEquals(listOf(0 to 100, 1 to 100), summaryCounts(seen))
        }

    @Test
    fun observeSummaryKeepsANullCapacityAndLeavesStillToArriveNull() =
        runTest {
            api.summaryReplies.enqueue(NetworkResult.Success(summaryDto(checkedIn = 5, capacity = null)))

            val seen = collect(repository.observeSummary(eventId))
            awaitUntil { seen.isNotEmpty() }

            val summary = assertIs<DomainResult.Success<CheckInSummary>>(seen.single()).value
            assertNull(summary.capacity)
            assertNull(summary.stillToArrive)
        }

    @Test
    fun observeSummaryWithoutCacheEmitsForbiddenWhenTheFetchIsForbidden() =
        runTest {
            api.summaryReplies.enqueue(NetworkResult.Failure(NetworkError.Forbidden))

            val seen = collect(repository.observeSummary(eventId))
            awaitUntil { seen.isNotEmpty() }

            assertEquals(listOf<DomainResult<CheckInSummary>>(DomainResult.Failure(DomainError.Forbidden)), seen)
        }

    @Test
    fun observeRecentCheckInsReturnsNewestFirstAcrossTwoPages() =
        runTest {
            api.recentReplies.enqueue(
                NetworkResult.Success(
                    PageDto(
                        items = listOf(checkedInDto("Newest", at), checkedInDto("Second", at)),
                        nextCursor = "page-2",
                    ),
                ),
            )
            api.recentReplies.enqueue(
                NetworkResult.Success(PageDto(items = listOf(checkedInDto("Oldest", at)), nextCursor = null)),
            )

            val names = repository.observeRecentCheckIns(eventId).asSnapshot().map { (it as CheckInResult.CheckedIn).attendeeName }

            assertEquals(listOf("Newest", "Second", "Oldest"), names)
        }

    @Test
    fun observeRecentCheckInsSurfacesForbiddenFromAPageLoad() =
        runTest {
            api.recentReplies.enqueue(NetworkResult.Failure(NetworkError.Forbidden))

            val failure =
                assertFailsWith<DomainException> { repository.observeRecentCheckIns(eventId).asSnapshot() }

            assertEquals(DomainError.Forbidden, failure.error)
        }

    @Test
    fun checkInRetriesAnUnreachableAttemptWithTheSameKeyAndReturnsTheResult() =
        runTest {
            api.checkInReplies.enqueue(NetworkResult.Failure(NetworkError.Unreachable))
            api.checkInReplies.enqueue(NetworkResult.Success(CheckInResultDto.CheckedIn("Zawadi Otieno", EntryTypeDto.GENERAL, at)))
            api.summaryReplies.enqueue(NetworkResult.Success(summaryDto(checkedIn = 1, capacity = 100)))

            val result = repository.checkIn(eventId, "AB12CD")

            assertEquals(DomainResult.Success(CheckInResult.CheckedIn("Zawadi Otieno", EntryType.General, at)), result)
            assertEquals(2, api.idempotencyKeys.size)
            assertEquals(1, api.idempotencyKeys.toSet().size)
        }

    @Test
    fun checkInReturnsNetworkAfterThreeUnreachableAttemptsWithoutRefetchingTheSummary() =
        runTest {
            repeat(3) { api.checkInReplies.enqueue(NetworkResult.Failure(NetworkError.Unreachable)) }

            val result = repository.checkIn(eventId, "AB12CD")

            assertEquals(DomainResult.Failure(DomainError.Network), result)
            assertEquals(3, api.idempotencyKeys.size)
        }

    @Test
    fun checkingInAgainAfterNoAnswerReusesTheKeyUntilTheServerAnswers() =
        runTest {
            repeat(3) { api.checkInReplies.enqueue(NetworkResult.Failure(NetworkError.Unreachable)) }
            repeat(2) {
                api.checkInReplies.enqueue(NetworkResult.Success(CheckInResultDto.CheckedIn("Zawadi Otieno", EntryTypeDto.GENERAL, at)))
                api.summaryReplies.enqueue(NetworkResult.Success(summaryDto(checkedIn = 1, capacity = 100)))
            }

            repeat(3) { repository.checkIn(eventId, "AB12CD") }

            assertEquals(
                1,
                api.idempotencyKeys
                    .take(4)
                    .toSet()
                    .size,
            )
            assertNotEquals(api.idempotencyKeys[3], api.idempotencyKeys[4])
        }

    @Test
    fun checkingInAgainAfterNoAnswerUsesANewKeyForAnotherCodeOrTooLateARetry() =
        runTest {
            repeat(9) { api.checkInReplies.enqueue(NetworkResult.Failure(NetworkError.Unreachable)) }

            repository.checkIn(eventId, "AB12CD")
            repository.checkIn(eventId, "ZZ99ZZ")
            timeSource += 2.minutes
            repository.checkIn(eventId, "AB12CD")

            assertEquals(3, api.idempotencyKeys.toSet().size)
        }

    @Test
    fun typingTheCodeAfterAScanGotNoAnswerReusesTheKey() =
        runTest {
            repeat(6) { api.checkInReplies.enqueue(NetworkResult.Failure(NetworkError.Unreachable)) }

            repository.checkIn(eventId, "kke254:ticket:zawadi-meetup-AB12CD")
            repository.checkIn(eventId, "AB12CD")

            assertEquals(1, api.idempotencyKeys.toSet().size)
        }

    @Test
    fun checkInGivesUpWhenTheServerNeverReplies() =
        runTest {
            val silent =
                object : CheckInApi by api {
                    override suspend fun checkIn(
                        eventId: String,
                        code: CheckInCodeDto,
                        idempotencyKey: String,
                    ): NetworkResult<CheckInResultDto> = awaitCancellation()
                }

            val result = NetworkCheckInRepository(silent).checkIn(eventId, "AB12CD")

            assertEquals(DomainResult.Failure(DomainError.Network), result)
        }

    @Test
    fun checkInReturnsItsResultWhenTheCountNeverLoads() =
        runTest {
            api.checkInReplies.enqueue(NetworkResult.Success(CheckInResultDto.NotOnList("ZZ99ZZ")))
            val silent =
                object : CheckInApi by api {
                    override suspend fun getSummary(eventId: String): NetworkResult<CheckInSummaryDto> = awaitCancellation()
                }

            val result = NetworkCheckInRepository(silent).checkIn(eventId, "ZZ99ZZ")

            assertEquals(DomainResult.Success(CheckInResult.NotOnList("ZZ99ZZ")), result)
        }

    @Test
    fun checkInForbiddenIsNotRetried() =
        runTest {
            api.checkInReplies.enqueue(NetworkResult.Failure(NetworkError.Forbidden))

            assertEquals(DomainResult.Failure(DomainError.Forbidden), repository.checkIn(eventId, "AB12CD"))
            assertEquals(1, api.idempotencyKeys.size)
        }

    @Test
    fun undoLastCheckInRetriesAServerErrorAndReturnsTheResult() =
        runTest {
            api.undoReplies.enqueue(NetworkResult.Failure(NetworkError.Server(status = 503, message = null)))
            api.undoReplies.enqueue(NetworkResult.Success(CheckInResultDto.CheckedIn("Zawadi Otieno", EntryTypeDto.GENERAL, at)))
            api.summaryReplies.enqueue(NetworkResult.Success(summaryDto(checkedIn = 0, capacity = 100)))

            val result = repository.undoLastCheckIn(eventId)

            assertEquals(DomainResult.Success(CheckInResult.CheckedIn("Zawadi Otieno", EntryType.General, at)), result)
            assertEquals(2, api.idempotencyKeys.size)
            assertEquals(1, api.idempotencyKeys.toSet().size)
        }

    @Test
    fun undoLastCheckInConflictIsNotRetried() =
        runTest {
            api.undoReplies.enqueue(NetworkResult.Failure(NetworkError.Conflict("There is no check-in to undo")))

            assertEquals(
                DomainResult.Failure(DomainError.Conflict(reason = "There is no check-in to undo")),
                repository.undoLastCheckIn(eventId),
            )
            assertEquals(1, api.idempotencyKeys.size)
        }

    private fun summaryDto(
        checkedIn: Int,
        capacity: Int?,
    ) = CheckInSummaryDto(eventId = eventId.value, checkedIn = checkedIn, capacity = capacity)

    private fun checkedInDto(
        name: String,
        at: Instant,
    ) = CheckInResultDto.CheckedIn(attendeeName = name, entryType = EntryTypeDto.GENERAL, at = at)

    private fun <T> TestScope.collect(flow: Flow<T>): MutableList<T> {
        val seen = mutableListOf<T>()
        backgroundScope.launch { flow.collect { seen += it } }
        return seen
    }

    private fun summaryCounts(results: List<DomainResult<CheckInSummary>>): List<Pair<Int, Int?>> =
        results.map {
            val summary = (it as DomainResult.Success).value
            summary.checkedIn to summary.capacity
        }
}
