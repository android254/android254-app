package ke.kotlinke.android254.core.data.events

import ke.kotlinke.android254.core.data.support.RobolectricTests
import ke.kotlinke.android254.core.data.support.inMemoryDatabase
import ke.kotlinke.android254.core.domain.ids.EventId
import ke.kotlinke.android254.core.network.auth.InMemoryTokenStore
import ke.kotlinke.android254.core.network.auth.models.AuthTokensDto
import ke.kotlinke.android254.core.network.events.models.EventUpdateDto
import ke.kotlinke.android254.core.network.events.models.NewEventUpdateDto
import ke.kotlinke.android254.core.network.events.models.SentUpdateDto
import ke.kotlinke.android254.core.network.events.models.SentUpdatesDto
import ke.kotlinke.android254.core.network.organiser.SentEventUpdates
import ke.kotlinke.android254.core.network.result.NetworkError
import ke.kotlinke.android254.core.network.result.NetworkResult
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Instant

class EventUpdateRepositoryImplTest : RobolectricTests() {
    private val database = inMemoryDatabase()
    private val eventId = EventId("event-1")
    private var reply: NetworkResult<List<EventUpdateDto>> = NetworkResult.Success(listOf(update("upd_1", "We moved to Hall B")))
    private val repository =
        EventUpdateRepositoryImpl(
            getEventUpdates = { reply },
            sentEventUpdates = NothingSent,
            eventUpdateDao = database.eventUpdateDao(),
            tokenStore = InMemoryTokenStore(tokens()),
        )

    @AfterTest
    fun tearDown() {
        database.close()
    }

    @Test
    fun theUpdatesAreShown() =
        runTest {
            assertEquals(listOf("We moved to Hall B"), repository.shown())
        }

    @Test
    fun theLastOnesAreShownOffline() =
        runTest {
            repository.shown()
            reply = NetworkResult.Failure(NetworkError.Unreachable)

            assertEquals(listOf("We moved to Hall B"), repository.observeUpdates(eventId).first().map { it.text })
        }

    @Test
    fun theyGoAwayOnceTheMemberIsNoLongerGoing() =
        runTest {
            repository.shown()
            reply = NetworkResult.Success(emptyList())

            assertEquals(emptyList(), repository.observeUpdates(eventId).first { it.isEmpty() })
        }

    private suspend fun EventUpdateRepositoryImpl.shown(): List<String> = observeUpdates(eventId).first { it.isNotEmpty() }.map { it.text }

    private fun update(
        id: String,
        text: String,
    ) = EventUpdateDto(id, text, Instant.parse("2027-01-23T06:14:00Z"))

    private fun tokens() = AuthTokensDto(accessToken = "access", refreshToken = "refresh", expiresAt = Instant.parse("2027-01-01T00:00:00Z"), memberId = "member-1")

    private object NothingSent : SentEventUpdates {
        override suspend fun all(eventId: String): NetworkResult<SentUpdatesDto> = NetworkResult.Failure(NetworkError.NotFound)

        override suspend fun send(
            eventId: String,
            body: NewEventUpdateDto,
            idempotencyKey: String,
        ): NetworkResult<SentUpdateDto> = NetworkResult.Failure(NetworkError.NotFound)
    }
}
