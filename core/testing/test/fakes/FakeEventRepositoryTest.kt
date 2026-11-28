package ke.kotlinke.android254.core.testing.fakes

import androidx.paging.testing.asSnapshot
import ke.kotlinke.android254.core.domain.ids.ChapterId
import ke.kotlinke.android254.core.domain.ids.EventId
import ke.kotlinke.android254.core.domain.events.EventStatus
import ke.kotlinke.android254.core.domain.result.DomainError
import ke.kotlinke.android254.core.domain.result.DomainResult
import ke.kotlinke.android254.core.testing.conditions.FakeConditions
import ke.kotlinke.android254.core.testing.conditions.FakeConditionsState
import ke.kotlinke.android254.core.testing.fixtures.Fixtures
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.take
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.runCurrent
import kotlin.test.Test
import kotlin.test.assertContains
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class FakeEventRepositoryTest {
    @Test
    fun `observeEvents lists the chapter's events and no event from another chapter`() =
        runTest {
            val repository = FakeEventRepository()

            val results = repository.observeEvents(Fixtures.nairobi.id).asSnapshot()

            assertContains(results, Fixtures.meetup)
            assertTrue(results.all { it.chapterId == Fixtures.nairobi.id })
        }

    @Test
    fun `observeEvent fails with NotFound for an unknown event`() =
        runTest {
            val repository = FakeEventRepository()

            val result = repository.observeEvent(EventId("event-unknown")).first()

            assertEquals(DomainResult.Failure(DomainError.NotFound), result)
        }

    @Test
    fun `observeEvent emits cancellation when an RSVP race cancels the event`() =
        runTest {
            val conditions = FakeConditions()
            val repository = FakeEventRepository(conditions = conditions)
            val observed = mutableListOf<DomainResult<ke.kotlinke.android254.core.domain.events.Event>>()
            backgroundScope.launch { repository.observeEvent(Fixtures.openEvent.id).take(2).toList(observed) }
            runCurrent()

            conditions.set(FakeConditionsState(rsvpScenario = ke.kotlinke.android254.core.testing.conditions.RsvpScenario.CancelledEventRace, eventCancelledDuringWrite = Fixtures.openEvent.id))
            runCurrent()

            assertEquals(EventStatus.Cancelled, (observed.last() as DomainResult.Success).value.status)
        }

    @Test
    fun `observeSessions lists the event's sessions in start order`() =
        runTest {
            val repository = FakeEventRepository()

            assertEquals(Fixtures.meetupSessions, repository.observeSessions(Fixtures.meetup.id).first())
        }

    @Test
    fun `refresh succeeds`() =
        runTest {
            val repository = FakeEventRepository()

            assertEquals(DomainResult.Success(Unit), repository.refresh(Fixtures.nairobi.id))
        }

    @Test
    fun `refresh fails with NotFound for a chapter the repository does not know`() =
        runTest {
            val repository = FakeEventRepository()

            assertEquals(
                DomainResult.Failure(DomainError.NotFound),
                repository.refresh(ChapterId("chapter-unknown")),
            )
        }

    @Test
    fun `observeEvent emits the read failure while a read failure is set`() =
        runTest {
            val conditions = FakeConditions(FakeConditionsState(readFailure = DomainError.Network))
            val repository = FakeEventRepository(conditions = conditions)

            assertEquals(
                DomainResult.Failure(DomainError.Network),
                repository.observeEvent(Fixtures.meetup.id).first(),
            )
        }

    @Test
    fun `observeSessions emits an empty list while a read failure is set`() =
        runTest {
            val conditions = FakeConditions(FakeConditionsState(readFailure = DomainError.Network))
            val repository = FakeEventRepository(conditions = conditions)

            assertEquals(emptyList(), repository.observeSessions(Fixtures.meetup.id).first())
        }

    @Test
    fun `refresh fails with the write failure while one is set`() =
        runTest {
            val conditions = FakeConditions(FakeConditionsState(writeFailure = DomainError.Forbidden))
            val repository = FakeEventRepository(conditions = conditions)

            assertEquals(
                DomainResult.Failure(DomainError.Forbidden),
                repository.refresh(Fixtures.nairobi.id),
            )
        }

    @Test
    fun `refresh fails with Network while offline, and reads keep serving the cache`() =
        runTest {
            val conditions = FakeConditions(FakeConditionsState(offline = true))
            val repository = FakeEventRepository(conditions = conditions)

            assertEquals(
                DomainResult.Failure(DomainError.Network),
                repository.refresh(Fixtures.nairobi.id),
            )
            assertEquals(DomainResult.Success(Fixtures.meetup), repository.observeEvent(Fixtures.meetup.id).first())
        }

    @Test
    fun `observeEvents pages through the chapter's events at page size two`() =
        runTest {
            val conditions = FakeConditions(FakeConditionsState(pageSize = 2))
            val repository = FakeEventRepository(conditions = conditions)
            val expected = Fixtures.events.filter { it.chapterId == Fixtures.nairobi.id }.sortedBy { it.startsAt }

            val loaded = repository.observeEvents(Fixtures.nairobi.id).asSnapshot { scrollTo(expected.lastIndex) }

            assertEquals(expected, loaded)
        }
}
